/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.Compatibility

/**
 * Taste compatibility between two people from their ranked top lists. Each item weighs 1/rank, so
 * sharing your number ones counts more than sharing your tenth places; a list's similarity is the
 * weight both lists share (the lower of the two) over their average total weight (identical lists
 * give 1). Artists count for 70 %, tracks for 30 %. Same rules as `compatibility.ts` in the web app.
 */
object CompatibilityCalculator {
    private const val ARTIST_SHARE = 0.7
    private const val TRACK_SHARE = 0.3
    private const val PERCENT = 100
    const val MAX_SHARED_ARTISTS = 5

    /** Null when either side has no artists (nothing to compare). */
    fun compute(myArtists: List<String>, myTracks: List<String>, theirArtists: List<String>, theirTracks: List<String>): Compatibility? {
        if (myArtists.isEmpty() || theirArtists.isEmpty()) return null
        val artists = similarity(myArtists, theirArtists)
        val tracks = if (myTracks.isEmpty() || theirTracks.isEmpty()) artists else similarity(myTracks, theirTracks)
        val theirKeys = theirArtists.map(::key).toSet()
        return Compatibility(
            score = Math.round((ARTIST_SHARE * artists + TRACK_SHARE * tracks) * PERCENT).toInt().coerceIn(0, PERCENT),
            sharedArtists = myArtists.distinctBy(::key).filter { key(it) in theirKeys }.take(MAX_SHARED_ARTISTS),
        )
    }

    private fun similarity(mine: List<String>, theirs: List<String>): Double {
        val myWeights = weights(mine)
        val theirWeights = weights(theirs)
        val shared = myWeights.entries.sumOf { (name, weight) -> minOf(weight, theirWeights[name] ?: 0.0) }
        return shared / ((myWeights.values.sum() + theirWeights.values.sum()) / 2)
    }

    /** name key -> 1/rank of its first appearance. */
    private fun weights(names: List<String>): Map<String, Double> = buildMap {
        names.forEachIndexed { index, name -> putIfAbsent(key(name), 1.0 / (index + 1)) }
    }

    private fun key(name: String) = name.trim().lowercase()
}
