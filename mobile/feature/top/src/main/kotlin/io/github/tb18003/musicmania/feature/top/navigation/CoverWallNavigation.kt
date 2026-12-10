/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.top.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import io.github.tb18003.musicmania.core.designsystem.theme.ProvideEntranceOnce
import io.github.tb18003.musicmania.core.model.TimeRange
import io.github.tb18003.musicmania.feature.top.CoverWallRoute
import io.github.tb18003.musicmania.feature.top.TopTab
import kotlinx.serialization.Serializable

/** Property names match the [io.github.tb18003.musicmania.feature.top.CoverWallViewModel] argument keys. */
@Serializable
data class CoverWallDestination(
    val range: String,
    val tab: String,
)

fun NavController.navigateToCoverWall(range: TimeRange, tab: TopTab) = navigate(CoverWallDestination(range.name, tab.name))

fun NavGraphBuilder.coverWallScreen(onBack: () -> Unit) {
    composable<CoverWallDestination> {
        ProvideEntranceOnce("coverWall") { CoverWallRoute(onBack) }
    }
}
