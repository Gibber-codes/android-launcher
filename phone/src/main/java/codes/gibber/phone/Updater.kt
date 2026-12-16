package codes.gibber.phone

import android.content.Context
import codes.gibber.phone.call.CallManager
import codes.gibber.updates.Releases
import codes.gibber.updates.Updates

/**
 * Updates People from GitHub, through the updater it shares with the launcher (the `:updates` module).
 * People builds are posted as "phone-N" pre-releases, so they never get in the way of the launcher's
 * own Update button, which reads the repo's latest (non-pre) release.
 */
object Updater : Updates(
    Releases(tagPrefix = "phone-", apk = "gibber-phone.apk", preRelease = true),
    version = BuildConfig.VERSION_CODE,
    fileAuthority = "${BuildConfig.APPLICATION_ID}.files",
) {
    /** The whole Update tap. [say] shows progress; the return value is what to show at the end. */
    suspend fun run(context: Context, say: (String) -> Unit): String {
        say("Checking…")
        val release = latest() ?: return "Couldn't reach GitHub. Try again in a bit."
        if (!isNewer(release)) return "You're on the newest (build ${BuildConfig.VERSION_CODE})"
        if (CallManager.calls.value.isNotEmpty()) return "Update after your call ends"
        if (!canInstall(context)) {
            openInstallPermission(context)
            return "Turn on Allow, come back and tap Update again"
        }
        say("Downloading build ${release.build}…")
        val apk = download(context, release) ?: return "The download didn't finish. Tap Update to try again."
        if (installQuietly(context, apk)) return "Installing build ${release.build}…"
        openInstaller(context, apk)
        return "Build ${release.build} is ready to install"
    }
}
