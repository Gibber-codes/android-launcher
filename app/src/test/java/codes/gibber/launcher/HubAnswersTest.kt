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

    // A copy of what the live hub answered a phone on 2026-12-17 (GWS-259's hub: folder names only,
    // with startable and why), words cut short, one given two lines and one with no card.
    private val readyText = """{"handoffs":[
        {"id":"bw-72-20261218-0320","folder":"games","words":"/implement-spec BW-P9 (board BW, Game Kit).\nPlan BW-P9 holds the spec.",
         "card":"BW-72","session":"local_3c802d57-f8ed-46b6-a479-4855c50f8d9f","writtenAt":"2026-12-18T03:20:00.000Z","startable":true,"why":null},
        {"id":"gcc-27-20261218-0204","folder":"gibbercodes","words":"GCC-27, the first gibbercodes video.","card":"GCC-27","session":null,
         "writtenAt":"2026-12-18T02:04:00.000Z","startable":false,
         "why":"Not a folder the hub knows: This hub, a project on This hub that has a start, or a worktree in either one's .claude/worktrees/."},
        {"id":"metro-20261218-0033","folder":"metro-batch-3","words":"\n  Fix the review's findings.  ","card":null,"session":null,
         "writtenAt":"2026-12-18T00:33:00.000Z","startable":null,"why":null},
        {"id":"","folder":"x","words":"no id","writtenAt":"2026-12-18T00:00:00.000Z"},
        "not a hand-off"
    ]}"""

    @Test
    fun readyHandoffsAreReadWithTheirCardFirstLineAndWhetherTheyStart() {
        val ready = HubAnswers.handoffs(readyText)!!
        assertEquals(listOf("bw-72-20261218-0320", "gcc-27-20261218-0204", "metro-20261218-0033"), ready.map { it.id })
        assertEquals(Handoff("bw-72-20261218-0320", "BW-72", "/implement-spec BW-P9 (board BW, Game Kit).", 1_797_564_000_000, true, null), ready[0])
        assertEquals(false, ready[1].startable)
        assertEquals(true, ready[1].why!!.startsWith("Not a folder the hub knows"))
        // No card: the folder's name. Words' first line, without the blank line or spaces around it.
        assertEquals("metro-batch-3", ready[2].title)
        assertEquals("Fix the review's findings.", ready[2].firstLine)
        // A hub that can't tell (null), or one from before GWS-259 (no startable), is left to say at the start.
        assertNull(ready[2].startable)
        assertNull(HubAnswers.handoffs("""{"handoffs":[{"id":"a","folder":"f","words":"w","writtenAt":"2026-12-18T00:00:00Z"}]}""")!![0].startable)
    }

    @Test
    fun aHandoffWithABadDateHasNoTimeAndAnAnswerThatIsNotHandoffsIsNone() {
        assertEquals(0L, HubAnswers.handoffs("""{"handoffs":[{"id":"a","folder":"f","words":"w","writtenAt":"soon"}]}""")!![0].at)
        assertNull(HubAnswers.handoffs("""{"sessions":[]}"""))
        assertNull(HubAnswers.handoffs("<html>not the hub</html>"))
        assertEquals(emptyList<Handoff>(), HubAnswers.handoffs("""{"handoffs":[]}"""))
    }
}
