package codes.gibber.launcher

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.Inet4Address

/** Talks to the Tailscale app: whether its VPN is up, and asking it to connect. */
object Tailscale {
    const val PACKAGE = "com.tailscale.ipn"
    private const val CONNECT = "com.tailscale.ipn.CONNECT_VPN"

    fun installed(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage(PACKAGE) != null

    /**
     * Whether a VPN network carries a Tailscale address (100.64.0.0/10), so another VPN doesn't count.
     * If Tailscale's split tunnelling leaves this launcher out, its network isn't visible here at all.
     */
    fun isTailscale(lp: LinkProperties?): Boolean = lp?.linkAddresses.orEmpty().any {
        val a = it.address
        a is Inet4Address && (a.address[0].toInt() and 0xFF) == 100 && (a.address[1].toInt() and 0xC0) == 64
    }

    /**
     * Asks Tailscale to connect. Newer versions take it as an activity, which wakes a stopped app; older ones
     * only as a broadcast to their receiver, sent with the flag that reaches an app that was force-stopped.
     */
    fun connect(context: Context) {
        try {
            context.startActivity(Intent(CONNECT).setPackage(PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            context.sendBroadcast(
                Intent(CONNECT)
                    .setComponent(ComponentName(PACKAGE, "$PACKAGE.IPNReceiver"))
                    .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
            )
        }
    }

    fun open(context: Context) {
        context.packageManager.getLaunchIntentForPackage(PACKAGE)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/**
 * Whether Tailscale's VPN is up, told by Android as networks come and go: no polling, and nothing asked on the
 * main thread. The callbacks arrive on Android's own network thread.
 */
@Composable
private fun rememberTailscaleOn(context: Context): Boolean {
    var on by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val tailscale = mutableMapOf<Network, Boolean>()
        fun update() { on = synchronized(tailscale) { tailscale.values.any { it } } }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) {
                synchronized(tailscale) { tailscale[network] = Tailscale.isTailscale(lp) }
                update()
            }
            override fun onLost(network: Network) {
                synchronized(tailscale) { tailscale.remove(network) }
                update()
            }
        }
        // A request carries "not a VPN" by default; take it off so VPN networks are the ones it hears about.
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val registered = try {
            cm?.registerNetworkCallback(request, callback); cm != null
        } catch (_: RuntimeException) { false }
        onDispose { if (registered) cm?.unregisterNetworkCallback(callback) }
    }
    return on
}

/**
 * Home's Tailscale button, on the date line: off, a tap turns Tailscale on; on, a tap opens the Tailscale app.
 * It lights blue while Tailscale's VPN is up. If it isn't up a few seconds after the tap, it says so and opens
 * Tailscale, which shows why (logged out, VPN permission). Without Tailscale installed, a tap says so.
 */
@Composable
fun TailscaleButton() {
    val context = LocalContext.current
    val on = rememberTailscaleOn(context)
    val latestOn by androidx.compose.runtime.rememberUpdatedState(on)
    val scope = rememberCoroutineScope()
    var waiting by remember { mutableStateOf<Job?>(null) }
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
                        waiting?.cancel()
                        waiting = scope.launch {
                            delay(8_000)
                            if (!latestOn) {
                                Toast.makeText(context, "Tailscale didn't connect: opening it", Toast.LENGTH_LONG).show()
                                Tailscale.open(context)
                            }
                        }
                    }
                }
            },
    ) {
        // Tailscale's own mark: a three-by-three grid of dots, the middle row and the bottom middle lit.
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
