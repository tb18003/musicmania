/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.top

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.tb18003.musicmania.core.designsystem.component.Artwork
import io.github.tb18003.musicmania.core.designsystem.component.SegmentedSelector
import io.github.tb18003.musicmania.core.designsystem.component.staggeredEntrance
import io.github.tb18003.musicmania.core.designsystem.theme.DisplayFontFamily
import io.github.tb18003.musicmania.core.ui.EmptyState
import io.github.tb18003.musicmania.core.ui.labelRes
import io.github.tb18003.musicmania.core.ui.shareImage
import kotlinx.coroutines.launch

@Composable
fun CoverWallRoute(onBack: () -> Unit, viewModel: CoverWallViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    CoverWallScreen(
        state = state,
        onBack = onBack,
        onSelectCoverCount = viewModel::selectCoverCount,
        onShare = { scope.launch { shareImage(context, layer.toImageBitmap().asAndroidBitmap(), "musicmania_cover_wall") } },
        cardModifier = Modifier.drawWithContent {
            // Record the card into a GraphicsLayer so it can be exported as a bitmap.
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        },
    )
}

/** Stateless: [cardModifier] lets the route capture the card for sharing. */
@Composable
fun CoverWallScreen(
    state: CoverWallUiState,
    onBack: () -> Unit,
    onSelectCoverCount: (Int) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    cardModifier: Modifier = Modifier,
) {
    val kind = stringResource(state.tab.kindRes())
    val period = stringResource(state.range.labelRes())
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.feature_top_back))
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(stringResource(R.string.feature_top_wall_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    "$kind · $period",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val tiles = state.tiles
        when {
            tiles == null -> Unit
            tiles.isEmpty() -> EmptyState(
                title = stringResource(R.string.feature_top_empty_title),
                message = stringResource(R.string.feature_top_empty_message),
            )
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
            ) {
                SegmentedSelector(
                    options = CoverWallUiState.COVER_COUNTS.map { pluralStringResource(R.plurals.feature_top_wall_count, it, it) },
                    selectedIndex = CoverWallUiState.COVER_COUNTS.indexOf(state.coverCount).coerceAtLeast(0),
                    onSelect = { onSelectCoverCount(CoverWallUiState.COVER_COUNTS[it]) },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.feature_top_wall_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                Box(cardModifier) { CoverWallCard(tiles, state.mosaic, kind, period) }
                Spacer(Modifier.height(20.dp))
                Button(onClick = onShare) {
                    Icon(Icons.Rounded.Share, null)
                    Text(stringResource(R.string.feature_top_wall_share), modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Brand card exported as an image: always dark so it looks the same in both themes. */
@Composable
private fun CoverWallCard(tiles: List<CoverTile>, mosaic: CoverMosaic, kind: String, period: String) {
    Column(
        Modifier
            .widthIn(max = CARD_MAX_WIDTH.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(CARD_BACKGROUND)
            .padding(TILE_GAP.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = TILE_GAP.dp
            val cell = (maxWidth - gap * (mosaic.columns - 1)) / mosaic.columns
            Box(Modifier.fillMaxWidth().height(cell * mosaic.rows + gap * (mosaic.rows - 1).coerceAtLeast(0))) {
                mosaic.cells.forEachIndexed { order, placed ->
                    val side = cell * placed.span + gap * (placed.span - 1)
                    val tileModifier = Modifier
                        .offset(x = (cell + gap) * placed.column, y = (cell + gap) * placed.row)
                        .size(side)
                        .staggeredEntrance(order)
                    val tile = placed.tile?.let(tiles::getOrNull)
                    if (tile != null) {
                        Artwork(imageUrl = tile.imageUrl, title = tile.title, shape = RectangleShape, modifier = tileModifier)
                    } else {
                        Box(tileModifier.background(EMPTY_TILE))
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(brush = Brush.linearGradient(BRAND_GRADIENT))) { append("MusicMania") }
                },
                fontFamily = DisplayFontFamily,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                "$kind · $period",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = CAPTION_ALPHA),
            )
        }
    }
}

private fun TopTab.kindRes(): Int = when (this) {
    TopTab.TRACKS -> R.string.feature_top_wall_kind_tracks
    TopTab.ARTISTS -> R.string.feature_top_wall_kind_artists
    TopTab.ALBUMS, TopTab.GENRES -> R.string.feature_top_wall_kind_albums
}

// The card is always dark, so the dark theme's brand gradient keeps the logo readable in both themes.
private val BRAND_GRADIENT = listOf(Color(0xFFC8FF4D), Color(0xFF4DE8FF), Color(0xFF8B7CFF))
private val CARD_BACKGROUND = Color(0xFF0B0B10)
private val EMPTY_TILE = Color(0xFF1A1A22)
private const val CARD_MAX_WIDTH = 380
private const val TILE_GAP = 3
private const val CAPTION_ALPHA = 0.7f
