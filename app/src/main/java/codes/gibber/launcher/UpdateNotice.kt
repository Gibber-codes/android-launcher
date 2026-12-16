package codes.gibber.launcher

import codes.gibber.updates.ReadyNotice

/** The "Update ready" notification: tapping it brings the launcher up and starts the update. */
object UpdateNotice : ReadyNotice(
    action = "codes.gibber.launcher.action.UPDATE",
    id = 4208,
    appName = "Gibber Launcher",
    channelName = "Launcher updates",
    activity = MainActivity::class.java,
)
