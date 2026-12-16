package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

private fun entry(activity: String, pkg: String) = AppEntry(label = "X", packageName = pkg, activityName = activity)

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
