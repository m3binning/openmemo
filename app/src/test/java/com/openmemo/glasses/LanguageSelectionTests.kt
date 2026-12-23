package com.openmemo.glasses

import com.openmemo.glasses.data.AppLanguage
import com.openmemo.glasses.data.AppSettings
import com.openmemo.glasses.data.QuickReplies
import com.openmemo.glasses.data.demoTeleprompterScript
import com.openmemo.glasses.data.withAppLanguage
import com.openmemo.glasses.protocol.FirmwareLanguages
import com.openmemo.glasses.protocol.HebrewGlyphEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Settings → Language (issue #5): one choice, and the language-specific data that follows it.
 * English, Hebrew and Spanish; the glasses' firmware language stays read-only.
 */
class LanguageSelectionTests {

    @Test fun everyLanguageCarriesTheCodesItsConsumersNeed() {
        for (language in AppLanguage.entries) {
            assertTrue(language.name, language.languageCode in setOf("en", "he", "es"))
            // Recognizers and the AI service's `lang` take a BCP-47 tag; whisper and cloud STT take the ISO code.
            assertTrue(language.speechTag, language.speechTag.matches(Regex("^[a-z]{2}-[A-Z]{2}$")))
            assertEquals(language.languageCode, language.speechTag.substringBefore('-'))
            assertEquals(language.languageCode, language.sttCode)
            assertFalse(language.name, language.speechTag in setOf(AppSettings.MIXED_SPEECH, AppSettings.DETECT_LANGUAGE))
        }
        assertEquals(listOf("en-US", "he-IL", "es-MX"), AppSettings.speechTags)
        assertTrue(AppSettings.SPEECH_TAGS.containsAll(AppSettings.speechTags))
        assertTrue(AppSettings.TRANSCRIPTION_CODES.containsAll(AppLanguage.entries.map { it.sttCode }))
    }

    @Test fun thePhonesLanguagePicksTheStartingPoint() {
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromDevice(Locale("iw")))
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromDevice(Locale("he")))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromDevice(Locale("es", "MX")))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromDevice(Locale("fr")))
    }

    /** An install made before this screen existed keeps the language its speech setting was already using. */
    @Test fun anExistingInstallIsReadOutOfTheSettingsItAlreadyHad() {
        assertEquals(AppLanguage.HEBREW, AppLanguage.fromStored("he-IL", "he"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromStored(null, "es"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromStored("en-US", null))
        // "auto" says nothing about the language, and a fresh install has nothing stored at all.
        assertNull(AppLanguage.fromStored(AppSettings.MIXED_SPEECH, AppSettings.DETECT_LANGUAGE))
        assertNull(AppLanguage.fromStored(null, null))
    }

    @Test fun choosingALanguageMovesSpeechTranscriptionAndAnswers() {
        val english = AppSettings().withAppLanguage(AppLanguage.SPANISH)
        assertEquals(AppLanguage.SPANISH, english.appLanguage)
        assertEquals("es-MX", english.aiLanguage)
        assertEquals("es", english.transcriptionLanguage)
        assertEquals("es-MX", english.aiAnswerLanguage)
    }

    /** Mixed listening and per-recording detection are choices of their own; a language change keeps them. */
    @Test fun mixedListeningAndDetectionSurviveALanguageChange() {
        val mixed = AppSettings().copy(aiLanguage = AppSettings.MIXED_SPEECH, transcriptionLanguage = AppSettings.DETECT_LANGUAGE)
        val hebrew = mixed.withAppLanguage(AppLanguage.HEBREW)
        assertEquals(AppSettings.MIXED_SPEECH, hebrew.aiLanguage)
        assertEquals(AppSettings.DETECT_LANGUAGE, hebrew.transcriptionLanguage)
        // It still answers in one language, and that is the app's own.
        assertEquals("he-IL", hebrew.aiAnswerLanguage)
        // The recognizer is offered the app's language first, then the others.
        assertEquals(listOf("he-IL", "en-US", "es-MX"), hebrew.mixedSpeechTags)
        assertEquals(listOf("en-US", "he-IL", "es-MX"), mixed.withAppLanguage(AppLanguage.ENGLISH).mixedSpeechTags)
        // A plain language keeps its plain tag as the answer language.
        assertEquals("en-US", AppSettings().withAppLanguage(AppLanguage.ENGLISH).aiAnswerLanguage)
    }

    @Test fun quickRepliesStartInEnglishPlusTheChosenLanguage() {
        val hebrew = QuickReplies.defaults(AppLanguage.HEBREW)
        assertEquals(12, hebrew.size)
        assertEquals("On my way!", hebrew.first())
        assertTrue(hebrew.contains("אני בדרך!"))
        assertFalse(hebrew.any { it.contains("junta") })
        val spanish = QuickReplies.defaults(AppLanguage.SPANISH)
        assertEquals(12, spanish.size)
        assertTrue(spanish.contains("¡Voy para allá!"))
        assertFalse(spanish.any { it.contains("אני") })
        assertEquals(6, QuickReplies.defaults(AppLanguage.ENGLISH).size)
    }

    @Test fun theScriptsLibraryStartsWithAnExampleInTheChosenLanguage() {
        assertEquals("demo_en", demoTeleprompterScript(AppLanguage.ENGLISH).id)
        assertEquals("demo_he", demoTeleprompterScript(AppLanguage.HEBREW).id)
        assertEquals("demo_es", demoTeleprompterScript(AppLanguage.SPANISH).id)
        assertTrue(HebrewGlyphEngine.containsHebrew(demoTeleprompterScript(AppLanguage.HEBREW).content))
        assertTrue(demoTeleprompterScript(AppLanguage.SPANISH).content.contains("Bienvenidos"))
        assertTrue(demoTeleprompterScript(AppLanguage.SPANISH).content.any { it.code in 0x00C0..0x00FF })
    }

    /** The lens preload is the language's own letters: none for ASCII, the alef-beit for Hebrew, accents for Spanish. */
    @Test fun theGlyphPackFollowsTheLanguage() {
        assertTrue(HebrewGlyphEngine.coreCodepoints(AppLanguage.ENGLISH).isEmpty())
        assertEquals(HebrewGlyphEngine.HEBREW_CORE_CODEPOINTS, HebrewGlyphEngine.coreCodepoints(AppLanguage.HEBREW))
        val spanish = HebrewGlyphEngine.coreCodepoints(AppLanguage.SPANISH)
        assertTrue(spanish.containsAll("ÁÉÍÓÚÑÜáéíóúñü¿¡".toList().map { it.code }))
        assertTrue(spanish.none { it < 0x80 })
        assertEquals(HebrewGlyphEngine.SPANISH_CORE_CODEPOINTS, spanish)
    }

    /** The greyed rows in the picker: the eleven menu languages the official MemoMind app shows, issue #5. */
    @Test fun theFirmwareMenuLanguagesAreTheOnesMemoMindShows() {
        assertEquals(11, FirmwareLanguages.LIST.size)
        assertEquals("简体中文 (Simplified Chinese)", FirmwareLanguages.LIST.first().label)
        assertEquals("Português (Portuguese)", FirmwareLanguages.LIST.last().label)
        // A language whose name is already English is not written out twice.
        assertEquals("English", FirmwareLanguages.LIST[2].label)
        // Every row reads differently, or the dropdown would show one line twice.
        assertEquals(FirmwareLanguages.LIST.size, FirmwareLanguages.LIST.map { it.label }.distinct().size)
        // Counting the official list from 0, which is the base Settings → Language prints the index under.
        assertEquals("Español (Spanish)", FirmwareLanguages.label(7))
        // The firmware has no Hebrew menu: everything Hebrew does happens on the phone.
        assertTrue(FirmwareLanguages.LIST.none { language -> language.nativeLabel.any { it in 'א'..'ת' } })
        assertNull(FirmwareLanguages.label(null))
        assertNull(FirmwareLanguages.label(FirmwareLanguages.LIST.size))
        assertNull(FirmwareLanguages.label(-1))
    }
}
