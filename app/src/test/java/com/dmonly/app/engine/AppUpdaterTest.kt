package com.dmonly.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun normalizeRepoSlug_acceptsSlugAndGithubUrls() {
        assertEquals("dhritishkalita9-arch/DMBox", AppUpdater.normalizeRepoSlug("dhritishkalita9-arch/DMBox"))
        assertEquals("dhritishkalita9-arch/DMBox", AppUpdater.normalizeRepoSlug("  dhritishkalita9-arch/DMBox/  "))
        assertEquals("dhritishkalita9-arch/DMBox", AppUpdater.normalizeRepoSlug("https://github.com/dhritishkalita9-arch/DMBox"))
        assertEquals("dhritishkalita9-arch/DMBox", AppUpdater.normalizeRepoSlug("https://github.com/dhritishkalita9-arch/DMBox.git"))
        assertEquals("dhritishkalita9-arch/DMBox", AppUpdater.normalizeRepoSlug("https://github.com/dhritishkalita9-arch/DMBox/releases"))
        assertNull(AppUpdater.normalizeRepoSlug(""))
        assertNull(AppUpdater.normalizeRepoSlug("just-one-word"))
        assertNull(AppUpdater.normalizeRepoSlug("https://evil.com/owner/repo"))
    }

    @Test
    fun buildReleasesUrl_returnsLatestGithubReleaseUrl() {
        assertEquals(
            "https://github.com/dhritishkalita9-arch/DMBox/releases/latest",
            AppUpdater.buildReleasesUrl("dhritishkalita9-arch/DMBox")
        )
        assertNull(AppUpdater.buildReleasesUrl("not-a-repo"))
    }

    @Test
    fun isTrustedGithubUrl_enforcesHttpsAndGithubHost() {
        assertTrue(AppUpdater.isTrustedGithubUrl("https://github.com/dhritishkalita9-arch/DMBox/releases/latest"))
        assertFalse(AppUpdater.isTrustedGithubUrl("http://github.com/dhritishkalita9-arch/DMBox/releases/latest"))
        assertFalse(AppUpdater.isTrustedGithubUrl("https://github.com.evil.com/DMBox"))
        assertFalse(AppUpdater.isTrustedGithubUrl("https://evil.example/DMBox"))
    }
}
