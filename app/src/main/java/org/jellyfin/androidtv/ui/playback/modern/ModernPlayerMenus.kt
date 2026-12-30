package org.jellyfin.androidtv.ui.playback.modern

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import org.jellyfin.androidtv.R
import org.jellyfin.androidtv.ui.base.Icon
import org.jellyfin.androidtv.ui.base.Text
import org.jellyfin.androidtv.ui.home.modern.ModernHomeColors
import org.jellyfin.androidtv.ui.home.modern.awaitFrames
import org.jellyfin.androidtv.ui.home.modern.tryRequestFocus
import org.jellyfin.sdk.api.client.ApiClient
import org.koin.compose.koinInject
import java.util.Locale

private const val TICKS_PER_MS = 10_000L

private val menuShape = RoundedCornerShape(22.dp)
private val rowShape = RoundedCornerShape(18.dp)
private val MenuBackground = Color(0xEB1E1F22)
private val MenuWidth = 340.dp

/**
 * The menus of the buttons: small panels just above the button that opened them, in the corner,
 * so the video stays in view (like Plex). Only one is open at a time. ↑/↓ move, OK chooses, Back
 * (or ↓ on the last option) closes and goes back to the button.
 */
@Composable
internal fun PlayerMenus(
	overlay: ModernPlayerOverlay,
	menu: PlayerMenu?,
	/** The button that opened it, in the coordinates of the screen */
	anchor: Rect?,
	onDismissRequest: () -> Unit,
) {
	if (menu == null) return
	val noneLabel = stringResource(R.string.modern_player_subtitles_off)
	// Options are read when the menu opens (the tracks can change with the item)
	val options = remember(menu, overlay.state.item) {
		when (menu) {
			PlayerMenu.AUDIO -> overlay.audioOptions()
			PlayerMenu.SUBTITLES -> overlay.subtitleOptions(noneLabel)
			PlayerMenu.QUALITY -> overlay.qualityOptions()
			PlayerMenu.SPEED -> overlay.speedOptions()
			PlayerMenu.PLAYBACK_MODE -> overlay.playbackModeOptions()
			PlayerMenu.ANIME4K -> overlay.anime4kOptions()
			PlayerMenu.SUBTITLE_OFFSET -> emptyList()
		}
	}

	// The audio and subtitle lists speak for themselves; the others say what they are (and how it plays)
	val title = when (menu) {
		PlayerMenu.AUDIO, PlayerMenu.SUBTITLES -> null
		PlayerMenu.QUALITY -> stringResource(R.string.modern_player_quality)
		PlayerMenu.SPEED -> stringResource(R.string.modern_player_speed)
		PlayerMenu.SUBTITLE_OFFSET -> stringResource(R.string.modern_player_subtitle_offset)
		PlayerMenu.PLAYBACK_MODE -> stringResource(R.string.modern_player_playback_mode) + " · " +
			stringResource(R.string.modern_player_playback_mode_now, overlay.playMethodLabel())
		PlayerMenu.ANIME4K -> remember(menu, options) { overlay.anime4kTitle() }
	}

	Box(
		modifier = Modifier
			.anchoredAbove(anchor, gap = 12.dp, margin = 24.dp)
			.width(MenuWidth)
			.background(MenuBackground, menuShape)
			.border(1.dp, Color.White.copy(alpha = 0.08f), menuShape)
			.padding(8.dp),
	) {
		if (menu == PlayerMenu.SUBTITLE_OFFSET) {
			SubtitleOffsetPanel(title = title.orEmpty(), overlay = overlay, onDismissRequest = onDismissRequest)
		} else {
			OptionsPanel(menu = menu, title = title, options = options, onDismissRequest = onDismissRequest)
		}
	}
}

/**
 * Placed with its right edge on the right of [anchor] and its bottom just above it, inside the
 * screen; as tall as the room above the button allows (it scrolls past that).
 */
private fun Modifier.anchoredAbove(anchor: Rect?, gap: Dp, margin: Dp): Modifier = layout { measurable, constraints ->
	val gapPx = gap.roundToPx()
	val marginPx = margin.roundToPx()
	val width = constraints.maxWidth
	val height = constraints.maxHeight
	val bottom = ((anchor?.top ?: (height - marginPx * 4).toFloat()).toInt() - gapPx).coerceAtLeast(marginPx * 2)
	val placeable = measurable.measure(
		Constraints(maxWidth = (width - marginPx * 2).coerceAtLeast(0), maxHeight = (bottom - marginPx * 3).coerceAtLeast(0))
	)
	layout(width, height) {
		val right = (anchor?.right ?: (width - marginPx).toFloat()).toInt() + gapPx
		val x = (right - placeable.width).coerceIn(marginPx, (width - marginPx - placeable.width).coerceAtLeast(marginPx))
		val y = (bottom - placeable.height).coerceAtLeast(marginPx)
		placeable.place(x, y)
	}
}

@Composable
private fun MenuTitle(text: String) {
	Text(
		text = text,
		color = ModernHomeColors.TextSecondary,
		fontSize = 12.sp,
		fontWeight = FontWeight.SemiBold,
		maxLines = 2,
		overflow = TextOverflow.Ellipsis,
		modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
	)
}

/**
 * List of options with the current one checked and focused.
 */
@Composable
private fun OptionsPanel(
	menu: PlayerMenu,
	title: String?,
	options: List<PlayerOption>,
	onDismissRequest: () -> Unit,
) {
	val selectedFocusRequester = remember { FocusRequester() }
	var focusedIndex by remember(menu) { mutableIntStateOf(-1) }
	val selectedIndex = options.indexOfFirst { it.selected }.coerceAtLeast(0)

	LaunchedEffect(menu, options) {
		awaitFrames(2)
		selectedFocusRequester.tryRequestFocus()
	}

	Column(
		modifier = Modifier
			.fillMaxWidth()
			.onPreviewKeyEvent { event ->
				when (event.key) {
					// The menu keeps the remote: nothing to the sides
					Key.DirectionLeft, Key.DirectionRight -> true
					Key.DirectionUp -> focusedIndex <= 0
					// ↓ on the last option: back to the button
					Key.DirectionDown -> if (focusedIndex >= options.lastIndex) {
						if (event.type == KeyEventType.KeyDown) onDismissRequest()
						true
					} else false
					else -> false
				}
			},
	) {
		if (title != null) MenuTitle(title)
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(2.dp),
		) {
			options.forEachIndexed { index, option ->
				OptionRow(
					option = option,
					onClick = {
						option.onSelect()
						onDismissRequest()
					},
					modifier = Modifier
						.onFocusChanged { if (it.isFocused) focusedIndex = index }
						.then(if (index == selectedIndex) Modifier.focusRequester(selectedFocusRequester) else Modifier),
				)
			}
		}
	}
}

@Composable
private fun OptionRow(
	option: PlayerOption,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val interactionSource = remember { MutableInteractionSource() }
	val focused by interactionSource.collectIsFocusedAsState()
	val contentColor = if (focused) Color(0xFF16171A) else ModernHomeColors.TextPrimary

	Row(
		modifier = modifier
			.fillMaxWidth()
			.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
			.background(if (focused) Color(0xFFEDEEF0) else Color.Transparent, rowShape)
			.padding(horizontal = 14.dp, vertical = 9.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = option.label,
				color = contentColor,
				fontSize = 15.sp,
				fontWeight = if (option.selected) FontWeight.SemiBold else FontWeight.Medium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			option.detail?.let { detail ->
				Text(
					text = detail,
					color = if (focused) Color(0xFF55585E) else ModernHomeColors.TextSecondary,
					fontSize = 11.sp,
					fontWeight = FontWeight.Medium,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
		if (option.selected) {
			Spacer(Modifier.width(10.dp))
			Icon(
				imageVector = ImageVector.vectorResource(R.drawable.ic_check),
				contentDescription = null,
				tint = if (focused) Color(0xFF16171A) else ModernHomeColors.Accent,
				modifier = Modifier.size(16.dp),
			)
		}
	}
}

/**
 * Move the subtitles earlier or later when they are out of sync: ←/→ between the steps, OK applies
 * (the panel stays open to try again).
 */
@Composable
private fun SubtitleOffsetPanel(
	title: String,
	overlay: ModernPlayerOverlay,
	onDismissRequest: () -> Unit,
) {
	val offsetMs = overlay.state.subtitleOffsetMs
	val resetFocusRequester = remember { FocusRequester() }
	var focusedIndex by remember { mutableIntStateOf(2) }
	val steps = listOf(
		"−0.5" to { overlay.changeSubtitleOffset(-500) },
		"−0.1" to { overlay.changeSubtitleOffset(-100) },
		stringResource(R.string.modern_player_reset) to { overlay.setSubtitleOffset(0) },
		"+0.1" to { overlay.changeSubtitleOffset(100) },
		"+0.5" to { overlay.changeSubtitleOffset(500) },
	)

	LaunchedEffect(Unit) {
		awaitFrames(2)
		resetFocusRequester.tryRequestFocus()
	}

	Column(
		modifier = Modifier
			.fillMaxWidth()
			.onPreviewKeyEvent { event ->
				when (event.key) {
					Key.DirectionLeft -> focusedIndex <= 0
					Key.DirectionRight -> focusedIndex >= steps.lastIndex
					Key.DirectionUp -> true
					Key.DirectionDown -> {
						if (event.type == KeyEventType.KeyDown) onDismissRequest()
						true
					}
					else -> false
				}
			},
	) {
		MenuTitle(title)
		Text(
			text = String.format(Locale.getDefault(), "%+.2f s", offsetMs / 1000f),
			color = if (offsetMs == 0L) ModernHomeColors.TextPrimary else ModernHomeColors.Accent,
			fontSize = 24.sp,
			fontWeight = FontWeight.Bold,
			modifier = Modifier.align(Alignment.CenterHorizontally),
		)
		Text(
			text = stringResource(R.string.modern_player_subtitle_offset_hint),
			color = ModernHomeColors.TextSecondary,
			fontSize = 11.sp,
			maxLines = 2,
			modifier = Modifier
				.align(Alignment.CenterHorizontally)
				.padding(horizontal = 12.dp, vertical = 4.dp),
		)
		Spacer(Modifier.height(6.dp))
		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(4.dp),
		) {
			steps.forEachIndexed { index, (label, action) ->
				val interactionSource = remember { MutableInteractionSource() }
				val focused by interactionSource.collectIsFocusedAsState()
				Box(
					modifier = Modifier
						.weight(if (index == 2) 1.4f else 1f)
						.onFocusChanged { if (it.isFocused) focusedIndex = index }
						.then(if (index == 2) Modifier.focusRequester(resetFocusRequester) else Modifier)
						.clickable(interactionSource = interactionSource, indication = null, onClick = action)
						.background(if (focused) Color(0xFFEDEEF0) else Color.White.copy(alpha = 0.07f), rowShape)
						.padding(vertical = 9.dp),
					contentAlignment = Alignment.Center,
				) {
					Text(
						text = label,
						color = if (focused) Color(0xFF16171A) else ModernHomeColors.TextPrimary,
						fontSize = 13.sp,
						fontWeight = FontWeight.SemiBold,
						maxLines = 1,
					)
				}
			}
		}
	}
}

/**
 * The scenes under the seek bar, opened with ↓ from it: small images to jump through the video
 * while it keeps playing. OK jumps to the scene, ↑ goes back to the bar.
 */
@Composable
internal fun ChaptersRow(
	overlay: ModernPlayerOverlay,
	open: Boolean,
) {
	val item = overlay.state.item
	val chapters = item?.chapters.orEmpty()
	if (chapters.isEmpty() || overlay.state.live) return

	val api = koinInject<ApiClient>()
	val imageLoader = koinInject<ImageLoader>()
	val positionMs = overlay.state.positionMs
	val currentIndex = chapters.indexOfLast { it.startPositionTicks / TICKS_PER_MS <= positionMs }.coerceAtLeast(0)
	val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0))
	val currentFocusRequester = remember { FocusRequester() }

	LaunchedEffect(open) {
		if (!open) return@LaunchedEffect
		listState.scrollToItem((currentIndex - 1).coerceAtLeast(0))
		awaitFrames(2)
		currentFocusRequester.tryRequestFocus()
	}

	Column(modifier = Modifier.fillMaxWidth()) {
		// Closed: just its name, as a hint that ↓ shows them
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier.padding(start = 76.dp, top = 4.dp),
		) {
			Text(
				text = stringResource(R.string.modern_player_chapters),
				color = if (open) ModernHomeColors.TextPrimary else ModernHomeColors.TextSecondary,
				fontSize = if (open) 14.sp else 11.sp,
				fontWeight = FontWeight.SemiBold,
			)
			if (!open) {
				Spacer(Modifier.width(4.dp))
				Icon(
					imageVector = ImageVector.vectorResource(R.drawable.ic_chevron_down),
					contentDescription = null,
					tint = ModernHomeColors.TextSecondary,
					modifier = Modifier.size(12.dp),
				)
			}
		}

		AnimatedVisibility(
			visible = open,
			enter = fadeIn() + expandVertically(),
			exit = fadeOut() + shrinkVertically(),
		) {
			LazyRow(
				state = listState,
				contentPadding = PaddingValues(start = 76.dp, end = 76.dp, top = 8.dp, bottom = 2.dp),
				horizontalArrangement = Arrangement.spacedBy(10.dp),
			) {
				itemsIndexed(chapters) { index, chapter ->
					val interactionSource = remember { MutableInteractionSource() }
					val focused by interactionSource.collectIsFocusedAsState()
					val playing = index == currentIndex
					// The image of the scene made by the server, when it makes them (it's off by
					// default), on top of the frame of the trickplay images (most videos have them)
					val imageUrl = remember(item?.id, index, chapter.imageTag) {
						val itemId = item?.id
						val tag = chapter.imageTag
						if (itemId == null || tag == null) null else chapterImageUrl(api, itemId, index, tag)
					}
					val frameMs = remember(chapters, index) { sceneThumbnailMs(chapters, index) }

					Column(
						modifier = Modifier
							.width(150.dp)
							.then(if (playing) Modifier.focusRequester(currentFocusRequester) else Modifier)
							.clickable(interactionSource = interactionSource, indication = null) {
								overlay.seekTo(chapter.startPositionTicks / TICKS_PER_MS)
							},
					) {
						Box(
							modifier = Modifier
								.fillMaxWidth()
								.height(84.dp)
								.clip(RoundedCornerShape(8.dp))
								.background(ModernHomeColors.CardSurface)
								.border(
									width = if (focused) 2.5.dp else 0.dp,
									color = if (focused) Color.White else Color.Transparent,
									shape = RoundedCornerShape(8.dp),
								),
						) {
							SceneFrame(
								item = item,
								mediaSourceId = overlay.state.mediaSourceId,
								positionMs = frameMs,
								modifier = Modifier.fillMaxSize(),
							)
							if (imageUrl != null) {
								AsyncImage(
									model = imageUrl,
									contentDescription = null,
									imageLoader = imageLoader,
									contentScale = ContentScale.Crop,
									modifier = Modifier.fillMaxSize(),
								)
							}
							Text(
								text = formatTime(chapter.startPositionTicks / TICKS_PER_MS),
								color = Color.White,
								fontSize = 10.sp,
								fontWeight = FontWeight.Bold,
								modifier = Modifier
									.align(Alignment.BottomEnd)
									.padding(5.dp)
									.background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
									.padding(horizontal = 4.dp, vertical = 1.dp),
							)
						}
						Spacer(Modifier.height(4.dp))
						Text(
							text = chapter.name?.takeIf { it.isNotBlank() } ?: "${index + 1}",
							color = if (playing) ModernHomeColors.Accent else ModernHomeColors.TextPrimary,
							fontSize = 11.sp,
							fontWeight = FontWeight.SemiBold,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
						)
					}
				}
			}
		}
	}
}
