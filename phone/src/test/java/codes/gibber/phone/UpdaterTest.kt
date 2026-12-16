package codes.gibber.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdaterTest {
    private fun tag(t: String) =
        """<link rel="alternate" type="text/html" href="https://github.com/Gibber-codes/android-launcher/releases/tag/$t"/>"""

    @Test
    fun theNewestPhoneBuildOnAPageIsFoundAmongLauncherBuilds() {
        val page = listOf("build-111", "phone-18", "build-109", "phone-20", "phone-9").joinToString("\n") { tag(it) }
        assertEquals(
            Updater.Release(20, "https://github.com/Gibber-codes/android-launcher/releases/download/phone-20/gibber-phone.apk"),
            Updater.newestOnPage(page),
        )
    }

    @Test
    fun aPageWithOnlyLauncherBuildsHasNone() {
        assertNull(Updater.newestOnPage(tag("build-111") + tag("build-109")))
    }

    @Test
    fun aTagThatOnlyStartsLikeAPhoneBuildIsNotOne() {
        assertNull(Updater.newestOnPage(tag("phone-x") + tag("phone-")))
    }
}
