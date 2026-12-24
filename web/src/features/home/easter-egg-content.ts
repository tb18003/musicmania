/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { SMITHS, TANTO_LA_QUERIA } from '$lib/domain/easter-eggs'
import type { MessageKey } from '$lib/ui/i18n/en'
import tantoLaQueria from './easter-eggs/tanto-la-queria.jpg'

/**
 * A picture shown by an easter egg (EasterEggMedia): an image file imported from `easter-eggs/`, so Vite
 * bundles it and the CSP's `img-src 'self'` allows it. A GIF is frozen on its first frame with reduced motion.
 */
export interface EasterEggMedia {
  readonly kind: 'image' | 'gif'
  readonly src: string
  /** Description for screen readers. */
  readonly alt: MessageKey
}

/** What an easter egg shows once its emoji is tapped (EasterEggContent): a text, a picture, or both. */
export type EasterEggContent = {
  readonly emoji: string
  /** What the emoji says to screen readers before it is opened. */
  readonly teaser: MessageKey
} & (
  | { readonly message: MessageKey; readonly media?: EasterEggMedia }
  | { readonly message?: MessageKey; readonly media: EasterEggMedia }
)

/**
 * Content of every easter egg in the catalog, by id; an id without content shows nothing. Text is original;
 * pictures are published with the site, so only use ones that may be public.
 */
export const EASTER_EGG_CONTENTS: Readonly<Record<string, EasterEggContent>> = {
  [SMITHS]: { emoji: '🎬', teaser: 'home_easter_egg_teaser', message: 'home_easter_egg_smiths' },
  [TANTO_LA_QUERIA]: {
    emoji: '🌰',
    teaser: 'home_easter_egg_teaser_song',
    message: 'home_easter_egg_tanto_la_queria',
    media: { kind: 'image', src: tantoLaQueria, alt: 'home_easter_egg_tanto_la_queria_photo' },
  },
}
