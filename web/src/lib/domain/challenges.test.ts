/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import type { PlayEvent } from '$lib/model/music'
import { play as basePlay } from '$testing/fixtures'
import { addDays, type LocalDate } from './dates'
import {
  badgeCount,
  badgesSince,
  perfectWeeks,
  WeeklyChallengesAccumulator,
  type Challenge,
  type WeeklyChallenges,
} from './challenges'

// Same cases as WeeklyChallengesAccumulatorTest.kt, pinned to UTC like the Android test.
// Monday 2026-01-05 starts week 0; "today" defaults to Wednesday of week 2.
const MONDAY = '2026-01-05'
const day = (week: number, weekday = 0): LocalDate => addDays(MONDAY, week * 7 + weekday)
const TODAY = day(2, 2)
const utcDate = (ms: number) => new Date(ms).toISOString().slice(0, 10)

const play = (artist: string, date: LocalDate, msPlayed = 200_000): PlayEvent =>
  basePlay({
    trackId: null,
    trackName: `Song by ${artist}`,
    artistName: artist,
    playedAt: Date.parse(`${date}T12:00:00Z`),
    msPlayed,
  })

function challenges(plays: PlayEvent[], today: LocalDate = TODAY): WeeklyChallenges {
  const accumulator = new WeeklyChallengesAccumulator(today, utcDate)
  for (const p of [...plays].sort((a, b) => a.playedAt - b.playedAt)) accumulator.add(p)
  return accumulator.result()
}

const valueOf = (result: WeeklyChallenges, challenge: Challenge) =>
  result.progress.find((p) => p.challenge === challenge)?.value

describe('WeeklyChallengesAccumulator', () => {
  it('this week counts new artists, different artists and active days', () => {
    const result = challenges([
      play('Old', day(0)),
      play('Old', day(2, 0)),
      play('New A', day(2, 0)),
      play('New B', day(2, 1)),
      play('New B', day(2, 2)),
      play('Skipped', day(2, 2), 10_000), // under 30 s: ignored
    ])

    expect(result.weekStart).toBe(day(2))
    expect(result.daysLeft).toBe(5) // Wednesday to Sunday
    expect(valueOf(result, 'explorer')).toBe(2)
    expect(valueOf(result, 'variety')).toBe(3)
    expect(valueOf(result, 'consistency')).toBe(3)
    expect(result.earned).toEqual([])
  })

  it('each challenge reaching its target earns a badge for its week', () => {
    const week1 = [
      ...[0, 1, 2, 3, 4].map((d) => play('Old', day(1, d))), // 5 days: consistency
      ...Array.from({ length: 20 }, (_, i) => play(`Artist ${i + 1}`, day(1, 6))), // 20 new, 21 different
    ]
    const result = challenges([play('Old', day(0)), ...week1])

    expect(result.earned).toEqual([{ weekStart: day(1), challenges: ['explorer', 'variety', 'consistency'] }])
    expect(perfectWeeks(result)).toBe(1)
    expect(badgeCount(result, 'explorer')).toBe(1)
    // Nothing streamed this week yet.
    expect(valueOf(result, 'variety')).toBe(0)
  })

  it('the first week of the history never earns the explorer badge', () => {
    const result = challenges(Array.from({ length: 20 }, (_, i) => play(`Artist ${i + 1}`, day(0))))

    expect(result.earned).toEqual([{ weekStart: day(0), challenges: ['variety'] }])
  })

  it('badges since a date only count the weeks that start on or after it', () => {
    const plays = [0, 1, 2].flatMap((week) => [0, 1, 2, 3, 4].map((d) => play('Old', day(week, d))))
    const result = challenges(plays, day(2, 6))

    expect(badgeCount(result, 'consistency')).toBe(3)
    expect(badgesSince(result, day(0))).toBe(3)
    expect(badgesSince(result, day(2))).toBe(1)
    expect(valueOf(result, 'consistency')).toBe(5)
  })

  it('plays after today are ignored', () => {
    const result = challenges([play('Old', day(0)), play('Future', day(3))])

    expect(valueOf(result, 'variety')).toBe(0)
  })
})
