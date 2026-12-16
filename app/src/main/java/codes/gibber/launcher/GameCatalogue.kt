package codes.gibber.launcher

import android.content.Context

/** One Game or Project the launcher knows of. */
data class Game(
    val id: String,
    val name: String,
    /** The hub groups it as something other than a game; it shows under Dev tools. */
    val isProject: Boolean,
    /** Its Live site, or "". */
    val live: String,
    /** Older versions you saved: name to address. */
    val versions: List<Pair<String, String>>,
)

/** Where the Game catalogue keeps what it knows. */
interface GameStore {
    /** The Games and Projects, id to name, in the hub's order. */
    var list: List<Pair<String, String>>
    var projects: Set<String>
    fun live(id: String): String
    fun setLive(id: String, url: String)
    fun versions(id: String): List<Pair<String, String>>
    fun setVersions(id: String, list: List<Pair<String, String>>)
}

/**
 * The launcher's own record of the Games and Projects, kept in step with the hub and with the
 * Chrome copies on the phone. It is kept while the PC is off, so the Games stay in My apps.
 */
class GameCatalogue(private val store: GameStore) {

    fun games(): List<Game> {
        val projects = store.projects
        return store.list.map { (id, name) -> Game(id, name, id in projects, store.live(id), store.versions(id)) }
    }

    fun game(id: String): Game? = games().firstOrNull { it.id == id }

    /**
     * Takes in the hub's answer: its list replaces the saved one, and a Live site the hub knows
     * fills in where you haven't set one. Null means the PC is out of reach, which keeps what's
     * saved. True when anything changed.
     */
    fun fromHub(workspaces: List<HubWorkspace>?): Boolean {
        if (workspaces == null) return false
        var changed = false
        workspaces.forEach { w ->
            if (w.live != null && store.live(w.id).isBlank()) {
                store.setLive(w.id, w.live)
                changed = true
            }
        }
        val list = workspaces.map { it.id to it.name }
        val projects = workspaces
            .filter { it.group.isNotBlank() && !it.group.contains("game", ignoreCase = true) }
            .map { it.id }.toSet()
        if (list != store.list || projects != store.projects) {
            store.list = list
            store.projects = projects
            changed = true
        }
        return changed
    }

    /** The Chrome copies found, by Game id, and whether a Live site came from one. */
    data class Installed(val copies: Map<String, AppEntry>, val changed: Boolean)

    /**
     * Finds each Game's Chrome copy among the installed apps (the same name, case and spaces
     * aside), which lends the Game its address when it has no Live site yet. [addressOf] gives the
     * address an installed app opens, or null.
     */
    fun fromInstalled(apps: List<AppEntry>, addressOf: (AppEntry) -> String?): Installed {
        val copies = mutableMapOf<String, AppEntry>()
        var changed = false
        store.list.forEach { (id, name) ->
            val copy = apps.firstOrNull {
                !HubLink.isOwn(it) && it.label.trim().equals(name.trim(), ignoreCase = true)
            } ?: return@forEach
            copies[id] = copy
            val address = addressOf(copy)
            if (address != null && store.live(id).isBlank()) {
                store.setLive(id, address)
                changed = true
            }
        }
        return Installed(copies, changed)
    }

    /**
     * Each Game as an app: the icon that opens its pop-up and, once it has a Live site, the app
     * that plays it.
     */
    fun entries(packageName: String): List<AppEntry> =
        store.list.flatMap { (id, name) ->
            listOfNotNull(
                HubGames.menuEntry(packageName, id, name),
                if (store.live(id).isBlank()) null else HubGames.liveEntry(packageName, id, name),
            )
        }

    /**
     * Where to look for each Game's picture: its Live site, then its dev server on the PC the hub
     * runs on, when [workspaces] (the hub's answer, or null) gives its port.
     */
    fun iconPlaces(hubUrl: String, workspaces: List<HubWorkspace>?): Map<String, List<String>> {
        val pc = try { java.net.URI(hubUrl).host } catch (e: Exception) { null }
        val ports = workspaces.orEmpty().associate { it.id to it.port }
        return (store.list.map { it.first } + ports.keys).distinct().associateWith { id ->
            listOfNotNull(
                store.live(id).ifBlank { null },
                if (pc != null && ports[id] != null) "http://$pc:${ports[id]}/" else null,
            )
        }
    }

    fun setLive(id: String, url: String) = store.setLive(id, url)

    fun setVersions(id: String, list: List<Pair<String, String>>) = store.setVersions(id, list)

    companion object {
        fun of(context: Context) = GameCatalogue(SavedGames(context))
    }
}

/** The Game catalogue's store on the phone: the launcher's saved settings, under their old keys. */
private class SavedGames(context: Context) : GameStore {
    private val sp = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    override var list: List<Pair<String, String>>
        get() = pairs("hub_games")
        set(value) = putPairs("hub_games", value)

    override var projects: Set<String>
        get() = sp.getStringSet("hub_projects", emptySet())!!.toSet()
        set(value) = sp.edit().putStringSet("hub_projects", value).apply()

    override fun live(id: String): String = sp.getString("game_live_$id", "")!!
    override fun setLive(id: String, url: String) = sp.edit().putString("game_live_$id", url.trim()).apply()

    override fun versions(id: String) = pairs("game_versions_$id")
    override fun setVersions(id: String, list: List<Pair<String, String>>) = putPairs("game_versions_$id", list)

    private fun pairs(key: String) = sp.getString(key, "")!!.split("\n").filter { it.isNotBlank() }
        .mapNotNull { l -> l.split('\t').takeIf { it.size >= 2 }?.let { it[0] to it[1] } }

    private fun putPairs(key: String, list: List<Pair<String, String>>) =
        sp.edit().putString(key, list.joinToString("\n") { "${it.first}\t${it.second}" }).apply()
}
