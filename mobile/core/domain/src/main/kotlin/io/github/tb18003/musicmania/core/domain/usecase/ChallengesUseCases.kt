/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.usecase

import io.github.tb18003.musicmania.core.common.di.Dispatcher
import io.github.tb18003.musicmania.core.common.di.MusicManiaDispatchers
import io.github.tb18003.musicmania.core.domain.repository.HistoryRepository
import io.github.tb18003.musicmania.core.domain.stats.WeeklyChallengesAccumulator
import io.github.tb18003.musicmania.core.model.DateRange
import io.github.tb18003.musicmania.core.model.WeeklyChallenges
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** This week's challenges and every badge earned, recomputed whenever plays are added or removed. */
class GetWeeklyChallengesUseCase @Inject constructor(
    private val history: HistoryRepository,
    private val clock: Clock,
    @param:Dispatcher(MusicManiaDispatchers.Default) private val dispatcher: CoroutineDispatcher,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<WeeklyChallenges> = history.observeEventCount()
        .distinctUntilChanged()
        .mapLatest { computeWeeklyChallenges(history, clock) }
        .flowOn(dispatcher)
}

/** One streamed pass over the whole history up to now. */
internal suspend fun computeWeeklyChallenges(history: HistoryRepository, clock: Clock): WeeklyChallenges {
    val accumulator = WeeklyChallengesAccumulator(LocalDate.now(clock), clock.zone)
    history.scan(DateRange(Instant.EPOCH, clock.instant().plus(Duration.ofMinutes(1))), accumulator::add)
    return accumulator.result()
}
