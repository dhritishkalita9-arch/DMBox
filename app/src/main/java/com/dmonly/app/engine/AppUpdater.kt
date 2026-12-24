package com.dmonly.app.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256Digest: String?
)

data class GitHubRelease(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val apkAsset: ReleaseAsset?
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: GitHubRelease) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class NoApkAsset(val release: GitHubRelease) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface DownloadResult {
    data class Success(val apkFile: File) : DownloadResult
    data class Error(val message: String) : DownloadResult
}

sealed interface InstallLaunchResult {
    data object Launched : InstallLaunchResult
    data object NeedsInstallPermission : InstallLaunchResult
    data class Error(val message: String) : InstallLaunchResult
}

/**
 * On-demand, zero-background-polling GitHub Releases updater.
 * Uses strictly Android/JDK HttpURLConnection + org.json (zero Retrofit/OkHttp bloat)
 * with HTTPS host allowlisting, redirect validation, SHA-256 digest check, and
 * package-name archive verification before invoking the system installer.
 */
object AppUpdater {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_REDIRECTS = 5
    private const val MAX_APK_BYTES = 50L * 1024L * 1024L
    private const val UPDATE_CACHE_DIR = "updates"
    private const val UPDATE_APK_NAME = "dmbox-update.apk"

    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")
    private val VERSION_STRIP_REGEX = Regex("""^[vV]+""")
    private val SHA256_REGEX = Regex("""[0-9a-fA-F]{64}""")

    fun getCurrentVersionName(context: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    /**
     * Normalizes "owner/repo" or "https://github.com/owner/repo(.git|/releases)" to "owner/repo".
     */
    fun normalizeRepoSlug(rawInput: String): String? {
        var cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return null

        val lower = cleaned.lowercase(Locale.US)
        if (lower.startsWith("https://github.com/") || lower.startsWith("http://github.com/")) {
            val path = try {
                URI(cleaned).path.orEmpty()
            } catch (_: Exception) {
                return null
            }
            val segments = path.split('/').filter { it.isNotBlank() }
            if (segments.size < 2) return null
            cleaned = "${segments[0]}/${segments[1]}"
        }

        cleaned = cleaned.trimEnd('/')
        if (cleaned.endsWith(".git", ignoreCase = true)) {
            cleaned = cleaned.dropLast(4)
        }
        return if (REPO_SLUG_REGEX.matches(cleaned)) cleaned else null
    }

    /**
     * Compares numeric semantic versions (e.g. "v1.10.0" > "1.2.0", "1.2.0-beta" < "1.2.0").
     */
    fun compareVersions(candidate: String, current: String): Int {
        val (candCore, candPre) = splitVersion(candidate)
        val (currCore, currPre) = splitVersion(current)

        val maxLen = maxOf(candCore.size, currCore.size)
        for (i in 0 until maxLen) {
            val c = candCore.getOrElse(i) { 0 }
            val u = currCore.getOrElse(i) { 0 }
            if (c != u) return c.compareTo(u)
        }

        return when {
            candPre == null && currPre != null -> 1
            candPre != null && currPre == null -> -1
            candPre != null && currPre != null -> candPre.compareTo(currPre)
            else -> 0
        }
    }

    private fun splitVersion(raw: String): Pair<List<Int>, String?> {
        val stripped = raw.trim().replace(VERSION_STRIP_REGEX, "")
        val plusCut = stripped.substringBefore('+')
        val coreText = plusCut.substringBefore('-')
        val preRelease = if ('-' in plusCut) plusCut.substringAfter('-').takeIf { it.isNotBlank() } else null
        val parts = coreText.split('.').map { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
        return parts to preRelease
    }

    /**
     * Strictly allows HTTPS URLs on GitHub's official release and asset hosts.
     */
    fun isTrustedDownloadUrl(rawUrl: String): Boolean {
        val uri = try {
            URI(rawUrl.trim())
        } catch (_: Exception) {
            return false
        }
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host == "github.com" ||
            host == "api.github.com" ||
            host == "objects.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    fun parseLatestRelease(jsonText: String, currentVersion: String): UpdateCheckResult {
        return try {
            val obj = JSONObject(jsonText)
            if (obj.optBoolean("draft", false)) {
                return UpdateCheckResult.UpToDate(currentVersion)
            }
            val tagName = obj.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return UpdateCheckResult.Error("Invalid release metadata from GitHub.")
            }

            val cleanVersion = tagName.replace(VERSION_STRIP_REGEX, "").ifBlank { tagName }
            val title = obj.optString("name").trim().ifBlank { tagName }
            val body = obj.optString("body").trim()
            val htmlUrl = obj.optString("html_url").trim()
            val assetsArray = obj.optJSONArray("assets") ?: JSONArray()
            val apkAsset = pickBestApkAsset(assetsArray)

            val release = GitHubRelease(
                tagName = tagName,
                versionName = cleanVersion,
                title = title,
                notes = body,
                htmlUrl = htmlUrl,
                apkAsset = apkAsset
            )

            if (compareVersions(cleanVersion, currentVersion) <= 0) {
                UpdateCheckResult.UpToDate(currentVersion)
            } else if (apkAsset == null) {
                UpdateCheckResult.NoApkAsset(release)
            } else {
                UpdateCheckResult.UpdateAvailable(release)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Could not parse GitHub release response.")
        }
    }

    private fun pickBestApkAsset(assets: JSONArray): ReleaseAsset? {
        val candidates = mutableListOf<ReleaseAsset>()
        for (i in 0 until assets.length()) {
            val item = assets.optJSONObject(i) ?: continue
            val name = item.optString("name").trim()
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val url = item.optString("browser_download_url").trim()
            if (!isTrustedDownloadUrl(url)) continue
            val size = item.optLong("size", 0L)
            val digestRaw = item.optString("digest").trim()
            val sha256 = if (digestRaw.startsWith("sha256:", ignoreCase = true)) {
                digestRaw.substringAfter(':').takeIf { SHA256_REGEX.matches(it) }?.lowercase(Locale.US)
            } else {
                null
            }
            candidates.add(ReleaseAsset(name = name, downloadUrl = url, sizeBytes = size, sha256Digest = sha256))
        }
        if (candidates.isEmpty()) return null
        // Prefer signed release APKs over unsigned or debug artifacts.
        return candidates.firstOrNull {
            it.name.contains("release", ignoreCase = true) && !it.name.contains("unsigned", ignoreCase = true)
        } ?: candidates.firstOrNull {
            !it.name.contains("unsigned", ignoreCase = true)
        } ?: candidates.first()
    }

    fun checkForUpdate(rawRepoSlug: String, currentVersion: String): UpdateCheckResult {
        val repoSlug = normalizeRepoSlug(rawRepoSlug)
            ?: return UpdateCheckResult.Error("Enter a valid GitHub repo like owner/DMbox.")

        val apiUrl = "https://api.github.com/repos/$repoSlug/releases/latest"
        var conn: HttpURLConnection? = null
        return try {
            conn = openTrustedConnection(apiUrl, accept = "application/vnd.github+json", currentVersion = currentVersion)
            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    parseLatestRelease(body, currentVersion)
                }
                HttpURLConnection.HTTP_NOT_FOUND ->
                    UpdateCheckResult.Error("No published releases found for $repoSlug.")
                HttpURLConnection.HTTP_FORBIDDEN ->
                    UpdateCheckResult.Error("GitHub rate limit reached. Try again later.")
                else ->
                    UpdateCheckResult.Error("GitHub returned HTTP $code.")
            }
        } catch (_: SecurityException) {
            UpdateCheckResult.Error("Blocked untrusted redirect URL.")
        } catch (_: java.net.UnknownHostException) {
            UpdateCheckResult.Error("No internet connection.")
        } catch (_: java.net.SocketTimeoutException) {
            UpdateCheckResult.Error("Connection timed out.")
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message?.take(80) ?: "Update check failed.")
        } finally {
            conn?.disconnect()
        }
    }

    fun downloadApk(
        context: Context,
        asset: ReleaseAsset,
        currentVersion: String,
        onProgress: (Int) -> Unit
    ): DownloadResult {
        if (!isTrustedDownloadUrl(asset.downloadUrl)) {
            return DownloadResult.Error("Untrusted download URL blocked.")
        }
        if (asset.sizeBytes > MAX_APK_BYTES) {
            return DownloadResult.Error("APK exceeds 50 MB safety limit.")
        }

        val updatesDir = File(context.cacheDir, UPDATE_CACHE_DIR).apply {
            if (!exists()) mkdirs()
        }
        // Clean older cached APKs before downloading.
        updatesDir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        val targetFile = File(updatesDir, UPDATE_APK_NAME)

        var conn: HttpURLConnection? = null
        return try {
            conn = openTrustedConnection(
                startUrl = asset.downloadUrl,
                accept = "application/vnd.android.package-archive, application/octet-stream",
                currentVersion = currentVersion
            )
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return DownloadResult.Error("Download failed (HTTP ${conn.responseCode}).")
            }

            val totalBytes = if (conn.contentLengthLong > 0L) conn.contentLengthLong else asset.sizeBytes
            if (totalBytes > MAX_APK_BYTES) {
                return DownloadResult.Error("APK exceeds 50 MB safety limit.")
            }

            val sha = if (asset.sha256Digest != null) MessageDigest.getInstance("SHA-256") else null
            var downloaded = 0L
            var lastReportedPct = -1

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            targetFile.delete()
                            return DownloadResult.Error("APK exceeds 50 MB safety limit.")
                        }
                        output.write(buffer, 0, read)
                        sha?.update(buffer, 0, read)
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReportedPct && (pct - lastReportedPct >= 2 || pct == 100)) {
                                lastReportedPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (downloaded < 4L || !hasZipMagicBytes(targetFile)) {
                targetFile.delete()
                return DownloadResult.Error("Downloaded file is not a valid APK.")
            }

            if (sha != null && asset.sha256Digest != null) {
                val actualHex = sha.digest().joinToString("") { "%02x".format(it) }
                if (!actualHex.equals(asset.sha256Digest, ignoreCase = true)) {
                    targetFile.delete()
                    return DownloadResult.Error("APK checksum mismatch. Download aborted.")
                }
            }

            if (!matchesExpectedPackage(context, targetFile)) {
                targetFile.delete()
                return DownloadResult.Error("Downloaded APK package name does not match DMbox.")
            }

            onProgress(100)
            DownloadResult.Success(targetFile)
        } catch (_: SecurityException) {
            targetFile.delete()
            DownloadResult.Error("Blocked untrusted redirect during download.")
        } catch (_: java.net.UnknownHostException) {
            targetFile.delete()
            DownloadResult.Error("No internet connection.")
        } catch (_: java.net.SocketTimeoutException) {
            targetFile.delete()
            DownloadResult.Error("Download timed out.")
        } catch (e: Exception) {
            targetFile.delete()
            DownloadResult.Error(e.message?.take(80) ?: "Download failed.")
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallUnknownAppsSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists()) return InstallLaunchResult.Error("Update file missing. Download again.")
        if (!canInstallPackages(context)) return InstallLaunchResult.NeedsInstallPermission

        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallLaunchResult.Launched
        } catch (e: Exception) {
            InstallLaunchResult.Error(e.message?.take(80) ?: "Could not open installer.")
        }
    }

    fun openReleasePage(context: Context, rawUrl: String): Boolean {
        if (!isTrustedDownloadUrl(rawUrl)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun openTrustedConnection(
        startUrl: String,
        accept: String,
        currentVersion: String
    ): HttpURLConnection {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!isTrustedDownloadUrl(currentUrl)) {
                throw SecurityException("Untrusted host: $currentUrl")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "DMbox-Android/$currentVersion")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw SecurityException("Redirect missing Location")
                val resolved = URI(currentUrl).resolve(location).toString()
                if (!isTrustedDownloadUrl(resolved)) throw SecurityException("Untrusted redirect")
                currentUrl = resolved
            } else {
                return conn
            }
        }
        throw SecurityException("Too many redirects")
    }

    private fun hasZipMagicBytes(file: File): Boolean {
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(4)
                if (input.read(header) < 4) return false
                header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() && header[3] == 0x04.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun matchesExpectedPackage(context: Context, apkFile: File): Boolean {
        val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                apkFile.absolutePath,
                android.content.pm.PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
        } ?: return false
        val pkg = archiveInfo.packageName ?: return false
        // Allow either base release package or debug suffix package.
        val basePkg = context.packageName.removeSuffix(".debug")
        return pkg == context.packageName || pkg == basePkg
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "APK"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
