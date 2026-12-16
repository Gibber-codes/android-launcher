package codes.gibber.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class HomePcTest {
    @Test
    fun `the hub's address is built from the PC's one address and the hub's port`() {
        assertEquals("http://${HomePc.ADDRESS}:${HomePc.HUB_PORT}", HomePc.HUB)
    }

    @Test
    fun `what the phone shows is that same address`() {
        assertEquals("${HomePc.ADDRESS}:${HomePc.HUB_PORT}", HomePc.SHOWN)
    }

    @Test
    fun `a game's https page is on the PC's https name at its port plus the step`() {
        assertEquals("https://${HomePc.HTTPS_NAME}:15211/play", HomePc.securePage(5211, "/play"))
    }
}
