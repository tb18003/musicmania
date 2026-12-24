/*
 * MusicMania - open-source Spotify listening statistics for the web.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

import type { EasterEgg } from '$lib/domain/easter-eggs'
import type { EasterEggContent } from './easter-egg-content'

/**
 * Private easter eggs (personal photos and GIFs), as in the Android app's `src/private`: they live in
 * `./private/easter-eggs.ts` and its pictures, a folder ignored by git, so only builds made on this
 * machine include them; CI, the published site and the repository never see them. Without the folder
 * the glob finds nothing and both exports are empty.
 *
 * `./private/easter-eggs.ts` exports `catalog` (EasterEgg[]) and `contents` (Record<id, EasterEggContent>),
 * with texts written in place for each language (`{ en: '…', es: '…' }`) and pictures imported from the folder.
 */
interface PrivateEasterEggs {
  readonly catalog: readonly EasterEgg[]
  readonly contents: Readonly<Record<string, EasterEggContent>>
}

const found = Object.values(import.meta.glob<PrivateEasterEggs>('./private/easter-eggs.ts', { eager: true }))[0]

export const PRIVATE_EASTER_EGGS: readonly EasterEgg[] = found?.catalog ?? []
export const PRIVATE_EASTER_EGG_CONTENTS: Readonly<Record<string, EasterEggContent>> = found?.contents ?? {}
