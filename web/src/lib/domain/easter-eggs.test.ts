/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import { easterEggFor } from './easter-eggs'

describe('easterEggFor', () => {
  it('recognises The Smiths whatever the case or spacing', () => {
    expect(easterEggFor(['Morrissey', '  the SMITHS '])).toBe('SMITHS')
  })

  it('ignores everyone else', () => {
    expect(easterEggFor(['Smiths Tribute Band', 'The Cure'])).toBeNull()
  })
})
