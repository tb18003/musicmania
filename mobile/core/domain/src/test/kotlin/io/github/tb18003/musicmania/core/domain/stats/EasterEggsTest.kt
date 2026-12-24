/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.EasterEgg
import io.github.tb18003.musicmania.core.model.EasterEggTrigger
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Same cases as `easter-eggs.test.ts` in the web app. */
class EasterEggsTest {
    private val band = EasterEgg("band", EasterEggTrigger.Artist("Los Planetas"))
    private val song = EasterEgg("song", EasterEggTrigger.Track("Canción Única", artist = "Los Planetas"))
    private val anyVersion = EasterEgg("anywhere", EasterEggTrigger.Track("Himno"))
    private val catalog = listOf(band, song, anyVersion)

    private fun egg(title: String, vararg artists: String) = EasterEggs.forTrack(title, artists.toList(), catalog)?.id

    @Test
    fun `the smiths trigger the summer nod, whatever the casing or the featured artists`() {
        assertEquals(EasterEggs.SMITHS, EasterEggs.forTrack("There Is a Light", listOf("The Smiths"))?.id)
        assertEquals(EasterEggs.SMITHS, EasterEggs.forTrack("Any", listOf("Morrissey", " the smiths "))?.id)
    }

    @Test
    fun `tanto la queria only triggers with the andy and lucas version`() {
        assertEquals(EasterEggs.TANTO_LA_QUERIA, EasterEggs.forTrack("Tanto la quería", listOf("Andy & Lucas"))?.id)
        assertEquals(EasterEggs.TANTO_LA_QUERIA, EasterEggs.forTrack("Tanto La Queria - Remasterizado", listOf("Andy y Lucas"))?.id)
        assertNull(EasterEggs.forTrack("Tanto la quería", listOf("Otro Artista")))
    }

    @Test
    fun `other artists trigger nothing`() {
        assertNull(EasterEggs.forTrack("Any", listOf("Smiths Tribute Band", "Morrissey")))
        assertNull(EasterEggs.forTrack("Any", emptyList()))
    }

    @Test
    fun `a song trigger wins over its artist's, ignoring accents, case and version suffixes`() {
        assertEquals("song", egg("cancion  unica", "LOS PLANETAS"))
        assertEquals("song", egg("Canción Única - Remastered 2011", "Los Planetas"))
        assertEquals("song", egg("Canción Única (En Directo)", "Los Planetas"))
        assertEquals("band", egg("Otra Canción", "Los Planetas"))
    }

    @Test
    fun `duos match however they write "and"`() {
        val duo = listOf(EasterEgg("duo", EasterEggTrigger.Artist("Andy y Lucas")))
        assertEquals("duo", EasterEggs.forTrack("Any", listOf("Andy & Lucas"), duo)?.id)
        assertEquals("duo", EasterEggs.forTrack("Any", listOf("andy and lucas"), duo)?.id)
        assertNull(EasterEggs.forTrack("Any", listOf("Andy"), duo))
    }

    @Test
    fun `a song trigger with an artist needs that artist, one without matches any`() {
        assertNull(egg("Canción Única", "Otro Grupo"))
        assertEquals("anywhere", egg("Himno [Demo]", "Quien Sea"))
        assertNull(egg("Himnos", "Quien Sea"))
    }
}
