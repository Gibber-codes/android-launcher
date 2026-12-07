package codes.gibber.launcher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Talks to the Tailscale app: whether a VPN is on, and asking Tailscale to connect. */
object Tailscale {
    const val PACKAGE = "com.tailscale.ipn"
    private const val CONNECT = "com.tailscale.ipn.CONNECT_VPN"

    fun installed(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(PACKAGE) != null

    /** Any VPN counts: Android doesn't say whose it is, and Tailscale is the only one on this phone. */
    fun on(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        return cm.allNetworks.any { cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }
    }

    /**
     * Asks Tailscale to connect. Newer versions take it as an activity, which wakes a stopped app; older ones
     * only as a broadcast to their receiver, so that is the fallback.
     */
    fun connect(context: Context) {
        try {
            context.startActivity(Intent(CONNECT).setPackage(PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            context.sendBroadcast(Intent(CONNECT).setComponent(ComponentName(PACKAGE, "$PACKAGE.IPNReceiver")))
        }
    }

    fun open(context: Context) {
        context.packageManager.getLaunchIntentForPackage(PACKAGE)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/**
 * Home's Tailscale button, on the date line: off, a tap turns Tailscale on; on, a tap opens the Tailscale app.
 * Its dots light blue while a VPN is on. Without Tailscale installed, a tap says so.
 */
@Composable
fun TailscaleButton() {
    val context = LocalContext.current
    // Asked every two seconds: cheap, and it catches Tailscale turning on a moment after the tap.
    val on by produceState(Tailscale.on(context)) {
        while (true) {
            value = Tailscale.on(context)
            delay(2_000)
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (on) Dark.Blue.copy(alpha = 0.35f) else Dark.Frost)
            .border(1.dp, if (on) Dark.Blue else Dark.FrostHi, CircleShape)
            .clickable(onClickLabel = if (on) "Open Tailscale" else "Turn Tailscale on") {
                when {
                    !Tailscale.installed(context) ->
                        Toast.makeText(context, "Tailscale isn't installed", Toast.LENGTH_SHORT).show()
                    on -> Tailscale.open(context)
                    else -> {
                        Tailscale.connect(context)
                        Toast.makeText(context, "Turning Tailscale on", Toast.LENGTH_SHORT).show()
                    }
                }
            },
    ) {
        // A three-by-three grid of dots, the middle row lit: a plain network mark.
        val lit = if (on) Color.White else Dark.W62
        val dim = Color.White.copy(alpha = 0.22f)
        Canvas(Modifier.size(16.dp)) {
            val step = size.width / 3f
            val r = step * 0.28f
            for (row in 0..2) for (col in 0..2) {
                val bright = row == 1 || (row == 2 && col == 1)
                drawCircle(if (bright) lit else dim, r, Offset(step * (col + 0.5f), step * (row + 0.5f)))
            }
        }
    }
}
