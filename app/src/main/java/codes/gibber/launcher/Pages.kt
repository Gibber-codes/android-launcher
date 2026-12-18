package codes.gibber.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What Home needs to draw its sections and their menus. */
class PageKit(
    val apps: List<AppEntry>,
    val cells: Map<String, List<Cell>>,
    val groups: List<AppGroup>,
    val onGroupsChange: (List<AppGroup>) -> Unit,
    val moved: Map<String, String>,
    val hubProjects: Set<String>,
    val onAskMove: (AppEntry) -> Unit,
    val onRemove: (AppEntry) -> Unit,
    val onOpenDrawer: () -> Unit,
)

@Composable
private fun SectionList(kit: PageKit, names: List<String>, onHold: () -> Unit = {}) {
    SectionsArea(
        sections = names,
        cells = kit.cells,
        groups = kit.groups,
        onGroupsChange = kit.onGroupsChange,
        moved = kit.moved,
        hubProjects = kit.hubProjects,
        onAskMove = kit.onAskMove,
        onRemove = kit.onRemove,
        onHold = onHold,
    )
}

/**
 * Home: the date line with the Talk mic, open space where the logo stands, the music with Spotify
 * beside it, and the eight apps. Hold empty space for the widget menu; any widgets you added sit under
 * the date line.
 */
@Composable
fun HomePage(kit: PageKit, prefs: Prefs, onOpenPlayer: () -> Unit, onHoldEmpty: () -> Unit, widgets: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    // Holding an app opens its own menu; this keeps that hold from also opening the widget menu.
    val lastAppHold = remember { longArrayOf(0L) }
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxSize()
            .then(rememberSwipeUp(kit.onOpenDrawer))
            .pointerInput(onHoldEmpty) {
                detectTapGestures(onLongPress = {
                    scope.launch {
                        delay(150)
                        if (System.currentTimeMillis() - lastAppHold[0] > 1_000) onHoldEmpty()
                    }
                })
            }
            .padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 10.dp),
    ) {
        DateLine {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TailscaleButton()
                TalkMic(prefs)
            }
        }
        widgets()
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { MusicCard(onOpenPlayer) }
            SpotifyButton()
        }
        SectionList(kit, listOf("Apps")) { lastAppHold[0] = System.currentTimeMillis() }
    }
}

/** A row in a list: a dot, a name over a line, and a word at the right. */
@Composable
fun StatusRow(dot: Color, title: String, sub: String, action: String?, onAction: () -> Unit = {}, onClick: (() -> Unit)? = null, bold: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
    ) {
        Dot(dot)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = if (bold) FontWeight.SemiBold else null, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = Dark.W62, fontSize = 12.sp, maxLines = 2)
        }
        if (action != null) {
            Text(action, color = Dark.W62, fontSize = 12.sp, modifier = Modifier.clickable(onClick = onAction).padding(8.dp))
        }
    }
}

@Composable
fun Spacing(h: Int) = Spacer(Modifier.height(h.dp))
