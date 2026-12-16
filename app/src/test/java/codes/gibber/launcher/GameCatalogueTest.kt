package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A store kept in memory, so the catalogue's rules run without a phone. */
private class MemoryGameStore : GameStore {
    override var list: List<Pair<String, String>> = emptyList()
    override var projects: Set<String> = emptySet()
    val lives = mutableMapOf<String, String>()
    val saved = mutableMapOf<String, List<Pair<String, String>>>()
    override fun live(id: String) = lives[id].orEmpty()
    override fun setLive(id: String, url: String) { lives[id] = url.trim() }
    override fun versions(id: String) = saved[id].orEmpty()
    override fun setVersions(id: String, list: List<Pair<String, String>>) { saved[id] = list }
}

private fun ws(id: String, name: String = id, group: String = "games", live: String? = null, port: Int = 5200) =
    HubWorkspace(id = id, name = name, port = port, startable = true, state = "down", nav = emptyList(), group = group, live = live)

private fun app(label: String, pkg: String = "org.chromium.webapk.$label") =
    AppEntry(label = label, packageName = pkg, activityName = "$pkg.Main")

class GameCatalogueTest {
    private val store = MemoryGameStore()
    private val catalogue = GameCatalogue(store)

    @Test
    fun theHubsLiveSiteFillsInOnlyWhenYouHaventSetOne() {
        store.list = listOf("drift" to "Drift Sim", "tide" to "Dead Tide")
        store.lives["tide"] = "https://mine.netlify.app"

        catalogue.fromHub(listOf(
            ws("drift", "Drift Sim", live = "https://drift.netlify.app"),
            ws("tide", "Dead Tide", live = "https://hubs.netlify.app"),
        ))

        assertEquals("https://drift.netlify.app", catalogue.games().first { it.id == "drift" }.live)
        assertEquals("https://mine.netlify.app", catalogue.games().first { it.id == "tide" }.live)
    }

    @Test
    fun aChromeCopyMatchesByNameAndLendsItsAddressOnlyWhenThereIsNone() {
        store.list = listOf("drift" to "Drift Sim", "tide" to "Dead Tide", "labs" to "Labs")
        store.lives["tide"] = "https://mine.netlify.app"
        val drift = app("  drift sim ")
        val tide = app("Dead Tide")
        // The launcher's own entry for a Game has the same name, but is never its Chrome copy.
        val own = catalogue.entries("codes.gibber.launcher").first { it.label == "Labs" }
        val addresses = mapOf(drift to "https://drift.netlify.app", tide to "https://other.netlify.app")

        val found = catalogue.fromInstalled(listOf(own, drift, tide, app("Spotify"))) { addresses[it] }

        assertEquals(mapOf("drift" to drift, "tide" to tide), found.copies)
        assertTrue(found.changed)
        assertEquals("https://drift.netlify.app", store.live("drift"))
        assertEquals("https://mine.netlify.app", store.live("tide"))
        assertEquals("", store.live("labs"))
    }

    @Test
    fun aHubGroupWithoutGameInItMakesAProject() {
        catalogue.fromHub(listOf(
            ws("drift", group = "Games"),
            ws("hub", group = "tools"),
            ws("loose", group = ""),
        ))

        assertEquals(setOf("hub"), catalogue.games().filter { it.isProject }.map { it.id }.toSet())
    }

    @Test
    fun thePcOutOfReachKeepsTheSavedList() {
        store.list = listOf("drift" to "Drift Sim")
        store.projects = setOf("drift")

        assertFalse(catalogue.fromHub(null))

        assertEquals(listOf("drift" to "Drift Sim"), catalogue.games().map { it.id to it.name })
        assertTrue(catalogue.games().single().isProject)
    }

    @Test
    fun changedOnlyWhenSomethingActuallyChanged() {
        val hub = listOf(ws("drift", "Drift Sim", live = "https://drift.netlify.app"), ws("hub", "Hub", group = "tools"))

        assertTrue(catalogue.fromHub(hub))
        assertFalse(catalogue.fromHub(hub))
        assertTrue(catalogue.fromHub(hub + ws("tide", "Dead Tide")))

        val copy = app("Dead Tide")
        assertTrue(catalogue.fromInstalled(listOf(copy)) { "https://tide.netlify.app" }.changed)
        assertFalse(catalogue.fromInstalled(listOf(copy)) { "https://tide.netlify.app" }.changed)
        assertFalse(catalogue.fromInstalled(listOf(app("Dead Tide", "com.not.a.webapk"))) { null }.changed)
    }

    @Test
    fun eachGameIsAnAppTwiceOnceItHasALiveSite() {
        store.list = listOf("drift" to "Drift Sim", "tide" to "Dead Tide")
        store.lives["drift"] = "https://drift.netlify.app"

        val entries = catalogue.entries("codes.gibber.launcher")

        assertEquals(3, entries.size)
        assertEquals(2, entries.count { it.kind is AppKind.GameMenu })
        assertEquals(listOf("drift"), entries.mapNotNull { (it.kind as? AppKind.GameLive)?.id })
    }

    @Test
    fun iconsAreLookedForAtTheLiveSiteThenTheDevServer() {
        store.list = listOf("drift" to "Drift Sim", "tide" to "Dead Tide")
        store.lives["drift"] = "https://drift.netlify.app"

        val places = catalogue.iconPlaces("http://100.112.100.42:5175", listOf(ws("drift", port = 5211)))

        assertEquals(listOf("https://drift.netlify.app", "http://100.112.100.42:5211/"), places["drift"])
        assertEquals(emptyList<String>(), places["tide"])
        assertEquals(listOf("https://drift.netlify.app"), catalogue.iconPlaces("", null)["drift"])
    }
}
