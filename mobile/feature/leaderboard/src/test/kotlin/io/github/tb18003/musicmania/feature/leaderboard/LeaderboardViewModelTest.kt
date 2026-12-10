/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.leaderboard

import androidx.lifecycle.SavedStateHandle
import io.github.tb18003.musicmania.core.common.result.AppError
import io.github.tb18003.musicmania.core.domain.usecase.BuildSharedStatsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetCompatibilityUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetFriendStatsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetLeaderboardUseCase
import io.github.tb18003.musicmania.core.domain.usecase.PublishListeningStatsUseCase
import io.github.tb18003.musicmania.core.model.Compatibility
import io.github.tb18003.musicmania.core.model.FriendStats
import io.github.tb18003.musicmania.core.model.LeaderboardEntry
import io.github.tb18003.musicmania.core.model.LeaderboardMetric
import io.github.tb18003.musicmania.core.model.LeaderboardPeriod
import io.github.tb18003.musicmania.core.model.RankedItem
import io.github.tb18003.musicmania.core.testing.MainDispatcherRule
import io.github.tb18003.musicmania.core.testing.TestData
import io.github.tb18003.musicmania.core.testing.repository.FakeCloudRepository
import io.github.tb18003.musicmania.core.testing.repository.FakeSessionRepository
import io.github.tb18003.musicmania.core.testing.repository.FakeUserRepository
import io.github.tb18003.musicmania.core.testing.repository.InMemoryHistoryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class LeaderboardViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cloud = FakeCloudRepository()
    private val clock = TestData.fixedClock
    private val history = InMemoryHistoryRepository()

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = LeaderboardViewModel(
        savedStateHandle = handle,
        cloud = cloud,
        userRepository = FakeUserRepository(),
        getLeaderboard = GetLeaderboardUseCase(cloud, clock),
        getFriendStats = GetFriendStatsUseCase(cloud, clock),
        getCompatibility = GetCompatibilityUseCase(history, clock),
        publishStats = PublishListeningStatsUseCase(
            cloud,
            FakeSessionRepository(),
            BuildSharedStatsUseCase(InMemoryHistoryRepository(), clock),
        ),
    )

    private val entries = listOf(
        LeaderboardEntry(1, "ana", "Ana", null, 1_510, isMe = false),
        LeaderboardEntry(2, "me", "Me", null, 1_240, isMe = true),
    )

    @Test
    fun `accounts outside the allowlist see their Spotify id to send to the admin`() = runTest {
        cloud.failure = AppError.NotAllowlisted
        val content = viewModel().uiState.value.content
        assertEquals(LeaderboardContent.NotAllowlisted(spotifyUserId = "user"), content)
    }

    @Test
    fun `nothing is shown until the user opts in`() = runTest {
        assertEquals(LeaderboardContent.SharingOff, viewModel().uiState.value.content)
    }

    @Test
    fun `opting in publishes right away and shows the ranking`() = runTest {
        cloud.entries = entries
        val viewModel = viewModel()

        viewModel.enableSharing()

        assertEquals(1, cloud.published.size, "my stats are uploaded so I appear immediately")
        assertEquals(LeaderboardContent.Ranking(entries), viewModel.uiState.value.content)
    }

    @Test
    fun `a failed upload when opting in offers a retry instead of an empty ranking`() = runTest {
        cloud.publishFailure = AppError.Network
        val viewModel = viewModel()

        viewModel.enableSharing()

        assertIs<LeaderboardContent.Error>(viewModel.uiState.value.content)
        assertEquals(false, viewModel.uiState.value.isEnablingSharing)
    }

    @Test
    fun `sharing but missing from the ranking uploads once and fetches again`() = runTest {
        cloud.profile = cloud.profile.copy(sharingEnabled = true)
        cloud.entries = entries.filterNot { it.isMe }

        val viewModel = viewModel()

        assertEquals(1, cloud.published.size, "my stats are uploaded so I can appear")
        assertEquals(2, cloud.leaderboardRequests.size, "the ranking is fetched again after the upload")
        viewModel.selectPeriod(LeaderboardPeriod.YEAR)
        assertEquals(1, cloud.published.size, "only one automatic upload per screen")
    }

    @Test
    fun `changing metric and period reloads and survives process death`() = runTest {
        cloud.profile = cloud.profile.copy(sharingEnabled = true)
        cloud.entries = entries
        val handle = SavedStateHandle()
        val viewModel = viewModel(handle)

        viewModel.selectMetric(LeaderboardMetric.STREAMS)
        viewModel.selectPeriod(LeaderboardPeriod.YEAR)

        val (metric, period, _) = cloud.leaderboardRequests.last()
        assertEquals(LeaderboardMetric.STREAMS, metric)
        assertEquals(LeaderboardPeriod.YEAR, period)
        val restored = viewModel(handle).uiState.value
        assertEquals(LeaderboardMetric.STREAMS, restored.metric)
        assertEquals(LeaderboardPeriod.YEAR, restored.period)
    }

    @Test
    fun `the streak is only ranked over all time, other periods fall back to minutes`() = runTest {
        cloud.profile = cloud.profile.copy(sharingEnabled = true)
        cloud.entries = entries
        val handle = SavedStateHandle()
        val viewModel = viewModel(handle)

        viewModel.selectPeriod(LeaderboardPeriod.ALL_TIME)
        viewModel.selectMetric(LeaderboardMetric.STREAK)
        assertEquals(LeaderboardMetric.STREAK to LeaderboardPeriod.ALL_TIME, cloud.leaderboardRequests.last().let { it.first to it.second })

        viewModel.selectPeriod(LeaderboardPeriod.WEEK)

        assertEquals(LeaderboardMetric.MINUTES, viewModel.uiState.value.metric)
        assertEquals(LeaderboardMetric.MINUTES to LeaderboardPeriod.WEEK, cloud.leaderboardRequests.last().let { it.first to it.second })
        assertEquals(LeaderboardMetric.MINUTES, viewModel(handle).uiState.value.metric)
    }

    @Test
    fun `a saved streak selection outside all time is not restored`() = runTest {
        val handle = SavedStateHandle(mapOf("metric" to LeaderboardMetric.STREAK, "period" to LeaderboardPeriod.MONTH))
        assertEquals(LeaderboardMetric.MINUTES, viewModel(handle).uiState.value.metric)
    }

    @Test
    fun `streak tabs are only offered for all time`() {
        assertEquals(LeaderboardMetric.entries, LeaderboardMetric.availableFor(LeaderboardPeriod.ALL_TIME))
        LeaderboardPeriod.entries.filter { it != LeaderboardPeriod.ALL_TIME }.forEach { period ->
            assertEquals(false, LeaderboardMetric.STREAK in LeaderboardMetric.availableFor(period), "$period")
        }
    }

    @Test
    fun `tapping a friend opens their details with covers, closing clears them`() = runTest {
        cloud.profile = cloud.profile.copy(sharingEnabled = true)
        cloud.entries = entries
        val coral = RankedItem("Coral Echo", "https://i.scdn.co/image/coral")
        cloud.friends = mapOf("ana" to FriendStats("ana", "Ana", 1_510, 520, 33, 30, listOf(coral), listOf(RankedItem("Low Tide"))))
        val viewModel = viewModel()

        viewModel.openFriend("ana")
        val selected = viewModel.uiState.value.selected
        assertEquals(false, selected?.isLoading)
        assertEquals(listOf(coral), selected?.stats?.topArtists)
        assertNull(selected?.compatibility) // nothing played locally this week

        viewModel.closeFriend()
        history.setEvents(listOf(TestData.play(track = "Low Tide", artist = "Coral Echo")))
        viewModel.openFriend("ana")
        assertEquals(Compatibility(score = 100, sharedArtists = listOf("Coral Echo")), viewModel.uiState.value.selected?.compatibility)

        viewModel.closeFriend()
        assertNull(viewModel.uiState.value.selected)
    }

    @Test
    fun `a friend whose stats cannot be loaded stops loading without stats`() = runTest {
        cloud.profile = cloud.profile.copy(sharingEnabled = true)
        cloud.entries = entries
        val viewModel = viewModel()

        viewModel.openFriend("nobody")
        assertEquals(SelectedFriend("nobody", stats = null, isLoading = false), viewModel.uiState.value.selected)
    }

    @Test
    fun `changing the period closes the dialog`() = runTest {
        cloud.profile = cloud.profile.copy(sharingEnabled = true)
        cloud.entries = entries
        val viewModel = viewModel()

        viewModel.openFriend("nobody")
        viewModel.selectPeriod(LeaderboardPeriod.MONTH)
        assertNull(viewModel.uiState.value.selected)
    }

    @Test
    fun `server errors offer a retry`() = runTest {
        cloud.failure = AppError.Network
        assertIs<LeaderboardContent.Error>(viewModel().uiState.value.content)
    }
}
