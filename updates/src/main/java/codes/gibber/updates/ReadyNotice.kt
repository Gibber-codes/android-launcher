package codes.gibber.updates

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * The "Update ready" notification. A tap opens [activity] with [action], which starts the update.
 * [appName] is how the notice names the app ("People"); [channelName] is its row in Android's settings.
 */
open class ReadyNotice(
    val action: String,
    private val id: Int,
    private val appName: String,
    private val channelName: String,
    private val activity: Class<out Activity>,
) {
    fun allowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, build: Int) {
        if (!allowed(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, channelName, NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Says when a new $appName build is out" },
        )
        val tap = PendingIntent.getActivity(
            context, 0,
            Intent(context, activity).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notice = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("$appName update ready")
            .setContentText("Build $build is out. Tap to update.")
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, notice) } catch (_: SecurityException) { }
    }

    fun clear(context: Context) = NotificationManagerCompat.from(context).cancel(id)

    private companion object {
        /** Both apps named their channel "updates"; it stays, so Android keeps each app's setting for it. */
        const val CHANNEL = "updates"
    }
}
