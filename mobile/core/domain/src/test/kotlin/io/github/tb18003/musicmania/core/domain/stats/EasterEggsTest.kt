/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.EasterEgg
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EasterEggsTest {
    @Test
    fun `the smiths trigger the summer nod, whatever the casing or the featured artists`() {
        assertEquals(EasterEgg.SMITHS, EasterEggs.forArtists(listOf("The Smiths")))
        assertEquals(EasterEgg.SMITHS, EasterEggs.forArtists(listOf("Morrissey", " the smiths ")))
    }

    @Test
    fun `other artists trigger nothing`() {
        assertNull(EasterEggs.forArtists(listOf("Smiths Tribute Band", "Morrissey")))
        assertNull(EasterEggs.forArtists(emptyList()))
    }
}
