/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.top

import org.junit.Test
import kotlin.test.assertEquals

/** Same cases as `cover-mosaic.test.ts` in the web app. */
class CoverMosaicTest {
    @Test
    fun `size follows weight and holes are filled with the next covers`() {
        val mosaic = coverMosaic(listOf(10.0, 6.0, 5.0, 4.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0), count = 6)
        assertEquals(4, mosaic.rows)
        assertEquals(
            listOf(
                MosaicCell(0, 0, 0, 3),
                MosaicCell(1, 3, 0, 2),
                MosaicCell(2, 3, 2, 2),
                MosaicCell(3, 5, 0, 1),
                MosaicCell(4, 5, 1, 1),
                MosaicCell(5, 5, 2, 1),
                MosaicCell(6, 0, 3, 1),
                MosaicCell(7, 1, 3, 1),
                MosaicCell(8, 2, 3, 1),
                MosaicCell(9, 5, 3, 1),
            ),
            mosaic.cells,
        )
    }

    @Test
    fun `two near-equal favourites are both large and empty cells appear when covers run out`() {
        val mosaic = coverMosaic(listOf(10.0, 9.0, 1.0), count = 3)
        assertEquals(4, mosaic.rows)
        assertEquals(listOf(MosaicCell(0, 0, 0, 3), MosaicCell(1, 3, 0, 3), MosaicCell(2, 0, 3, 1)), mosaic.cells.take(3))
        assertEquals(5, mosaic.cells.count { it.tile == null })
    }

    @Test
    fun `no covers, no mosaic`() {
        assertEquals(0, coverMosaic(emptyList(), count = 10).rows)
    }

    @Test
    fun `covers sharing an album add their streams, and rank decides when counts are missing`() {
        val withStreams = weighCovers(
            listOf(
                CoverEntry("A", "img-a", rank = 1, streams = 10),
                CoverEntry("B", "img-b", rank = 2, streams = 8),
                CoverEntry("B", "img-b", rank = 3, streams = 7),
            ),
        )
        assertEquals(listOf("B" to 15.0, "A" to 10.0), withStreams.map { it.title to it.weight })

        val byRank = weighCovers(listOf(CoverEntry("A", "img-a", 1, null), CoverEntry("B", null, 4, null)))
        assertEquals(listOf("A" to 1.0, "B" to 0.5), byRank.map { it.title to it.weight })
    }
}
