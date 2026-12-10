/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.insights

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.github.tb18003.musicmania.core.domain.usecase.GetInsightsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetListeningStoriesUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetWeeklyChallengesUseCase
import io.github.tb18003.musicmania.core.model.Challenge
import io.github.tb18003.musicmania.core.model.TimeRange
import io.github.tb18003.musicmania.core.testing.MainDispatcherRule
import io.github.tb18003.musicmania.core.testing.TestData
import io.github.tb18003.musicmania.core.testing.repository.InMemoryHistoryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InsightsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModel(history: InMemoryHistoryRepository) = InsightsViewModel(
        SavedStateHandle(),
        GetInsightsUseCase(history, TestData.fixedClock),
        GetListeningStoriesUseCase(history, TestData.fixedClock, mainDispatcherRule.testDispatcher),
        GetWeeklyChallengesUseCase(history, TestData.fixedClock, mainDispatcherRule.testDispatcher),
    )

    @Test
    fun `builds a 7x24 heatmap and switches range`() = runTest {
        val history = InMemoryHistoryRepository().apply {
            // 2026-06-15 is a Monday; 12:00 UTC
            setEvents(listOf(TestData.play(), TestData.play(playedAt = TestData.NOW.minus(Duration.ofDays(400)))))
        }
        val viewModel = viewModel(history)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(7, state.heatmap.size)
            assertTrue(state.heatmap.all { it.size == 24 })
            assertEquals(180_000L, state.heatmap[0][12])
            viewModel.selectRange(TimeRange.LIFETIME)
            val lifetime = expectMostRecentItem()
            assertEquals(TimeRange.LIFETIME, lifetime.range)
            assertEquals(2, lifetime.insights?.comparison?.current?.streams)
        }
    }

    @Test
    fun `this week's challenges come with the state, whatever the range`() = runTest {
        // Last week, Monday 8 to Friday 12 June: five active days complete the consistency challenge.
        // Today (Monday 15) one artist so far.
        val history = InMemoryHistoryRepository().apply {
            setEvents((0L..4L).map { TestData.play(playedAt = TestData.NOW.minus(Duration.ofDays(3 + it))) } + TestData.play())
        }
        val viewModel = viewModel(history)

        viewModel.uiState.test {
            val challenges = expectMostRecentItem().challenges
            assertEquals(1, challenges?.progress?.single { it.challenge == Challenge.VARIETY }?.value)
            assertEquals(1, challenges?.badgeCount(Challenge.CONSISTENCY))
            viewModel.selectRange(TimeRange.LIFETIME)
            assertEquals(challenges, expectMostRecentItem().challenges)
        }
    }

    @Test
    fun `empty history is reported`() = runTest {
        val viewModel = viewModel(InMemoryHistoryRepository())
        viewModel.uiState.test { assertTrue(expectMostRecentItem().isEmpty) }
    }

    @Test
    fun `stories show obsessions and sessions of the range`() = runTest {
        val history = InMemoryHistoryRepository().apply {
            // Five back-to-back plays of one song yesterday: one session and an obsession.
            setEvents(
                (0L..4L).map {
                    TestData.play(track = "Loop", playedAt = TestData.NOW.minus(Duration.ofDays(1)).plusSeconds(it * 180))
                },
            )
        }
        viewModel(history).uiState.test {
            val stories = expectMostRecentItem().stories
            assertEquals(1, stories?.sessions?.count)
            assertEquals(listOf("Loop" to 5), stories?.obsessions?.map { it.trackName to it.streams })
            assertEquals(emptyList(), stories?.rediscoveries)
        }
    }
}
