package com.karaokevault.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.karaokevault.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = KaraokeDatabase.dao(app)
    private val prefs = app.getSharedPreferences("vault", 0)
    val tracks = dao.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var queue by mutableStateOf(prefs.getString("queue", "")!!.split(",").filter { it.isNotEmpty() })
        private set
    var inApp by mutableStateOf(prefs.getBoolean("inApp", false))
        private set
    var playing by mutableStateOf<KaraokeTrackEntity?>(null)

    fun updateQueue(q: List<String>) { queue = q; prefs.edit().putString("queue", q.joinToString(",")).apply() }
    fun useInApp(on: Boolean) { inApp = on; playing = null; prefs.edit().putBoolean("inApp", on).apply() }
    fun play(t: KaraokeTrackEntity) { if (inApp) playing = t else openYouTube(getApplication(), t) }
    fun playQueued(index: Int) {
        val id = queue.getOrNull(index) ?: run { playing = null; return }
        updateQueue(queue.filterIndexed { i, _ -> i != index })
        tracks.value.find { it.videoId == id }?.let(::play)
    }
    fun save(t: KaraokeTrackEntity) = viewModelScope.launch {
        // A new entry for a video that already exists keeps its identity and favorite.
        val old = dao.find(t.videoId)
        dao.save(if (t.id == 0L && old != null) t.copy(id = old.id, createdAt = old.createdAt, isFavorite = old.isFavorite) else t)
    }
    fun delete(t: KaraokeTrackEntity) = viewModelScope.launch { dao.delete(t); updateQueue(queue - t.videoId) }

    fun export(uri: Uri) = io("Export failed") {
        val all = dao.all()
        getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(JsonBackup.export(all).toByteArray()) }
        "Exported ${all.size} tracks"
    }
    /** null loads the bundled starter pack. */
    fun import(uri: Uri?) = io("Import failed: not a valid track file") {
        val app = getApplication<Application>()
        val stream = if (uri == null) app.assets.open("karaoke-starter-pack.json") else app.contentResolver.openInputStream(uri)!!
        val items = JsonBackup.parse(stream.bufferedReader().use { it.readText() })
        val added = dao.insertAll(items).count { it != -1L }
        "Imported $added new tracks (${items.size - added} duplicates skipped)"
    }
    private fun io(error: String, work: suspend () -> String) = viewModelScope.launch {
        val message = withContext(Dispatchers.IO) { runCatching { work() }.getOrDefault(error) }
        toast(getApplication(), message)
    }
}
