package codes.gibber.launcher

/**
 * What an entry in the app list is. It is read from the entry's activity name alone, which is also
 * half of its saved key (`packageName/activityName`), so favourites, sections, groups and launch
 * counts saved by key keep working.
 */
sealed interface AppKind {
    /** An app installed on the phone. */
    data object Android : AppKind

    /** A shortcut pinned to this launcher, like a website added from Chrome. */
    data object Shortcut : AppKind

    /** Gibber Hub, opened full screen. */
    data object Hub : AppKind

    /** Gibber Settings. */
    data object Settings : AppKind

    /** Ideas. */
    data object Ideas : AppKind

    /** A Game's icon that opens its pop-up. */
    data class GameMenu(val id: String) : AppKind

    /** A Game's app that plays its Live site. */
    data class GameLive(val id: String) : AppKind

    /** One of the launcher's own entries, which have no Android app info page. */
    val isOwn: Boolean get() = this != Android && this != Shortcut

    /** The game's id, for a Game's pop-up or Live app. */
    val gameId: String? get() = (this as? GameMenu)?.id ?: (this as? GameLive)?.id

    companion object {
        const val HUB = "gibber-hub"
        const val SETTINGS = "gibber-settings"
        const val IDEAS = "gibber-ideas"
        const val GAME = "hub-game:"
        const val LIVE = "hub-live:"
        const val SHORTCUT = "shortcut:"

        fun of(activityName: String): AppKind = when {
            activityName == HUB -> Hub
            activityName == SETTINGS -> Settings
            activityName == IDEAS -> Ideas
            activityName.startsWith(GAME) -> GameMenu(activityName.removePrefix(GAME))
            activityName.startsWith(LIVE) -> GameLive(activityName.removePrefix(LIVE))
            activityName.startsWith(SHORTCUT) -> Shortcut
            else -> Android
        }
    }
}

val AppEntry.kind: AppKind get() = AppKind.of(activityName)
