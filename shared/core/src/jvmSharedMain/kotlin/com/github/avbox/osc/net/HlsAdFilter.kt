package com.github.avbox.osc.net

object HlsAdFilter {
    fun filter(playlist: String): String {
        val lines = playlist.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        if (lines.firstOrNull() != "#EXTM3U" || lines.lastOrNull() != "#EXT-X-ENDLIST") return playlist
        val output = mutableListOf<String>()
        var inAd = false
        var duration: String? = null
        var needsDiscontinuity = false
        var kept = 0
        var removed = 0
        for (line in lines) {
            when {
                line == "#EXT-X-CUE-OUT" || line.startsWith("#EXT-X-CUE-OUT:") -> {
                    if (inAd || duration != null) return playlist
                    inAd = true
                }
                line == "#EXT-X-CUE-IN" -> {
                    if (!inAd || duration != null) return playlist
                    inAd = false
                }
                line.startsWith("#EXTINF:") -> {
                    if (duration != null) return playlist
                    duration = line
                }
                !line.startsWith('#') -> {
                    val tag = duration ?: return playlist
                    if (inAd) {
                        removed++
                        needsDiscontinuity = kept > 0
                    } else {
                        if (needsDiscontinuity && output.lastOrNull() != "#EXT-X-DISCONTINUITY") {
                            output.add("#EXT-X-DISCONTINUITY")
                        }
                        needsDiscontinuity = false
                        output.add(tag)
                        output.add(line)
                        kept++
                    }
                    duration = null
                }
                line == "#EXT-X-DISCONTINUITY" -> {
                    if (duration != null) return playlist
                    if (!inAd) output.add(line)
                }
                line == "#EXTM3U" || line == "#EXT-X-ENDLIST" || line == "#EXT-X-INDEPENDENT-SEGMENTS" ||
                    line.startsWith("#EXT-X-TARGETDURATION:") || line.startsWith("#EXT-X-VERSION:") ||
                    line.startsWith("#EXT-X-MEDIA-SEQUENCE:") || line.startsWith("#EXT-X-PLAYLIST-TYPE:") -> {
                    if (inAd || duration != null) return playlist
                    output.add(line)
                }
                else -> return playlist
            }
        }
        return if (!inAd && duration == null && kept > 0 && removed > 0) {
            output.joinToString("\n", postfix = "\n")
        } else playlist
    }
}
