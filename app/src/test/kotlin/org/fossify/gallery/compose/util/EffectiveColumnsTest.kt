package org.fossify.gallery.compose.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectiveColumnsTest {

    @Test
    fun `phone portrait preserves base column count without subtracting rail`() {
        assertEquals(360f, effectiveContentWidthDp(360f), 0.01f)
        assertEquals(3, computeEffectiveColumnCount(base = 3, windowWidthDp = 360f))
        assertEquals(
            2,
            computeEffectiveColumnCount(
                base = 2,
                windowWidthDp = 360f,
                maxColumns = DEFAULT_ALBUM_MAX_COLUMNS,
                minTileWidthDp = DEFAULT_ALBUM_MIN_TILE_DP,
            ),
        )
    }

    @Test
    fun `legion y700 portrait accounts for navigation rail and maintains comfortable tile widths`() {
        // Lenovo Legion Y700 (2023): 1600px portrait at ~2.125 density (~753dp) or 2.0 density (800dp)
        val contentWidth753 = effectiveContentWidthDp(753f)
        assertEquals(673f, contentWidth753, 0.01f)

        val mediaCols = computeEffectiveColumnCount(base = 3, windowWidthDp = 753f)
        assertEquals(6, mediaCols)
        assertTrue(contentWidth753 / mediaCols >= DEFAULT_MEDIA_MIN_TILE_DP)

        val albumCols = computeEffectiveColumnCount(
            base = 2,
            windowWidthDp = 753f,
            maxColumns = DEFAULT_ALBUM_MAX_COLUMNS,
            minTileWidthDp = DEFAULT_ALBUM_MIN_TILE_DP,
        )
        assertEquals(4, albumCols)
        assertTrue(contentWidth753 / albumCols >= DEFAULT_ALBUM_MIN_TILE_DP)
    }

    @Test
    fun `legion y700 landscape caps media and album grids cleanly without tiny tiles`() {
        // Lenovo Legion Y700 (2023): 2560px landscape at ~2.125 density (~1205dp) or 2.0 density (1280dp)
        val contentWidth1205 = effectiveContentWidthDp(1205f)
        assertEquals(1125f, contentWidth1205, 0.01f)

        val mediaCols = computeEffectiveColumnCount(base = 3, windowWidthDp = 1205f)
        assertEquals(DEFAULT_MEDIA_MAX_COLUMNS, mediaCols)
        assertTrue(contentWidth1205 / mediaCols >= DEFAULT_MEDIA_MIN_TILE_DP)

        val albumCols = computeEffectiveColumnCount(
            base = 2,
            windowWidthDp = 1205f,
            maxColumns = DEFAULT_ALBUM_MAX_COLUMNS,
            minTileWidthDp = DEFAULT_ALBUM_MIN_TILE_DP,
        )
        assertEquals(DEFAULT_ALBUM_MAX_COLUMNS, albumCols)
        assertTrue(contentWidth1205 / albumCols >= DEFAULT_ALBUM_MIN_TILE_DP)
    }

    @Test
    fun `high user preference is never reduced below base`() {
        assertEquals(6, computeEffectiveColumnCount(base = 6, windowWidthDp = 360f))
        assertEquals(6, computeEffectiveColumnCount(base = 6, windowWidthDp = 753f))
    }
}
