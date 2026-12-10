/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.insights

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.tb18003.musicmania.core.designsystem.chart.rememberEntranceProgress
import io.github.tb18003.musicmania.core.model.Challenge
import io.github.tb18003.musicmania.core.model.ChallengeProgress
import io.github.tb18003.musicmania.core.model.WeeklyChallenges

/** This week's three challenges with their progress, and the badges collected so far. */
@Composable
internal fun ChallengesCard(challenges: WeeklyChallenges, modifier: Modifier = Modifier) {
    InsightCard(stringResource(R.string.feature_insights_challenges), modifier) {
        Text(
            pluralStringResource(R.plurals.feature_insights_challenges_days_left, challenges.daysLeft, challenges.daysLeft),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        challenges.progress.forEach { progress ->
            Spacer(Modifier.height(16.dp))
            ChallengeRow(progress)
        }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.feature_insights_badges), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Challenge.entries.forEach { challenge -> BadgeTile(challenge, challenges.badgeCount(challenge), Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                challenges.perfectWeeks > 0 -> pluralStringResource(
                    R.plurals.feature_insights_perfect_weeks,
                    challenges.perfectWeeks,
                    challenges.perfectWeeks,
                )
                challenges.earned.isEmpty() -> stringResource(R.string.feature_insights_badges_none)
                else -> stringResource(R.string.feature_insights_badges_perfect_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChallengeRow(progress: ChallengeProgress) {
    val challenge = progress.challenge
    val fraction = (progress.value.toFloat() / challenge.target).coerceIn(0f, 1f)
    val grow = rememberEntranceProgress(progress)
    val label = stringResource(
        R.string.feature_insights_challenge_progress_description,
        stringResource(challenge.titleRes()),
        progress.value.coerceAtMost(challenge.target),
        challenge.target,
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = label
        },
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) { Text(challenge.emoji(), style = MaterialTheme.typography.titleMedium) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(challenge.titleRes()),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (progress.completed) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        "${progress.value}/${challenge.target}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                pluralStringResource(challenge.goalRes(), challenge.target, challenge.target),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { fraction * grow },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = if (progress.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun BadgeTile(challenge: Challenge, count: Int, modifier: Modifier = Modifier) {
    val label = pluralStringResource(R.plurals.feature_insights_badge_description, count, stringResource(challenge.titleRes()), count)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = label },
    ) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                challenge.emoji(),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.alpha(if (count > 0) 1f else LOCKED_ALPHA),
            )
            Text(
                "×$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(challenge.titleRes()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

private fun Challenge.emoji(): String = when (this) {
    Challenge.EXPLORER -> "🧭" // compass
    Challenge.VARIETY -> "🎨" // palette
    Challenge.CONSISTENCY -> "📅" // calendar
}

private fun Challenge.titleRes(): Int = when (this) {
    Challenge.EXPLORER -> R.string.feature_insights_challenge_explorer
    Challenge.VARIETY -> R.string.feature_insights_challenge_variety
    Challenge.CONSISTENCY -> R.string.feature_insights_challenge_consistency
}

private fun Challenge.goalRes(): Int = when (this) {
    Challenge.EXPLORER -> R.plurals.feature_insights_challenge_explorer_goal
    Challenge.VARIETY -> R.plurals.feature_insights_challenge_variety_goal
    Challenge.CONSISTENCY -> R.plurals.feature_insights_challenge_consistency_goal
}

private const val LOCKED_ALPHA = 0.35f
