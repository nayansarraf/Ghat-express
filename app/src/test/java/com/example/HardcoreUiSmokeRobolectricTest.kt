package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.ChapterProgressEntity
import com.example.data.local.PlayerProfileEntity
import com.example.game.GameCatalog
import com.example.ui.screens.IntroHubScreen
import com.example.ui.screens.StorySelectScreen
import com.example.ui.theme.GhatExpressTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "land-xxhdpi")
class HardcoreUiSmokeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `StorySelectScreen opens Field Lore Journal, switches all 3 tabs, and closes cleanly`() {
        val progress = GameCatalog.chapters.map { ch ->
            ChapterProgressEntity(
                chapterId = ch.id,
                unlocked = ch.id <= 10,
                bestStars = if (ch.id < 5) 3 else 0
            )
        }
        composeRule.setContent {
            GhatExpressTheme {
                StorySelectScreen(
                    progressList = progress,
                    rupees = 24_500,
                    onBack = {},
                    onStartChapter = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_lore_journal_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lore_tab_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lore_tab_2").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lore_tab_0").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("close_lore_journal_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Confirm journal dismissed cleanly and header button is visible again
        composeRule.onNodeWithTag("open_lore_journal_button").assertIsDisplayed()
    }

    @Test
    fun `IntroHubScreen renders cleanly and fires primary story navigation`() {
        var continued = false
        var tutored = false
        val profile = PlayerProfileEntity(
            rupees = 12_800,
            selectedTruckId = GameCatalog.trucks.first().id
        )
        composeRule.setContent {
            GhatExpressTheme {
                IntroHubScreen(
                    profile = profile,
                    completedChapters = 6,
                    onContinueStory = { continued = true },
                    onOpenStory = {},
                    onOpenFreeDrive = {},
                    onOpenGarage = {},
                    onOpenArtStudio = {},
                    onOpenTutorial = { tutored = true },
                    onToggleMute = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("play_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("tutorial_button").assertIsDisplayed().performClick()
        assertTrue("Expected play_button to trigger onContinueStory", continued)
        assertTrue("Expected tutorial_button to trigger onOpenTutorial", tutored)
        composeRule.onNodeWithText("PROUDLY MADE IN INDIA", substring = true, ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithText("EARLY DEMO", substring = true, ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithTag("open_3d_showroom").assertDoesNotExist()
    }
}
