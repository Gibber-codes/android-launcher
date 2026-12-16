package codes.gibber.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** A line of the list: a letter's heading, or an app. */
private sealed class SearchLine(val key: String) {
    class Letter(val c: Char) : SearchLine("letter-$c")
    class App(val app: AppEntry) : SearchLine(app.key)
}

/**
 * Search, opened from the search bar in My apps: every app A to Z with the letters down the right side,
 * and the search bar still at the bottom, ready to type in. Swipe down or Back to step back to My apps.
 */
@Composable
fun Search(
    apps: List<AppEntry>,
    favorites: List<String>,
    onFavoritesChange: (List<String>) -> Unit,
    onClose: () -> Unit,
    onAppsChanged: () -> Unit = {},
    seenBuild: Int = 0,
    onAskMove: (AppEntry) -> Unit = {},
) {
    val context = LocalContext.current
    val opener = LocalOpener.current
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val lines = remember(shown, query) {
        if (query.isNotBlank()) shown.map { SearchLine.App(it) }
        else buildList<SearchLine> {
            var last: Char? = null
            shown.forEach { a ->
                if (a.letter != last) { add(SearchLine.Letter(a.letter)); last = a.letter }
                add(SearchLine.App(a))
            }
        }
    }
    val letters = remember(shown) { shown.map { it.letter }.distinct() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    // You tapped the search bar to get here, so it is ready to type in.
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun jumpTo(letter: Char) {
        val index = lines.indexOfFirst { it is SearchLine.Letter && it.c == letter }
        if (index >= 0) scope.launch { listState.scrollToItem(index) }
    }

    val stripPx = with(LocalDensity.current) { 30.dp.toPx() }

    Box(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .swipeDownToClose(onClose) { start, width ->
                // Not on the letters, and only with the list at its top.
                start.x < width - stripPx &&
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            }
    ) {
        Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(start = 22.dp, top = 16.dp)) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(state = listState, modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    items(lines.size, key = { lines[it].key }) { i ->
                        when (val line = lines[i]) {
                            is SearchLine.Letter -> Text(
                                line.c.toString(),
                                color = Dark.W40,
                                fontFamily = Dark.Mono,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            is SearchLine.App -> SearchRow(
                                app = line.app,
                                actions = buildList {
                                    val app = line.app
                                    add(RowAction("Move to a section") { onAskMove(app) })
                                    if (app.kind == AppKind.Shortcut) add(RowAction("Remove shortcut") {
                                        Shortcuts.remove(context, app)
                                        onFavoritesChange(favorites - app.key)
                                        onAppsChanged()
                                    })
                                    if (Apps.canUninstall(context, app)) add(RowAction("Uninstall") { Apps.uninstall(context, app) })
                                },
                            )
                        }
                    }
                    item { Box(Modifier.height(12.dp)) }
                }
                if (query.isBlank() && letters.size > 1) AlphabetStrip(letters = letters, onLetter = ::jumpTo)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(end = 22.dp).fillMaxWidth().height(46.dp).frost().padding(horizontal = 14.dp),
            ) {
                Glyph(Glyphs.Search, 18.dp, Dark.W62)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search apps", color = Dark.W62, fontSize = 15.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { shown.firstOrNull()?.let { opener.open(it) } }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
            }
            BuildLine(seenBuild)
        }
    }
}

/** One app in the list: its tile and its name. Tap opens it; hold opens its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchRow(app: AppEntry, actions: List<RowAction>) {
    val opener = LocalOpener.current
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .combinedClickable(onClick = { opener.open(app) }, onLongClick = { menuOpen = true }),
        ) {
            AppTile(app, 36.dp, corner = 10.dp)
            Text(app.label, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HoldMenu(menuOpen, actions) { menuOpen = false }
    }
}

@Composable
private fun AlphabetStrip(letters: List<Char>, onLetter: (Char) -> Unit) {
    fun letterAt(y: Float, height: Int): Char {
        val i = ((y / height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[i]
    }
    Column(
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxHeight(0.8f)
            .width(22.dp)
            .pointerInput(letters) { detectTapGestures { offset -> onLetter(letterAt(offset.y, size.height)) } }
            .pointerInput(letters) {
                detectVerticalDragGestures { change, _ -> onLetter(letterAt(change.position.y, size.height)) }
            },
    ) {
        letters.forEach { c -> Text(c.toString(), color = Dark.W62, fontFamily = Dark.Mono, fontSize = 9.sp) }
    }
}
