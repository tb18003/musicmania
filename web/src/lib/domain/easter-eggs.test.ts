/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { describe, expect, it } from 'vitest'
import { easterEggFor, SMITHS, TANTO_LA_QUERIA, type EasterEgg } from './easter-eggs'

// Same cases as EasterEggsTest.kt.
const catalog: EasterEgg[] = [
  { id: 'band', trigger: { kind: 'artist', name: 'Los Planetas' } },
  { id: 'song', trigger: { kind: 'track', title: 'Canción Única', artist: 'Los Planetas' } },
  { id: 'anywhere', trigger: { kind: 'track', title: 'Himno' } },
]
const egg = (title: string, ...artists: string[]) => easterEggFor(title, artists, catalog)?.id ?? null

describe('easterEggFor', () => {
  it('the smiths trigger the summer nod, whatever the casing or the featured artists', () => {
    expect(easterEggFor('There Is a Light', ['The Smiths'])?.id).toBe(SMITHS)
    expect(easterEggFor('Any', ['Morrissey', ' the smiths '])?.id).toBe(SMITHS)
  })

  it('tanto la queria only triggers with the andy and lucas version', () => {
    expect(easterEggFor('Tanto la quería', ['Andy & Lucas'])?.id).toBe(TANTO_LA_QUERIA)
    expect(easterEggFor('Tanto La Queria - Remasterizado', ['Andy y Lucas'])?.id).toBe(TANTO_LA_QUERIA)
    expect(easterEggFor('Tanto la quería', ['Otro Artista'])).toBeNull()
  })

  it('other artists trigger nothing', () => {
    expect(easterEggFor('Any', ['Smiths Tribute Band', 'Morrissey'])).toBeNull()
    expect(easterEggFor('Any', [])).toBeNull()
  })

  it("a song trigger wins over its artist's, ignoring accents, case and version suffixes", () => {
    expect(egg('cancion  unica', 'LOS PLANETAS')).toBe('song')
    expect(egg('Canción Única - Remastered 2011', 'Los Planetas')).toBe('song')
    expect(egg('Canción Única (En Directo)', 'Los Planetas')).toBe('song')
    expect(egg('Otra Canción', 'Los Planetas')).toBe('band')
  })

  it('duos match however they write "and"', () => {
    const duo: EasterEgg[] = [{ id: 'duo', trigger: { kind: 'artist', name: 'Andy y Lucas' } }]
    expect(easterEggFor('Any', ['Andy & Lucas'], duo)?.id).toBe('duo')
    expect(easterEggFor('Any', ['andy and lucas'], duo)?.id).toBe('duo')
    expect(easterEggFor('Any', ['Andy'], duo)).toBeNull()
  })

  it('a song trigger with an artist needs that artist, one without matches any', () => {
    expect(egg('Canción Única', 'Otro Grupo')).toBeNull()
    expect(egg('Himno [Demo]', 'Quien Sea')).toBe('anywhere')
    expect(egg('Himnos', 'Quien Sea')).toBeNull()
  })
})
