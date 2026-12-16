package codes.gibber.updates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasesTest {
    private val launcher = Releases(tagPrefix = "build-", apk = "gibber-launcher.apk", preRelease = false)
    private val people = Releases(tagPrefix = "phone-", apk = "gibber-phone.apk", preRelease = true)

    private val repo = "https://github.com/Gibber-codes/android-launcher"

    // A releases feed's links (full address) and a releases web page's links (no host), as GitHub sends them.
    private fun feedLink(tag: String) = """<link rel="alternate" type="text/html" href="$repo/releases/tag/$tag"/>"""
    private fun pageLink(tag: String) = """<a href="/Gibber-codes/android-launcher/releases/tag/$tag" data-view-component="true">x</a>"""

    /** One release as the API sends it, trimmed to the fields read. */
    private fun apiRelease(tag: String, vararg assets: String) = """
        {"tag_name": "$tag", "prerelease": false, "assets": [${assets.joinToString(",") {
            """{"name": "$it", "browser_download_url": "$repo/releases/download/$tag/$it"}"""
        }}]}
    """

    // The launcher: the API's latest release, and the latest-release page's redirect when the API is spent.

    @Test
    fun theLatestReleaseGivesItsBuildAndApk() {
        assertEquals(
            Release(111, "$repo/releases/download/build-111/gibber-launcher.apk"),
            launcher.fromLatest(apiRelease("build-111", "gibber-launcher.apk")),
        )
    }

    @Test
    fun aLatestReleaseWithoutTheApkIsNone() {
        assertNull(launcher.fromLatest(apiRelease("build-111", "notes.txt")))
    }

    @Test
    fun aLatestReleaseWithAnotherTagIsNone() {
        assertNull(launcher.fromLatest(apiRelease("phone-20", "gibber-launcher.apk")))
    }

    @Test
    fun aLatestReleaseWithANullTagIsNone() {
        assertNull(launcher.fromLatest("""{"tag_name": null, "assets": []}"""))
    }

    @Test
    fun theLatestPageRedirectsToItsTag() {
        assertEquals(
            Release(58, "$repo/releases/download/build-58/gibber-launcher.apk"),
            launcher.fromRedirect("$repo/releases/tag/build-58"),
        )
    }

    @Test
    fun aRedirectElsewhereIsNone() {
        assertNull(launcher.fromRedirect("$repo/releases"))
        assertNull(launcher.fromRedirect(null))
    }

    // People: pre-releases, so never "latest"; the API's list, and the feed and pages when the API is spent.

    @Test
    fun theNewestPeopleBuildInTheListIsFoundAmongLauncherBuilds() {
        val list = "[" + listOf(
            apiRelease("build-111", "gibber-launcher.apk"),
            apiRelease("phone-18", "gibber-phone.apk"),
            apiRelease("phone-20", "gibber-phone.apk"),
            apiRelease("phone-9", "gibber-phone.apk"),
        ).joinToString(",") + "]"
        assertEquals(Release(20, "$repo/releases/download/phone-20/gibber-phone.apk"), people.newestIn(list))
    }

    @Test
    fun aPeopleBuildWithoutItsApkIsSkipped() {
        val list = "[" + apiRelease("phone-21", "notes.txt") + "," + apiRelease("phone-20", "gibber-phone.apk") + "]"
        assertEquals(20, people.newestIn(list)?.build)
    }

    @Test
    fun aListWithOnlyLauncherBuildsHasNone() {
        assertNull(people.newestIn("[" + apiRelease("build-111", "gibber-launcher.apk") + "]"))
    }

    @Test
    fun theNewestPeopleBuildInAFeedIsFoundAmongLauncherBuilds() {
        val feed = listOf("build-111", "phone-18", "build-109", "phone-20", "phone-9").joinToString("\n") { feedLink(it) }
        assertEquals(Release(20, "$repo/releases/download/phone-20/gibber-phone.apk"), people.newestOnPage(feed))
    }

    @Test
    fun aReleasesWebPageLinksToItsTagsWithoutTheHost() {
        assertEquals(20, people.newestOnPage(pageLink("build-68") + pageLink("phone-20"))?.build)
    }

    @Test
    fun aPageWithOnlyLauncherBuildsHasNone() {
        assertNull(people.newestOnPage(feedLink("build-111") + feedLink("build-109")))
    }

    @Test
    fun aTagThatOnlyStartsLikeABuildIsNotOne() {
        assertNull(people.newestOnPage(feedLink("phone-x") + feedLink("phone-") + feedLink("phone-20-rc")))
        assertNull(launcher.fromRedirect("$repo/releases/tag/build-58-rc"))
    }

    // Each app keeps to its own builds.

    @Test
    fun theLauncherNeverTakesAPeopleBuild() {
        assertNull(launcher.newestOnPage(feedLink("phone-20")))
        assertNull(launcher.fromRedirect("$repo/releases/tag/phone-20"))
    }

    @Test
    fun aDownloadIsNamedForItsApkAndBuild() {
        assertEquals("gibber-phone-20.apk", people.fileFor(Release(20, "x")))
        assertEquals("gibber-launcher-111.apk", launcher.fileFor(Release(111, "x")))
    }
}
