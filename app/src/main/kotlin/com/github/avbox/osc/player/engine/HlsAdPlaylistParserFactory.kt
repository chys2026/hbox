package com.github.avbox.osc.player.engine

import androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParser
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParserFactory
import androidx.media3.exoplayer.upstream.ParsingLoadable
import com.github.avbox.osc.data.settings.PlaybackSettingsStore
import com.github.avbox.osc.net.HlsAdFilter

internal class HlsAdPlaylistParserFactory : HlsPlaylistParserFactory {
    private val adblockEnabled = PlaybackSettingsStore.current.hlsAdFilterEnabled

    override fun createPlaylistParser(): ParsingLoadable.Parser<HlsPlaylist> =
        wrap(ParsingLoadable.Parser { uri, stream ->
            HlsPlaylistParser().parse(uri, stream)
        })

    override fun createPlaylistParser(
        multivariantPlaylist: HlsMultivariantPlaylist,
        previousMediaPlaylist: HlsMediaPlaylist?,
    ): ParsingLoadable.Parser<HlsPlaylist> =
        wrap(ParsingLoadable.Parser { uri, stream ->
            HlsPlaylistParser(
                multivariantPlaylist, previousMediaPlaylist,
            ).parse(uri, stream)
        })

    private fun wrap(parser: ParsingLoadable.Parser<HlsPlaylist>): ParsingLoadable.Parser<HlsPlaylist> =
        ParsingLoadable.Parser { uri, stream ->
            if (!adblockEnabled) {
                parser.parse(uri, stream)
            } else {
                val bytes = stream.use { it.readBytes() }
                val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
                val filtered = HlsAdFilter.filter(text)
                val input = if (filtered == text) bytes else filtered.toByteArray(Charsets.UTF_8)
                parser.parse(uri, input.inputStream())
            }
        }
}
