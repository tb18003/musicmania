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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tb18003.musicmania.core.designsystem.component.Artwork
import io.github.tb18003.musicmania.core.designsystem.component.bouncyClickable
import io.github.tb18003.musicmania.core.designsystem.component.staggeredEntrance
import io.github.tb18003.musicmania.core.designsystem.theme.LocalReduceMotion
import io.github.tb18003.musicmania.core.model.EasterEgg
import io.github.tb18003.musicmania.core.model.OnThisDay
import io.github.tb18003.musicmania.core.model.TrackPlayCount
import io.github.tb18003.musicmania.core.ui.Formatters

/**
 * Wraps the now-playing card: when the track triggers an easter egg, a faint glow breathes behind
 * the card's corner and a tiny emoji wiggles there now and then; tapping the emoji reveals the
 * message below the card. Both loops are ambient: off with reduced motion and once opened.
 */
@Composable
internal fun EasterEggFrame(easterEgg: EasterEgg?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    var open by rememberSaveable(easterEgg) { mutableStateOf(false) }
    val animate = easterEgg != null && !reduceMotion && !open
    val glowColor = MaterialTheme.colorScheme.tertiary
    Column(modifier) {
        Box {
            if (easterEgg != null) {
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
                    Modifier.matchParentSize().drawBehind {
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
            content()
            if (easterEgg != null) {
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
                val description = stringResource(R.string.feature_home_easter_egg_teaser)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { open = !open }
                        .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        EMOJI.getValue(easterEgg),
                        fontSize = 16.sp,
                        modifier = Modifier.graphicsLayer { rotationZ = tilt },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = easterEgg != null && open,
            enter = if (reduceMotion) EnterTransition.None else expandVertically() + fadeIn(),
            exit = if (reduceMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
        ) {
            Text(
                stringResource(R.string.feature_home_easter_egg_smiths),
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp),
            )
        }
    }
}

private val EMOJI = mapOf(EasterEgg.SMITHS to "\uD83C\uDFAC")
private const val GLOW_MIN = 0.35f
private const val GLOW_ALPHA = 0.45f
private const val GLOW_MS = 1_800
private const val WIGGLE_DEGREES = 14f
private const val WIGGLE_STEP_MS = 120
private const val WIGGLE_CYCLE_MS = 3_600

/** "A year ago you were listening to…": one card per year back, most recent first. */
@Composable
internal fun OnThisDayCarousel(memories: List<OnThisDay>, onClick: (TrackPlayCount) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        itemsIndexed(memories, key = { _, memory -> memory.yearsAgo }) { index, memory ->
            val track = memory.track
            Column(
                Modifier
                    .width(CARD_WIDTH.dp)
                    .staggeredEntrance(index)
                    .bouncyClickable(onClick = { onClick(track) }),
            ) {
                Artwork(
                    imageUrl = track.imageUrl,
                    title = track.trackName,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.size(CARD_WIDTH.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    pluralStringResource(R.plurals.feature_home_years_ago, memory.yearsAgo, memory.yearsAgo),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(track.trackName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${track.artistName} · ${pluralStringResource(
                        io.github.tb18003.musicmania.core.ui.R.plurals.core_ui_streams,
                        track.streams,
                        Formatters.number(track.streams.toLong()),
                    )}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val CARD_WIDTH = 148
