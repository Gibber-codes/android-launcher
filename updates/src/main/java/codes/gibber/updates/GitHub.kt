package codes.gibber.updates

import java.net.HttpURLConnection
import java.net.URL

/** Reads from GitHub. Tests hand [Updates] a stand-in, so the order it looks in is tested without a network. */
open class GitHub {
    /** A page's text, or null when GitHub can't be reached or doesn't answer 200. */
    open fun text(url: String, api: Boolean): String? = try {
        val conn = open(URL(url), readTimeout = 15_000)
        conn.instanceFollowRedirects = true // As before: a moved page still answers.
        if (api) conn.setRequestProperty("Accept", "application/vnd.github+json")
        if (conn.responseCode == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Exception) {
        null
    }

    /** Where a page redirects to, or null when it doesn't. */
    open fun redirect(url: String): String? = try {
        val conn = open(URL(url), readTimeout = 10_000)
        if (conn.responseCode in 300..399) conn.getHeaderField("Location") else null
    } catch (_: Exception) {
        null
    }

    companion object {
        /** Both apps post their builds to this one repo. */
        const val REPO = "Gibber-codes/android-launcher"
        const val SITE = "https://github.com/$REPO"
        const val API = "https://api.github.com/repos/$REPO"

        /** A connection that doesn't follow redirects by itself, so a caller sees where it points. */
        fun open(url: URL, readTimeout: Int, connectTimeout: Int = 10_000): HttpURLConnection =
            (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                this.connectTimeout = connectTimeout
                this.readTimeout = readTimeout
            }
    }
}
