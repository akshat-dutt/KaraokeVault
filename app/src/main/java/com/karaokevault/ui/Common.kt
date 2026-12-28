package com.karaokevault.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.karaokevault.data.*

val Amber = Color(0xFFF59E0B)
val Rose = Color(0xFFF43F5E)
val Muted = Color(0xFF9CA3AF)
val PresetTags = listOf("Solo", "Duet", "Retro", "Romantic", "Upbeat", "Classical/Ghazal", "Sufi", "Party", "90s", "2000s", "Modern", "Indie", "Unplugged", "Patriotic")

@Composable fun VaultTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Amber, onPrimary = Color(0xFF0F1117), secondary = Rose, error = Rose,
        background = Color(0xFF0F1117), surface = Color(0xFF181C26), surfaceVariant = Color(0xFF1F2433),
        surfaceContainerLow = Color(0xFF181C26), surfaceContainerHigh = Color(0xFF1F2433),
        surfaceContainerHighest = Color(0xFF1F2433), secondaryContainer = Color(0xFF4A3510),
        outline = Color(0xFF2A3142), onBackground = Color(0xFFF3F4F6), onSurface = Color(0xFFF3F4F6),
        onSurfaceVariant = Muted
    ), content = content
)

fun thumb(id: String) = "https://img.youtube.com/vi/$id/hqdefault.jpg"
fun toast(c: Context, s: String) = Toast.makeText(c, s, Toast.LENGTH_SHORT).show()
fun openYouTube(c: Context, t: KaraokeTrackEntity) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse("${watchUrl(t.videoId)}&t=${t.startSeconds}s"))
    runCatching { c.startActivity(Intent(i).setPackage("com.google.android.youtube")) }
        .recoverCatching { c.startActivity(i) }
        .onFailure { toast(c, "No app can open this link") }
}

/** Shared by the share overlay, Add and Edit. */
@Composable fun TrackForm(existing: KaraokeTrackEntity?, videoId: String, title: String, start: Int, isUpdate: Boolean, saveLabel: String, onSave: (KaraokeTrackEntity) -> Unit) {
    var link by remember { mutableStateOf(videoId) }
    var name by remember { mutableStateOf(existing?.title ?: "") }
    var singer by remember { mutableStateOf(existing?.singer ?: "") }
    var movie by remember { mutableStateOf(existing?.movie ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var seconds by remember { mutableStateOf((if (start > 0) start else existing?.startSeconds ?: 0).toString()) }
    var tags by remember { mutableStateOf(existing?.tags ?: emptyList()) }
    var custom by remember { mutableStateOf("") }
    val id = YouTube.videoId(link)
    LaunchedEffect(title) { if (name.isBlank()) name = title }
    LaunchedEffect(id) { if (name.isBlank() && id != null) YouTube.title(id)?.let { if (name.isBlank()) name = it } }

    @Composable fun field(label: String, value: String, number: Boolean = false, set: (String) -> Unit) =
        OutlinedTextField(value, set, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text))

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isUpdate) Text("Already in your library", color = Amber)
        if (videoId.isEmpty()) field("YouTube link or video ID", link) { link = it }
        if (id != null) {
            AsyncImage(thumb(id), null, Modifier.height(120.dp))
            Text("Video ID $id", color = Muted)
        }
        field("Title (type it if not filled in)", name) { name = it }
        field("Singer", singer) { singer = it }
        field("Movie or album", movie) { movie = it }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (PresetTags + tags).distinct().forEach { tag ->
                FilterChip(tag in tags, { tags = if (tag in tags) tags - tag else tags + tag }, { Text(tag) })
            }
        }
        Row {
            Box(Modifier.weight(1f)) { field("Custom tag", custom) { custom = it } }
            TextButton({ if (custom.isNotBlank()) tags = (tags + custom.trim()).distinct(); custom = "" }) { Text("Add tag") }
        }
        field("Start time (seconds)", seconds, true) { seconds = it.filter(Char::isDigit).take(5) }
        field("Vocal notes", notes) { notes = it }
        Button({
            val base = existing ?: KaraokeTrackEntity(videoId = id!!, title = "")
            onSave(base.copy(videoId = id!!, url = watchUrl(id), title = name.trim(), singer = singer.trim(), movie = movie.trim(),
                tags = tags, notes = notes.trim(), startSeconds = seconds.toIntOrNull() ?: 0))
        }, Modifier.fillMaxWidth(), enabled = id != null && name.isNotBlank()) { Text(saveLabel) }
    }
}
