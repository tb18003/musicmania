/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import type { PlayEvent } from '$lib/model/music'
import { localDateOf, type DateRange, type LocalDate } from './dates'
import { STREAM_MS, type Accumulator } from './stats'

/** A run of streams with no pause longer than 30 minutes between them. */
export interface ListeningSession {
  readonly start: number
  readonly end: number
  readonly streams: number
}

export interface SessionStats {
  readonly count: number
  readonly averageMs: number
  readonly longest: ListeningSession | null
  /** Local hour (0-23) most sessions start at; null without sessions. */
  readonly typicalStartHour: number | null
}

/** A track played over and over: its most streams inside any 7 consecutive days. */
export interface Obsession {
  readonly trackName: string
  readonly artistName: string
  readonly imageUrl: string | null
  readonly streams: number
  /** Local date of the first stream of that busiest week. */
  readonly weekStart: LocalDate
}

/** An artist you came back to after a long time without playing them. */
export interface Rediscovery {
  readonly artistName: string
  readonly imageUrl: string | null
  readonly daysAway: number
  readonly returnedOn: LocalDate
}

export interface ListeningStories {
  readonly sessions: SessionStats
  readonly obsessions: readonly Obsession[]
  readonly rediscoveries: readonly Rediscovery[]
}

/** How epoch millis become local hours and dates (injectable so tests can pin the time zone). */
export interface LocalTime {
  hourOf(epochMs: number): number
  dateOf(epochMs: number): LocalDate
}

const deviceTime: LocalTime = {
  hourOf: (epochMs) => new Date(epochMs).getHours(),
  dateOf: localDateOf,
}

const SESSION_GAP_MS = 30 * 60_000
const MIN_SESSION_STREAMS = 2
const DAY_MS = 86_400_000
const WEEK_MS = 7 * DAY_MS
const AWAY_MS = 90 * DAY_MS
const MIN_OBSESSION_STREAMS = 5
const TOP = 3

/** Code-point order, like Kotlin's String.compareTo (localeCompare would differ between engines). */
const compare = (a: string, b: string) => (a < b ? -1 : a > b ? 1 : 0)

/**
 * Port of ListeningStoriesAccumulator.kt (same rules, same test cases). Feed it every play, oldest
 * first, from the start of the history up to the end of the window: rediscoveries need the past.
 * Only streams (30 s or more) count; a stream starts `msPlayed` before `playedAt` (its end).
 */
export class ListeningStoriesAccumulator implements Accumulator<ListeningStories> {
  #sessionStart = 0
  #sessionEnd = 0
  #sessionStreams = 0
  readonly #sessions: ListeningSession[] = []
  readonly #recentByTrack = new Map<string, number[]>()
  readonly #bestByTrack = new Map<string, Obsession>()
  readonly #lastByArtist = new Map<string, number>()
  readonly #returnsByArtist = new Map<string, Rediscovery>()

  constructor(
    private readonly window: DateRange,
    private readonly time: LocalTime = deviceTime,
  ) {}

  add(play: PlayEvent) {
    if (play.msPlayed < STREAM_MS) return
    const at = play.playedAt
    if (at >= this.window.end) return
    const inWindow = at >= this.window.start
    this.#trackReturn(play, at, inWindow)
    if (!inWindow) return
    this.#trackSession(at - play.msPlayed, at)
    this.#trackObsession(play, at)
  }

  #trackSession(start: number, end: number) {
    if (this.#sessionStreams > 0 && start - this.#sessionEnd <= SESSION_GAP_MS) {
      this.#sessionEnd = Math.max(this.#sessionEnd, end)
      this.#sessionStreams++
      return
    }
    this.#closeSession()
    this.#sessionStart = start
    this.#sessionEnd = end
    this.#sessionStreams = 1
  }

  #closeSession() {
    if (this.#sessionStreams >= MIN_SESSION_STREAMS) {
      this.#sessions.push({ start: this.#sessionStart, end: this.#sessionEnd, streams: this.#sessionStreams })
    }
    this.#sessionStreams = 0
  }

  #trackObsession(play: PlayEvent, at: number) {
    const key = `${play.trackName}\u0000${play.artistName}`
    const recent = this.#recentByTrack.get(key) ?? []
    recent.push(at)
    while ((recent[0] ?? at) <= at - WEEK_MS) recent.shift()
    this.#recentByTrack.set(key, recent)
    const best = this.#bestByTrack.get(key)
    if (!best || recent.length > best.streams) {
      this.#bestByTrack.set(key, {
        trackName: play.trackName,
        artistName: play.artistName,
        imageUrl: play.imageUrl ?? best?.imageUrl ?? null,
        streams: recent.length,
        weekStart: this.time.dateOf(recent[0] ?? at),
      })
    }
  }

  #trackReturn(play: PlayEvent, at: number, inWindow: boolean) {
    const previous = this.#lastByArtist.get(play.artistName)
    this.#lastByArtist.set(play.artistName, at)
    if (!inWindow || previous === undefined || at - previous < AWAY_MS) return
    const daysAway = Math.floor((at - previous) / DAY_MS)
    const best = this.#returnsByArtist.get(play.artistName)
    if (!best || daysAway > best.daysAway) {
      this.#returnsByArtist.set(play.artistName, {
        artistName: play.artistName,
        imageUrl: play.imageUrl,
        daysAway,
        returnedOn: this.time.dateOf(at),
      })
    }
  }

  result(): ListeningStories {
    this.#closeSession()
    const sessions = this.#sessions
    const duration = (s: ListeningSession) => s.end - s.start
    // Longest first; on a tie, the earliest.
    const longest = sessions.reduce<ListeningSession | null>(
      (best, s) => (!best || duration(s) > duration(best) ? s : best),
      null,
    )
    const hours = new Map<number, number>()
    for (const s of sessions) {
      const hour = this.time.hourOf(s.start)
      hours.set(hour, (hours.get(hour) ?? 0) + 1)
    }
    const typical = [...hours.entries()].sort(([ha, ca], [hb, cb]) => cb - ca || ha - hb)[0]
    return {
      sessions: {
        count: sessions.length,
        averageMs:
          sessions.length === 0 ? 0 : Math.floor(sessions.reduce((sum, s) => sum + duration(s), 0) / sessions.length),
        longest,
        typicalStartHour: typical ? typical[0] : null,
      },
      obsessions: [...this.#bestByTrack.values()]
        .filter((o) => o.streams >= MIN_OBSESSION_STREAMS)
        .sort((a, b) => b.streams - a.streams || compare(a.weekStart, b.weekStart) || compare(a.trackName, b.trackName))
        .slice(0, TOP),
      rediscoveries: [...this.#returnsByArtist.values()]
        .sort((a, b) => b.daysAway - a.daysAway || compare(a.artistName, b.artistName))
        .slice(0, TOP),
    }
  }
}
