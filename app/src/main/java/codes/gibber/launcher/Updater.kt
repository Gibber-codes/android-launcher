package codes.gibber.launcher

import android.content.Context
import codes.gibber.updates.Releases
import codes.gibber.updates.Updates

/**
 * Updates the launcher from GitHub, through the updater it shares with People (the `:updates` module).
 * Launcher builds are full releases tagged build-N, so the newest is GitHub's latest release.
 */
object Updater : Updates(
    Releases(tagPrefix = "build-", apk = "gibber-launcher.apk", preRelease = false),
    version = BuildConfig.VERSION_CODE,
    fileAuthority = "${BuildConfig.APPLICATION_ID}.updates",
) {
    /**
     * The whole update from one tap: checks, asks for the install permission when needed, downloads
     * and opens Android's installer. `busy` shows the step under way (null when done); `say` tells the result.
     */
    suspend fun install(context: Context, busy: (String?) -> Unit, say: (String) -> Unit) {
        busy("Checking…")
        val release = latest()
        if (release == null) {
            busy(null); say("Couldn't reach GitHub to check for an update."); return
        }
        if (!isNewer(release)) {
            busy(null); say("You're on the newest version (build ${BuildConfig.VERSION_CODE})."); return
        }
        if (!canInstall(context)) {
            busy(null)
            say("Turn on Allow for Gibber Launcher, come back, and tap Check again.")
            openInstallPermission(context)
            return
        }
        busy("Downloading…")
        val apk = download(context, release)
        busy(null)
        if (apk == null) say("The download didn't finish. Tap Check to try again.")
        else if (!installQuietly(context, apk)) openInstaller(context, apk)
    }
}
