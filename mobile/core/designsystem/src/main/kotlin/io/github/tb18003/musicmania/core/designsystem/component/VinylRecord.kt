/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.designsystem.component

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import io.github.tb18003.musicmania.core.designsystem.theme.LocalReduceMotion

/**
 * A vinyl record with the artwork as its label. It turns at 33⅓ rpm while [spinning] and stops
 * where it is when paused (the angle survives recomposition and process death). With reduce
 * motion it stays still. The light reflection is drawn on top and does not turn, as on a real
 * record, so the spin reads through the label.
 */
@Composable
fun VinylRecord(imageUrl: String?, title: String, spinning: Boolean, modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    var angle by rememberSaveable { mutableFloatStateOf(0f) }
    LaunchedEffect(spinning, reduceMotion) {
        if (!spinning || reduceMotion) return@LaunchedEffect
        // Infinite-animation frames honour InfiniteAnimationPolicy (paused in UI tests).
        var last = withInfiniteAnimationFrameMillis { it }
        while (true) {
            withInfiniteAnimationFrameMillis { now ->
                angle = (angle + (now - last) * DEGREES_PER_MS) % FULL_TURN
                last = now
            }
        }
    }
    Box(modifier.aspectRatio(1f)) {
        // Read in the layer block: turning the record redraws it without recomposing.
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = angle }) {
            Canvas(Modifier.fillMaxSize()) { drawDisc() }
            Artwork(
                imageUrl = imageUrl,
                title = title,
                shape = CircleShape,
                modifier = Modifier.fillMaxSize(LABEL_FRACTION).align(Alignment.Center),
            )
        }
        Canvas(Modifier.fillMaxSize()) { drawSpindleAndSheen() }
    }
}

private fun DrawScope.drawDisc() {
    val radius = size.minDimension / 2
    drawCircle(VINYL)
    // Grooves: fine concentric rings between the label and the rim.
    val first = radius * LABEL_FRACTION + radius * GROOVE_MARGIN
    val last = radius * (1f - GROOVE_MARGIN)
    val step = (last - first) / GROOVES
    repeat(GROOVES + 1) { index ->
        drawCircle(
            color = GROOVE.copy(alpha = if (index % 2 == 0) GROOVE_ALPHA else GROOVE_ALPHA / 2),
            radius = first + step * index,
            style = Stroke(width = radius * GROOVE_WIDTH),
        )
    }
    drawCircle(RIM, radius = radius * (1f - RIM_WIDTH / 2), style = Stroke(width = radius * RIM_WIDTH))
}

private fun DrawScope.drawSpindleAndSheen() {
    val radius = size.minDimension / 2
    drawCircle(
        brush = Brush.sweepGradient(
            0f to Color.Transparent,
            SHEEN_START to Color.Transparent,
            SHEEN_PEAK to Color.White.copy(alpha = SHEEN_ALPHA),
            SHEEN_END to Color.Transparent,
            SHEEN_START + HALF_TURN_FRACTION to Color.Transparent,
            SHEEN_PEAK + HALF_TURN_FRACTION to Color.White.copy(alpha = SHEEN_ALPHA / 2),
            SHEEN_END + HALF_TURN_FRACTION to Color.Transparent,
            1f to Color.Transparent,
            center = center,
        ),
        radius = radius,
    )
    drawCircle(VINYL, radius = radius * SPINDLE_FRACTION)
    drawCircle(RIM, radius = radius * SPINDLE_FRACTION, style = Stroke(width = radius * GROOVE_WIDTH * 2))
}

/** 33⅓ revolutions per minute. */
private const val DEGREES_PER_MS = 360f * (100f / 3f) / 60_000f
private const val FULL_TURN = 360f
private const val LABEL_FRACTION = 0.56f
private const val SPINDLE_FRACTION = 0.05f
private const val GROOVES = 9
private const val GROOVE_MARGIN = 0.05f
private const val GROOVE_WIDTH = 0.012f
private const val GROOVE_ALPHA = 0.14f
private const val RIM_WIDTH = 0.025f
private const val SHEEN_START = 0.04f
private const val SHEEN_PEAK = 0.1f
private const val SHEEN_END = 0.17f
private const val HALF_TURN_FRACTION = 0.5f
private const val SHEEN_ALPHA = 0.16f
private val VINYL = Color(0xFF101014)
private val GROOVE = Color(0xFF8A8A99)
private val RIM = Color(0xFF26262E)
