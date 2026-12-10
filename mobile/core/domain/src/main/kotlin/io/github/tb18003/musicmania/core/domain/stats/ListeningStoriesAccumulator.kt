/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.core.domain.stats

import io.github.tb18003.musicmania.core.model.DateRange
import io.github.tb18003.musicmania.core.model.ListeningSession
import io.github.tb18003.musicmania.core.model.ListeningStories
import io.github.tb18003.musicmania.core.model.Obsession
import io.github.tb18003.musicmania.core.model.PlayEvent
import io.github.tb18003.musicmania.core.model.Rediscovery
import io.github.tb18003.musicmania.core.model.SessionStats
import java.time.Instant
import java.time.ZoneId

/**
 * Sessions, obsessions and rediscoveries of [window], fed one play at a time, oldest first, from the
 * start of the history up to the end of the window (rediscoveries need what came before).
 * Port shared with `stories.ts` in the web app: same rules, same test cases.
 *
 * Only streams (plays of 30 s or more) count.
 * - **Sessions**: streams whose start is at most 30 min after the previous one ended; a session
 *   needs at least 2 streams. A stream starts `msPlayed` before `playedAt` (its end).
 * - **Obsessions**: per track, the most streams inside any 7 consecutive days (at least 5); top 3.
 * - **Rediscoveries**: an artist streamed in the window after at least 90 days without them; the
 *   longest absence per artist, top 3.
 */
class ListeningStoriesAccumulator(
    private val window: DateRange,
    private val zone: ZoneId,
) {
    private val windowStart = window.start.toEpochMilli()
    private val windowEnd = window.endExclusive.toEpochMilli()

    private var sessionStart = 0L
    private var sessionEnd = 0L
    private var sessionStreams = 0
    private val sessions = mutableListOf<ListeningSession>()

    private val recentByTrack = HashMap<String, ArrayDeque<Long>>()
    private val bestByTrack = HashMap<String, Obsession>()

    private val lastByArtist = HashMap<String, Long>()
    private val returnsByArtist = HashMap<String, Rediscovery>()

    fun add(play: PlayEvent) {
        if (play.msPlayed < STREAM_MS) return
        val at = play.playedAt.toEpochMilli()
        if (at >= windowEnd) return
        val inWindow = at >= windowStart
        trackReturn(play, at, inWindow)
        if (!inWindow) return
        trackSession(at - play.msPlayed, at)
        trackObsession(play, at)
    }

    private fun trackSession(start: Long, end: Long) {
        if (sessionStreams > 0 && start - sessionEnd <= SESSION_GAP_MS) {
            sessionEnd = maxOf(sessionEnd, end)
            sessionStreams++
            return
        }
        closeSession()
        sessionStart = start
        sessionEnd = end
        sessionStreams = 1
    }

    private fun closeSession() {
        if (sessionStreams >= MIN_SESSION_STREAMS) {
            sessions += ListeningSession(Instant.ofEpochMilli(sessionStart), Instant.ofEpochMilli(sessionEnd), sessionStreams)
        }
        sessionStreams = 0
    }

    private fun trackObsession(play: PlayEvent, at: Long) {
        val key = "${play.trackName}\u0000${play.artistName}"
        val recent = recentByTrack.getOrPut(key) { ArrayDeque() }
        recent.addLast(at)
        while (recent.first() <= at - WEEK_MS) recent.removeFirst()
        val best = bestByTrack[key]
        if (best == null || recent.size > best.streams) {
            bestByTrack[key] = Obsession(
                trackName = play.trackName,
                artistName = play.artistName,
                imageUrl = play.imageUrl ?: best?.imageUrl,
                streams = recent.size,
                weekStart = Instant.ofEpochMilli(recent.first()).atZone(zone).toLocalDate(),
            )
        }
    }

    private fun trackReturn(play: PlayEvent, at: Long, inWindow: Boolean) {
        val previous = lastByArtist.put(play.artistName, at)
        if (!inWindow || previous == null || at - previous < AWAY_MS) return
        val daysAway = ((at - previous) / DAY_MS).toInt()
        val best = returnsByArtist[play.artistName]
        if (best == null || daysAway > best.daysAway) {
            returnsByArtist[play.artistName] = Rediscovery(
                artistName = play.artistName,
                imageUrl = play.imageUrl,
                daysAway = daysAway,
                returnedOn = Instant.ofEpochMilli(at).atZone(zone).toLocalDate(),
            )
        }
    }

    fun result(): ListeningStories {
        closeSession()
        val longest = sessions.maxWithOrNull(compareBy<ListeningSession> { it.durationMs }.thenByDescending { it.start })
        val typicalHour = sessions
            .groupingBy { it.start.atZone(zone).hour }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .firstOrNull()
            ?.key
        val stats = SessionStats(
            count = sessions.size,
            averageMs = if (sessions.isEmpty()) 0 else sessions.sumOf { it.durationMs } / sessions.size,
            longest = longest,
            typicalStartHour = typicalHour,
        )
        return ListeningStories(
            sessions = stats,
            obsessions = bestByTrack.values
                .filter { it.streams >= MIN_OBSESSION_STREAMS }
                .sortedWith(compareByDescending<Obsession> { it.streams }.thenBy { it.weekStart }.thenBy { it.trackName })
                .take(TOP),
            rediscoveries = returnsByArtist.values
                .sortedWith(compareByDescending<Rediscovery> { it.daysAway }.thenBy { it.artistName })
                .take(TOP),
        )
    }

    private companion object {
        const val STREAM_MS = 30_000L
        const val SESSION_GAP_MS = 30 * 60_000L
        const val MIN_SESSION_STREAMS = 2
        const val DAY_MS = 86_400_000L
        const val WEEK_MS = 7 * DAY_MS
        const val AWAY_MS = 90 * DAY_MS
        const val MIN_OBSESSION_STREAMS = 5
        const val TOP = 3
    }
}
