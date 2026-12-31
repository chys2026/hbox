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
    fun detectsAdDirectoriesWithoutCueTags() {
        val input = vod.replace("#EXT-X-CUE-OUT:5\n", "").replace("#EXT-X-CUE-IN\n", "")
        val expected = input.replace("#EXTINF:5,\nad.ts", "#EXT-X-DISCONTINUITY") + "\n"
        for (uri in listOf("/ads/part.ts", "../midroll/part.ts", "https://example.test/ADS/part.ts?token=1")) {
            assertEquals(expected, HlsAdFilter.filter(input.replace("ad.ts", uri)))
        }
    }

    @Test
    fun ignoresAdLikeNamesAndKeepsAllAdPlaylistsUnchanged() {
        val input = vod.replace("#EXT-X-CUE-OUT:5\n", "").replace("#EXT-X-CUE-IN\n", "")
        for (uri in listOf("/downloads/part.ts", "/video/ads.ts", "part.ts?next=/ads/a.ts", "https://ads.example.test/video/a.ts")) {
            val playlist = input.replace("ad.ts", uri)
            assertEquals(playlist, HlsAdFilter.filter(playlist))
        }
        val allAds = input.replace("first.ts", "/ads/first.ts").replace("ad.ts", "/ads/ad.ts").replace("last.ts", "/ads/last.ts")
        assertEquals(allAds, HlsAdFilter.filter(allAds))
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
