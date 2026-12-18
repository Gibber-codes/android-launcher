package codes.gibber.launcher

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** One item a workspace shows inside the hub, like its game or its style guide. */
data class HubNav(val id: String, val name: String, val path: String)

/** A game or project the hub can start, stop and open. */
data class HubWorkspace(
    val id: String,
    val name: String,
    val port: Int,
    val startable: Boolean,
    /** up, starting, down, or other (something else has its port). */
    val state: String,
    val nav: List<HubNav>,
    /** The hub's own grouping, like games, or blank. */
    val group: String = "",
    /** The game's live site (its Netlify address), when the hub knows it. */
    val live: String? = null,
)

data class HubLimit(val used: Int, val resets: String)

data class HubPace(val state: String, val unused: Int, val runsOut: String?)

data class HubAccount(
    val name: String,
    val plan: String?,
    val error: String?,
    val session: HubLimit?,
    val week: HubLimit?,
    val pace: HubPace?,
)

data class HubInboxItem(val id: String, val kind: String, val state: String, val note: String?)

/** A Claude Code session waiting on your answer: a question, or work ready for your look ("review"). */
data class WaitingSession(
    val title: String,
    val project: String,
    val kind: String,
    val ask: String,
    val at: Long,
    /** Its claude.ai link, built from its Remote Control id, or null without one. */
    val link: String?,
)

/**
 * A hand-off another session left on the PC, ready to start there as a new session (the hub's
 * `/api/handoffs`). [title] is its card, else its folder's name; [at] is when it was written, 0 when unknown.
 */
data class Handoff(
    val id: String,
    val title: String,
    val firstLine: String,
    val at: Long,
    /** Whether the hub can start it: false with [why], null when the hub didn't say. */
    val startable: Boolean?,
    val why: String?,
)

/** Asks the hub on the PC; [HubAnswers] reads what it answers and [HubAddress] builds its pages. */
class HubApi(hubUrl: String) {
    private val address = HubAddress(hubUrl)
    private val base: String = address.base

    /** Where the hub hands out a game's icon, read from its folder on the PC. */
    fun iconUrl(id: String) = "$base/api/workspaces/icon/${Uri.encode(id)}"

    class Answer(val code: Int, val body: String)

    private suspend fun call(path: String, post: JSONObject? = null): Answer? = withContext(Dispatchers.IO) {
        try {
            val conn = URL(base + path).openConnection() as HttpURLConnection
            conn.connectTimeout = 4_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/json")
            if (post != null) {
                conn.requestMethod = "POST"
                conn.doOutput = true
                // The hub takes a write only from its own page: its own address as Origin, and JSON.
                conn.setRequestProperty("Origin", base)
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(post.toString().toByteArray()) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            Answer(code, body)
        } catch (e: Exception) {
            null
        }
    }

    /** The answer's text when the hub said yes, or null when it can't be reached or said no. */
    private suspend fun text(path: String): String? = call(path)?.takeIf { it.code in 200..299 }?.body

    /** The hub's name, or null when the PC can't be reached. */
    suspend fun name(): String? = text("/api/name")?.let(HubAnswers::name)

    suspend fun workspaces(): List<HubWorkspace>? = text("/api/workspaces")?.let(HubAnswers::workspaces)

    /** Both Claude accounts' limits, or null when the hub has none (or isn't Gibber Hub). */
    suspend fun usage(): List<HubAccount>? = text("/api/usage")?.let(HubAnswers::usage)

    suspend fun inbox(): List<HubInboxItem>? = text("/api/inbox")?.let(HubAnswers::inbox)

    /** The Idea column of your board, newest first. Null when the hub can't be reached or doesn't send ideas yet. */
    suspend fun ideas(): List<Idea>? = text("/api/ideas")?.let(HubAnswers::ideas)

    /** The sessions waiting on you, newest first (`/api/waiting`, a hub add-on). Null when the hub can't be reached. */
    suspend fun waiting(): List<WaitingSession>? = text("/api/waiting")?.let(HubAnswers::waiting)

    /** The hand-offs ready to start, newest first. Null when the hub can't be reached. */
    suspend fun handoffs(): List<Handoff>? = text("/api/handoffs")?.let(HubAnswers::handoffs)

    /** Starts a hand-off on the PC, in a terminal there. Null when it started, or what the hub said went wrong. */
    suspend fun startHandoff(id: String): String? = pressAt("/api/handoffs/start", id)

    /** Starts or stops a workspace. Null when it worked, or what the hub said went wrong. */
    suspend fun press(what: String, id: String): String? = pressAt("/api/workspaces/$what", id)

    /** Posts `{ id }` to one of the hub's presses: null when it worked, else what went wrong. */
    private suspend fun pressAt(path: String, id: String): String? {
        val a = call(path, JSONObject().put("id", id)) ?: return "Couldn't reach your PC."
        return HubAnswers.pressProblem(a.code, a.body)
    }

    fun pageOf(w: HubWorkspace, path: String = "/"): String = address.pageOf(w, path)

    /**
     * A game's dev build: its https page when that answers, so it can use the microphone, else its
     * plain page, since Tailscale serves over https only the ports it was told to.
     */
    suspend fun devPageOf(w: HubWorkspace, path: String = "/"): String {
        val secure = address.securePageOf(w, path) ?: return pageOf(w, path)
        return if (answers(secure)) secure else pageOf(w, path)
    }

    private suspend fun answers(url: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 2_500
            conn.readTimeout = 2_500
            conn.requestMethod = "HEAD"
            try { conn.responseCode in 200..399 } finally { conn.disconnect() }
        } catch (e: Exception) {
            false
        }
    }
}
