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
import timber.log.Timber

/**
 * ⏩ / ⏪ of the remote while a song plays, anywhere in the app: pressed once they go 10 seconds
 * forward or back, pressed twice quickly the next or the previous song (of the queue or album).
 * Now Playing keeps its own keys (one press: the next song). Not in the video player.
 *
 * The keys come to the app ([handle]) or, on some devices (Fire TV), straight to the media session
 * of the music ([skipInsteadOfSeek]): both count the presses the same way.
 */
class MusicSkipKeys(
	private val mediaManager: MediaManager,
	private val playbackManager: PlaybackManager,
	private val playbackControllerContainer: PlaybackControllerContainer,
) {
	companion object {
		/** Two presses closer than this are a double press (a remote over Bluetooth needs some room) */
		const val DOUBLE_PRESS_MS = 800L

		/** Now Playing is on screen: its own ⏪ / ⏩ */
		@Volatile
		@JvmStatic
		var nowPlayingShowing: Boolean = false
	}

	private var lastForward: Boolean? = null
	private var lastPressTime = 0L

	/** A press of ⏩ ([forward]) or ⏪ at [time]: true when it is the second one of a double press */
	@Synchronized
	private fun secondPress(forward: Boolean, time: Long): Boolean {
		val second = lastForward == forward && time - lastPressTime in 0..DOUBLE_PRESS_MS
		lastForward = if (second) null else forward
		lastPressTime = time
		if (second) Timber.i("Double %s: %s song", if (forward) "⏩" else "⏪", if (forward) "next" else "previous")
		return second
	}

	/**
	 * ⏩ / ⏪ that reached the media session (the app didn't get the key): true when it is the
	 * second quick press of a song, the session then changes the song instead of seeking.
	 */
	fun skipInsteadOfSeek(forward: Boolean): Boolean {
		if (!songPlaying()) return false
		return secondPress(forward, SystemClock.uptimeMillis())
	}

	/** Returns true when the event was used (nothing else gets it) */
	fun handle(event: KeyEvent): Boolean {
		val forward = when (event.keyCode) {
			KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> true
			KeyEvent.KEYCODE_MEDIA_REWIND -> false
			else -> return false
		}
		if (!musicActive()) return false

		if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
			// When the key went down (not when it got here: the app can be busy)
			val pressTime = event.downTime.takeIf { it > 0 } ?: SystemClock.uptimeMillis()
			// Second press: the song itself changes (the 10 s of the first press don't matter)
			if (secondPress(forward, pressTime)) {
				if (forward) mediaManager.nextAudioItem() else mediaManager.prevAudioItem()
			} else {
				if (forward) mediaManager.fastForward() else mediaManager.rewind()
			}
		}
		return true
	}

	private fun musicActive(): Boolean {
		if (nowPlayingShowing || ModernPlayerOverlay.isShowing) return false
		// The video player is open (its controller has a screen until the playback ends)
		if (playbackControllerContainer.playbackController?.fragment != null) return false
		return songPlaying()
	}

	/** A song is the current entry of the queue, playing or not (loading, paused...) */
	private fun songPlaying(): Boolean {
		if (playbackManager.queue.entry.value?.baseItem?.mediaType != MediaType.AUDIO) return false
		return playbackManager.state.playState.value != PlayState.ERROR
	}
}
