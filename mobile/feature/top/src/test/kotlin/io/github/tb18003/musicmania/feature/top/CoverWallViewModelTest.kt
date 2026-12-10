/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.top

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.github.tb18003.musicmania.core.domain.usecase.GetTopAlbumsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetTopArtistsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetTopTracksUseCase
import io.github.tb18003.musicmania.core.model.TimeRange
import io.github.tb18003.musicmania.core.model.TopList
import io.github.tb18003.musicmania.core.testing.MainDispatcherRule
import io.github.tb18003.musicmania.core.testing.TestData
import io.github.tb18003.musicmania.core.testing.repository.FakeTopItemsRepository
import io.github.tb18003.musicmania.core.testing.repository.InMemoryHistoryRepository
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoverWallViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val topItems = FakeTopItemsRepository()
    private val history = InMemoryHistoryRepository()
    private val clock = TestData.fixedClock

    private fun viewModel(range: TimeRange, tab: TopTab, handle: SavedStateHandle = SavedStateHandle()) = CoverWallViewModel(
        savedStateHandle = handle.apply {
            set(CoverWallViewModel.ARG_RANGE, range.name)
            set(CoverWallViewModel.ARG_TAB, tab.name)
        },
        getTopTracks = GetTopTracksUseCase(topItems, history, clock),
        getTopArtists = GetTopArtistsUseCase(topItems, history, clock),
        getTopAlbums = GetTopAlbumsUseCase(topItems, history, clock),
    )

    @Test
    fun `tracks of the same album share one cover and keep the best rank`() = runTest {
        val tracks = listOf(
            TestData.track("1", albumName = "Night Drive"),
            TestData.track("2", albumName = "Sunrise"),
            TestData.track("3", albumName = "Night Drive"),
        )
        topItems.setTracks(TimeRange.FOUR_WEEKS, TopList(tracks, null, null))

        viewModel(TimeRange.FOUR_WEEKS, TopTab.TRACKS).uiState.test {
            val state = expectMostRecentItem()
            assertEquals(listOf("Night Drive", "Sunrise"), state.tiles?.map { it.title })
            assertEquals(TopTab.TRACKS, state.tab)
        }
    }

    @Test
    fun `the cover count shapes a full mosaic and survives process death`() = runTest {
        val artists = (1..40).map { TestData.artist("a$it") }
        topItems.setArtists(TimeRange.SIX_MONTHS, TopList(artists, null, null))
        val handle = SavedStateHandle()
        val viewModel = viewModel(TimeRange.SIX_MONTHS, TopTab.ARTISTS, handle)

        viewModel.uiState.test {
            assertEquals(CoverWallUiState.DEFAULT_COVER_COUNT, expectMostRecentItem().coverCount)
            viewModel.selectCoverCount(10)
            val mosaic = expectMostRecentItem().mosaic
            // A full rectangle: every cell is covered, and every cover is a real one.
            assertEquals(mosaic.columns * mosaic.rows, mosaic.cells.sumOf { it.span * it.span })
            assertTrue(mosaic.cells.all { it.tile != null })
            assertEquals(3, mosaic.cells.first().span) // #1 is the biggest
            viewModel.selectCoverCount(7) // unsupported counts are ignored
            expectNoEvents()
        }
        assertEquals(10, viewModel(TimeRange.SIX_MONTHS, TopTab.ARTISTS, handle).uiState.value.coverCount)
    }

    @Test
    fun `an empty ranking yields no covers`() = runTest {
        viewModel(TimeRange.LIFETIME, TopTab.ALBUMS).uiState.test {
            var state = awaitItem()
            while (state.tiles == null) state = awaitItem()
            assertEquals(emptyList(), state.tiles)
        }
    }
}
