package com.dmonly.app.engine

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.net.URI
import java.util.Locale

/**
 * Strictly offline release helper.
 * Opens the user's GitHub Releases page in the system browser instead of requesting
 * INTERNET or REQUEST_INSTALL_PACKAGES permissions.
 */
object AppUpdater {

    const val DEFAULT_REPO_SLUG = "dhritishkalita9-arch/DMBox"
    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")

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

    fun buildReleasesUrl(rawRepoSlug: String): String? {
        val slug = normalizeRepoSlug(rawRepoSlug) ?: return null
        return "https://github.com/$slug/releases/latest"
    }

    fun isTrustedGithubUrl(rawUrl: String): Boolean {
        val uri = try {
            URI(rawUrl.trim())
        } catch (_: Exception) {
            return false
        }
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host == "github.com"
    }

    fun openReleasesPage(context: Context, rawRepoSlug: String): Boolean {
        val url = buildReleasesUrl(rawRepoSlug) ?: return false
        if (!isTrustedGithubUrl(url)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
