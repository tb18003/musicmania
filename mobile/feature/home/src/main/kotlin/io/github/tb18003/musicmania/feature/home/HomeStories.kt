/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tb18003.musicmania.core.designsystem.component.Artwork
import io.github.tb18003.musicmania.core.designsystem.component.bouncyClickable
import io.github.tb18003.musicmania.core.designsystem.component.staggeredEntrance
import io.github.tb18003.musicmania.core.model.OnThisDay
import io.github.tb18003.musicmania.core.model.TrackPlayCount
import io.github.tb18003.musicmania.core.ui.Formatters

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
