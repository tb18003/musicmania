/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { fireEvent, render, screen } from '@testing-library/svelte'
import { createRawSnippet } from 'svelte'
import { describe, expect, it } from 'vitest'
import type { EasterEgg } from '$lib/domain/easter-eggs'
import { uiContextFor } from '$lib/ui/context'
import { Preferences } from '$lib/ui/preferences.svelte'
import EasterEggFrame from './EasterEggFrame.svelte'
import { EASTER_EGG_CONTENTS, type EasterEggContent } from './easter-egg-content'

const context = (reduceMotion: boolean) =>
  uiContextFor(new Preferences({ storage: undefined, languages: ['en'], prefersReducedMotion: () => reduceMotion }))
const card = createRawSnippet(() => ({ render: () => '<div>Now playing</div>' }))
const egg = (id: string): EasterEgg => ({ id, trigger: { kind: 'artist', name: 'Anyone' } })

// Existing strings stand in for an easter egg's own ones.
const contents: Record<string, EasterEggContent> = {
  photo: {
    emoji: '📸',
    teaser: 'home_easter_egg_teaser',
    message: 'home_easter_egg_smiths',
    media: { kind: 'image', src: '/photo.jpg', alt: 'home_now_playing' },
  },
  gif: {
    emoji: '🎞️',
    teaser: 'home_easter_egg_teaser',
    media: { kind: 'gif', src: '/loop.gif', alt: 'home_now_playing' },
  },
}

function open(id: string, reduceMotion = false) {
  render(EasterEggFrame, { props: { easterEgg: egg(id), contents, children: card }, context: context(reduceMotion) })
  return fireEvent.click(screen.getByRole('button', { name: /this band has a story/ }))
}

describe('EasterEggFrame', () => {
  it('a picture with a text shows both once the emoji is tapped', async () => {
    await open('photo')
    expect(screen.getByRole('img', { name: 'Now playing' }).getAttribute('src')).toBe('/photo.jpg')
    expect(screen.getByText(/Summer loved The Smiths too/)).toBeTruthy()
  })

  it('a GIF plays as an image, and is frozen on a canvas with reduced motion', async () => {
    await open('gif')
    expect(screen.getByRole('img', { name: 'Now playing' }).tagName).toBe('IMG')
    document.body.innerHTML = ''
    await open('gif', true)
    expect(screen.getByRole('img', { name: 'Now playing' }).querySelector('canvas')).toBeTruthy()
  })

  it('public easter eggs never carry pictures, those are private', () => {
    expect(Object.values(EASTER_EGG_CONTENTS).every((content) => content.media === undefined)).toBe(true)
  })

  it('texts written in place follow the language', async () => {
    const own: Record<string, EasterEggContent> = {
      own: { emoji: '🌰', teaser: 'home_easter_egg_teaser', message: { en: 'In English', es: 'En español' } },
    }
    render(EasterEggFrame, { props: { easterEgg: egg('own'), contents: own, children: card }, context: context(false) })
    await fireEvent.click(screen.getByRole('button', { name: /this band has a story/ }))
    expect(screen.getByText('In English')).toBeTruthy()
  })

  it('an easter egg without content shows nothing', () => {
    render(EasterEggFrame, { props: { easterEgg: egg('unknown'), contents, children: card }, context: context(false) })
    expect(screen.getByText('Now playing')).toBeTruthy()
    expect(screen.queryByRole('button')).toBeNull()
  })
})
