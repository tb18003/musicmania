/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Same cases as `compatibility.test.ts` in the web app. */
class CompatibilityCalculatorTest {
    @Test
    fun identicalTastesScore100() {
        val result = CompatibilityCalculator.compute(listOf("A", "B"), listOf("x"), listOf("a ", "B"), listOf("X"))
        assertEquals(100, result?.score)
        assertEquals(listOf("A", "B"), result?.sharedArtists)
    }

    @Test
    fun nothingInCommonScores0() {
        assertEquals(0, CompatibilityCalculator.compute(listOf("A"), listOf("x"), listOf("B"), listOf("y"))?.score)
    }

    @Test
    fun sharingTopRanksWeighsMoreThanSharingTheTail() {
        // Artists: A (1 vs 1) shared, B (2) and C (2) not -> shared 1, totals 1.5 each -> 0.667.
        // Tracks: x at 2 and 1 -> shared 0.5 over 1.5 -> 0.333. Score 0.7*0.667 + 0.3*0.333 = 0.567.
        val top = CompatibilityCalculator.compute(listOf("A", "B"), listOf("w", "x"), listOf("A", "C"), listOf("x", "z"))
        assertEquals(57, top?.score)
        assertEquals(listOf("A"), top?.sharedArtists)
        // Only the second places shared: 0.5 / 1.5 for artists, no tracks -> 0.7*0.333 = 0.233.
        val tail = CompatibilityCalculator.compute(listOf("A", "B"), listOf("x"), listOf("C", "B"), listOf("y"))
        assertEquals(23, tail?.score)
    }

    @Test
    fun withoutTracksArtistsDecideAlone() {
        assertEquals(67, CompatibilityCalculator.compute(listOf("A", "B"), emptyList(), listOf("A", "C"), emptyList())?.score)
    }

    @Test
    fun nothingToCompareGivesNull() {
        assertNull(CompatibilityCalculator.compute(emptyList(), emptyList(), listOf("A"), emptyList()))
    }

    @Test
    fun sharedArtistsAreCapped() {
        val names = (1..8).map { "Artist $it" }
        assertEquals(5, CompatibilityCalculator.compute(names, emptyList(), names, emptyList())?.sharedArtists?.size)
    }
}
