/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.model

import java.time.Instant
import java.time.LocalDate

/** A run of streams with no pause longer than 30 minutes between them. */
data class ListeningSession(
    val start: Instant,
    val end: Instant,
    val streams: Int,
) {
    val durationMs: Long get() = end.toEpochMilli() - start.toEpochMilli()
}

data class SessionStats(
    val count: Int,
    val averageMs: Long,
    val longest: ListeningSession?,
    /** Local hour (0-23) most sessions start at; null without sessions. */
    val typicalStartHour: Int?,
) {
    companion object {
        val EMPTY = SessionStats(count = 0, averageMs = 0, longest = null, typicalStartHour = null)
    }
}

/** A track played over and over: its most streams inside any 7 consecutive days. */
data class Obsession(
    val trackName: String,
    val artistName: String,
    val imageUrl: String?,
    val streams: Int,
    /** Local date of the first stream of that busiest week. */
    val weekStart: LocalDate,
)

/** An artist you came back to after a long time without playing them. */
data class Rediscovery(
    val artistName: String,
    val imageUrl: String?,
    val daysAway: Int,
    val returnedOn: LocalDate,
)

/** Listening stories of a period, computed in one pass over the history. */
data class ListeningStories(
    val sessions: SessionStats,
    val obsessions: List<Obsession>,
    val rediscoveries: List<Rediscovery>,
) {
    companion object {
        val EMPTY = ListeningStories(SessionStats.EMPTY, emptyList(), emptyList())
    }
}

/** "A year ago you were listening to…": the top track around this date, some years back. */
data class OnThisDay(
    val yearsAgo: Int,
    val track: TrackPlayCount,
)

/** What makes an easter egg appear. Names are compared ignoring case, accents and extra spaces. */
sealed interface EasterEggTrigger {
    /** Any track by this artist, as main or featured artist. */
    data class Artist(val name: String) : EasterEggTrigger

    /**
     * This song; with [artist], only by that artist. Version suffixes of the playing title, such as
     * " - Remastered 2011" or " (Live)", are ignored.
     */
    data class Track(
        val title: String,
        val artist: String? = null,
    ) : EasterEggTrigger
}

/**
 * A playful nod shown while a particular song or artist is playing. The catalog only says when it
 * appears; what it shows (emoji, text, picture or GIF) is looked up by [id] in the UI.
 */
data class EasterEgg(
    val id: String,
    val trigger: EasterEggTrigger,
)
