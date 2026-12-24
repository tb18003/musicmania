/*
 * MusicMania - open-source Spotify listening statistics for Android.
 * Copyright (C) 2026 MusicMania contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package io.github.tb18003.musicmania.feature.home

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.tb18003.musicmania.core.designsystem.theme.LocalReduceMotion
import io.github.tb18003.musicmania.core.designsystem.theme.MusicManiaTheme
import io.github.tb18003.musicmania.core.domain.stats.EasterEggs
import io.github.tb18003.musicmania.core.model.EasterEgg
import io.github.tb18003.musicmania.core.model.EasterEggTrigger
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class EasterEggFrameTest {
    @get:Rule
    val composeRule = createComposeRule()

    // Existing strings stand in for an easter egg's own ones.
    private val contents = mapOf(
        "photo" to EasterEggContent(
            emoji = "📸",
            teaser = R.string.feature_home_easter_egg_teaser,
            message = R.string.feature_home_easter_egg_smiths,
            media = EasterEggMedia.Image(android.R.drawable.ic_menu_camera, R.string.feature_home_now_playing),
        ),
    )

    private fun show(id: String) = composeRule.setContent {
        MusicManiaTheme(reduceMotion = true) {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                EasterEggFrame(EasterEgg(id, EasterEggTrigger.Artist("Anyone")), contents = contents) { Text("Card") }
            }
        }
    }

    @Test
    fun `tapping the emoji reveals the picture and the text`() {
        show("photo")
        composeRule.onAllNodesWithContentDescription("Now playing").assertCountEquals(0)

        composeRule.onNodeWithContentDescription("Psst… this band has a story").performClick()

        composeRule.onNodeWithContentDescription("Now playing").assertExists()
        composeRule.onNodeWithText("Summer loved The Smiths too. Spoiler: this is not a love story.").assertExists()
    }

    @Test
    fun `an easter egg without content shows nothing`() {
        show("unknown")
        composeRule.onNodeWithText("Card").assertExists()
        composeRule.onAllNodesWithContentDescription("Psst… this band has a story").assertCountEquals(0)
    }

    @Test
    fun `every easter egg in the catalog has content`() {
        assertTrue(EasterEggs.catalog.all { it.id in easterEggContents })
    }

    @Test
    fun `an easter egg must show something`() {
        assertFailsWith<IllegalArgumentException> { EasterEggContent("x", R.string.feature_home_easter_egg_teaser) }
    }
}
