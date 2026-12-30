package org.jellyfin.androidtv.ui.music.modern

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.ui.home.modern.ModernMenuDialog
import org.jellyfin.androidtv.ui.home.modern.ModernMenuOption
import org.jellyfin.sdk.model.api.BaseItemDto
import java.util.UUID

/** What a card of the music pages can do when OK is held on it */
internal class MusicCardActions(
	val play: (BaseItemDto) -> Unit,
	val shuffle: (BaseItemDto) -> Unit,
	val radio: (BaseItemDto) -> Unit,
	val addToQueue: (BaseItemDto) -> Unit,
	val isFavorite: (BaseItemDto) -> Boolean,
	val toggleFavorite: (BaseItemDto) -> Unit,
	val open: (UUID) -> Unit,
)

/** Cards with a menu (hold OK): albums, songs and playlists. The others open as before */
internal val MusicCard.hasMenu: Boolean
	get() = item != null && (kind == MusicCardKind.ALBUM || kind == MusicCardKind.TRACK || kind == MusicCardKind.PLAYLIST)

/**
 * Hold OK on an album: Play, Shuffle, Radio, Go to artist, Add to queue. On a song: Play, Add to
 * queue, Add to / Remove from favourites, Go to album, Go to artist. On a playlist: Play, Shuffle,
 * Radio, Add to queue. Nothing here depends on the shared queue.
 */
@Composable
internal fun MusicCardMenu(
	visible: Boolean,
	/** The card of the menu (kept while it fades out) */
	card: MusicCard?,
	actions: MusicCardActions,
	onDismissRequest: () -> Unit,
) {
	val item = card?.item
	ModernMenuDialog(
		visible = visible,
		title = card?.title.orEmpty(),
		subtitle = card?.subtitle?.takeIf { it.isNotBlank() },
		options = buildList {
			if (item == null) return@buildList
			val artistId = item.albumArtists?.firstOrNull()?.id ?: item.artistItems?.firstOrNull()?.id
			when (card.kind) {
				MusicCardKind.ALBUM -> {
					add(ModernMenuOption(stringResource(R.string.lbl_play), R.drawable.ic_play) { actions.play(item) })
					add(ModernMenuOption(stringResource(R.string.browse_shuffle), R.drawable.ic_shuffle) { actions.shuffle(item) })
					add(ModernMenuOption(stringResource(R.string.modern_music_radio), R.drawable.ic_radio) { actions.radio(item) })
					if (artistId != null) add(ModernMenuOption(stringResource(R.string.music_go_to_artist), R.drawable.ic_artist) { actions.open(artistId) })
					add(ModernMenuOption(stringResource(R.string.music_add_to_queue), R.drawable.ic_add) { actions.addToQueue(item) })
				}

				MusicCardKind.TRACK -> {
					add(ModernMenuOption(stringResource(R.string.lbl_play), R.drawable.ic_play) { actions.play(item) })
					add(ModernMenuOption(stringResource(R.string.music_add_to_queue), R.drawable.ic_add) { actions.addToQueue(item) })
					val favorite = actions.isFavorite(item)
					add(
						ModernMenuOption(
							stringResource(if (favorite) R.string.music_remove_favorite else R.string.music_add_favorite),
							if (favorite) R.drawable.ic_heart_red else R.drawable.ic_heart,
						) { actions.toggleFavorite(item) }
					)
					item.albumId?.let { albumId -> add(ModernMenuOption(stringResource(R.string.music_go_to_album), R.drawable.ic_album) { actions.open(albumId) }) }
					if (artistId != null) add(ModernMenuOption(stringResource(R.string.music_go_to_artist), R.drawable.ic_artist) { actions.open(artistId) })
				}

				MusicCardKind.PLAYLIST -> {
					add(ModernMenuOption(stringResource(R.string.lbl_play), R.drawable.ic_play) { actions.play(item) })
					add(ModernMenuOption(stringResource(R.string.browse_shuffle), R.drawable.ic_shuffle) { actions.shuffle(item) })
					add(ModernMenuOption(stringResource(R.string.modern_music_radio), R.drawable.ic_radio) { actions.radio(item) })
					add(ModernMenuOption(stringResource(R.string.music_add_to_queue), R.drawable.ic_add) { actions.addToQueue(item) })
				}

				else -> Unit
			}
		},
		onDismissRequest = onDismissRequest,
	)
}
