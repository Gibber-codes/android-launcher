package codes.gibber.launcher

/** The launcher's own apps in the app list: Gibber Hub, Gibber Settings and Ideas. */
object HubLink {
    fun entry(packageName: String) = AppEntry(label = "Gibber Hub", packageName = packageName, activityName = AppKind.HUB_ACTIVITY)

    fun settingsEntry(packageName: String) =
        AppEntry(label = "Gibber Settings", packageName = packageName, activityName = AppKind.SETTINGS_ACTIVITY)

    fun ideasEntry(packageName: String) = AppEntry(label = "Ideas", packageName = packageName, activityName = AppKind.IDEAS_ACTIVITY)

    /** All three, for the app list. */
    fun entries(packageName: String) = listOf(entry(packageName), settingsEntry(packageName), ideasEntry(packageName))
}
