package codes.gibber.launcher

/**
 * What an app on the launcher is: on Home, in My apps or in Search. It is read from the entry's activity name alone, which is also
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

    /** A Game's pop-up icon or Live app (not an app in Android's game category: see [AppEntry.isGame]). */
    val isHubGame: Boolean get() = gameId != null

    /** The game's id, for a Game's pop-up or Live app. */
    val gameId: String? get() = (this as? GameMenu)?.id ?: (this as? GameLive)?.id

    companion object {
        // The activity names each kind is saved under. Never change them: saved keys hold them.
        const val HUB_ACTIVITY = "gibber-hub"
        const val SETTINGS_ACTIVITY = "gibber-settings"
        const val IDEAS_ACTIVITY = "gibber-ideas"
        const val MENU_PREFIX = "hub-game:"
        const val LIVE_PREFIX = "hub-live:"
        const val SHORTCUT_PREFIX = "shortcut:"

        fun of(activityName: String): AppKind = when {
            activityName == HUB_ACTIVITY -> Hub
            activityName == SETTINGS_ACTIVITY -> Settings
            activityName == IDEAS_ACTIVITY -> Ideas
            activityName.startsWith(MENU_PREFIX) -> GameMenu(activityName.removePrefix(MENU_PREFIX))
            activityName.startsWith(LIVE_PREFIX) -> GameLive(activityName.removePrefix(LIVE_PREFIX))
            activityName.startsWith(SHORTCUT_PREFIX) -> Shortcut
            else -> Android
        }
    }
}

val AppEntry.kind: AppKind get() = AppKind.of(activityName)
