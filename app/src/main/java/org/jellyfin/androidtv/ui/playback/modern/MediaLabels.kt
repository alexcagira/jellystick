package org.jellyfin.androidtv.ui.playback.modern

import org.jellyfin.sdk.model.api.AudioSpatialFormat
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.VideoRangeType
import java.util.Locale

/**
 * Short names of the tracks, like Plex: "4K DoVi/HDR10+ HEVC Main 10", "English EAC3 5.1 + Atmos",
 * "English SRT". For the capsules under the title and the audio and subtitle menus.
 */
internal object MediaLabels {
	fun video(stream: MediaStream): String = listOfNotNull(
		resolution(stream.width, stream.height),
		range(stream.videoRangeType),
		videoCodec(stream.codec),
		stream.profile?.trim()?.takeIf { it.isNotEmpty() && !it.equals(stream.codec, ignoreCase = true) && it.length <= 12 },
	).joinToString(" ")

	/** "English EAC3 5.1 + Atmos" */
	fun audio(stream: MediaStream, locale: Locale): String = listOfNotNull(
		language(stream.language, locale),
		audioFormat(stream),
	).joinToString(" ").ifEmpty { stream.displayTitle.orEmpty() }

	/** "EAC3 5.1 + Atmos" */
	fun audioFormat(stream: MediaStream): String? = listOfNotNull(
		audioCodec(stream.codec, stream.profile),
		stream.channels?.let(::channels),
		spatial(stream),
	).joinToString(" ").ifEmpty { null }

	/** "English SRT" */
	fun subtitle(stream: MediaStream, locale: Locale): String = listOfNotNull(
		language(stream.language, locale),
		subtitleCodec(stream.codec),
	).joinToString(" ").ifEmpty { stream.displayTitle.orEmpty() }

	/** Menu: "English (EAC3 5.1 + Atmos)", the title of the track (commentary...) underneath */
	fun audioOption(stream: MediaStream, locale: Locale): Pair<String, String?> {
		val name = language(stream.language, locale) ?: stream.title?.takeIf { it.isNotBlank() } ?: stream.displayTitle ?: "#${stream.index}"
		val format = audioFormat(stream)
		val detail = stream.title?.trim()?.takeIf { it.isNotEmpty() && it != name && !it.equals(stream.language, ignoreCase = true) }
		return (if (format != null) "$name ($format)" else name) to detail
	}

	/** Menu: "English (SRT)", then "CC · Forced · External" and its title */
	fun subtitleOption(stream: MediaStream, locale: Locale, forced: String, external: String): Pair<String, String?> {
		val name = language(stream.language, locale) ?: stream.title?.takeIf { it.isNotBlank() } ?: stream.displayTitle ?: "#${stream.index}"
		val codec = subtitleCodec(stream.codec)
		val detail = listOfNotNull(
			stream.title?.trim()?.takeIf { it.isNotEmpty() && it != name && !it.equals(stream.language, ignoreCase = true) },
			if (stream.isHearingImpaired) "CC" else null,
			if (stream.isForced) forced else null,
			if (stream.isExternal) external else null,
		).joinToString(" · ").ifEmpty { null }
		return (if (codec != null) "$name ($codec)" else name) to detail
	}

	fun language(code: String?, locale: Locale): String? {
		val tag = code?.trim()?.takeIf { it.isNotEmpty() && !it.equals("und", ignoreCase = true) } ?: return null
		val name = Locale.forLanguageTag(tag).getDisplayLanguage(locale)
		return name.takeIf { it.isNotBlank() && !it.equals(tag, ignoreCase = true) }
			?.replaceFirstChar { it.titlecase(locale) }
			?: tag.uppercase(Locale.ROOT)
	}

	private fun resolution(width: Int?, height: Int?): String? {
		val w = width ?: 0
		val h = height ?: 0
		return when {
			w <= 0 && h <= 0 -> null
			// By the width too: 3840×1600 films are 4K
			w >= 3200 || h >= 2000 -> "4K"
			w >= 2400 || h >= 1400 -> "1440p"
			w >= 1800 || h >= 1000 -> "1080p"
			w >= 1200 || h >= 700 -> "720p"
			h >= 560 -> "576p"
			h >= 470 -> "480p"
			else -> "SD"
		}
	}

	private fun range(type: VideoRangeType?): String? = when (type) {
		null, VideoRangeType.SDR, VideoRangeType.UNKNOWN -> null
		VideoRangeType.HDR10 -> "HDR10"
		VideoRangeType.HDR10_PLUS -> "HDR10+"
		VideoRangeType.HLG -> "HLG"
		VideoRangeType.DOVI_WITH_HDR10 -> "DoVi/HDR10"
		VideoRangeType.DOVI_WITH_HDR10_PLUS, VideoRangeType.DOVI_WITH_ELHDR10_PLUS -> "DoVi/HDR10+"
		VideoRangeType.DOVI_WITH_HLG -> "DoVi/HLG"
		VideoRangeType.DOVI_WITH_SDR -> "DoVi/SDR"
		else -> if (type.serialName.startsWith("DOVI", ignoreCase = true)) "DoVi" else type.serialName
	}

	private fun videoCodec(codec: String?): String? = when (val lower = codec?.lowercase(Locale.ROOT)?.trim()) {
		null, "" -> null
		"h264", "avc", "avc1" -> "H.264"
		"hevc", "h265", "hvc1", "hev1", "dvh1", "dvhe" -> "HEVC"
		"av1", "av01" -> "AV1"
		"vp9" -> "VP9"
		"vp8" -> "VP8"
		"mpeg2video" -> "MPEG-2"
		"mpeg4" -> "MPEG-4"
		"vc1" -> "VC-1"
		else -> lower.uppercase(Locale.ROOT)
	}

	private fun audioCodec(codec: String?, profile: String?): String? {
		val p = profile.orEmpty()
		return when (val lower = codec?.lowercase(Locale.ROOT)?.trim()) {
			null, "" -> null
			"eac3" -> "EAC3"
			"ac3" -> "AC3"
			"truehd" -> "TrueHD"
			"dts" -> when {
				p.contains("MA", ignoreCase = true) -> "DTS-HD MA"
				p.contains("HRA", ignoreCase = true) || p.contains("HD", ignoreCase = true) -> "DTS-HD"
				else -> "DTS"
			}
			"aac" -> "AAC"
			"flac" -> "FLAC"
			"opus" -> "Opus"
			"mp3" -> "MP3"
			"vorbis" -> "Vorbis"
			"pcm_s16le", "pcm_s24le", "pcm_s32le", "pcm" -> "PCM"
			else -> lower.uppercase(Locale.ROOT)
		}
	}

	private fun channels(count: Int): String = when (count) {
		1 -> "Mono"
		2 -> "Stereo"
		3 -> "2.1"
		6 -> "5.1"
		7 -> "6.1"
		8 -> "7.1"
		else -> "${count}ch"
	}

	private fun spatial(stream: MediaStream): String? = when {
		stream.audioSpatialFormat == AudioSpatialFormat.DOLBY_ATMOS -> "+ Atmos"
		stream.audioSpatialFormat == AudioSpatialFormat.DTSX -> "+ DTS:X"
		stream.profile?.contains("Atmos", ignoreCase = true) == true -> "+ Atmos"
		else -> null
	}

	private fun subtitleCodec(codec: String?): String? = when (val lower = codec?.lowercase(Locale.ROOT)?.trim()) {
		null, "" -> null
		"subrip", "srt" -> "SRT"
		"ass", "ssa" -> lower.uppercase(Locale.ROOT)
		"pgssub", "pgs", "hdmv_pgs_subtitle" -> "PGS"
		"dvdsub", "dvd_subtitle", "vobsub" -> "VobSub"
		"webvtt", "vtt" -> "VTT"
		"mov_text", "tx3g" -> "TX3G"
		"dvbsub", "dvb_subtitle" -> "DVB"
		else -> lower.uppercase(Locale.ROOT)
	}
}
