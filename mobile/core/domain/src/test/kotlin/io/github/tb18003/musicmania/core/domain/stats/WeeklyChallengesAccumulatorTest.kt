/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.Challenge
import io.github.tb18003.musicmania.core.model.PlayEvent
import io.github.tb18003.musicmania.core.model.PlaySource
import io.github.tb18003.musicmania.core.model.WeekBadges
import io.github.tb18003.musicmania.core.model.WeeklyChallenges
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.test.assertEquals

/** Same cases as `challenges.test.ts` in the web app. */
class WeeklyChallengesAccumulatorTest {
    // Monday 2026-01-05 starts week 0; "today" defaults to Wednesday of week 2.
    private val monday = LocalDate.parse("2026-01-05")
    private val today = monday.plusWeeks(2).plusDays(2)

    private fun day(week: Long, weekday: Long = 0) = monday.plusWeeks(week).plusDays(weekday)

    private fun play(artist: String, day: LocalDate, ms: Long = 200_000, time: String = "12:00") = PlayEvent(
        trackId = null,
        trackName = "Song by $artist",
        artistName = artist,
        albumName = null,
        imageUrl = null,
        playedAt = day.atTime(LocalTime.parse(time)).toInstant(ZoneOffset.UTC),
        msPlayed = ms,
        source = PlaySource.IMPORT,
    )

    private fun challenges(plays: List<PlayEvent>, now: LocalDate = today): WeeklyChallenges {
        val accumulator = WeeklyChallengesAccumulator(now, ZoneOffset.UTC)
        plays.sortedBy { it.playedAt }.forEach(accumulator::add)
        return accumulator.result()
    }

    private fun WeeklyChallenges.valueOf(challenge: Challenge) = progress.single { it.challenge == challenge }.value

    @Test
    fun `this week counts new artists, different artists and active days`() {
        val result = challenges(
            listOf(
                play("Old", day(0)),
                play("Old", day(2, 0)),
                play("New A", day(2, 0)),
                play("New B", day(2, 1)),
                play("New B", day(2, 2)),
                play("Skipped", day(2, 2), ms = 10_000), // under 30 s: ignored
            ),
        )

        assertEquals(monday.plusWeeks(2), result.weekStart)
        assertEquals(5, result.daysLeft) // Wednesday to Sunday
        assertEquals(2, result.valueOf(Challenge.EXPLORER))
        assertEquals(3, result.valueOf(Challenge.VARIETY))
        assertEquals(3, result.valueOf(Challenge.CONSISTENCY))
        assertEquals(emptyList(), result.earned)
    }

    @Test
    fun `each challenge reaching its target earns a badge for its week`() {
        val week1 = (0L..4L).map { play("Old", day(1, it)) } + // 5 days: consistency
            (1..20).map { play("Artist $it", day(1, 6)) } // 20 new, 21 different: explorer + variety
        val result = challenges(listOf(play("Old", day(0))) + week1)

        assertEquals(listOf(WeekBadges(day(1), Challenge.entries.toSet())), result.earned)
        assertEquals(1, result.perfectWeeks)
        assertEquals(1, result.badgeCount(Challenge.EXPLORER))
        // Nothing streamed this week yet.
        assertEquals(0, result.valueOf(Challenge.VARIETY))
    }

    @Test
    fun `the first week of the history never earns the explorer badge`() {
        val result = challenges((1..20).map { play("Artist $it", day(0)) })

        assertEquals(listOf(WeekBadges(day(0), setOf(Challenge.VARIETY))), result.earned)
    }

    @Test
    fun `badges since a date only count the weeks that start on or after it`() {
        val plays = (0L..2L).flatMap { week -> (0L..4L).map { play("Old", day(week, it)) } }
        val result = challenges(plays, now = day(2, 6))

        assertEquals(3, result.badgeCount(Challenge.CONSISTENCY))
        assertEquals(3, result.badgesSince(day(0)))
        assertEquals(1, result.badgesSince(day(2)))
        assertEquals(5, result.valueOf(Challenge.CONSISTENCY))
    }

    @Test
    fun `plays after today are ignored`() {
        val result = challenges(listOf(play("Old", day(0)), play("Future", day(3))))

        assertEquals(0, result.valueOf(Challenge.VARIETY))
    }
}
