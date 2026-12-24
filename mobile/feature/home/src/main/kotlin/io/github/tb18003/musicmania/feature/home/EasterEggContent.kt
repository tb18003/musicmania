/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.home

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import io.github.tb18003.musicmania.core.domain.stats.EasterEggs

/** A picture shown by an easter egg, with its description for screen readers. */
internal sealed interface EasterEggMedia {
    val description: Int

    /** A still picture (JPEG, PNG or WebP in `res/drawable`). */
    data class Image(
        @param:DrawableRes val resId: Int,
        @param:StringRes override val description: Int,
    ) : EasterEggMedia

    /** An animated GIF in `res/raw`; with reduced motion only its first frame is shown. */
    data class Gif(
        @param:RawRes val resId: Int,
        @param:StringRes override val description: Int,
    ) : EasterEggMedia
}

/**
 * What an easter egg shows once its emoji is tapped: a text, a picture or GIF, or both.
 * @property teaser what the emoji says to screen readers before it is opened.
 */
internal data class EasterEggContent(
    val emoji: String,
    @param:StringRes val teaser: Int,
    @param:StringRes val message: Int? = null,
    val media: EasterEggMedia? = null,
) {
    init {
        require(message != null || media != null) { "An easter egg shows a text, a picture or both" }
    }
}

/**
 * Content of every easter egg in [EasterEggs.catalog], by id. An id without content shows nothing.
 * Text is original (no lyrics or film dialogue) and lives in `values/` and `values-es/`;
 * pictures are published with the app, so only use ones that may be public.
 */
internal val easterEggContents: Map<String, EasterEggContent> = mapOf(
    EasterEggs.SMITHS to EasterEggContent(
        emoji = "🎬", // clapper board
        teaser = R.string.feature_home_easter_egg_teaser,
        message = R.string.feature_home_easter_egg_smiths,
    ),
    EasterEggs.TANTO_LA_QUERIA to EasterEggContent(
        emoji = "\uD83C\uDF30", // chestnut
        teaser = R.string.feature_home_easter_egg_teaser_song,
        message = R.string.feature_home_easter_egg_tanto_la_queria,
        media = EasterEggMedia.Image(
            R.drawable.feature_home_easter_egg_tanto_la_queria,
            R.string.feature_home_easter_egg_tanto_la_queria_photo,
        ),
    ),
)
