/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.home

import io.github.tb18003.musicmania.core.model.EasterEgg

/**
 * No private easter eggs in this build. The real ones (personal pictures) live in the git-ignored
 * `src/private` folder of this module and replace this file when present; see `src/noPrivate/README.md`.
 */
internal object PrivateEasterEggs {
    val catalog: List<EasterEgg> = emptyList()
    val contents: Map<String, EasterEggContent> = emptyMap()
}
