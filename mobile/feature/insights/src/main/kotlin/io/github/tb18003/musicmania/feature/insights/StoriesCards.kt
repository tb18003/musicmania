/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.tb18003.musicmania.core.designsystem.component.AnimatedCounter
import io.github.tb18003.musicmania.core.designsystem.component.Artwork
import io.github.tb18003.musicmania.core.designsystem.theme.StatNumberStyle
import io.github.tb18003.musicmania.core.model.Obsession
import io.github.tb18003.musicmania.core.model.Rediscovery
import io.github.tb18003.musicmania.core.model.SessionStats
import io.github.tb18003.musicmania.core.ui.Formatters
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun SessionsCard(sessions: SessionStats, modifier: Modifier = Modifier) {
    InsightCard(stringResource(R.string.feature_insights_sessions), modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                AnimatedCounter(
                    sessions.count.toLong(),
                    style = StatNumberStyle.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize),
                )
                Text(stringResource(R.string.feature_insights_sessions_count), style = MaterialTheme.typography.labelLarge)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    durationText(sessions.averageMs),
                    style = StatNumberStyle.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize),
                )
                Text(stringResource(R.string.feature_insights_sessions_average), style = MaterialTheme.typography.labelLarge)
            }
        }
        sessions.typicalStartHour?.let { hour ->
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.feature_insights_sessions_start, "%02d:00".format(hour)),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        sessions.longest?.let { longest ->
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(
                    R.string.feature_insights_sessions_longest,
                    durationText(longest.durationMs),
                    pluralStringResource(R.plurals.feature_insights_songs, longest.streams, longest.streams),
                    Formatters.date(longest.start),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ObsessionsCard(obsessions: List<Obsession>, modifier: Modifier = Modifier) {
    InsightCard(stringResource(R.string.feature_insights_obsessions), modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            obsessions.forEach { obsession ->
                StoryRow(
                    title = obsession.trackName,
                    subtitle = obsession.artistName,
                    detail = stringResource(
                        R.string.feature_insights_obsession_detail,
                        pluralStringResource(R.plurals.feature_insights_times, obsession.streams, obsession.streams),
                        dateText(obsession.weekStart),
                    ),
                    imageUrl = obsession.imageUrl,
                    circular = false,
                )
            }
        }
    }
}

@Composable
internal fun RediscoveriesCard(rediscoveries: List<Rediscovery>, modifier: Modifier = Modifier) {
    InsightCard(stringResource(R.string.feature_insights_rediscoveries), modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rediscoveries.forEach { rediscovery ->
                StoryRow(
                    title = rediscovery.artistName,
                    subtitle = pluralStringResource(R.plurals.feature_insights_days_away, rediscovery.daysAway, rediscovery.daysAway),
                    detail = stringResource(R.string.feature_insights_returned_on, dateText(rediscovery.returnedOn)),
                    imageUrl = rediscovery.imageUrl,
                    circular = true,
                )
            }
        }
    }
}

@Composable
private fun StoryRow(title: String, subtitle: String, detail: String, imageUrl: String?, circular: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Artwork(
            imageUrl = imageUrl,
            title = title,
            shape = if (circular) CircleShape else MaterialTheme.shapes.small,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun durationText(ms: Long): String {
    val minutes = Formatters.minutes(ms)
    return if (minutes < MINUTES_PER_HOUR) {
        stringResource(R.string.feature_insights_duration_minutes, minutes)
    } else {
        stringResource(R.string.feature_insights_duration_hours, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
    }
}

private fun dateText(date: LocalDate): String = Formatters.date(date.atStartOfDay(ZoneId.systemDefault()).toInstant())

private const val MINUTES_PER_HOUR = 60
