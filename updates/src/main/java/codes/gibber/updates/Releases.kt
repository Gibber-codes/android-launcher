package codes.gibber.updates

import org.json.JSONArray
import org.json.JSONObject

/** One build on GitHub: its number and where its APK downloads from. */
data class Release(val build: Int, val apkUrl: String)

/**
 * One app's builds as GitHub posts them: tagged [tagPrefix] and a number (build-58, phone-20), each with
 * an APK named [apk]. The launcher's builds are full releases, so the newest is GitHub's "latest";
 * People's are pre-releases ([preRelease]), which never are, so it looks through the list.
 * Everything here reads text GitHub sent, so it is tested without a phone or a network.
 */
class Releases(val tagPrefix: String, val apk: String, val preRelease: Boolean) {
    /** A link to one of this app's tags, ending at its closing quote, so phone-20-rc or phone-x is no build. */
    private val linkedTag = Regex("""releases/tag/${Regex.escape(tagPrefix)}(\d+)"""")

    /** The build number in a tag of this app's, such as 58 in build-58; null for any other tag. */
    private fun buildOf(tag: String?): Int? =
        tag?.takeIf { it.startsWith(tagPrefix) }?.removePrefix(tagPrefix)?.takeIf { it.all(Char::isDigit) }?.toIntOrNull()

    /** Where a build's APK downloads from, built without the API. */
    private fun downloadUrl(build: Int) = "${GitHub.SITE}/releases/download/$tagPrefix$build/$apk"

    /** The file a download of [release] is saved as. */
    fun fileFor(release: Release) = "${apk.removeSuffix(".apk")}-${release.build}.apk"

    /** The API's latest release (one JSON object), when it is one of this app's builds with its APK. */
    fun fromLatest(json: String): Release? = try {
        fromRelease(JSONObject(json))
    } catch (_: Exception) {
        null
    }

    /** The newest of this app's builds with its APK in a page of the API's release list (a JSON array). */
    fun newestIn(json: String): Release? = try {
        val list = JSONArray(json)
        (0 until list.length()).mapNotNull { fromRelease(list.getJSONObject(it)) }.maxByOrNull { it.build }
    } catch (_: Exception) {
        null
    }

    /** How many releases a page of the API's list holds; fewer than asked for means it is the last page. */
    fun countIn(json: String): Int = try {
        JSONArray(json).length()
    } catch (_: Exception) {
        0
    }

    /** The latest-release page redirects to its tag (…/releases/tag/build-58); null when it points anywhere else. */
    fun fromRedirect(location: String?): Release? {
        val tag = location?.substringAfterLast("/releases/tag/", "") ?: return null
        return buildOf(tag)?.let { Release(it, downloadUrl(it)) }
    }

    /** The newest of this app's builds a releases feed or web page links to, or null when it links to none. */
    fun newestOnPage(text: String): Release? {
        val build = linkedTag.findAll(text).mapNotNull { it.groupValues[1].toIntOrNull() }.maxOrNull() ?: return null
        return Release(build, downloadUrl(build))
    }

    private fun fromRelease(release: JSONObject): Release? {
        val build = buildOf(textIn(release, "tag_name")) ?: return null
        val assets = release.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (textIn(asset, "name") == apk) return textIn(asset, "browser_download_url")?.let { Release(build, it) }
        }
        return null
    }

    /** A text field, or null when it is missing or JSON null (the phone's org.json would give "null"). */
    private fun textIn(obj: JSONObject, key: String): String? = if (obj.isNull(key)) null else obj.optString(key)

}
