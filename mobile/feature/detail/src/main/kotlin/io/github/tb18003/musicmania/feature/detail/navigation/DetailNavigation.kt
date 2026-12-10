/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.detail.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import io.github.tb18003.musicmania.core.designsystem.theme.ProvideEntranceOnce
import io.github.tb18003.musicmania.core.model.TimeRange
import io.github.tb18003.musicmania.core.ui.ProvideNavAnimatedScope
import io.github.tb18003.musicmania.feature.detail.DetailKind
import io.github.tb18003.musicmania.feature.detail.DetailRoute
import kotlinx.serialization.Serializable

/**
 * Type-safe route. Property names match [io.github.tb18003.musicmania.feature.detail.DetailViewModel]
 * argument keys. The image URL travels along so the shared element shows instantly.
 */
@Serializable
data class DetailDestination(
    val kind: String,
    val id: String? = null,
    val name: String,
    val artist: String = "",
    val imageUrl: String? = null,
    /** [TimeRange] name the stats are limited to; null means lifetime. */
    val range: String? = null,
)

fun NavController.navigateToTrack(id: String?, name: String, artist: String, imageUrl: String?, range: TimeRange? = null) =
    navigate(DetailDestination(DetailKind.TRACK.key, id, name, artist, imageUrl, range?.name))

fun NavController.navigateToArtist(id: String?, name: String, imageUrl: String?, range: TimeRange? = null) =
    navigate(DetailDestination(DetailKind.ARTIST.key, id, name, "", imageUrl, range?.name))

fun NavController.navigateToAlbum(id: String?, name: String, artist: String, imageUrl: String?, range: TimeRange? = null) =
    navigate(DetailDestination(DetailKind.ALBUM.key, id, name, artist, imageUrl, range?.name))

fun NavGraphBuilder.detailScreen(onBack: () -> Unit) {
    composable<DetailDestination> { entry ->
        // Keyed per item: each track/artist/album animates the first time it is opened in the session.
        val destination = entry.toRoute<DetailDestination>()
        ProvideEntranceOnce("detail|${destination.kind}|${destination.id ?: destination.name}") {
            ProvideNavAnimatedScope { DetailRoute(onBack) }
        }
    }
}
