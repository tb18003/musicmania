/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.usecase

import io.github.tb18003.musicmania.core.common.result.DataResult
import io.github.tb18003.musicmania.core.common.result.getOrNull
import io.github.tb18003.musicmania.core.domain.repository.CatalogRepository
import io.github.tb18003.musicmania.core.domain.repository.HistoryRepository
import io.github.tb18003.musicmania.core.domain.stats.toDateRange
import io.github.tb18003.musicmania.core.model.Album
import io.github.tb18003.musicmania.core.model.Artist
import io.github.tb18003.musicmania.core.model.DateRange
import io.github.tb18003.musicmania.core.model.ItemStats
import io.github.tb18003.musicmania.core.model.TimeRange
import io.github.tb18003.musicmania.core.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import java.time.Clock
import javax.inject.Inject

/** Metadata (from Spotify, may be null when offline or unknown) plus personal stats. */
data class ItemDetail<T>(
    val metadata: T?,
    val stats: ItemStats,
)

class ObserveTrackDetailUseCase @Inject constructor(
    private val catalog: CatalogRepository,
    private val history: HistoryRepository,
    private val clock: Clock,
) {
    /** Stats are limited to [range] (the period the item was opened from); lifetime by default. */
    operator fun invoke(
        trackId: String?,
        trackName: String,
        artistName: String,
        range: TimeRange = TimeRange.LIFETIME,
    ): Flow<ItemDetail<Track>> = combine(
        metadata(trackId) { catalog.getTrack(it) },
        history.observeTrackStats(trackName, artistName, range.window(clock)),
        ::ItemDetail,
    )
}

class ObserveArtistDetailUseCase @Inject constructor(
    private val catalog: CatalogRepository,
    private val history: HistoryRepository,
    private val clock: Clock,
) {
    operator fun invoke(artistId: String?, artistName: String, range: TimeRange = TimeRange.LIFETIME): Flow<ItemDetail<Artist>> =
        combine(metadata(artistId) { catalog.getArtist(it) }, history.observeArtistStats(artistName, range.window(clock)), ::ItemDetail)
}

class ObserveAlbumDetailUseCase @Inject constructor(
    private val catalog: CatalogRepository,
    private val history: HistoryRepository,
    private val clock: Clock,
) {
    operator fun invoke(
        albumId: String?,
        albumName: String,
        artistName: String,
        range: TimeRange = TimeRange.LIFETIME,
    ): Flow<ItemDetail<Album>> = combine(
        metadata(albumId) { catalog.getAlbum(it) },
        history.observeAlbumStats(albumName, artistName, range.window(clock)),
        ::ItemDetail,
    )
}

/** The absolute window of a relative range; null (no limit) for lifetime. */
private fun TimeRange.window(clock: Clock): DateRange? = if (this == TimeRange.LIFETIME) null else toDateRange(clock)

private fun <T> metadata(id: String?, load: suspend (String) -> DataResult<T>): Flow<T?> = flow {
    emit(null)
    if (id != null) load(id).getOrNull()?.let { emit(it) }
}
