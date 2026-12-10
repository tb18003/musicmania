/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.EasterEgg

/** Which easter egg, if any, a playing track triggers. Same rules as `easter-eggs.ts` in the web app. */
object EasterEggs {
    fun forArtists(artistNames: List<String>): EasterEgg? = when {
        artistNames.any { it.normalized() == "the smiths" } -> EasterEgg.SMITHS
        else -> null
    }

    private fun String.normalized() = trim().lowercase()
}
