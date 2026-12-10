/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import type { PlayEvent } from '$lib/model/music'
import { play as basePlay } from '$testing/fixtures'
import { ListeningStoriesAccumulator, type ListeningStories, type LocalTime } from './stories'

// Same cases as ListeningStoriesAccumulatorTest.kt, pinned to UTC like the Android test.
const DAY = 86_400_000
const T0 = Date.UTC(2026, 0, 1)
const utc: LocalTime = {
  hourOf: (ms) => new Date(ms).getUTCHours(),
  dateOf: (ms) => new Date(ms).toISOString().slice(0, 10),
}

const at = (days: number, time = '12:00:00') => {
  const [h, m, s] = time.split(':').map(Number)
  return T0 + days * DAY + ((h ?? 0) * 3600 + (m ?? 0) * 60 + (s ?? 0)) * 1000
}

const play = (track: string, artist: string, playedAt: number, msPlayed = 200_000): PlayEvent =>
  basePlay({ trackId: null, trackName: track, artistName: artist, imageUrl: `img:${track}`, playedAt, msPlayed })

function stories([from, to]: [number, number], plays: PlayEvent[]): ListeningStories {
  const accumulator = new ListeningStoriesAccumulator({ start: T0 + from * DAY, end: T0 + to * DAY }, utc)
  for (const p of [...plays].sort((a, b) => a.playedAt - b.playedAt)) accumulator.add(p)
  return accumulator.result()
}

describe('ListeningStoriesAccumulator', () => {
  it('sessions join streams up to 30 minutes apart and need two streams', () => {
    const { sessions } = stories(
      [0, 200],
      [
        // Session A: 09:56:40 → 10:06:40, three back-to-back streams.
        play('a1', 'X', at(0, '10:00:00')),
        play('a2', 'X', at(0, '10:03:20')),
        play('a3', 'X', at(0, '10:06:40')),
        play('skip', 'X', at(0, '10:07:00'), 10_000), // under 30 s: ignored
        // Session B: starts 10:56:40 (50 min later), the next stream starts 16:40 after it ended.
        play('b1', 'X', at(0, '11:00:00')),
        play('b2', 'X', at(0, '11:20:00')),
        // A lone stream is not a session.
        play('c1', 'X', at(0, '20:00:00')),
      ],
    )
    expect(sessions.count).toBe(2)
    expect(sessions.averageMs).toBe(1_000_000)
    expect(sessions.longest && sessions.longest.end - sessions.longest.start).toBe(1_400_000)
    expect(sessions.longest?.streams).toBe(2)
    expect(sessions.typicalStartHour).toBe(9) // A starts at 9, B at 10: ties go to the earliest hour
  })

  it('obsessions are the busiest 7 days of a track, at least 5 streams, top 3', () => {
    const range = (from: number, to: number) => Array.from({ length: to - from + 1 }, (_, i) => from + i)
    const plays = [
      ...range(1, 6).map((d) => play('Loop', 'X', at(d))),
      play('Loop', 'X', at(20)),
      ...range(1, 4).map((d) => play('Almost', 'Y', at(d))),
      ...range(0, 4).map((h) => play('Other', 'Z', at(30, `1${h}:00:00`))),
      // 8 days apart: never 2 inside the same 7 days.
      ...range(0, 6).map((i) => play('Spread', 'W', at(40 + i * 8))),
    ]
    const { obsessions } = stories([0, 200], plays)
    expect(obsessions.map((o) => [o.trackName, o.streams])).toEqual([
      ['Loop', 6],
      ['Other', 5],
    ])
    expect(obsessions[0]?.weekStart).toBe('2026-01-02')
    expect(obsessions[0]?.imageUrl).toBe('img:Loop')
  })

  it('rediscoveries are artists back after 90 days or more, longest absence first', () => {
    const plays = [
      play('t', 'A', at(0)),
      play('t', 'A', at(120)), // 120 days away, inside the window
      play('t', 'A', at(150)), // 30 days: not a return
      play('t', 'B', at(50)),
      play('t', 'B', at(140)), // exactly 90 days
      play('t', 'C', at(110)),
      play('t', 'C', at(190)), // 80 days: too soon
      play('t', 'D', at(150)), // first play ever: a discovery, not a return
      play('t', 'E', at(10)),
      play('t', 'E', at(250)), // after the window
    ]
    const { rediscoveries } = stories([100, 200], plays)
    expect(rediscoveries.map((r) => [r.artistName, r.daysAway])).toEqual([
      ['A', 120],
      ['B', 90],
    ])
    expect(rediscoveries[0]?.returnedOn).toBe('2026-05-01')
  })

  it('an empty history tells no stories', () => {
    const result = stories([0, 30], [])
    expect(result.sessions.count).toBe(0)
    expect(result.sessions.typicalStartHour).toBeNull()
    expect(result.obsessions).toEqual([])
    expect(result.rediscoveries).toEqual([])
  })
})
