package org.jellyfin.playback.media3.session

import android.app.PendingIntent
import androidx.annotation.DrawableRes

data class MediaSessionOptions(
	val channelId: String,
	val notificationId: Int,
	@DrawableRes val iconSmall: Int,
	val openIntent: PendingIntent,
	/**
	 * ⏩ / ⏪ that reach the session (the media keys of a remote come here when the app doesn't take
	 * them): true to go to the next / previous entry instead of seeking, e.g. on a second quick press.
	 */
	val skipInsteadOfSeek: (forward: Boolean) -> Boolean = { false },
)
