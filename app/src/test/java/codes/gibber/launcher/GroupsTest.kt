package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

private fun app(label: String, pkg: String = "com.example.$label") =
    AppEntry(label = label, packageName = pkg, activityName = "$pkg.Main")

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
    fun aGroupFollowsWhereItsFirstAppWasMoved() {
        val discord = app("Discord", "com.discord")
        val maps = app("Maps", "com.google.android.apps.maps")
        val group = AppGroup("g", "Out", listOf(discord.key, maps.key))

        val cells = Groups.cells(listOf(discord, maps), listOf(group), mapOf(discord.key to "Work"), emptySet())

        assertEquals(mapOf("Work" to listOf<Cell>(Cell.Many(group, listOf(discord, maps)))), cells)
    }

    @Test
    fun aGroupWithNoAppsLeftIsDropped() {
        val a = app("Thing")
        val cells = Groups.cells(listOf(a), listOf(AppGroup("g", "Gone", listOf("x/y"))), emptyMap(), emptySet())
        assertEquals(mapOf("Other" to listOf<Cell>(Cell.One(a))), cells)
    }
}
