/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import { coverMosaic, weighCovers } from './cover-mosaic'

// Same cases as CoverMosaicTest.kt in the Android app.
const cell = (tile: number | null, column: number, row: number, span: number) => ({ tile, column, row, span })

describe('coverMosaic', () => {
  it('size follows weight and holes are filled with the next covers', () => {
    const mosaic = coverMosaic([10, 6, 5, 4, 1, 1, 1, 1, 1, 1], 6)
    expect(mosaic.rows).toBe(4)
    expect(mosaic.cells).toEqual([
      cell(0, 0, 0, 3),
      cell(1, 3, 0, 2),
      cell(2, 3, 2, 2),
      cell(3, 5, 0, 1),
      cell(4, 5, 1, 1),
      cell(5, 5, 2, 1),
      cell(6, 0, 3, 1),
      cell(7, 1, 3, 1),
      cell(8, 2, 3, 1),
      cell(9, 5, 3, 1),
    ])
  })

  it('two near-equal favourites are both large and empty cells appear when covers run out', () => {
    const mosaic = coverMosaic([10, 9, 1], 3)
    expect(mosaic.rows).toBe(4)
    expect(mosaic.cells.slice(0, 3)).toEqual([cell(0, 0, 0, 3), cell(1, 3, 0, 3), cell(2, 0, 3, 1)])
    expect(mosaic.cells.filter((c) => c.tile === null)).toHaveLength(5)
  })

  it('no covers, no mosaic', () => {
    expect(coverMosaic([], 10).rows).toBe(0)
  })
})

describe('weighCovers', () => {
  it('covers sharing an album add their streams, and rank decides when counts are missing', () => {
    const withStreams = weighCovers([
      { key: 'a', title: 'A', imageUrl: 'img-a', rank: 1, streams: 10 },
      { key: 'b1', title: 'B', imageUrl: 'img-b', rank: 2, streams: 8 },
      { key: 'b2', title: 'B', imageUrl: 'img-b', rank: 3, streams: 7 },
    ])
    expect(withStreams.map((t) => [t.title, t.weight])).toEqual([
      ['B', 15],
      ['A', 10],
    ])

    const byRank = weighCovers([
      { key: 'a', title: 'A', imageUrl: 'img-a', rank: 1, streams: null },
      { key: 'b', title: 'B', imageUrl: null, rank: 4, streams: null },
    ])
    expect(byRank.map((t) => [t.title, t.weight])).toEqual([
      ['A', 1],
      ['B', 0.5],
    ])
  })
})
