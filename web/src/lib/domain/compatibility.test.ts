/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import { compatibility } from './compatibility'

describe('compatibility (same cases as CompatibilityCalculatorTest.kt)', () => {
  it('identical tastes score 100', () => {
    expect(compatibility(['A', 'B'], ['x'], ['a ', 'B'], ['X'])).toEqual({ score: 100, sharedArtists: ['A', 'B'] })
  })

  it('nothing in common scores 0', () => {
    expect(compatibility(['A'], ['x'], ['B'], ['y'])?.score).toBe(0)
  })

  it('sharing top ranks weighs more than sharing the tail', () => {
    expect(compatibility(['A', 'B'], ['w', 'x'], ['A', 'C'], ['x', 'z'])).toEqual({ score: 57, sharedArtists: ['A'] })
    expect(compatibility(['A', 'B'], ['x'], ['C', 'B'], ['y'])?.score).toBe(23)
  })

  it('without tracks artists decide alone', () => {
    expect(compatibility(['A', 'B'], [], ['A', 'C'], [])?.score).toBe(67)
  })

  it('nothing to compare gives null', () => {
    expect(compatibility([], [], ['A'], [])).toBeNull()
  })

  it('shared artists are capped', () => {
    const names = Array.from({ length: 8 }, (_, i) => `Artist ${i + 1}`)
    expect(compatibility(names, [], names, [])?.sharedArtists).toHaveLength(5)
  })
})
