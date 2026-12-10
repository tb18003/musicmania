/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.Challenge
import io.github.tb18003.musicmania.core.model.ChallengeProgress
import io.github.tb18003.musicmania.core.model.PlayEvent
import io.github.tb18003.musicmania.core.model.WeekBadges
import io.github.tb18003.musicmania.core.model.WeeklyChallenges
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Weekly challenges, fed one play at a time, oldest first, over the whole history up to now.
 * Port shared with `challenges.ts` in the web app: same rules, same test cases.
 *
 * Weeks run Monday to Sunday in [zone]. Only streams (plays of 30 s or more) count.
 * - **Explorer**: artists streamed for the first time ever. The first week of the history has nothing
 *   to compare with, so it never earns this badge.
 * - **Variety**: different artists streamed.
 * - **Consistency**: days with at least one stream.
 * Each challenge reaching its target in a week earns one badge for that week.
 */
class WeeklyChallengesAccumulator(
    private val today: LocalDate,
    private val zone: ZoneId,
) {
    private val seenArtists = HashSet<String>()
    private var firstWeek: LocalDate? = null

    private var week: LocalDate? = null
    private val weekArtists = HashSet<String>()
    private val weekDays = HashSet<LocalDate>()
    private var weekNewArtists = 0

    private val earned = mutableListOf<WeekBadges>()

    fun add(play: PlayEvent) {
        if (play.msPlayed < STREAM_MS) return
        val day = play.playedAt.atZone(zone).toLocalDate()
        if (day.isAfter(today)) return
        val playWeek = weekOf(day)
        if (playWeek != week) {
            closeWeek()
            week = playWeek
            if (firstWeek == null) firstWeek = playWeek
        }
        weekDays += day
        weekArtists += play.artistName
        if (seenArtists.add(play.artistName) && playWeek != firstWeek) weekNewArtists++
    }

    fun result(): WeeklyChallenges {
        val current = weekOf(today)
        val isCurrent = week == current
        val progress = Challenge.entries.map { challenge ->
            ChallengeProgress(challenge, if (isCurrent) valueOf(challenge) else 0)
        }
        // The last week fed is still open: this week, or a past one if nothing was streamed since.
        val badges = earned.toList() + listOfNotNull(badgesOfWeek())
        val daysLeft = ChronoUnit.DAYS.between(today, current.plusWeeks(1)).toInt()
        return WeeklyChallenges(current, daysLeft, progress, badges)
    }

    private fun closeWeek() {
        badgesOfWeek()?.let(earned::add)
        weekArtists.clear()
        weekDays.clear()
        weekNewArtists = 0
    }

    private fun badgesOfWeek(): WeekBadges? {
        val start = week ?: return null
        val completed = Challenge.entries.filter { valueOf(it) >= it.target }.toSet()
        return if (completed.isEmpty()) null else WeekBadges(start, completed)
    }

    private fun valueOf(challenge: Challenge): Int = when (challenge) {
        Challenge.EXPLORER -> weekNewArtists
        Challenge.VARIETY -> weekArtists.size
        Challenge.CONSISTENCY -> weekDays.size
    }

    private fun weekOf(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private companion object {
        const val STREAM_MS = 30_000L
    }
}
