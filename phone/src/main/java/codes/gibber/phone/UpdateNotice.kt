package codes.gibber.phone

import android.content.Context
import codes.gibber.updates.ReadyNotice

/** The "Update ready" notification, shared with the launcher: a tap brings Gibber Phone up and installs quietly. */
object UpdateNotice : ReadyNotice(
    action = "codes.gibber.phone.action.UPDATE",
    id = 4209,
    appName = "People",
    channelName = "People updates",
    activity = MainActivity::class.java,
) {
    private const val PREFS = "updates"

    /** A look on GitHub at most every half hour, when you open Gibber Phone. */
    private var lastCheck = 0L

    fun due(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastCheck < 30 * 60_000L) return false
        lastCheck = now
        return true
    }

    fun forget() {
        lastCheck = 0L
    }

    fun shownFor(context: Context): Int = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("notified", 0)

    fun setShownFor(context: Context, build: Int) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("notified", build).apply()
}
