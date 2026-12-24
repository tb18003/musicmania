/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

/**
 * What makes an easter egg appear (EasterEggTrigger). Names are compared ignoring case, accents and
 * extra spaces; a song trigger ignores version suffixes of the playing title (" - Remastered", " (Live)").
 */
export type EasterEggTrigger =
  | { readonly kind: 'artist'; readonly name: string }
  | { readonly kind: 'track'; readonly title: string; readonly artist?: string }

/** The catalog only says when an easter egg appears; what it shows is looked up by `id` in the UI. */
export interface EasterEgg {
  readonly id: string
  readonly trigger: EasterEggTrigger
}

/** The Smiths: Tom and Summer bond over them in *(500) Days of Summer*. */
export const SMITHS = 'smiths'

/** *Tanto la quería*, only the Andy & Lucas version: a friend once sang it on a loop, nonstop. */
export const TANTO_LA_QUERIA = 'tanto_la_queria'

/** Port of EasterEggs.catalog: same entries, same order. */
export const EASTER_EGGS: readonly EasterEgg[] = [
  { id: SMITHS, trigger: { kind: 'artist', name: 'The Smiths' } },
  { id: TANTO_LA_QUERIA, trigger: { kind: 'track', title: 'Tanto la quería', artist: 'Andy & Lucas' } },
]

/**
 * Lower case, without accents, with single spaces and one way of saying "and":
 * "  Tanto  la QUERÍA " → "tanto la queria", "Andy y Lucas" → "andy & lucas".
 */
export const normalized = (name: string): string =>
  name
    .normalize('NFD')
    .replace(/\p{M}+/gu, '')
    .toLowerCase()
    .replace(/\s+/g, ' ')
    .trim()
    .replace(/ (and|y|&) /g, ' & ')

/** A title without version suffixes: "Song - Remastered 2011", "Song (Live)" and "Song [Demo]" → "song". */
export function baseTitle(title: string): string {
  const base = normalized(title.split(' - ')[0]?.replace(/[([][^)\]]*[)\]]/g, ' ') ?? '')
  return base || normalized(title)
}

/**
 * Port of EasterEggs.forTrack (same test cases): a song trigger is more specific than an artist one,
 * so it wins; otherwise the first match in catalog order.
 */
export function easterEggFor(
  title: string,
  artistNames: readonly string[],
  catalog: readonly EasterEgg[] = EASTER_EGGS,
): EasterEgg | null {
  const song = baseTitle(title)
  const artists = new Set(artistNames.map(normalized))
  const matches = (trigger: EasterEggTrigger): boolean =>
    trigger.kind === 'artist'
      ? artists.has(normalized(trigger.name))
      : baseTitle(trigger.title) === song && (trigger.artist === undefined || artists.has(normalized(trigger.artist)))
  return (
    catalog.find((egg) => egg.trigger.kind === 'track' && matches(egg.trigger)) ??
    catalog.find((egg) => egg.trigger.kind === 'artist' && matches(egg.trigger)) ??
    null
  )
}
