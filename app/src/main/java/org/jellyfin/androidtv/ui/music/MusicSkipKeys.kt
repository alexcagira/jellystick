package org.jellyfin.androidtv.ui.music

import android.os.SystemClock
import android.view.KeyEvent
import org.jellyfin.androidtv.ui.playback.MediaManager
import org.jellyfin.androidtv.ui.playback.PlaybackControllerContainer
import org.jellyfin.androidtv.ui.playback.modern.ModernPlayerOverlay
import org.jellyfin.playback.core.PlaybackManager
import org.jellyfin.playback.core.model.PlayState
import org.jellyfin.playback.core.queue.queue
import org.jellyfin.playback.jellyfin.queue.baseItem
import org.jellyfin.sdk.model.api.MediaType

/**
 * ⏩ / ⏪ of the remote while a song plays, anywhere in the app: pressed once they go 10 seconds
 * forward or back, pressed twice quickly the next or the previous song (of the queue or album).
 * Now Playing keeps its own keys (one press: the next song). Not in the video player.
 */
class MusicSkipKeys(
	private val mediaManager: MediaManager,
	private val playbackManager: PlaybackManager,
	private val playbackControllerContainer: PlaybackControllerContainer,
) {
	companion object {
		/** Two presses closer than this are a double press */
		const val DOUBLE_PRESS_MS = 450L

		/** Now Playing is on screen: its own ⏪ / ⏩ */
		@Volatile
		@JvmStatic
		var nowPlayingShowing: Boolean = false
	}

	private var lastKeyCode = 0
	private var lastPressTime = 0L

	/** Returns true when the event was used (nothing else gets it) */
	fun handle(event: KeyEvent): Boolean {
		val forward = when (event.keyCode) {
			KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> true
			KeyEvent.KEYCODE_MEDIA_REWIND -> false
			else -> return false
		}
		if (!musicActive()) return false

		if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
			val now = SystemClock.uptimeMillis()
			if (event.keyCode == lastKeyCode && now - lastPressTime <= DOUBLE_PRESS_MS) {
				// Second press: the song itself changes (the 10 s of the first press don't matter)
				lastKeyCode = 0
				if (forward) mediaManager.nextAudioItem() else mediaManager.prevAudioItem()
			} else {
				lastKeyCode = event.keyCode
				lastPressTime = now
				if (forward) mediaManager.fastForward() else mediaManager.rewind()
			}
		}
		return true
	}

	private fun musicActive(): Boolean {
		if (nowPlayingShowing || ModernPlayerOverlay.isShowing) return false
		// A video is open (playing or paused)
		val controller = playbackControllerContainer.playbackController
		if (controller != null && (controller.isPlaying || controller.isPaused)) return false
		if (playbackManager.queue.entry.value?.baseItem?.mediaType != MediaType.AUDIO) return false
		val state = playbackManager.state.playState.value
		return state == PlayState.PLAYING || state == PlayState.PAUSED
	}
}
