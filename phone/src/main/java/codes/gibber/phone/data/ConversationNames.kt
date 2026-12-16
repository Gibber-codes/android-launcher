package codes.gibber.phone.data

import android.content.Context

/** Where a conversation's names come from: yours, Claude's sorting on the PC, and your contacts. */
interface NameBook {
    /** The name you gave a group. */
    fun yours(addresses: Collection<String>): String?

    /** Claude's name for a conversation, by its thread: how a chat-style group is known. */
    fun claudesThread(threadId: Long): String?

    /** Claude's name for a group, by who is in it. */
    fun claudesGroup(addresses: Collection<String>): String?

    /** The contact's name for a number. */
    fun contact(address: String): String?
}

/**
 * What a conversation and the people in it are called, worked out in one place, so Recent, the
 * conversation screen and the text notification always agree.
 */
class ConversationNames(private val book: NameBook) {
    /** A chat-style group: it reaches the phone with one member, and Claude names its thread as a group. */
    fun isChatGroup(addresses: Collection<String>, threadId: Long?): Boolean =
        addresses.size == 1 && threadId?.let(book::claudesThread) != null

    fun isGroup(addresses: Collection<String>, threadId: Long?): Boolean =
        addresses.size > 1 || isChatGroup(addresses, threadId)

    /**
     * A group's title: your name for it, then the phone's own ([phoneName]), then Claude's name for its
     * thread, then Claude's name for its people, else its people's first names.
     */
    fun title(addresses: List<String>, phoneName: String?, threadId: Long?): String =
        byMembers(addresses, book::yours)
            ?: phoneName
            ?: threadId?.let(book::claudesThread)
            ?: byMembers(addresses, book::claudesGroup)
            ?: addresses.joinToString(", ") { a -> book.contact(a)?.substringBefore(' ') ?: Numbers.pretty(a) }

    /** Where renaming a group starts: your name for it, else Claude's. */
    fun startingName(addresses: Collection<String>): String? = byMembers(addresses, book::yours) ?: claudesName(addresses)

    /** Claude's name for a group, from the sorting on your PC, to suggest when it has none yet. */
    fun claudesName(addresses: Collection<String>): String? = byMembers(addresses, book::claudesGroup)

    /** Who sent a text or is on a call: their contact name, else the number. */
    fun sender(address: String): String = shown(book.contact(address), address)

    // A name by members only counts for two or more; one member could be a text with just that person.
    private fun byMembers(addresses: Collection<String>, read: (Collection<String>) -> String?): String? =
        if (addresses.size < 2) null else read(addresses)

    companion object {
        fun of(context: Context, version: Int = 0) = ConversationNames(PhoneNameBook(context, version))

        /** A contact's [name] when there is one, else the [address] as a number. */
        fun shown(name: String?, address: String?): String = name ?: Numbers.pretty(address)
    }
}

/** The names on this phone: your group names, Claude's sorting and your contacts. */
private class PhoneNameBook(private val context: Context, private val version: Int) : NameBook {
    override fun yours(addresses: Collection<String>) = GroupNames.get(context, addresses)
    override fun claudesThread(threadId: Long) = Sorting.threadName(context, threadId)
    override fun claudesGroup(addresses: Collection<String>) = Sorting.groupName(context, addresses)
    override fun contact(address: String) = Contacts.lookup(context, address, version)?.name
}
