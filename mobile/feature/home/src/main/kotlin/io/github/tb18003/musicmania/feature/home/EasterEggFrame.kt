/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.decode.BitmapFactoryDecoder
import coil3.request.ImageRequest
import io.github.tb18003.musicmania.core.designsystem.theme.LocalReduceMotion
import io.github.tb18003.musicmania.core.model.EasterEgg

/**
 * Wraps the now-playing card: when the track triggers an easter egg, a faint glow breathes behind
 * the card's corner and a tiny emoji wiggles there now and then; tapping the emoji reveals what the
 * easter egg shows below the card (picture or GIF, text, or both). Both loops are ambient: off with
 * reduced motion and once opened.
 */
@Composable
internal fun EasterEggFrame(
    easterEgg: EasterEgg?,
    modifier: Modifier = Modifier,
    contents: Map<String, EasterEggContent> = easterEggContents + PrivateEasterEggs.contents,
    content: @Composable () -> Unit,
) {
    val egg = easterEgg?.let { contents[it.id] }
    val reduceMotion = LocalReduceMotion.current
    var open by rememberSaveable(easterEgg?.id) { mutableStateOf(false) }
    val animate = egg != null && !reduceMotion && !open
    Column(modifier) {
        Box {
            if (egg != null) Glow(animate, Modifier.matchParentSize())
            content()
            if (egg != null) {
                EggButton(egg, animate, onClick = { open = !open }, modifier = Modifier.align(Alignment.TopEnd))
            }
        }
        AnimatedVisibility(
            visible = egg != null && open,
            enter = if (reduceMotion) EnterTransition.None else expandVertically() + fadeIn(),
            exit = if (reduceMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
        ) {
            // Keep the last content while the reveal collapses after the track changes.
            if (egg != null) EggReveal(egg, reduceMotion)
        }
    }
}

@Composable
private fun Glow(animate: Boolean, modifier: Modifier) {
    val glowColor = MaterialTheme.colorScheme.tertiary
    val breath = if (animate) {
        val value by rememberInfiniteTransition(label = "glow").animateFloat(
            initialValue = GLOW_MIN,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(GLOW_MS), RepeatMode.Reverse),
            label = "breath",
        )
        value
    } else {
        GLOW_MIN
    }
    Box(
        modifier.drawBehind {
            drawCircle(
                Brush.radialGradient(
                    listOf(glowColor.copy(alpha = GLOW_ALPHA * breath), Color.Transparent),
                    center = Offset(size.width, 0f),
                    radius = size.height,
                ),
                radius = size.height,
                center = Offset(size.width, 0f),
            )
        },
    )
}

@Composable
private fun EggButton(egg: EasterEggContent, animate: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val tilt = if (animate) {
        val value by rememberInfiniteTransition(label = "wiggle").animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = WIGGLE_CYCLE_MS
                    0f at 0
                    -WIGGLE_DEGREES at WIGGLE_STEP_MS
                    WIGGLE_DEGREES at WIGGLE_STEP_MS * 2
                    -WIGGLE_DEGREES / 2 at WIGGLE_STEP_MS * 3
                    0f at WIGGLE_STEP_MS * 4
                },
            ),
            label = "tilt",
        )
        value
    } else {
        0f
    }
    val description = stringResource(egg.teaser)
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(egg.emoji, fontSize = 16.sp, modifier = Modifier.graphicsLayer { rotationZ = tilt })
    }
}

@Composable
private fun EggReveal(egg: EasterEggContent, reduceMotion: Boolean) {
    Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
        egg.media?.let { media -> EggMedia(media, reduceMotion) }
        egg.message?.let { message ->
            Text(
                stringResource(message),
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = if (egg.media != null) 8.dp else 0.dp),
            )
        }
    }
}

@Composable
private fun EggMedia(media: EasterEggMedia, reduceMotion: Boolean) {
    val context = LocalContext.current
    val request = ImageRequest.Builder(context)
        .data(
            when (media) {
                is EasterEggMedia.Image -> media.resId
                is EasterEggMedia.Gif -> media.resId
            },
        )
        // With reduced motion a GIF is decoded as a still picture: its first frame.
        .apply { if (reduceMotion && media is EasterEggMedia.Gif) decoderFactory(BitmapFactoryDecoder.Factory()) }
        .build()
    AsyncImage(
        model = request,
        contentDescription = stringResource(media.description),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = MEDIA_MAX_HEIGHT.dp)
            .clip(MaterialTheme.shapes.large),
    )
}

private const val GLOW_MIN = 0.35f
private const val GLOW_ALPHA = 0.45f
private const val GLOW_MS = 1_800
private const val WIGGLE_DEGREES = 14f
private const val WIGGLE_STEP_MS = 120
private const val WIGGLE_CYCLE_MS = 3_600
private const val MEDIA_MAX_HEIGHT = 280
