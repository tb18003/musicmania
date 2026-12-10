/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.model

import java.time.LocalDate

/** A weekly challenge (Monday to Sunday, local time) and how much it takes to complete it. */
enum class Challenge(val target: Int) {
    /** Stream artists you had never streamed before. */
    EXPLORER(5),

    /** Stream many different artists. */
    VARIETY(20),

    /** Stream music on several days. */
    CONSISTENCY(5),
}

data class ChallengeProgress(
    val challenge: Challenge,
    val value: Int,
) {
    val completed: Boolean get() = value >= challenge.target
}

/** The challenges completed in one week: one badge each. */
data class WeekBadges(
    val weekStart: LocalDate,
    val challenges: Set<Challenge>,
)

/**
 * This week's challenges and every badge earned so far, derived from the local history.
 * @property daysLeft days left in this week, today included (1 on Sunday).
 * @property earned weeks with at least one badge, oldest first (this week included).
 */
data class WeeklyChallenges(
    val weekStart: LocalDate,
    val daysLeft: Int,
    val progress: List<ChallengeProgress>,
    val earned: List<WeekBadges>,
) {
    fun badgeCount(challenge: Challenge): Int = earned.count { challenge in it.challenges }

    /** Weeks in which every challenge was completed. */
    val perfectWeeks: Int get() = earned.count { it.challenges.size == Challenge.entries.size }

    /** Badges earned in the weeks that start on or after [start] (what the friends ranking receives). */
    fun badgesSince(start: LocalDate): Int = earned.filter { !it.weekStart.isBefore(start) }.sumOf { it.challenges.size }
}
