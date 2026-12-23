package com.openmemo.glasses.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.openmemo.glasses.OpenMemoApp
import com.openmemo.glasses.data.AppLanguage
import com.openmemo.glasses.data.AppSettings
import com.openmemo.glasses.data.withAppLanguage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Settings → Language. Picking a language moves the speech and transcription settings with it, its own
 * fieldset appears only for the language that needs it, and the languages only the glasses' firmware
 * speaks stay on screen but unselectable (issue #5).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [ShadowEncryptedPreferences::class, ShadowMasterKeyBuilder::class],
    instrumentedPackages = ["androidx.security.crypto"])
class LanguageSettingsUiTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val picker = "What OpenMemo listens for, answers in, and can draw on the lens"

    private fun openPicker() = compose.onNodeWithText(picker).performScrollTo().performClick()

    @Test fun choosingALanguageMovesTheSettingsAndTheFieldset() {
        val app = ApplicationProvider.getApplicationContext<OpenMemoApp>()
        app.settingsStore.update { it.withAppLanguage(AppLanguage.ENGLISH) }
        compose.setContent { OpenMemoTheme { SettingsPageScreen(app, SettingsPage.LANGUAGE, {}, {}) } }

        // English: no Hebrew fieldset, and the firmware's own language is listed but cannot be picked.
        compose.onNodeWithText("Visual RTL shaping").assertDoesNotExist()
        openPicker()
        compose.onNodeWithText("Español").assertExists()
        compose.onNodeWithText("עברית").assertExists()
        // The glasses' own menu languages are on the list, and cannot be chosen here (issue #5).
        compose.onNodeWithText("日本語 (Japanese)").assertExists()
        compose.onNodeWithText("日本語 (Japanese)").assertIsNotEnabled()
        // Spanish is both a language the app speaks and a firmware menu language; the rows are different.
        compose.onNodeWithText("Español (Spanish)").assertExists()
        compose.onNodeWithText("Español").performClick()
        compose.runOnIdle {
            val s = app.settingsStore.settings.value
            assertEquals(AppLanguage.SPANISH, s.appLanguage)
            assertEquals("es-MX", s.aiLanguage)
            assertEquals("es", s.transcriptionLanguage)
        }
        compose.onNodeWithText("Visual RTL shaping").assertDoesNotExist()

        // Hebrew brings its own settings onto the same screen.
        openPicker()
        compose.onNodeWithText("עברית").performClick()
        compose.onNodeWithText("Visual RTL shaping").performScrollTo().assertExists()
        compose.runOnIdle { assertEquals("he-IL", app.settingsStore.settings.value.aiLanguage) }
    }

    @Test fun theSpeechSettingStillOffersMixedListeningOnItsOwn() {
        val app = ApplicationProvider.getApplicationContext<OpenMemoApp>()
        app.settingsStore.update { it.withAppLanguage(AppLanguage.ENGLISH) }
        compose.setContent { OpenMemoTheme { SettingsPageScreen(app, SettingsPage.AI_SERVICE, {}, {}) } }
        compose.onNodeWithText("Settings → Language sets it for the whole app").performScrollTo().performClick()
        compose.onNodeWithText("Mixed").performClick()
        compose.runOnIdle {
            val s = app.settingsStore.settings.value
            assertEquals(AppSettings.MIXED_SPEECH, s.aiLanguage)
            // Listening in all three, answering in the app's own language.
            assertEquals("en-US", s.aiAnswerLanguage)
        }
    }
}
