/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

/** How close my taste is to a friend's for one period (computed on device). */
export interface Compatibility {
  /** 0–100. */
  readonly score: number
  /** Artists in both top lists, in my order. */
  readonly sharedArtists: readonly string[]
}

const ARTIST_SHARE = 0.7
const TRACK_SHARE = 0.3
export const MAX_SHARED_ARTISTS = 5

const key = (name: string) => name.trim().toLowerCase()

/** name key → 1/rank of its first appearance. */
function weights(names: readonly string[]): Map<string, number> {
  const result = new Map<string, number>()
  names.forEach((name, index) => {
    if (!result.has(key(name))) result.set(key(name), 1 / (index + 1))
  })
  return result
}

const sum = (values: Iterable<number>) => [...values].reduce((total, value) => total + value, 0)

function similarity(mine: readonly string[], theirs: readonly string[]): number {
  const myWeights = weights(mine)
  const theirWeights = weights(theirs)
  let shared = 0
  myWeights.forEach((weight, name) => (shared += Math.min(weight, theirWeights.get(name) ?? 0)))
  return shared / ((sum(myWeights.values()) + sum(theirWeights.values())) / 2)
}

/**
 * Port of CompatibilityCalculator: each item weighs 1/rank; a list's similarity is the weight both
 * share (the lower of the two) over their average total weight. Artists 70 %, tracks 30 %.
 * Null when either side has no artists.
 */
export function compatibility(
  myArtists: readonly string[],
  myTracks: readonly string[],
  theirArtists: readonly string[],
  theirTracks: readonly string[],
): Compatibility | null {
  if (myArtists.length === 0 || theirArtists.length === 0) return null
  const artists = similarity(myArtists, theirArtists)
  const tracks = myTracks.length === 0 || theirTracks.length === 0 ? artists : similarity(myTracks, theirTracks)
  const theirKeys = new Set(theirArtists.map(key))
  const seen = new Set<string>()
  const sharedArtists = myArtists
    .filter((name) => {
      const k = key(name)
      if (seen.has(k) || !theirKeys.has(k)) return false
      seen.add(k)
      return true
    })
    .slice(0, MAX_SHARED_ARTISTS)
  return {
    score: Math.min(100, Math.max(0, Math.round((ARTIST_SHARE * artists + TRACK_SHARE * tracks) * 100))),
    sharedArtists,
  }
}
