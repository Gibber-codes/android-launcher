package codes.gibber.launcher

/**
 * Gabriel's PC on Tailscale, the one place its address is written: if the PC's address changes,
 * change it here. Its address is the same on any network while Tailscale is on on the phone.
 */
object HomePc {
    const val ADDRESS = "100.112.100.42"
    /** The name Tailscale serves the PC's https pages by. */
    const val HTTPS_NAME = "gabesgalleria.tail391988.ts.net"
    /** The hub's port on the PC. */
    const val HUB_PORT = 5175
    /** Tailscale serves a port over https at that port plus this. */
    const val HTTPS_UP = 10000

    /** The hub's address, the launcher's default. */
    const val HUB = "http://$ADDRESS:$HUB_PORT"
    /** The address as the phone's screens show it. */
    const val SHOWN = "$ADDRESS:$HUB_PORT"

    /** A page on the PC over https, at [port] plus [HTTPS_UP]; [path] starts with a slash. */
    fun securePage(port: Int, path: String) = "https://$HTTPS_NAME:${port + HTTPS_UP}$path"
}
