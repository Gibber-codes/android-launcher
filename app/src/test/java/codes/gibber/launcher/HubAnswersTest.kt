package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How the launcher reads what the hub on the PC answers. A change on the hub's side fails here first. */
class HubAnswersTest {
    @Test
    fun theHubsNameIsReadAndABlankOneIsNone() {
        assertEquals("Gibber Hub", HubAnswers.name("""{"name":"Gibber Hub"}"""))
        assertNull(HubAnswers.name("""{"name":""}"""))
        assertNull(HubAnswers.name("<html>not the hub</html>"))
    }

    @Test
    fun workspacesAreReadWithTheirPagesAndOnlyAnHttpsLiveSite() {
        val text = """[
            {"id":"drift","name":"Drift Sim","port":5211,"startable":true,"state":"up","group":"games",
             "live":"https://drift.netlify.app","nav":[{"id":"game","name":"Game","path":"/play"},{"id":"style","name":"Style guide"}]},
            {"id":"tide","name":"Dead Tide","port":5212,"live":"http://tide.example"}
        ]"""

        val (drift, tide) = HubAnswers.workspaces(text)!!

        assertEquals(
            HubWorkspace(
                id = "drift", name = "Drift Sim", port = 5211, startable = true, state = "up",
                nav = listOf(HubNav("game", "Game", "/play"), HubNav("style", "Style guide", "/")),
                group = "games", live = "https://drift.netlify.app",
            ),
            drift,
        )
        assertEquals("down", tide.state)
        assertEquals(false, tide.startable)
        assertEquals(emptyList<HubNav>(), tide.nav)
        assertNull(tide.live)
    }

    @Test
    fun workspacesAreNoneWhenTheAnswerIsntAList() {
        assertNull(HubAnswers.workspaces("""{"error":"nope"}"""))
        assertNull(HubAnswers.workspaces(""))
    }

    @Test
    fun usageReadsEachAccountsLimitsAndPace() {
        val text = """{"accounts":[
            {"name":"Max","plan":"max","error":null,"session":{"used":42.7,"resets":"5pm"},"week":{"used":80,"resets":"Mon"},
             "pace":{"state":"ahead","unused":12,"runsOut":"Sat"}},
            {"name":"Pro","plan":"","error":"signed out"}
        ]}"""

        val (max, pro) = HubAnswers.usage(text)!!

        assertEquals(
            HubAccount("Max", "max", null, HubLimit(42, "5pm"), HubLimit(80, "Mon"), HubPace("ahead", 12, "Sat")),
            max,
        )
        assertEquals(HubAccount("Pro", null, "signed out", null, null, null), pro)
        assertNull(HubAnswers.usage("""{"other":[]}"""))
    }

    @Test
    fun inboxItemsAreRead() {
        assertEquals(
            listOf(HubInboxItem("1", "build", "done", "it passed"), HubInboxItem("2", "ask", "open", null)),
            HubAnswers.inbox("""[{"id":"1","kind":"build","state":"done","note":"it passed"},{"id":"2","kind":"ask","state":"open"}]"""),
        )
    }

    // README: the hub may send `{ ideas: [...] }` or the list alone, and an idea with no title is dropped.
    @Test
    fun ideasComeWrappedOrAsTheListAloneAndBlankTitlesAreDropped() {
        val list = """[{"key":"GWS-1","title":"Darker orbs","kind":"idea"},{"key":"GWS-2","title":"  "}]"""
        val want = listOf(Idea("GWS-1", "Darker orbs", "idea"))

        assertEquals(want, HubAnswers.ideas(list))
        assertEquals(want, HubAnswers.ideas("""{"ideas":$list}"""))
        assertNull(HubAnswers.ideas("""{"nothing":true}"""))
    }

    @Test
    fun aWaitingSessionKeepsOnlyAClaudeLink() {
        val text = """{"sessions":[
            {"title":"Fix it","project":"launcher","kind":"review","ask":"Look?","at":1700000000000,"link":"https://claude.ai/code/abc"},
            {"title":"","project":"hub","kind":"question","ask":"Which?","at":5,"link":"https://evil.example/claude.ai/"},
            {"title":"No link","at":6}
        ]}"""

        val waiting = HubAnswers.waiting(text)!!

        assertEquals(WaitingSession("Fix it", "launcher", "review", "Look?", 1700000000000, "https://claude.ai/code/abc"), waiting[0])
        assertEquals("Untitled session", waiting[1].title)
        assertNull(waiting[1].link)
        assertNull(waiting[2].link)
        assertNull(HubAnswers.waiting("[]"))
    }

    @Test
    fun aRefusedPressSaysWhatTheHubSaid() {
        assertNull(HubAnswers.pressProblem(200, ""))
        assertEquals("Port in use", HubAnswers.pressProblem(409, """{"error":"Port in use"}"""))
        assertEquals("The hub said no (error 403).", HubAnswers.pressProblem(403, "Forbidden"))
        assertEquals("The hub said no (error 500).", HubAnswers.pressProblem(500, """{"error":""}"""))
    }
}

class HubAddressTest {
    private val drift = HubWorkspace("drift", "Drift Sim", 5211, true, "up", emptyList())

    @Test
    fun theBaseIsTheHubsSchemeAndAuthorityAlone() {
        assertEquals("http://100.112.100.42:5175", HubAddress("http://100.112.100.42:5175/hub?x=1#top").base)
        assertEquals("https://pc.example:443", HubAddress("https://pc.example:443").base)
    }

    @Test
    fun aGamesPageIsOnTheHubsHostAtTheGamesPort() {
        assertEquals("http://100.112.100.42:5211/play", HubAddress("http://100.112.100.42:5175").pageOf(drift, "play"))
        assertEquals("http://100.112.100.42:5211/", HubAddress("http://100.112.100.42:5175").pageOf(drift))
    }

    // GWS-196/198: a hub saved by its https address has its games over https too, at port plus 10000.
    @Test
    fun overHttpsAGamesPortStepsUp() {
        assertEquals("https://pc.example:15211/play", HubAddress("https://pc.example:15175").pageOf(drift, "/play"))
    }

    @Test
    fun theSecurePageIsTheHttpsOneOrTheHomePcsOrNone() {
        assertEquals("https://pc.example:15211/", HubAddress("https://pc.example:15175").securePageOf(drift))
        assertEquals(HomePc.securePage(5211, "/play"), HubAddress(HomePc.HUB).securePageOf(drift, "/play"))
        assertNull(HubAddress("http://192.168.1.20:5175").securePageOf(drift))
    }
}
