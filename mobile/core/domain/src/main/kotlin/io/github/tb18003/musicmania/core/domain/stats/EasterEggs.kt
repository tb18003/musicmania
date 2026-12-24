/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.EasterEgg
import io.github.tb18003.musicmania.core.model.EasterEggTrigger
import java.text.Normalizer
import java.util.Locale

/**
 * The easter egg catalog and which entry, if any, a playing track triggers.
 * Same catalog and rules as `easter-eggs.ts` in the web app (same test cases).
 *
 * To add one: an entry here (and in the web catalog) plus its content in the UI, keyed by [EasterEgg.id].
 */
object EasterEggs {
    /** The Smiths: Tom and Summer bond over them in *(500) Days of Summer*. */
    const val SMITHS = "smiths"

    /** *Tanto la quería*, only the Andy & Lucas version: a friend once sang it on a loop, nonstop. */
    const val TANTO_LA_QUERIA = "tanto_la_queria"

    val catalog: List<EasterEgg> = listOf(
        EasterEgg(SMITHS, EasterEggTrigger.Artist("The Smiths")),
        EasterEgg(TANTO_LA_QUERIA, EasterEggTrigger.Track("Tanto la quería", artist = "Andy & Lucas")),
    )

    /**
     * The easter egg of a playing track. A song trigger is more specific than an artist one, so it wins;
     * otherwise the first match in [catalog] order.
     */
    fun forTrack(title: String, artistNames: List<String>, catalog: List<EasterEgg> = this.catalog): EasterEgg? {
        val song = baseTitle(title)
        val artists = artistNames.map(::normalized).toSet()
        fun matches(trigger: EasterEggTrigger): Boolean = when (trigger) {
            is EasterEggTrigger.Artist -> normalized(trigger.name) in artists
            is EasterEggTrigger.Track -> baseTitle(trigger.title) == song &&
                (trigger.artist?.let { normalized(it) in artists } ?: true)
        }
        return catalog.firstOrNull { it.trigger is EasterEggTrigger.Track && matches(it.trigger) }
            ?: catalog.firstOrNull { it.trigger is EasterEggTrigger.Artist && matches(it.trigger) }
    }

    /**
     * Lower case, without accents, with single spaces and one way of saying "and":
     * "  Tanto  la QUERÍA " → "tanto la queria", "Andy y Lucas" → "andy & lucas".
     */
    internal fun normalized(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase(Locale.ROOT)
        .replace(SPACES, " ")
        .trim()
        .replace(AND, " & ")

    /** A title without version suffixes: "Song - Remastered 2011", "Song (Live)" and "Song [Demo]" → "song". */
    internal fun baseTitle(title: String): String =
        normalized(title.substringBefore(VERSION_SEPARATOR).replace(BRACKETS, " ")).ifEmpty { normalized(title) }

    private val DIACRITICS = Regex("\\p{M}+")
    private val SPACES = Regex("\\s+")
    private val AND = Regex(" (and|y|&) ")
    private val BRACKETS = Regex("""[(\[][^)\]]*[)\]]""")
    private const val VERSION_SEPARATOR = " - "
}
