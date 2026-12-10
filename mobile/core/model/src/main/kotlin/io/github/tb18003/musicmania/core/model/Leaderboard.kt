/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** What the friends leaderboard ranks by. */
enum class LeaderboardMetric {
    MINUTES,
    STREAMS,
    STREAK,
    UNIQUE_ARTISTS,
    ;

    /** A streak runs across period boundaries, so it is only ranked over all time. */
    fun isAvailableFor(period: LeaderboardPeriod): Boolean = this != STREAK || period == LeaderboardPeriod.ALL_TIME

    companion object {
        fun availableFor(period: LeaderboardPeriod): List<LeaderboardMetric> = entries.filter { it.isAvailableFor(period) }
    }
}

/** Calendar periods: everyone is ranked on exactly the same window (local calendar). */
enum class LeaderboardPeriod {
    WEEK,
    MONTH,
    YEAR,
    ALL_TIME,
    ;

    /** First day of the period that contains [today] (weeks start on Monday). */
    fun startOf(today: LocalDate): LocalDate = when (this) {
        WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        MONTH -> today.withDayOfMonth(1)
        YEAR -> today.withDayOfYear(1)
        ALL_TIME -> ALL_TIME_START
    }

    /** First day after the period that starts on [start]; null for all time. */
    fun endExclusive(start: LocalDate): LocalDate? = when (this) {
        WEEK -> start.plusWeeks(1)
        MONTH -> start.plusMonths(1)
        YEAR -> start.plusYears(1)
        ALL_TIME -> null
    }

    companion object {
        val ALL_TIME_START: LocalDate = LocalDate.of(1970, 1, 1)
    }
}

data class LeaderboardEntry(
    val rank: Int,
    val spotifyUserId: String,
    val displayName: String?,
    val avatarUrl: String?,
    val value: Long,
    val isMe: Boolean,
    /** Best streak ever (days); null when the server does not report it. */
    val longestStreak: Int? = null,
)

/** My profile on the cloud API. */
data class CloudProfile(
    val spotifyUserId: String,
    val displayName: String?,
    val sharingEnabled: Boolean,
)

/** Aggregated statistics of one period, the only listening data that ever leaves the device. */

/** One entry of a shared top-10 list: its name and public cover (Spotify CDN), if known. */
data class RankedItem(
    val name: String,
    val imageUrl: String? = null,
) {
    companion object {
        private const val MAX_IMAGE_URL = 2048
        private const val HTTPS = "https://"

        /** The cover URL if it is HTTPS and fits the API limit, otherwise null (never send or show anything else). */
        fun safeImageUrl(url: String?): String? = url?.takeIf { it.startsWith(HTTPS) && it.length in (HTTPS.length + 1)..MAX_IMAGE_URL }
    }
}

data class SharedPeriodStats(
    val period: LeaderboardPeriod,
    val start: LocalDate,
    val minutes: Long,
    val streams: Int,
    val uniqueArtists: Int,
    val uniqueTracks: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    /** Weekly challenges completed in the weeks that start inside the period. */
    val badges: Int,
    val topArtists: List<RankedItem>,
    val topTracks: List<RankedItem>,
)

/** A friend's statistics for one period, shown when their leaderboard row is expanded. */
data class FriendStats(
    val spotifyUserId: String,
    val displayName: String?,
    val minutes: Long,
    val streams: Int,
    val uniqueArtists: Int,
    val currentStreak: Int,
    val topArtists: List<RankedItem>,
    val topTracks: List<RankedItem>,
    /** Weekly-challenge badges of the period (0 from servers that predate them). */
    val badges: Int = 0,
)

/**
 * How close my taste is to a friend's for one period, from both top-10 lists (computed on device).
 * @property score 0–100.
 * @property sharedArtists artists in both top lists, in my order.
 */
data class Compatibility(
    val score: Int,
    val sharedArtists: List<String>,
)
