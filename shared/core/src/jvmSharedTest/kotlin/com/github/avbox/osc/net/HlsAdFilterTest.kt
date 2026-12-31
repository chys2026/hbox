package com.github.avbox.osc.net

import org.junit.Assert.assertEquals
import org.junit.Test

class HlsAdFilterTest {
    private val vod = """
        #EXTM3U
        #EXT-X-TARGETDURATION:5
        #EXTINF:5,
        first.ts
        #EXT-X-CUE-OUT:5
        #EXTINF:5,
        ad.ts
        #EXT-X-CUE-IN
        #EXTINF:5,
        last.ts
        #EXT-X-ENDLIST
    """.trimIndent()

    @Test
    fun skipsMarkedBreakAndAddsDiscontinuity() {
        val expected = vod.replace("#EXT-X-CUE-OUT:5\n#EXTINF:5,\nad.ts\n#EXT-X-CUE-IN", "#EXT-X-DISCONTINUITY")
        assertEquals("$expected\n", HlsAdFilter.filter(vod))
    }

    @Test
    fun leavesUnsupportedOrIncompletePlaylistsUntouched() {
        listOf(
            vod.substringBeforeLast("#EXT-X-ENDLIST"),
            vod.replace("#EXT-X-CUE-IN\n", ""),
            vod.replace("#EXT-X-CUE-OUT:5", "#EXT-X-KEY:METHOD=AES-128,URI=\"key\"\n#EXT-X-CUE-OUT:5"),
            "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=123\nvideo.m3u8\n",
        ).forEach { assertEquals(it, HlsAdFilter.filter(it)) }
    }
}
