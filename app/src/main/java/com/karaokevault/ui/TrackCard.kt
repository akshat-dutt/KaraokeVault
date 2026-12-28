package com.karaokevault.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.karaokevault.data.KaraokeTrackEntity

@Composable fun TrackCard(t: KaraokeTrackEntity, onPlay: () -> Unit, onFavorite: () -> Unit, onQueue: () -> Unit, onYouTube: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(onClick = onPlay) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(100.dp).aspectRatio(16 / 9f)) {
                AsyncImage(thumb(t.videoId), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                if (t.startSeconds > 0) Text("Skip to %d:%02d".format(t.startSeconds / 60, t.startSeconds % 60),
                    Modifier.align(Alignment.BottomStart).background(Amber).padding(horizontal = 3.dp),
                    color = Color.Black, style = MaterialTheme.typography.labelSmall)
            }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(t.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text(listOf(t.singer, t.movie).filter { it.isNotBlank() }.joinToString(" • "), color = Muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                if (t.notes.isNotBlank()) Text("♪ ${t.notes}", color = Amber, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onFavorite, Modifier.size(40.dp)) {
                Icon(if (t.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = Rose)
            }
            IconButton(onQueue, Modifier.size(40.dp)) { Icon(Icons.Default.Add, "Add to Up next", tint = Amber) }
            Box {
                IconButton({ menu = true }, Modifier.size(40.dp)) { Icon(Icons.Default.MoreVert, "More options") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Open in YouTube") }, { menu = false; onYouTube() })
                    DropdownMenuItem({ Text("Edit") }, { menu = false; onEdit() })
                    DropdownMenuItem({ Text("Delete", color = Rose) }, { menu = false; onDelete() })
                }
            }
        }
    }
}
