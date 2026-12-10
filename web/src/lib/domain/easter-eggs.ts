/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

export type EasterEgg = 'SMITHS'

const normalized = (name: string) => name.trim().toLowerCase()

/** Which easter egg, if any, a playing track triggers. Same rules as `EasterEggs.kt` in the app. */
export function easterEggFor(artistNames: readonly string[]): EasterEgg | null {
  if (artistNames.some((name) => normalized(name) === 'the smiths')) return 'SMITHS'
  return null
}
