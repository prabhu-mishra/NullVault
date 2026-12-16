package com.example.nullvault

import com.example.nullvault.ui.screens.about.AboutPage
import com.example.nullvault.ui.screens.about.guides
import com.example.nullvault.ui.screens.about.releases
import com.example.nullvault.ui.screens.settings.SettingsPage
import com.example.nullvault.ui.screens.settings.SettingsSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutContentTest {
    @Test
    fun newestReleaseNotesAreForThisVersion() {
        assertEquals(BuildConfig.VERSION_NAME.removeSuffix("-dev"), releases.first().version)
        assertEquals(releases.size, releases.distinctBy { it.version }.size)
        assertTrue(releases.all { it.changes.isNotEmpty() })
    }

    @Test
    fun guidesHaveUniqueTitlesAndSteps() {
        assertEquals(guides.size, guides.distinctBy { it.title }.size)
        assertTrue(guides.all { it.steps.isNotEmpty() })
    }

    @Test
    fun pagesRoundTripThroughTheirRouteName() {
        AboutPage.entries.forEach { assertEquals(it, AboutPage.fromName(it.name)) }
        assertNull(AboutPage.fromName("missing"))
    }

    @Test
    fun settingsSearchFindsUpdatesAndDocumentation() {
        listOf("software update", "documentation", "release").forEach { assertEquals(SettingsPage.About, SettingsSearch.find(it).first().page) }
    }
}
