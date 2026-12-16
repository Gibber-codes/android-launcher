package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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
