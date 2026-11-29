package codes.gibber.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Talking to Claude from the launcher: each project can keep the link of its own Claude chat, which
 * you paste in. With no link, it opens Claude Duet, else the Claude app.
 */
object ClaudeChat {
    /** Claude Duet if it's on the phone, else the Claude app, else null. */
    fun app(context: Context): Intent? {
        val pm = context.packageManager
        val all = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        val pick = listOf("Claude Duet", "Claude").firstNotNullOfOrNull { name ->
            all.firstOrNull { it.loadLabel(pm).toString().trim().equals(name, ignoreCase = true) }
        } ?: return null
        return Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(pick.activityInfo.packageName, pick.activityInfo.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** A pasted link as an https address, or "" when it isn't one. */
    fun cleaned(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        val url = if (t.contains("://")) t else "https://$t"
        return if (url.startsWith("https://") && Uri.parse(url).host != null) url else ""
    }

    /** Opens the project's chat link, or the Claude app when it has none or the link won't open. */
    fun open(context: Context, link: String) {
        if (link.isNotBlank()) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // Nothing on the phone opens it; fall back to the app.
            }
        }
        val app = app(context)
        if (app != null) context.startActivity(app)
        else Toast.makeText(context, "Claude isn't on this phone.", Toast.LENGTH_LONG).show()
    }
}

/**
 * A wide Talk button that opens a Claude Duet channel (Settings has one for app-launcher). Hold it to
 * paste the channel's link; with none yet, a tap asks for it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TalkToClaude(prefs: Prefs, channel: String, name: String) {
    val context = LocalContext.current
    var link by remember { mutableStateOf(prefs.chatLink(channel)) }
    var editing by remember { mutableStateOf(false) }
    // No box, as in the design: a small lit circle with a microphone, and the words beside it.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (link.isBlank()) editing = true else ClaudeChat.open(context, link) },
                onLongClick = { editing = true },
            )
            .padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        0f to androidx.compose.ui.graphics.lerp(Dark.Mix, Color.White, 0.4f),
                        0.55f to Dark.Mix,
                        1f to Dark.Blue,
                    )
                ),
        ) { Glyph(Glyphs.Mic, 20.dp, Color.White) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp)) {
            Text("Talk to Claude", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                if (link.isBlank()) "Tap to set the $name channel" else "Opens $name · hold to change",
                color = Dark.W62,
                fontSize = 12.sp,
            )
        }
    }
    if (editing) {
        ChatLinkDialog(name, link, onClose = { editing = false }) {
            prefs.setChatLink(channel, it)
            link = it
        }
    }
}

/** Home's small Talk mic, at the end of the date line: it opens the Everything channel. Hold to paste its link. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TalkMic(prefs: Prefs, channel: String = EVERYTHING_CHANNEL, name: String = "Everything") {
    val context = LocalContext.current
    var link by remember { mutableStateOf(prefs.chatLink(channel)) }
    var editing by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    0f to androidx.compose.ui.graphics.lerp(Dark.Mix, Color.White, 0.4f),
                    0.55f to Dark.Mix,
                    1f to Dark.Blue,
                )
            )
            .combinedClickable(
                onClickLabel = "Talk to Claude in $name",
                onClick = { if (link.isBlank()) editing = true else ClaudeChat.open(context, link) },
                onLongClick = { editing = true },
            ),
    ) { Glyph(Glyphs.Mic, 16.dp, Color.White) }
    if (editing) {
        ChatLinkDialog(name, link, onClose = { editing = false }) {
            prefs.setChatLink(channel, it)
            link = it
        }
    }
}

/** Paste or clear the Claude chat link a project opens. */
@Composable
fun ChatLinkDialog(project: String, current: String, onClose: () -> Unit, onSave: (String) -> Unit) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Claude Duet channel: $project") },
        text = {
            Column {
                Text("Paste the link of the channel this opens. Leave it empty to just open Claude.", fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("https://claude.ai/...", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val url = ClaudeChat.cleaned(draft)
                if (draft.isNotBlank() && url.isEmpty()) {
                    Toast.makeText(context, "That isn't a web link.", Toast.LENGTH_LONG).show()
                } else {
                    onSave(url)
                    onClose()
                }
            }) { Text("Save link") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

/** A small microphone in a lilac circle. */
@Composable
fun MicMark(size: Dp) {
    Canvas(Modifier.size(size).clip(CircleShape).background(Look.Lilac)) {
        val w = this.size.width
        val h = this.size.height
        val ink = Color(0xFF141317)
        val line = w * 0.06f
        drawRoundRect(ink, topLeft = Offset(w * 0.42f, h * 0.24f), size = Size(w * 0.16f, h * 0.3f), cornerRadius = CornerRadius(w * 0.08f))
        drawArc(ink, 0f, 180f, false, topLeft = Offset(w * 0.33f, h * 0.3f), size = Size(w * 0.34f, h * 0.32f), style = Stroke(width = line, cap = StrokeCap.Round))
        drawLine(ink, Offset(w * 0.5f, h * 0.62f), Offset(w * 0.5f, h * 0.74f), strokeWidth = line, cap = StrokeCap.Round)
    }
}

/** The Claude Duet channels the Talk buttons open: Home's mic, and Settings' button for the launcher. */
const val EVERYTHING_CHANNEL = "everything"
const val LAUNCHER_CHANNEL = "app-launcher"
