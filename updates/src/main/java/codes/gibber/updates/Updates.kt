package codes.gibber.updates

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updating one app from GitHub, shared by the launcher and People: finding its newest build, downloading
 * it and installing it. Each app makes one, with its [releases], its own build number ([version]) and
 * the FileProvider authority that hands a download to Android's installer ([fileAuthority]).
 * When to look and what to say stay in each app.
 */
open class Updates(val releases: Releases, private val version: Int, private val fileAuthority: String) {

    /**
     * The newest build, from GitHub's API, or from its web pages once the API's hourly limit (60 a hour,
     * which a phone network's shared address soon uses up) is spent; null when neither can be reached.
     */
    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        if (releases.preRelease) fromList() ?: fromPages() else fromLatest() ?: fromRedirect()
    }

    fun isNewer(release: Release): Boolean = release.build > version

    /** The newest build, when it is newer than this one. */
    suspend fun newer(): Release? = latest()?.takeIf(::isNewer)

    private fun fromLatest(): Release? = textOf("$API/releases/latest", api = true)?.let(releases::fromLatest)

    /** The latest-release page redirects to its tag and has no hourly limit. */
    private fun fromRedirect(): Release? = try {
        val conn = URL("${Releases.REPO}/releases/latest").openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = false
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        if (conn.responseCode in 300..399) releases.fromRedirect(conn.getHeaderField("Location")) else null
    } catch (_: Exception) {
        null
    }

    /** Launcher builds share the list, so it looks through up to three pages of 100. */
    private fun fromList(): Release? {
        var best: Release? = null
        for (page in 1..3) {
            val text = textOf("$API/releases?per_page=100&page=$page", api = true) ?: break
            val found = releases.newestIn(text)
            if (found != null && (best == null || found.build > best.build)) best = found
            val count = try { JSONArray(text).length() } catch (_: Exception) { 0 }
            if (count < 100) break
        }
        return best
    }

    /**
     * The releases feed and web pages hold 10 releases each, newest first, and launcher builds outnumber
     * People's, so after the feed it reads older pages, about 60 releases back in all.
     */
    private fun fromPages(): Release? {
        val pages = listOf("${Releases.REPO}/releases.atom") + (2..6).map { "${Releases.REPO}/releases?page=$it" }
        for (page in pages) {
            val text = textOf(page, api = false) ?: return null
            releases.newestOnPage(text)?.let { return it }
        }
        return null
    }

    private fun textOf(url: String, api: Boolean): String? = try {
        val conn = URL(url).openConnection() as HttpURLConnection
        if (api) conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Exception) {
        null
    }

    /** Downloads the build into the app's cache, in place of any earlier download. */
    suspend fun download(context: Context, release: Release): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, releases.fileFor(release))
            var url = URL(release.apkUrl)
            // GitHub sends the file from another host; follow those hops by hand.
            repeat(5) {
                val conn = url.openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 15_000
                conn.readTimeout = 60_000
                val code = conn.responseCode
                if (code in 300..399) {
                    url = URL(url, conn.getHeaderField("Location"))
                    return@repeat
                }
                if (code != 200) return@withContext null
                conn.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
                return@withContext file
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    /** Android asks once whether this app may install apps. */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens Android's "Install unknown apps" switch for this app. */
    fun openInstallPermission(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Installs through Android's own installer session, asking it not to show "Do you want to install
     * this update?" (Android 12 and later). Android skips that only once this app installed the version
     * being replaced, so the first update this way may still ask. [InstallResult] hears how it went.
     * False if the session failed.
     */
    suspend fun installQuietly(context: Context, apk: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val id = installer.createSession(params)
            installer.openSession(id).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("update.apk", 0, apk.length()).use { out ->
                        input.copyTo(out)
                        session.fsync(out)
                    }
                }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val done = PendingIntent.getBroadcast(context, id, Intent(context, InstallResult::class.java), flags)
                session.commit(done.intentSender)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Android's own install screen for the download, when the quiet install couldn't start. */
    fun openInstaller(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, fileAuthority, apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private companion object {
        const val API = "https://api.github.com/repos/Gibber-codes/android-launcher"
    }
}
