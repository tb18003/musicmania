/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.usecase

import io.github.tb18003.musicmania.core.common.di.Dispatcher
import io.github.tb18003.musicmania.core.common.di.MusicManiaDispatchers
import io.github.tb18003.musicmania.core.domain.repository.HistoryRepository
import io.github.tb18003.musicmania.core.domain.stats.ListeningStoriesAccumulator
import io.github.tb18003.musicmania.core.domain.stats.toDateRange
import io.github.tb18003.musicmania.core.model.DateRange
import io.github.tb18003.musicmania.core.model.ListeningStories
import io.github.tb18003.musicmania.core.model.OnThisDay
import io.github.tb18003.musicmania.core.model.TimeRange
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * Sessions, obsessions and rediscoveries of [TimeRange], in one streamed pass over the history up to
 * the end of the window. Recomputed whenever plays are added or removed.
 */
class GetListeningStoriesUseCase @Inject constructor(
    private val history: HistoryRepository,
    private val clock: Clock,
    @param:Dispatcher(MusicManiaDispatchers.Default) private val dispatcher: CoroutineDispatcher,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(range: TimeRange): Flow<ListeningStories> = history.observeEventCount()
        .distinctUntilChanged()
        .mapLatest {
            val window = range.toDateRange(clock)
            val accumulator = ListeningStoriesAccumulator(window, clock.zone)
            history.scan(DateRange(Instant.EPOCH, window.endExclusive), accumulator::add)
            accumulator.result()
        }
        .flowOn(dispatcher)
}

/**
 * "A year ago you were listening to…": for each of the last [MAX_YEARS] years, the most streamed
 * track within [DAYS_AROUND] days of today's date. Years without plays are left out.
 */
class GetOnThisDayUseCase @Inject constructor(
    private val history: HistoryRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<List<OnThisDay>> {
        val today = LocalDate.now(clock)
        val years = (1..MAX_YEARS).map { yearsAgo ->
            history.observeTopTracks(windowAround(today.minusYears(yearsAgo.toLong())), 1).map { tracks ->
                tracks.firstOrNull()?.takeIf { it.streams > 0 }?.let { OnThisDay(yearsAgo, it) }
            }
        }
        return combine(years) { found -> found.filterNotNull() }
    }

    private fun windowAround(day: LocalDate) = DateRange(
        day.minusDays(DAYS_AROUND).atStartOfDay(clock.zone).toInstant(),
        day.plusDays(DAYS_AROUND + 1).atStartOfDay(clock.zone).toInstant(),
    )

    companion object {
        const val MAX_YEARS = 5
        const val DAYS_AROUND = 3L
    }
}
