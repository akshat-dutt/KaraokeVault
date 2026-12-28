package com.karaokevault.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import com.karaokevault.data.KaraokeTrackEntity
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

@Composable fun Player(t: KaraokeTrackEntity, onEnded: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val ended by rememberUpdatedState(onEnded)
    key(t.videoId) {
        AndroidView(
            factory = { c ->
                YouTubePlayerView(c).apply {
                    owner.lifecycle.addObserver(this)
                    addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                        override fun onReady(youTubePlayer: YouTubePlayer) =
                            youTubePlayer.loadVideo(t.videoId, t.startSeconds.toFloat())
                        override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                            if (state == PlayerConstants.PlayerState.ENDED) ended()
                        }
                        override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) =
                            toast(c, "Can't play here. Use Open in YouTube.")
                    })
                }
            },
            modifier = Modifier.fillMaxWidth().aspectRatio(16 / 9f),
            onRelease = { owner.lifecycle.removeObserver(it); it.release() }
        )
    }
    Row {
        TextButton({ openYouTube(context, t) }) { Text("Open in YouTube") }
        Spacer(Modifier.weight(1f))
        TextButton(onEnded) { Text("Next") }
        TextButton(onClose) { Text("Close") }
    }
}
