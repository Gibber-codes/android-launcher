package codes.gibber.updates

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The order each app looks in, and when it gives up, with a stand-in for GitHub. */
class UpdatesTest {
    private val site = "https://github.com/Gibber-codes/android-launcher"
    private val api = "https://api.github.com/repos/Gibber-codes/android-launcher"

    /** Answers only the addresses it is given; every other address can't be reached. */
    private class StandIn(val pages: Map<String, String>, val redirects: Map<String, String> = emptyMap()) : GitHub() {
        val asked = mutableListOf<String>()
        override fun text(url: String, api: Boolean): String? = pages[url].also { asked += url }
        override fun redirect(url: String): String? = redirects[url].also { asked += url }
    }

    private fun launcher(gitHub: GitHub) =
        Updates(Releases("build-", "gibber-launcher.apk", preRelease = false), version = 100, fileAuthority = "x", gitHub = gitHub)

    private fun people(gitHub: GitHub) =
        Updates(Releases("phone-", "gibber-phone.apk", preRelease = true), version = 10, fileAuthority = "x", gitHub = gitHub)

    private fun apiRelease(tag: String, apk: String) =
        """{"tag_name": "$tag", "assets": [{"name": "$apk", "browser_download_url": "$site/releases/download/$tag/$apk"}]}"""

    private fun link(tag: String) = """<a href="/Gibber-codes/android-launcher/releases/tag/$tag">x</a>"""

    @Test
    fun theLauncherReadsTheApiFirst() = runBlocking {
        val gitHub = StandIn(mapOf("$api/releases/latest" to apiRelease("build-111", "gibber-launcher.apk")))
        assertEquals(111, launcher(gitHub).latest()?.build)
        assertEquals(listOf("$api/releases/latest"), gitHub.asked)
    }

    @Test
    fun theLauncherReadsTheLatestPagesRedirectOnceTheApiIsSpent() = runBlocking {
        val gitHub = StandIn(emptyMap(), mapOf("$site/releases/latest" to "$site/releases/tag/build-112"))
        assertEquals(
            Release(112, "$site/releases/download/build-112/gibber-launcher.apk"),
            launcher(gitHub).latest(),
        )
    }

    @Test
    fun theLauncherHasNoneWhenNeitherAnswers() = runBlocking {
        assertNull(launcher(StandIn(emptyMap())).latest())
    }

    @Test
    fun peopleReadsTheApiListFirst() = runBlocking {
        val list = "[" + apiRelease("build-111", "gibber-launcher.apk") + "," + apiRelease("phone-20", "gibber-phone.apk") + "]"
        val gitHub = StandIn(mapOf("$api/releases?per_page=100&page=1" to list))
        assertEquals(20, people(gitHub).latest()?.build)
        assertEquals(listOf("$api/releases?per_page=100&page=1"), gitHub.asked)
    }

    @Test
    fun peopleReadsTheNextApiPageOnlyWhenThisOneIsFull() = runBlocking {
        val full = "[" + (1..100).joinToString(",") { apiRelease("build-$it", "gibber-launcher.apk") } + "]"
        val next = "[" + apiRelease("phone-19", "gibber-phone.apk") + "]"
        val gitHub = StandIn(mapOf("$api/releases?per_page=100&page=1" to full, "$api/releases?per_page=100&page=2" to next))
        assertEquals(19, people(gitHub).latest()?.build)
        assertEquals(2, gitHub.asked.size)
    }

    @Test
    fun peopleReadsTheFeedThenOlderPagesOnceTheApiIsSpent() = runBlocking {
        val gitHub = StandIn(
            mapOf(
                "$site/releases.atom" to link("build-111"),
                "$site/releases?page=2" to link("build-101") + link("phone-18"),
            ),
        )
        assertEquals(18, people(gitHub).latest()?.build)
    }

    @Test
    fun peopleStopsAtAPageThatCantBeReached() = runBlocking {
        val gitHub = StandIn(mapOf("$site/releases.atom" to link("build-111"), "$site/releases?page=3" to link("phone-18")))
        assertNull(people(gitHub).latest())
    }

    @Test
    fun onlyANewerBuildIsNewer() = runBlocking {
        val list = "[" + apiRelease("phone-10", "gibber-phone.apk") + "]"
        assertNull(people(StandIn(mapOf("$api/releases?per_page=100&page=1" to list))).newer())
    }
}
