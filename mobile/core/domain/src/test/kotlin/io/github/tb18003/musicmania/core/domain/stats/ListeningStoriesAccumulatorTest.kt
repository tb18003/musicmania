/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.DateRange
import io.github.tb18003.musicmania.core.model.ListeningStories
import io.github.tb18003.musicmania.core.model.PlayEvent
import io.github.tb18003.musicmania.core.model.PlaySource
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Same cases as `stories.test.ts` in the web app. */
class ListeningStoriesAccumulatorTest {
    private val t0 = Instant.parse("2026-01-01T00:00:00Z")

    private fun at(days: Long, time: String = "12:00:00"): Instant =
        t0.plus(Duration.ofDays(days)).plus(Duration.between(LocalTime.MIDNIGHT, LocalTime.parse(time)))

    private fun play(track: String, artist: String, playedAt: Instant, ms: Long = 200_000) = PlayEvent(
        trackId = null,
        trackName = track,
        artistName = artist,
        albumName = null,
        imageUrl = "img:$track",
        playedAt = playedAt,
        msPlayed = ms,
        source = PlaySource.IMPORT,
    )

    private fun stories(windowDays: Pair<Long, Long>, plays: List<PlayEvent>): ListeningStories {
        val window = DateRange(t0.plus(Duration.ofDays(windowDays.first)), t0.plus(Duration.ofDays(windowDays.second)))
        val accumulator = ListeningStoriesAccumulator(window, ZoneOffset.UTC)
        plays.sortedBy { it.playedAt }.forEach(accumulator::add)
        return accumulator.result()
    }

    @Test
    fun `sessions join streams up to 30 minutes apart and need two streams`() {
        val result = stories(
            0L to 200L,
            listOf(
                // Session A: 09:56:40 → 10:06:40, three back-to-back streams.
                play("a1", "X", at(0, "10:00:00")),
                play("a2", "X", at(0, "10:03:20")),
                play("a3", "X", at(0, "10:06:40")),
                play("skip", "X", at(0, "10:07:00"), ms = 10_000), // under 30 s: ignored
                // Session B: starts 10:56:40 (50 min later), the next stream starts 16:40 after it ended.
                play("b1", "X", at(0, "11:00:00")),
                play("b2", "X", at(0, "11:20:00")),
                // A lone stream is not a session.
                play("c1", "X", at(0, "20:00:00")),
            ),
        ).sessions

        assertEquals(2, result.count)
        assertEquals(1_000_000L, result.averageMs)
        assertEquals(1_400_000L, result.longest?.durationMs)
        assertEquals(2, result.longest?.streams)
        assertEquals(9, result.typicalStartHour) // A starts at 9, B at 10: ties go to the earliest hour
    }

    @Test
    fun `obsessions are the busiest 7 days of a track, at least 5 streams, top 3`() {
        val plays = (1L..6L).map { play("Loop", "X", at(it)) } +
            play("Loop", "X", at(20)) +
            (1L..4L).map { play("Almost", "Y", at(it)) } +
            (0L..4L).map { play("Other", "Z", at(30, "1$it:00:00")) } +
            // 8 days apart: never 2 inside the same 7 days.
            (0L..6L).map { play("Spread", "W", at(40 + it * 8)) }
        val result = stories(0L to 200L, plays).obsessions

        assertEquals(listOf("Loop" to 6, "Other" to 5), result.map { it.trackName to it.streams })
        assertEquals(LocalDate.of(2026, 1, 2), result.first().weekStart)
        assertEquals("img:Loop", result.first().imageUrl)
    }

    @Test
    fun `rediscoveries are artists back after 90 days or more, longest absence first`() {
        val plays = listOf(
            play("t", "A", at(0)),
            play("t", "A", at(120)), // 120 days away, inside the window
            play("t", "A", at(150)), // 30 days: not a return
            play("t", "B", at(50)),
            play("t", "B", at(140)), // exactly 90 days
            play("t", "C", at(110)),
            play("t", "C", at(190)), // 80 days: too soon
            play("t", "D", at(150)), // first play ever: a discovery, not a return
            play("t", "E", at(10)),
            play("t", "E", at(250)), // after the window
        )
        val result = stories(100L to 200L, plays).rediscoveries

        assertEquals(listOf("A" to 120, "B" to 90), result.map { it.artistName to it.daysAway })
        assertEquals(LocalDate.of(2026, 5, 1), result.first().returnedOn)
    }

    @Test
    fun `an empty history tells no stories`() {
        val result = stories(0L to 30L, emptyList())
        assertEquals(0, result.sessions.count)
        assertNull(result.sessions.typicalStartHour)
        assertEquals(emptyList(), result.obsessions)
        assertEquals(emptyList(), result.rediscoveries)
    }
}
