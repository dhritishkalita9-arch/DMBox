package com.dmonly.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun normalizeRepoSlug_acceptsSlugAndGithubUrls() {
        assertEquals("dhritish/DMbox", AppUpdater.normalizeRepoSlug("dhritish/DMbox"))
        assertEquals("dhritish/DMbox", AppUpdater.normalizeRepoSlug("  dhritish/DMbox/  "))
        assertEquals("dhritish/DMbox", AppUpdater.normalizeRepoSlug("https://github.com/dhritish/DMbox"))
        assertEquals("dhritish/DMbox", AppUpdater.normalizeRepoSlug("https://github.com/dhritish/DMbox.git"))
        assertEquals("dhritish/DMbox", AppUpdater.normalizeRepoSlug("https://github.com/dhritish/DMbox/releases"))
        assertNull(AppUpdater.normalizeRepoSlug(""))
        assertNull(AppUpdater.normalizeRepoSlug("just-one-word"))
        assertNull(AppUpdater.normalizeRepoSlug("https://evil.com/owner/repo"))
    }

    @Test
    fun compareVersions_handlesSemanticAndPrereleaseOrdering() {
        assertTrue(AppUpdater.compareVersions("v1.0.1", "1.0.0") > 0)
        assertTrue(AppUpdater.compareVersions("v1.10.0", "1.2.0") > 0)
        assertTrue(AppUpdater.compareVersions("2.0", "1.9.9") > 0)
        assertEquals(0, AppUpdater.compareVersions("v1.0.0", "1.0.0"))
        assertTrue(AppUpdater.compareVersions("1.2.0-beta", "1.2.0") < 0)
        assertTrue(AppUpdater.compareVersions("1.2.0", "1.2.0-beta") > 0)
        assertTrue(AppUpdater.compareVersions("0.9.0", "1.0.0") < 0)
    }

    @Test
    fun isTrustedDownloadUrl_enforcesHttpsAndGithubHosts() {
        assertTrue(AppUpdater.isTrustedDownloadUrl("https://github.com/a/b/releases/download/v1.1/app.apk"))
        assertTrue(AppUpdater.isTrustedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertTrue(AppUpdater.isTrustedDownloadUrl("https://api.github.com/repos/a/b/releases/latest"))

        assertFalse(AppUpdater.isTrustedDownloadUrl("http://github.com/a/b/releases/download/v1.1/app.apk"))
        assertFalse(AppUpdater.isTrustedDownloadUrl("https://github.com.evil.com/app.apk"))
        assertFalse(AppUpdater.isTrustedDownloadUrl("https://evil.example/app.apk"))
        assertFalse(AppUpdater.isTrustedDownloadUrl("not a url"))
    }

    @Test
    fun parseLatestRelease_detectsUpdateAndPrefersSignedReleaseApk() {
        val json = """
            {
              "tag_name": "v1.2.0",
              "name": "DMbox 1.2.0",
              "body": "Faster filtering and bug fixes.",
              "html_url": "https://github.com/user/DMbox/releases/tag/v1.2.0",
              "draft": false,
              "assets": [
                {
                  "name": "DMbox-release-unsigned.apk",
                  "browser_download_url": "https://github.com/user/DMbox/releases/download/v1.2.0/DMbox-release-unsigned.apk",
                  "size": 1400000
                },
                {
                  "name": "DMbox-release.apk",
                  "browser_download_url": "https://github.com/user/DMbox/releases/download/v1.2.0/DMbox-release.apk",
                  "size": 1450000,
                  "digest": "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
                }
              ]
            }
        """.trimIndent()

        val result = AppUpdater.parseLatestRelease(json, "1.0.0")
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val avail = result as UpdateCheckResult.UpdateAvailable
        assertEquals("1.2.0", avail.release.versionName)
        assertEquals("DMbox-release.apk", avail.release.apkAsset?.name)
        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            avail.release.apkAsset?.sha256Digest
        )

        val upToDate = AppUpdater.parseLatestRelease(json, "1.2.0")
        assertTrue(upToDate is UpdateCheckResult.UpToDate)
    }

    @Test
    fun parseLatestRelease_handlesMissingAssetDraftAndMalformedJson() {
        val noAssetJson = """
            {
              "tag_name": "v2.0.0",
              "name": "Source only",
              "html_url": "https://github.com/user/DMbox/releases/tag/v2.0.0",
              "assets": []
            }
        """.trimIndent()
        assertTrue(AppUpdater.parseLatestRelease(noAssetJson, "1.0.0") is UpdateCheckResult.NoApkAsset)

        val draftJson = """
            { "tag_name": "v9.9.9", "draft": true, "assets": [] }
        """.trimIndent()
        assertTrue(AppUpdater.parseLatestRelease(draftJson, "1.0.0") is UpdateCheckResult.UpToDate)

        assertTrue(AppUpdater.parseLatestRelease("{bad json", "1.0.0") is UpdateCheckResult.Error)
    }
}
