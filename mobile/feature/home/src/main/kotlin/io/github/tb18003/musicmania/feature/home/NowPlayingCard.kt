/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tb18003.musicmania.core.designsystem.component.EqualizerBars
import io.github.tb18003.musicmania.core.designsystem.component.VinylRecord
import io.github.tb18003.musicmania.core.designsystem.component.bouncyClickable
import io.github.tb18003.musicmania.core.model.NowPlaying
import io.github.tb18003.musicmania.core.ui.Formatters
import io.github.tb18003.musicmania.core.ui.rememberArtworkColors

/**
 * Live "now playing" card. The API is polled every ~10 s; in between, progress is
 * interpolated every frame so the bar moves smoothly. The card tints itself with
 * the artwork's palette and the artwork spins as a vinyl record while music plays.
 */
@Composable
internal fun NowPlayingCard(nowPlaying: NowPlaying, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val track = nowPlaying.track
    val colors = rememberArtworkColors(track.album.imageUrl, track.name)
    var progressMs by remember(nowPlaying) { mutableLongStateOf(nowPlaying.progressMs) }
    // The bar reads progressMs while drawing; the label only recomposes when the second changes.
    val elapsedSeconds by remember(nowPlaying) { derivedStateOf { progressMs / MILLIS_PER_SECOND } }
    LaunchedEffect(nowPlaying) {
        if (!nowPlaying.isPlaying) return@LaunchedEffect
        // Infinite-animation frames honour InfiniteAnimationPolicy (paused in UI tests).
        val start = withInfiniteAnimationFrameMillis { it }
        while (progressMs < track.durationMs) {
            withInfiniteAnimationFrameMillis { frame ->
                progressMs = (nowPlaying.progressMs + frame - start).coerceAtMost(track.durationMs)
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(colors.map { it.copy(alpha = 0.55f) } + MaterialTheme.colorScheme.surfaceContainer))
            .bouncyClickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = track,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
                label = "artwork",
            ) { current ->
                VinylRecord(
                    imageUrl = current.album.imageUrl,
                    title = current.name,
                    spinning = nowPlaying.isPlaying,
                    modifier = Modifier.size(84.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EqualizerBars(color = Color.White, playing = nowPlaying.isPlaying)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (nowPlaying.isPlaying) R.string.feature_home_now_playing else R.string.feature_home_paused),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    track.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artistNames,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (track.durationMs > 0) progressMs.toFloat() / track.durationMs else 0f },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeCap = StrokeCap.Round,
                    drawStopIndicator = {},
                )
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text(
                        Formatters.trackDuration(elapsedSeconds * MILLIS_PER_SECOND),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        Formatters.trackDuration(track.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

private const val MILLIS_PER_SECOND = 1_000L
