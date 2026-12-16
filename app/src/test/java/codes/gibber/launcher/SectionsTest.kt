package codes.gibber.launcher

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Test

private fun app(
    label: String,
    pkg: String = "com.example.$label",
    activity: String = "$pkg.Main",
    isGame: Boolean = false,
    category: Int = -1,
) = AppEntry(label = label, packageName = pkg, activityName = activity, isGame = isGame, category = category)

private fun of(app: AppEntry, moved: Map<String, String> = emptyMap(), projects: Set<String> = emptySet()) =
    Sections.of(app, moved, projects)

class SectionsTest {
    @Test
    fun whereYouMovedAnAppWins() {
        val maps = app("Maps", "com.google.android.apps.maps")
        assertEquals("Work", of(maps, moved = mapOf(maps.key to "Work")))
    }

    // Old section names are kept on purpose, so apps you moved before stay put.
    @Test
    fun oldSectionNamesBecomeTodaysOnes() {
        val a = app("A")
        mapOf(
            "Wallet" to "Apps", "Money" to "Apps", "Contact" to "Apps", "Media" to "Apps",
            "Games" to "Play", "Dev" to "Dev tools", "Code" to "Dev tools", "AI" to "Dev tools",
        ).forEach { (old, now) -> assertEquals(old, now, of(a, moved = mapOf(a.key to old))) }
    }

    @Test
    fun theLaunchersOwnEntriesHaveTheirPlaces() {
        assertEquals("Dev tools", of(HubLink.entry("p")))
        assertEquals("Dev tools", of(HubLink.settingsEntry("p")))
        assertEquals("Other", of(HubLink.ideasEntry("p")))
        assertEquals("Play", of(HubGames.liveEntry("p", "drift", "Drift Sim")))
        assertEquals("My games", of(HubGames.menuEntry("p", "drift", "Drift Sim")))
        assertEquals("Dev tools", of(HubGames.menuEntry("p", "hub", "Hub"), projects = setOf("hub")))
    }

    @Test
    fun guessesFromWhatTheAppIs() {
        assertEquals("Apps", of(app("YouTube", "com.google.android.youtube")))
        assertEquals("Dev tools", of(app("Claude Duet", "com.someone.duet")))
        assertEquals("Media", of(app("JBL Portable", "com.harman.jbl")))
        assertEquals("Other", of(app("Site", "com.android.chrome", activity = "shortcut:x")))
        assertEquals("Social", of(app("Discord", "com.discord")))
        assertEquals("Play", of(app("Chess", isGame = true)))
        assertEquals("Maps", of(app("Trail", category = ApplicationInfo.CATEGORY_MAPS)))
        assertEquals("Other", of(app("Thing")))
    }
}

class GroupsTest {
    @Test
    fun aGroupSitsInItsFirstAppsSectionAndItsAppsLeaveTheirOwn() {
        val messages = app("Messages", "com.google.android.apps.messaging")
        val contacts = app("Contacts", "com.google.android.contacts")
        val discord = app("Discord", "com.discord")
        val chat = AppGroup("g1", "Chat", listOf(messages.key, discord.key))

        val cells = Groups.cells(listOf(messages, contacts, discord), listOf(chat), emptyMap(), emptySet())

        assertEquals(listOf(Cell.Many(chat, listOf(messages, discord)), Cell.One(contacts)), cells["Apps"])
        assertEquals(null, cells["Social"])
    }

    @Test
    fun aGroupWithNoAppsLeftIsDropped() {
        val a = app("Thing")
        val cells = Groups.cells(listOf(a), listOf(AppGroup("g", "Gone", listOf("x/y"))), emptyMap(), emptySet())
        assertEquals(mapOf("Other" to listOf<Cell>(Cell.One(a))), cells)
    }
}
