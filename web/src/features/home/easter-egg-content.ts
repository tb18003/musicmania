/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import { SMITHS } from '$lib/domain/easter-eggs'
import type { MessageKey } from '$lib/ui/i18n/en'
import type { Locale } from '$lib/ui/i18n/translate'

/**
 * A text of the app's catalog, or one written in place for each language (private easter eggs, whose
 * texts must not live in the public translations).
 */
export type EasterEggText = MessageKey | Readonly<Record<Locale, string>>

/**
 * A picture shown by an easter egg (EasterEggMedia): an image file imported from this folder, so Vite
 * bundles it and the CSP's `img-src 'self'` allows it. A GIF is frozen on its first frame with reduced motion.
 */
export interface EasterEggMedia {
  readonly kind: 'image' | 'gif'
  readonly src: string
  /** Description for screen readers. */
  readonly alt: EasterEggText
}

/** What an easter egg shows once its emoji is tapped (EasterEggContent): a text, a picture, or both. */
export type EasterEggContent = {
  readonly emoji: string
  /** What the emoji says to screen readers before it is opened. */
  readonly teaser: MessageKey
} & (
  | { readonly message: EasterEggText; readonly media?: EasterEggMedia }
  | { readonly message?: EasterEggText; readonly media: EasterEggMedia }
)

/**
 * Content of every easter egg in the catalog, by id; an id without content shows nothing. Text is original.
 * Public easter eggs are text only: pictures are personal, so they go in the git-ignored `private/` folder
 * (see `private-easter-eggs.ts`); a test enforces it.
 */
export const EASTER_EGG_CONTENTS: Readonly<Record<string, EasterEggContent>> = {
  [SMITHS]: { emoji: '🎬', teaser: 'home_easter_egg_teaser', message: 'home_easter_egg_smiths' },
}
