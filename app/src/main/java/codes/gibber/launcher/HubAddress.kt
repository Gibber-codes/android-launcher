package codes.gibber.launcher

/**
 * The hub's address, and the pages of its games as the phone reaches them. Read as plain text, not
 * with Android's Uri, so the unit tests cover it.
 */
class HubAddress(hubUrl: String) {
    private val scheme: String = hubUrl.substringBefore("://", "").ifBlank { "http" }
    private val authority: String = hubUrl.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
    private val host: String = authority.substringAfter('@').let { if (it.startsWith("[")) it.substringBefore(']') + "]" else it.substringBefore(':') }

    /** The hub's scheme and authority alone, like `http://100.112.100.42:5175`. */
    val base: String = "$scheme://$authority"

    /**
     * A game's page as the phone reaches it: the PC's address, its own port. A hub saved by its
     * https address has its games over https too, each at its port plus 10000 (the hub's GWS-196).
     */
    fun pageOf(w: HubWorkspace, path: String = "/"): String {
        val port = if (scheme == "https") w.port + HomePc.HTTPS_UP else w.port
        return "$scheme://$host:$port${slashed(path)}"
    }

    /**
     * The same page over https, where the PC's Tailscale serves it, or null when this hub has no https
     * name the launcher knows. A phone gives the microphone only to an https page (a game's Voice).
     */
    fun securePageOf(w: HubWorkspace, path: String = "/"): String? = when {
        scheme == "https" -> pageOf(w, path)
        host == HomePc.ADDRESS -> HomePc.securePage(w.port, slashed(path))
        else -> null
    }

    private fun slashed(path: String) = if (path.startsWith("/")) path else "/$path"
}
