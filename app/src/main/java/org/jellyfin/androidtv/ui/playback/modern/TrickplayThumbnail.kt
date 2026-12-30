package org.jellyfin.androidtv.ui.playback.modern

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.client.extensions.trickplayApi
import org.jellyfin.sdk.api.client.extensions.userLibraryApi
import org.jellyfin.sdk.api.client.util.AuthorizationHeaderBuilder
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.ChapterInfo
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.TrickplayInfoDto
import org.jellyfin.sdk.model.serializer.toUUIDOrNull
import org.koin.compose.koinInject
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

private val thumbnailShape = RoundedCornerShape(6.dp)

private typealias TrickplayInfo = Map<String, Map<String, TrickplayInfoDto>>

/** The trickplay information of [item]: the item of the player can come without it (asked once) */
@Composable
private fun rememberTrickplayInfo(item: BaseItemDto?): TrickplayInfo? {
	val api = koinInject<ApiClient>()
	val trickplay by produceState(item?.trickplay?.takeIf { it.isNotEmpty() } ?: item?.id?.let(TrickplayInfoCache::get), item?.id) {
		if (item == null || value != null) return@produceState
		value = trickplayInfo(api, item)
	}
	return trickplay
}

private suspend fun trickplayInfo(api: ApiClient, item: BaseItemDto): TrickplayInfo? =
	item.trickplay?.takeIf { it.isNotEmpty() }
		?: TrickplayInfoCache.get(item.id)
		?: runCatching { api.userLibraryApi.getItem(item.id).content.trickplay }
			.onFailure { if (it is CancellationException) throw it }
			.getOrNull()
			?.also { TrickplayInfoCache.put(item.id, it) }

/**
 * Preview image of [positionMs] from the server trickplay tiles. Draws an empty frame when the
 * item has no trickplay images.
 */
@Composable
internal fun TrickplayThumbnail(
	item: BaseItemDto?,
	mediaSourceId: String?,
	positionMs: Long,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val api = koinInject<ApiClient>()
	val imageLoader = koinInject<ImageLoader>()

	val tiles = TrickplayTiles.of(rememberTrickplayInfo(item), mediaSourceId)
	val info = tiles?.info
	val tileSize = tiles?.tileSize
	val thumbnail = tiles?.thumbnail(positionMs)
	val tileUrl = if (item != null && tiles != null && thumbnail != null) tiles.url(api, item.id, thumbnail) else null

	val tile by produceState<ImageBitmap?>(initialValue = null, tileUrl) {
		if (tileUrl == null) {
			value = null
			return@produceState
		}

		val result = imageLoader.execute(trickplayTileRequest(context, api, tileUrl))
		if (result is SuccessResult) value = result.image.toBitmap().asImageBitmap()
	}

	Box(
		modifier = modifier
			.clip(thumbnailShape)
			.background(Color.Black.copy(alpha = 0.6f))
			.drawBehind {
				val image = tile ?: return@drawBehind
				if (info == null || tileSize == null || thumbnail == null) return@drawBehind

				val offset = thumbnail % tileSize
				val x = (offset % info.tileWidth) * info.width
				val y = (offset / info.tileWidth) * info.height
				if (x + info.width > image.width || y + info.height > image.height) return@drawBehind

				drawImage(
					image = image,
					srcOffset = IntOffset(x, y),
					srcSize = IntSize(info.width, info.height),
					dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
				)
			}
			.border(1.5.dp, Color.White.copy(alpha = 0.85f), thumbnailShape),
	)
}

/**
 * The frame of a scene (under the seek bar) from the trickplay images: only that thumbnail is
 * decoded, not its whole tile. Nothing is drawn while it loads or when there are no images.
 */
@Composable
internal fun SceneFrame(
	item: BaseItemDto?,
	mediaSourceId: String?,
	positionMs: Long,
	modifier: Modifier = Modifier,
) {
	val context = LocalContext.current
	val api = koinInject<ApiClient>()
	val imageLoader = koinInject<ImageLoader>()

	val tiles = TrickplayTiles.of(rememberTrickplayInfo(item), mediaSourceId)
	val thumbnail = tiles?.thumbnail(positionMs)
	val url = if (item != null && tiles != null && thumbnail != null) tiles.url(api, item.id, thumbnail) else null

	val cached = remember(url, thumbnail) {
		if (url != null && thumbnail != null) TrickplayFrames.cached(url, thumbnail)?.asImageBitmap() else null
	}
	val frame by produceState(cached, url, thumbnail) {
		if (value != null || url == null || tiles == null || thumbnail == null) return@produceState
		value = TrickplayFrames.load(context, api, imageLoader, url, tiles, thumbnail)?.asImageBitmap()
	}

	frame?.let { image ->
		Image(
			bitmap = image,
			contentDescription = null,
			contentScale = ContentScale.Crop,
			modifier = modifier,
		)
	}
}

/**
 * The trickplay images of one version of the file: the one being played, otherwise another one
 * (the server may have made them only for one, e.g. not for the 4K Dolby Vision one). The smallest.
 */
internal class TrickplayTiles private constructor(val sourceId: String, val info: TrickplayInfoDto) {
	/** Thumbnails in one tile (an image with a grid of them) */
	val tileSize = info.tileWidth * info.tileHeight

	fun thumbnail(positionMs: Long): Int? {
		if (info.interval <= 0) return null
		val thumbnail = (positionMs.coerceAtLeast(0) / info.interval).toInt()
		// Not past the last one (the end of the video)
		return if (info.thumbnailCount > 0) thumbnail.coerceAtMost(info.thumbnailCount - 1) else thumbnail
	}

	fun url(api: ApiClient, itemId: UUID, thumbnail: Int): String = api.trickplayApi.getTrickplayTileImageUrl(
		itemId = itemId,
		width = info.width,
		index = thumbnail / tileSize,
		mediaSourceId = sourceId.toUUIDOrNull(),
	)

	/** Where [thumbnail] is in its tile */
	fun rect(thumbnail: Int): Rect {
		val offset = thumbnail % tileSize
		val x = (offset % info.tileWidth) * info.width
		val y = (offset / info.tileWidth) * info.height
		return Rect(x, y, x + info.width, y + info.height)
	}

	companion object {
		fun of(trickplay: TrickplayInfo?, mediaSourceId: String?): TrickplayTiles? {
			val sources = trickplay.orEmpty().filterValues { it.isNotEmpty() }
			val playedSource = mediaSourceId?.toUUIDOrNull()
			val sourceId = sources.keys.firstOrNull { it == mediaSourceId || (playedSource != null && it.toUUIDOrNull() == playedSource) }
				?: sources.keys.firstOrNull()
				?: return null
			val info = sources[sourceId]?.values?.minByOrNull { it.width } ?: return null
			if (info.width <= 0 || info.height <= 0 || info.tileWidth <= 0 || info.tileHeight <= 0) return null
			return TrickplayTiles(sourceId, info)
		}
	}
}

/** The same request for showing and for downloading ahead: the second one finds the tile on disk */
private fun trickplayTileRequest(
	context: Context,
	api: ApiClient,
	url: String,
	downloadOnly: Boolean = false,
): ImageRequest = ImageRequest.Builder(context)
	.data(url)
	.apply {
		// Downloading ahead: kept on disk, decoded tiny and not kept in memory (a whole tile is big)
		if (downloadOnly) size(Size(64, 64)).memoryCachePolicy(CachePolicy.DISABLED)
		else size(Size.ORIGINAL)
	}
	.allowHardware(false)
	.httpHeaders(
		NetworkHeaders.Builder().apply {
			set(
				key = "Authorization",
				value = AuthorizationHeaderBuilder.buildHeader(
					api.clientInfo.name,
					api.clientInfo.version,
					api.deviceInfo.id,
					api.deviceInfo.name,
					api.accessToken,
				),
			)
		}.build()
	)
	.build()

/**
 * Single thumbnails cut out of the trickplay tiles. A tile of 10×10 thumbnails is 3200×1800 (23 MB
 * once decoded) and a film has several: the scenes only keep their own small pictures.
 */
private object TrickplayFrames {
	private const val MAX_BYTES = 16 * 1024 * 1024

	private val frames = object : LruCache<String, Bitmap>(MAX_BYTES) {
		override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
	}

	/** One download per tile at a time (the scenes of one tile ask together) */
	private val downloads = ConcurrentHashMap<String, Mutex>()

	private fun key(url: String, thumbnail: Int) = "$url#$thumbnail"

	fun cached(url: String, thumbnail: Int): Bitmap? = frames.get(key(url, thumbnail))

	suspend fun load(
		context: Context,
		api: ApiClient,
		imageLoader: ImageLoader,
		url: String,
		tiles: TrickplayTiles,
		thumbnail: Int,
	): Bitmap? = withContext(Dispatchers.IO) {
		cached(url, thumbnail)?.let { return@withContext it }
		val rect = tiles.rect(thumbnail)

		val frame = try {
			downloads.getOrPut(url) { Mutex() }.withLock {
				fromDisk(imageLoader, url, rect) ?: run {
					// Not downloaded yet
					imageLoader.execute(trickplayTileRequest(context, api, url, downloadOnly = true))
					fromDisk(imageLoader, url, rect)
				}
			} ?: fromWholeTile(context, api, imageLoader, url, rect)
		} catch (err: CancellationException) {
			throw err
		} catch (err: Exception) {
			Timber.w(err, "Could not load the frame of a scene")
			null
		}

		frame?.also { frames.put(key(url, thumbnail), it) }
	}

	/** Decodes only [rect] of the tile saved on disk */
	private fun fromDisk(imageLoader: ImageLoader, url: String, rect: Rect): Bitmap? {
		val snapshot = imageLoader.diskCache?.openSnapshot(url) ?: return null
		try {
			val path = snapshot.data.toFile().path
			val decoder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) BitmapRegionDecoder.newInstance(path)
			else @Suppress("DEPRECATION") BitmapRegionDecoder.newInstance(path, false)
			decoder ?: return null
			try {
				if (rect.right > decoder.width || rect.bottom > decoder.height) return null
				return decoder.decodeRegion(rect, BitmapFactory.Options())
			} finally {
				decoder.recycle()
			}
		} finally {
			snapshot.close()
		}
	}

	/** Without a disk cache: the whole tile once, only the thumbnail kept */
	private suspend fun fromWholeTile(context: Context, api: ApiClient, imageLoader: ImageLoader, url: String, rect: Rect): Bitmap? {
		val request = trickplayTileRequest(context, api, url).newBuilder()
			.memoryCachePolicy(CachePolicy.DISABLED)
			.build()
		val result = imageLoader.execute(request) as? SuccessResult ?: return null
		val tile = result.image.toBitmap()
		if (rect.right > tile.width || rect.bottom > tile.height) return null
		return Bitmap.createBitmap(tile, rect.left, rect.top, rect.width(), rect.height())
	}
}

/**
 * Loads ahead the images of the scenes of [item] (when the playback starts): the server images of
 * the scenes and the trickplay frames of their positions, so the scenes under the seek bar show at
 * once.
 */
internal suspend fun prefetchSceneImages(
	context: Context,
	api: ApiClient,
	imageLoader: ImageLoader,
	item: BaseItemDto,
	mediaSourceId: String?,
) {
	val chapters = item.chapters.orEmpty()
	if (chapters.isEmpty()) return

	// Scene images made by the server (when it extracts them)
	chapters.forEachIndexed { index, chapter ->
		val tag = chapter.imageTag ?: return@forEachIndexed
		imageLoader.enqueue(ImageRequest.Builder(context).data(chapterImageUrl(api, item.id, index, tag)).build())
	}

	// Trickplay frames of the scenes (most videos have trickplay images, not scene images)
	val tiles = TrickplayTiles.of(trickplayInfo(api, item), mediaSourceId) ?: return
	chapters.indices.forEach { index ->
		val thumbnail = tiles.thumbnail(sceneThumbnailMs(chapters, index)) ?: return@forEach
		TrickplayFrames.load(context, api, imageLoader, tiles.url(api, item.id, thumbnail), tiles, thumbnail)
	}
}

/** Image of a scene made by the server */
internal fun chapterImageUrl(api: ApiClient, itemId: UUID, index: Int, tag: String): String = api.imageApi.getItemImageUrl(
	itemId = itemId,
	imageType = ImageType.CHAPTER,
	imageIndex = index,
	tag = tag,
	maxWidth = 320,
)

/**
 * Moment shown for a scene: a few seconds after it starts (its first frame is often black), before
 * the next one.
 */
internal fun sceneThumbnailMs(chapters: List<ChapterInfo>, index: Int): Long {
	val start = chapters[index].startPositionTicks / 10_000L
	val next = chapters.getOrNull(index + 1)?.startPositionTicks?.div(10_000L)
	val offset = if (next != null && next > start) minOf(SCENE_OFFSET_MS, (next - start) / 2) else SCENE_OFFSET_MS
	return start + offset
}

private const val SCENE_OFFSET_MS = 4_000L

/** Trickplay information asked to the server, by item (a few items per playback session) */
private object TrickplayInfoCache {
	private const val MAX_ITEMS = 20
	private val items = LinkedHashMap<UUID, TrickplayInfo>()

	@Synchronized
	fun get(id: UUID) = items[id]

	@Synchronized
	fun put(id: UUID, value: TrickplayInfo) {
		items[id] = value
		while (items.size > MAX_ITEMS) items.remove(items.keys.first())
	}
}
