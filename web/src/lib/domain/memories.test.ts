/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import { InMemoryHistoryRepository } from '$testing/fakes'
import { play } from '$testing/fixtures'
import { onThisDay } from './memories'

const NOW = new Date(2026, 11, 10, 18).getTime()

describe('onThisDay', () => {
  it('finds the most played song around this date in past years', async () => {
    const history = new InMemoryHistoryRepository()
    await history.addPlays([
      play({ trackName: 'Last Summer', playedAt: new Date(2025, 11, 8, 20).getTime() }),
      play({ trackName: 'Old Flame', playedAt: new Date(2023, 11, 12, 9).getTime() }),
      play({ trackName: 'Old Flame', playedAt: new Date(2023, 11, 13, 9).getTime() }),
      play({ trackName: 'Too Early', playedAt: new Date(2024, 11, 3, 9).getTime() }),
      play({ trackName: 'Skipped', playedAt: new Date(2022, 11, 10, 9).getTime(), msPlayed: 5_000 }),
    ])

    const memories = await onThisDay(history, NOW)

    expect(memories.map((memory) => [memory.yearsAgo, memory.track.item.name, memory.track.streams])).toEqual([
      [1, 'Last Summer', 1],
      [3, 'Old Flame', 2],
    ])
  })

  it('is empty without old history', async () => {
    expect(await onThisDay(new InMemoryHistoryRepository(), NOW)).toEqual([])
  })
})
