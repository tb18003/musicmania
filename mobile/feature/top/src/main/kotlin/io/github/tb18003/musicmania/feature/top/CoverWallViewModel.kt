/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.top

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.tb18003.musicmania.core.domain.usecase.GetTopAlbumsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetTopArtistsUseCase
import io.github.tb18003.musicmania.core.domain.usecase.GetTopTracksUseCase
import io.github.tb18003.musicmania.core.model.TimeRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.math.sqrt

/** One cover of the wall; [weight] decides its size in the mosaic. */
data class CoverTile(
    val title: String,
    val imageUrl: String?,
    val weight: Double,
)

data class CoverWallUiState(
    val range: TimeRange = TimeRange.FOUR_WEEKS,
    val tab: TopTab = TopTab.ALBUMS,
    /** How many covers get a size by weight; the mosaic may add a few more to fill its last rows. */
    val coverCount: Int = DEFAULT_COVER_COUNT,
    /** All distinct covers of the ranking, heaviest first; null while loading. */
    val tiles: List<CoverTile>? = null,
) {
    val mosaic: CoverMosaic get() = coverMosaic(tiles.orEmpty().map { it.weight }, coverCount)

    companion object {
        const val DEFAULT_COVER_COUNT = 20
        val COVER_COUNTS = listOf(10, 20, 30)
    }
}

/** One ranked item as the wall sees it. */
data class CoverEntry(
    val title: String,
    val imageUrl: String?,
    val rank: Int,
    val streams: Int?,
)

/**
 * Merges entries that share a cover (tracks of one album) and weighs them: the sum of their streams
 * when every entry has a count (local history), otherwise `1 / √rank` of the best rank (Spotify's
 * ranges give no counts). Heaviest first; ties keep the ranking order. Same rule as the web app.
 */
fun weighCovers(entries: List<CoverEntry>): List<CoverTile> {
    val byStreams = entries.isNotEmpty() && entries.all { it.streams != null }
    return entries
        .groupBy { it.imageUrl ?: "title:${it.title}" }
        .values
        .map { group ->
            val first = group.first()
            val weight = if (byStreams) group.sumOf { it.streams ?: 0 }.toDouble() else 1.0 / sqrt(first.rank.toDouble())
            CoverTile(first.title, first.imageUrl, weight)
        }
        .sortedByDescending { it.weight }
}

/**
 * Builds a shareable mosaic with the artwork of the current top tracks, artists or albums, where
 * the most played covers are the biggest.
 */
@HiltViewModel
class CoverWallViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    getTopTracks: GetTopTracksUseCase,
    getTopArtists: GetTopArtistsUseCase,
    getTopAlbums: GetTopAlbumsUseCase,
) : ViewModel() {
    private val range = TimeRange.entries.firstOrNull { it.name == savedStateHandle.get<String>(ARG_RANGE) } ?: TimeRange.FOUR_WEEKS
    private val tab = TopTab.entries.firstOrNull { it.name == savedStateHandle.get<String>(ARG_TAB) } ?: TopTab.ALBUMS
    private val coverCount = savedStateHandle.getStateFlow(KEY_COVER_COUNT, CoverWallUiState.DEFAULT_COVER_COUNT)

    private val tiles: Flow<List<CoverTile>> = when (tab) {
        TopTab.TRACKS -> getTopTracks(range).map { list ->
            list.map { CoverEntry(it.item.album.name, it.item.album.imageUrl, it.rank, it.streams) }
        }
        TopTab.ARTISTS -> getTopArtists(range).map { list -> list.map { CoverEntry(it.item.name, it.item.imageUrl, it.rank, it.streams) } }
        TopTab.ALBUMS -> getTopAlbums(range).map { list ->
            list.map { CoverEntry(it.item.album.name, it.item.album.imageUrl, it.rank, it.streams) }
        }
        TopTab.GENRES -> flowOf(emptyList())
    }.map(::weighCovers)

    val uiState: StateFlow<CoverWallUiState> = combine(tiles, coverCount) { covers, count ->
        CoverWallUiState(range = range, tab = tab, coverCount = count, tiles = covers)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        CoverWallUiState(range = range, tab = tab, coverCount = coverCount.value),
    )

    fun selectCoverCount(count: Int) {
        if (count in CoverWallUiState.COVER_COUNTS) savedStateHandle[KEY_COVER_COUNT] = count
    }

    companion object {
        const val ARG_RANGE = "range"
        const val ARG_TAB = "tab"
        private const val KEY_COVER_COUNT = "coverCount"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
