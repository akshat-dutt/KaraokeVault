package com.karaokevault.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.karaokevault.data.KaraokeTrackEntity

@Composable fun TrackCard(t: KaraokeTrackEntity, onPlay: () -> Unit, onFavorite: () -> Unit, onQueue: () -> Unit, onYouTube: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val scrim = Color.Black.copy(alpha = .55f)
    Card {
        Box(Modifier.fillMaxWidth().aspectRatio(16 / 9f).clickable(onClick = onPlay)) {
            AsyncImage(thumb(t.videoId), t.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Icon(Icons.Default.PlayArrow, "Play", Modifier.align(Alignment.Center).size(56.dp).background(scrim), tint = Color.White)
            IconButton(onFavorite, Modifier.align(Alignment.TopEnd).padding(6.dp).background(scrim)) {
                Icon(if (t.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = Rose)
            }
            if (t.startSeconds > 0) Text("Skip to %d:%02d".format(t.startSeconds / 60, t.startSeconds % 60),
                Modifier.align(Alignment.BottomStart).padding(8.dp).background(Amber).padding(6.dp, 2.dp), color = Color.Black)
        }
        Column(Modifier.padding(12.dp)) {
            Text(t.title, maxLines = 2, style = MaterialTheme.typography.titleMedium)
            Text(listOf(t.singer, t.movie).filter { it.isNotBlank() }.joinToString(" • "), color = Muted)
            if (t.notes.isNotBlank()) Text("♪ ${t.notes}", color = Amber, maxLines = 2)
            Text(t.tags.joinToString("   "), color = Muted, style = MaterialTheme.typography.labelMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onQueue) { Text("+ Queue") }
                TextButton(onYouTube) { Text("Open in YouTube") }
                Spacer(Modifier.weight(1f))
                IconButton(onEdit) { Icon(Icons.Default.Edit, "Edit") }
                IconButton(onDelete) { Icon(Icons.Default.Delete, "Delete", tint = Rose) }
            }
        }
    }
}
