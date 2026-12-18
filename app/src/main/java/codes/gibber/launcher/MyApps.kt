package codes.gibber.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * My apps, what swiping up from Home opens: every app not on Home, then Games with an Add game spot,
 * and the search bar at the bottom, which opens Search. Swipe down or Back to close.
 */
@Composable
fun MyApps(kit: PageKit, hubUrl: String, seenBuild: Int, onOpenSearch: () -> Unit, onAddGame: () -> Unit, onClose: () -> Unit) {
    val scroll = rememberScrollState()
    // Asked of the hub each time My apps opens, and every half minute while it stays open.
    val waiting by produceState<List<WaitingSession>?>(null, hubUrl) {
        while (true) {
            value = if (hubUrl.isBlank()) null else HubApi(hubUrl).waiting()
            delay(30_000)
        }
    }
    // The hand-offs, asked every half minute and again right after a start, whether or not it worked.
    var handoffAsks by remember { mutableIntStateOf(0) }
    val ready by produceState<List<Handoff>?>(null, hubUrl, handoffAsks) {
        while (true) {
            value = if (hubUrl.isBlank()) null else HubApi(hubUrl).handoffs()
            delay(30_000)
        }
    }
    // Home's own section, the apps you removed, the games (they have their own section) and Spotify
    // (it sits beside Home's music) stay out.
    val mine = remember(kit.cells) {
        kit.cells.filterKeys { it != HOME_SECTION && it != Sections.HIDDEN }.values.flatten()
            .mapNotNull { c -> withoutSpotify(c) }
            .filterNot { it is Cell.One && it.app.kind.isHubGame }
            .sortedBy { c -> (if (c is Cell.Many) c.group.name else (c as Cell.One).app.label).lowercase() }
    }
    val games = remember(kit.apps) { kit.apps.filter { it.kind is AppKind.GameMenu }.sortedBy { it.label.lowercase() } }
    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .swipeDownToClose(onClose) { _, _ -> scroll.value == 0 }
    ) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 22.dp)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(26.dp),
                modifier = Modifier.weight(1f).verticalScroll(scroll).padding(top = 18.dp, bottom = 18.dp),
            ) {
                WaitingOnYou(waiting, hubUrl.isNotBlank())
                ReadyToStart(ready, hubUrl) { handoffAsks++ }
                SectionsArea(
                    sections = listOf(MY_APPS),
                    cells = mapOf(MY_APPS to mine),
                    groups = kit.groups,
                    onGroupsChange = kit.onGroupsChange,
                    moved = kit.moved,
                    hubProjects = kit.hubProjects,
                    onAskMove = kit.onAskMove,
                    onRemove = kit.onRemove,
                    lineIcons = emptySet(),
                )
                GamesSection(games, onAddGame)
            }
            SearchBarButton(onOpenSearch)
            BuildLine(seenBuild)
        }
    }
}

/**
 * Waiting on you: the Claude Code sessions waiting for your answer, newest first, each with its project,
 * how long it has waited and what it asks. A tap opens it in the Claude app. Nothing waiting, no section;
 * your PC out of reach, a line saying so.
 */
@Composable
private fun WaitingOnYou(sessions: List<WaitingSession>?, asked: Boolean) {
    val context = LocalContext.current
    if (sessions != null && sessions.isEmpty()) return
    if (sessions == null && !asked) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Head("Waiting on you")
        if (sessions == null) {
            Text("Not read: your PC's hub can't be reached (is Tailscale on?)", color = Dark.W62, fontSize = 12.sp)
            return@Column
        }
        sessions.forEach { s ->
            StatusRow(
                dot = if (s.kind == "question") Dark.Red else Dark.Blue,
                title = s.title,
                sub = listOf(s.project, agoOf(s.at), s.ask.ifBlank { if (s.kind == "question") "Asks you something" else "Ready for your look" })
                    .filter { it.isNotBlank() }.joinToString(" · "),
                action = null,
                onClick = { openSession(context, s.link) },
            )
        }
    }
}

/**
 * Ready to start: the hand-offs other sessions left on the PC, newest first, each its card (else its
 * folder) in bold, how long ago it was written and its words' first line. A tap starts it on the PC with Remote
 * Control on, then opens the Claude app, where it shows under its card. One the hub can't start says why
 * and takes no tap. Dropping one stays on the PC's Desk. None, or the PC out of reach, no section
 * (Waiting on you already says the PC can't be reached).
 */
@Composable
private fun ReadyToStart(handoffs: List<Handoff>?, hubUrl: String, onPressed: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var starting by remember { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    if (handoffs.isNullOrEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Head("Ready to start")
        handoffs.forEach { h ->
            val can = h.startable != false
            // One start at a time: a second tap while one is under way does nothing.
            val start: (() -> Unit)? = if (!can || starting != null) null else ({
                starting = h.id
                problem = null
                scope.launch {
                    val said = HubApi(hubUrl).startHandoff(h.id)
                    starting = null
                    onPressed() // refused too: the hub may say it was started already
                    if (said == null) {
                        openSession(context, null)
                    } else {
                        problem = said
                    }
                }
            })
            StatusRow(
                dot = if (can) Dark.Green else Dark.W40,
                title = h.title,
                sub = if (!can) h.why ?: "The hub can't start it" else listOf(if (h.at > 0) agoOf(h.at) else "", h.firstLine)
                    .filter { it.isNotBlank() }.joinToString(" · "),
                action = when {
                    !can -> null
                    starting == h.id -> "Starting…"
                    else -> "Start"
                },
                onAction = { start?.invoke() },
                onClick = start,
                bold = true,
            )
        }
        problem?.let { Text(it, color = Dark.Red, fontSize = 12.sp) }
    }
}

/** How long ago, in the largest whole unit: "5 min", "3 h", "2 d". */
private fun agoOf(at: Long): String {
    val min = ((System.currentTimeMillis() - at) / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> "now"
        min < 60 -> "$min min"
        min < 60 * 24 -> "${min / 60} h"
        else -> "${min / (60 * 24)} d"
    }
}

/** Opens a waiting session at its link, else the Claude app, else Claude Duet. */
private fun openSession(context: Context, link: String?) {
    if (link != null) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) { /* nothing opens it: the app instead */ }
    }
    val app = context.packageManager.getLaunchIntentForPackage("com.anthropic.claude")
    if (app != null) context.startActivity(app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) else ClaudeChat.open(context, "")
}

/** A cell without Spotify: gone if it was Spotify, a single app if a group is left with one. */
private fun withoutSpotify(c: Cell): Cell? = when (c) {
    is Cell.One -> c.takeUnless { it.app.packageName == SPOTIFY_PACKAGE }
    is Cell.Many -> {
        val left = c.apps.filterNot { it.packageName == SPOTIFY_PACKAGE }
        when {
            left.size == c.apps.size -> c
            left.size >= 2 -> c.copy(apps = left)
            left.size == 1 -> Cell.One(left.first())
            else -> null
        }
    }
}

private const val SPOTIFY_PACKAGE = "com.spotify.music"

/** Games: each of your games, tapped for its pop-up, then a spot for adding the next one. */
@Composable
private fun GamesSection(games: List<AppEntry>, onAddGame: () -> Unit) {
    val cells: List<AppEntry?> = games + null
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Head("Games")
        cells.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { app ->
                    Box(Modifier.weight(1f)) {
                        if (app == null) AddGameCell(onAddGame)
                        // A game's tile opens its pop-up; holding it has nothing to offer yet.
                        else AppCell(app, emptyList())
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AddGameCell(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).frost(), contentAlignment = Alignment.Center) {
            Glyph(Glyphs.Plus, 22.dp, Dark.W62)
        }
        Text("Add game", color = Dark.W62, fontSize = 12.sp, style = Dark.UnderIcon, textAlign = TextAlign.Center)
    }
}

/** The search bar at the bottom of My apps: tapping it opens Search. */
@Composable
private fun SearchBarButton(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().height(46.dp).frost().clickable(onClick = onClick).padding(horizontal = 14.dp),
    ) {
        Glyph(Glyphs.Search, 18.dp, Dark.W62)
        Text("Search apps", color = Dark.W62, fontSize = 15.sp)
    }
}

/** The launcher's build, under the search bar, once you've seen a build of your own. */
@Composable
fun BuildLine(seenBuild: Int) {
    if (seenBuild > 0) {
        Text(
            "Gibber Launcher build ${BuildConfig.VERSION_CODE}",
            color = Dark.W40,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )
    } else {
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * Swiping down closes a screen when its list is at the top (`allowed`, given where the touch began and
 * the screen's width).
 * It watches the touch without taking it, so scrolling works as before.
 */
@Composable
fun Modifier.swipeDownToClose(onClose: () -> Unit, allowed: (start: Offset, width: Int) -> Boolean): Modifier {
    val swipeDownPx = with(LocalDensity.current) { 90.dp.toPx() }
    return pointerInput(onClose) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!allowed(down.position, size.width)) return@awaitEachGesture
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial)
                    .changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dy = change.position.y - down.position.y
                val dx = change.position.x - down.position.x
                if (dy < -viewConfiguration.touchSlop) break
                if (dy > swipeDownPx && dy > 2 * abs(dx)) {
                    onClose()
                    break
                }
            }
        }
    }
}

/** Home's one section, which My apps leaves out. */
const val HOME_SECTION = "Apps"
private const val MY_APPS = "My apps"
