package com.karaokevault.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karaokevault.data.KaraokeTrackEntity
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VaultTheme { MainScreen() } }
    }
}

private val Eras = setOf("Retro", "90s", "2000s", "Modern")
/** Filters of one kind widen the list; different kinds narrow it. */
private fun kind(filter: String) = when (filter) {
    "Favorites" -> 0
    "Solo", "Duet" -> 1
    in Eras -> 2
    else -> 3
}

private val Sorts = listOf("Recently added", "Title A–Z", "Singer A–Z", "Favorites first")

@Composable fun MainScreen(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(emptySet<String>()) }
    var sort by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<KaraokeTrackEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<KaraokeTrackEntity?>(null) }
    var showQueue by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(vm::export) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::import) }

    val shown = remember(tracks, query, filters, sort) {
        val q = query.trim()
        val list = tracks.filter { t ->
            filters.groupBy(::kind).values.all { group -> group.any { if (it == "Favorites") t.isFavorite else it in t.tags } } &&
                (listOf(t.title, t.singer, t.movie, t.notes) + t.tags).any { it.contains(q, ignoreCase = true) }
        }
        when (sort) {
            1 -> list.sortedBy { it.title.lowercase() }
            2 -> list.sortedBy { it.singer.lowercase() }
            3 -> list.sortedByDescending { it.isFavorite }
            else -> list
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("KaraokeVault") }, actions = {
                TextButton({ showQueue = true }) { Text("Up next (${vm.queue.size})") }
                TextButton({ showBackup = true }) { Text("Backup") }
            })
        },
        bottomBar = {
            vm.queue.firstOrNull()?.let { id ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { showQueue = true }) {
                            Text("Next up", color = Amber, style = MaterialTheme.typography.labelMedium)
                            Text(tracks.find { it.videoId == id }?.title ?: id, maxLines = 1)
                        }
                        Button({ vm.playQueued(0) }) { Text("Play") }
                    }
                }
            }
        },
        floatingActionButton = { FloatingActionButton({ adding = true }, containerColor = Amber) { Icon(Icons.Default.Add, "Add track") } }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            vm.playing?.let { t -> Player(t, { vm.playQueued(0) }, { vm.playing = null }) }
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), singleLine = true,
                placeholder = { Text("Search songs, singers, movies, notes") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Default.Close, "Clear search") } })
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(filters.isEmpty(), { filters = emptySet() }, { Text("All") })
                (listOf("Favorites") + PresetTags + tracks.flatMap { it.tags }).distinct().forEach { f ->
                    FilterChip(f in filters, { filters = if (f in filters) filters - f else filters + f }, { Text(f) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${shown.size} songs", Modifier.weight(1f).padding(start = 16.dp), color = Muted)
                TextButton({ sort = (sort + 1) % Sorts.size }) { Text("Sort: ${Sorts[sort]}") }
            }
            if (shown.isEmpty()) Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (tracks.isEmpty()) {
                    Text("Your songbook is empty. Share a video from YouTube, or start with the bundled songs.")
                    Button({ vm.import(null) }) { Text("Load 247-song starter library") }
                } else Text("No songs match. Clear the search or filters.")
            } else LazyColumn(contentPadding = PaddingValues(12.dp, 0.dp, 12.dp, 88.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { t ->
                    TrackCard(t, onPlay = { vm.play(t) }, onFavorite = { vm.save(t.copy(isFavorite = !t.isFavorite)) },
                        onQueue = { vm.updateQueue(vm.queue + t.videoId); toast(context, "Added to Up next") },
                        onYouTube = { openYouTube(context, t) }, onEdit = { editing = t }, onDelete = { deleting = t })
                }
            }
        }
    }

    if (adding || editing != null) {
        val close = { adding = false; editing = null }
        ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            val t = editing
            TrackForm(t, t?.videoId ?: "", "", 0, false, "Save track") { vm.save(it); close() }
        }
    }
    deleting?.let { t ->
        AlertDialog({ deleting = null }, title = { Text("Delete this track?") }, text = { Text(t.title) },
            confirmButton = { TextButton({ vm.delete(t); deleting = null }) { Text("Delete", color = Rose) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } })
    }
    if (showBackup) AlertDialog({ showBackup = false }, title = { Text("Backup and settings") }, text = {
        Column {
            TextButton({ exporter.launch("karaoke-vault-backup-${LocalDate.now()}.json"); showBackup = false }) { Text("Export library") }
            TextButton({ importer.launch(arrayOf("application/json", "text/*", "application/octet-stream")); showBackup = false }) { Text("Import tracks") }
            TextButton({ vm.import(null); showBackup = false }) { Text("Load starter library") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Play inside the app (auto-advances)", Modifier.weight(1f))
                Switch(vm.inApp, vm::useInApp)
            }
        }
    }, confirmButton = { TextButton({ showBackup = false }) { Text("Done") } })

    if (showQueue) ModalBottomSheet({ showQueue = false }) {
        Row(Modifier.padding(horizontal = 16.dp)) {
            Button({ vm.playQueued(0); showQueue = false }, enabled = vm.queue.isNotEmpty()) { Text("Play next") }
            Spacer(Modifier.weight(1f))
            TextButton({ vm.updateQueue(emptyList()) }) { Text("Clear all") }
        }
        if (vm.queue.isEmpty()) Text("Nothing queued. Tap + Queue on a song.", Modifier.padding(16.dp))
        fun move(from: Int, to: Int) {
            if (to in vm.queue.indices) vm.updateQueue(vm.queue.toMutableList().apply { add(to, removeAt(from)) })
        }
        LazyColumn {
            itemsIndexed(vm.queue) { i, id ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tracks.find { it.videoId == id }?.title ?: id,
                        Modifier.weight(1f).clickable { vm.playQueued(i); showQueue = false }.padding(16.dp), maxLines = 2)
                    IconButton({ move(i, i - 1) }) { Icon(Icons.Default.KeyboardArrowUp, "Move up") }
                    IconButton({ move(i, i + 1) }) { Icon(Icons.Default.KeyboardArrowDown, "Move down") }
                    IconButton({ vm.updateQueue(vm.queue.filterIndexed { n, _ -> n != i }) }) { Icon(Icons.Default.Close, "Remove") }
                }
            }
        }
    }
}
