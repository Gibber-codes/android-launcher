package codes.gibber.phone.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A name book kept in memory, so the naming rules run without a phone. */
private class MemoryNameBook : NameBook {
    val yours = mutableMapOf<String, String>()
    val threads = mutableMapOf<Long, String>()
    val groups = mutableMapOf<String, String>()
    val contacts = mutableMapOf<String, String>()
    override fun yours(addresses: Collection<String>) = yours[Numbers.groupKey(addresses)]
    override fun claudesThread(threadId: Long) = threads[threadId]
    override fun claudesGroup(addresses: Collection<String>) = groups[Numbers.groupKey(addresses)]
    override fun contact(address: String) = contacts[Numbers.key(address)]
}

private const val ANA = "+1 (555) 010-0001"
private const val BO = "5550100002"

class ConversationNamesTest {
    private val book = MemoryNameBook()
    private val names = ConversationNames(book)

    @Test
    fun aGroupIsKnownByItsPeopleWhateverOrderOrFormat() {
        assertEquals(Numbers.groupKey(listOf(BO, ANA)), Numbers.groupKey(listOf("15550100001", "(555) 010-0002")))
        assertEquals("5550100001,5550100002", Numbers.groupKey(listOf(BO, ANA)))
    }

    @Test
    fun aGroupsTitleIsYoursThenThePhonesThenClaudesThreadThenClaudesGroupThenFirstNames() {
        val people = listOf(ANA, BO)
        book.contacts[Numbers.key(ANA)] = "Ana Lima"
        assertEquals("Ana, " + Numbers.pretty(BO), names.title(people, phoneName = null, threadId = 7))

        book.groups[Numbers.groupKey(people)] = "Claude's group"
        assertEquals("Claude's group", names.title(people, null, 7))

        book.threads[7] = "Claude's thread"
        assertEquals("Claude's thread", names.title(people, null, 7))

        assertEquals("Phone's name", names.title(people, "Phone's name", 7))

        book.yours[Numbers.groupKey(people)] = "Climbing"
        assertEquals("Climbing", names.title(people, "Phone's name", 7))
    }

    // Sorting's comment: one member could be a text with just that person, so names by members need two or more.
    @Test
    fun namesByMembersCountOnlyForTwoOrMore() {
        book.yours[Numbers.groupKey(listOf(ANA))] = "Not a group"
        book.groups[Numbers.groupKey(listOf(ANA))] = "Not a group either"
        book.contacts[Numbers.key(ANA)] = "Ana Lima"

        assertEquals("Ana", names.title(listOf(ANA), null, null))
        assertNull(names.startingName(listOf(ANA)))
    }

    @Test
    fun aChatGroupIsOneMemberWithClaudesNameForItsThread() {
        book.threads[7] = "Climbing"

        assertTrue(names.isChatGroup(listOf(ANA), 7))
        assertTrue(names.isGroup(listOf(ANA), 7))
        assertFalse(names.isChatGroup(listOf(ANA), 8))
        assertFalse(names.isGroup(listOf(ANA), 8))
        assertFalse(names.isGroup(listOf(ANA), null))
        assertTrue(names.isGroup(listOf(ANA, BO), null))
        assertFalse(names.isChatGroup(listOf(ANA, BO), 7))
    }

    @Test
    fun renamingStartsFromYourNameElseClaudes() {
        val people = listOf(ANA, BO)
        assertNull(names.startingName(people))
        book.groups[Numbers.groupKey(people)] = "Claude's group"
        assertEquals("Claude's group", names.startingName(people))
        book.yours[Numbers.groupKey(people)] = "Climbing"
        assertEquals("Climbing", names.startingName(people))
    }

    @Test
    fun aSenderIsTheirContactNameElseTheNumber() {
        book.contacts[Numbers.key(ANA)] = "Ana Lima"
        assertEquals("Ana Lima", names.sender(ANA))
        assertEquals(Numbers.pretty(BO), names.sender(BO))
        assertEquals("Ana Lima", ConversationNames.shown("Ana Lima", ANA))
        assertEquals("Unknown", ConversationNames.shown(null, null))
    }
}
