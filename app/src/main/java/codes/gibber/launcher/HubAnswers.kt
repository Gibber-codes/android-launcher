package codes.gibber.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Reads the text of each answer from the hub on the PC, the same way its own page reads it.
 * [HubApi] fetches the text; nothing here touches the network, so the unit tests cover it.
 * Each read is null when the answer isn't what the hub sends.
 */
object HubAnswers {
    /** The answer as JSON: a list, an object, or null when it is neither. */
    private fun parse(text: String): Any? = try {
        val t = text.trim()
        when {
            t.startsWith("[") -> JSONArray(t)
            t.startsWith("{") -> JSONObject(t)
            else -> null
        }
    } catch (e: Exception) {
        null
    }

    /** `/api/name`: the hub's name. */
    fun name(text: String): String? = (parse(text) as? JSONObject)?.optString("name")?.ifBlank { null }

    /** `/api/workspaces`: each game or project, with a Live site only when it is https. */
    fun workspaces(text: String): List<HubWorkspace>? {
        val arr = parse(text) as? JSONArray ?: return null
        return arr.objects().map { w ->
            HubWorkspace(
                id = w.optString("id"),
                name = w.optString("name"),
                port = w.optInt("port"),
                startable = w.optBoolean("startable"),
                state = w.optString("state", "down"),
                nav = w.optJSONArray("nav")?.objects()?.map {
                    HubNav(it.optString("id"), it.optString("name"), it.optString("path", "/"))
                }.orEmpty(),
                group = w.optString("group"),
                live = w.optString("live").takeIf { it.startsWith("https://") },
            )
        }
    }

    /** `/api/usage`: both Claude accounts' limits. */
    fun usage(text: String): List<HubAccount>? {
        val arr = (parse(text) as? JSONObject)?.optJSONArray("accounts") ?: return null
        return arr.objects().map { a ->
            HubAccount(
                name = a.optString("name"),
                plan = a.str("plan"),
                error = a.str("error"),
                session = limitOf(a.optJSONObject("session")),
                week = limitOf(a.optJSONObject("week")),
                pace = a.optJSONObject("pace")?.let { HubPace(it.optString("state"), it.optInt("unused"), it.str("runsOut")) },
            )
        }
    }

    /** `/api/inbox`. */
    fun inbox(text: String): List<HubInboxItem>? {
        val arr = parse(text) as? JSONArray ?: return null
        return arr.objects().map { HubInboxItem(it.optString("id"), it.optString("kind"), it.optString("state"), it.str("note")) }
    }

    /** `/api/ideas`: `{ ideas: [{ key, title, kind }] }` or the list alone; an idea with no title is dropped. */
    fun ideas(text: String): List<Idea>? {
        val any = parse(text)
        val arr = (any as? JSONObject)?.optJSONArray("ideas") ?: any as? JSONArray ?: return null
        return arr.objects()
            .map { Idea(it.optString("key"), it.optString("title"), it.optString("kind")) }
            .filter { it.title.isNotBlank() }
    }

    /** `/api/waiting`: the sessions waiting on you; a link is kept only when it goes to claude.ai. */
    fun waiting(text: String): List<WaitingSession>? {
        val arr = (parse(text) as? JSONObject)?.optJSONArray("sessions") ?: return null
        return arr.objects().map { s ->
            WaitingSession(
                title = s.optString("title").ifBlank { "Untitled session" },
                project = s.optString("project"),
                kind = s.optString("kind"),
                ask = s.optString("ask"),
                at = s.optLong("at"),
                link = s.str("link")?.takeIf { it.startsWith("https://claude.ai/") },
            )
        }
    }

    /**
     * `/api/handoffs`: the hand-offs ready to start, as the hub orders them (newest first). A row is
     * titled by its card, else its folder's name, and shows its words' first line. One with no id is dropped.
     */
    fun handoffs(text: String): List<Handoff>? {
        val arr = (parse(text) as? JSONObject)?.optJSONArray("handoffs") ?: return null
        return arr.objects().mapNotNull { h ->
            val id = h.str("id") ?: return@mapNotNull null
            Handoff(
                id = id,
                title = h.str("card") ?: h.str("folder").orEmpty(),
                firstLine = h.str("words").orEmpty().lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty(),
                at = h.str("writtenAt")?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L,
                startable = if (h.isNull("startable")) null else h.optBoolean("startable"),
                why = h.str("why"),
            )
        }
    }

    /** A press's answer (a workspace's start or stop, a hand-off's start): null when it worked, else what the hub said went wrong. */
    fun pressProblem(code: Int, body: String): String? {
        if (code in 200..299) return null
        return (parse(body) as? JSONObject)?.optString("error")?.ifBlank { null } ?: "The hub said no (error $code)."
    }

    private fun limitOf(o: JSONObject?): HubLimit? =
        o?.let { HubLimit(it.optDouble("used", 0.0).toInt(), it.optString("resets")) }

    /** A text field, or null when it is missing, null or blank. */
    private fun JSONObject.str(key: String): String? = if (isNull(key)) null else optString(key).ifBlank { null }

    /** The list's objects, skipping anything else in it. */
    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }
}
