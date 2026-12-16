package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun entry(activity: String, pkg: String = "codes.gibber.launcher", label: String = "X") =
    AppEntry(label = label, packageName = pkg, activityName = activity)

class AppKindTest {
    @Test
    fun eachKindIsReadFromTheActivityName() {
        assertEquals(AppKind.Android, entry("com.example.Main", "com.example").kind)
        assertEquals(AppKind.Shortcut, entry("shortcut:abc", "com.android.chrome").kind)
        assertEquals(AppKind.Hub, entry("gibber-hub").kind)
        assertEquals(AppKind.Settings, entry("gibber-settings").kind)
        assertEquals(AppKind.Ideas, entry("gibber-ideas").kind)
        assertEquals(AppKind.GameMenu("drift"), entry("hub-game:drift").kind)
        assertEquals(AppKind.GameLive("drift"), entry("hub-live:drift").kind)
    }

    // Favourites, sections, groups and launch counts are saved by these keys: they must not change.
    @Test
    fun theSavedKeysStayAsTheyWere() {
        assertEquals("p/hub-game:drift", HubGames.menuEntry("p", "drift", "Drift Sim").key)
        assertEquals("p/hub-live:drift", HubGames.liveEntry("p", "drift", "Drift Sim").key)
        assertEquals("p/gibber-hub", HubLink.entry("p").key)
        assertEquals("p/gibber-settings", HubLink.settingsEntry("p").key)
        assertEquals("p/gibber-ideas", HubLink.ideasEntry("p").key)
    }

    @Test
    fun ownEntriesAreTheLaunchersButNotShortcuts() {
        listOf(AppKind.Hub, AppKind.Settings, AppKind.Ideas, AppKind.GameMenu("a"), AppKind.GameLive("a"))
            .forEach { assertTrue("$it", it.isOwn) }
        assertFalse(AppKind.Shortcut.isOwn)
        assertFalse(AppKind.Android.isOwn)
    }

    @Test
    fun onlyGamesHaveAGameId() {
        assertEquals("drift", AppKind.GameMenu("drift").gameId)
        assertEquals("drift", AppKind.GameLive("drift").gameId)
        assertEquals(null, AppKind.Hub.gameId)
        assertEquals(null, AppKind.Android.gameId)
    }

    @Test
    fun aGameWithALiveAppShowsOnceInSearch() {
        val drift = HubGames.menuEntry("p", "drift", "Drift Sim")
        val driftLive = HubGames.liveEntry("p", "drift", "Drift Sim")
        val tide = HubGames.menuEntry("p", "tide", "Dead Tide")
        val other = entry("com.example.Main", "com.example")

        assertEquals(listOf(driftLive, tide, other), Apps.oneEntryPerGame(listOf(drift, driftLive, tide, other)))
    }
}

class OpenerTest {
    private val said = mutableListOf<String>()
    private val opener = Opener(
        hub = { said += "hub" },
        settings = { said += "settings" },
        ideas = { said += "ideas" },
        gameMenu = { said += "menu $it" },
        gameLive = { said += "live $it" },
        shortcut = { said += "shortcut ${it.key}" },
        android = { said += "android ${it.key}" },
        counted = { said += "count ${it.key}" },
    )

    @Test
    fun eachKindOpensItsOwnWayAndEveryLaunchIsCounted() {
        opener.open(entry("gibber-hub", "p"))
        opener.open(entry("gibber-settings", "p"))
        opener.open(entry("gibber-ideas", "p"))
        opener.open(entry("hub-game:drift", "p"))
        opener.open(entry("hub-live:drift", "p"))
        opener.open(entry("shortcut:abc", "c"))
        opener.open(entry("com.example.Main", "com.example"))

        assertEquals(
            listOf(
                "count p/gibber-hub", "hub",
                "count p/gibber-settings", "settings",
                "count p/gibber-ideas", "ideas",
                "count p/hub-game:drift", "menu drift",
                "count p/hub-live:drift", "live drift",
                "count c/shortcut:abc", "shortcut c/shortcut:abc",
                "count com.example/com.example.Main", "android com.example/com.example.Main",
            ),
            said,
        )
    }
}
