package com.karaokevault.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.karaokevault.data.*
import kotlinx.coroutines.launch

class QuickSaveOverlayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
            .removePrefix("Watch \"").removeSuffix("\" on YouTube")
        val id = YouTube.videoId(text) ?: YouTube.videoId(subject)
        if (id == null) { toast(this, "No YouTube video link found"); finish(); return }
        val dao = KaraokeDatabase.dao(this)
        setContent {
            VaultTheme {
                val lookup by produceState<Pair<Boolean, KaraokeTrackEntity?>>(false to null) { value = true to dao.find(id) }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .5f)).clickable { finish() }.statusBarsPadding(), Alignment.BottomCenter) {
                    if (lookup.first) Surface(Modifier.fillMaxWidth().fillMaxHeight(.85f).clickable(enabled = false) {}) {
                        Box(Modifier.navigationBarsPadding().imePadding()) {
                            val old = lookup.second
                            TrackForm(old, id, subject, YouTube.startSeconds(text), old != null,
                                if (old != null) "Update track and return" else "Save and return to YouTube") {
                                lifecycleScope.launch { dao.save(it); toast(applicationContext, "Saved to KaraokeVault"); finish() }
                            }
                        }
                    }
                }
            }
        }
    }
}
