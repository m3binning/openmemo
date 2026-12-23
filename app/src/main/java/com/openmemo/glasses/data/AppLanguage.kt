package com.openmemo.glasses.data

import java.util.Locale

/**
 * The language the user works in. One choice in Settings → Language drives:
 *
 *  - the speech recognizer and the cloud speech providers ([speechTag]),
 *  - the `lang` OpenMemo asks its AI service to answer in ([speechTag]),
 *  - the language recordings are transcribed in ([sttCode]),
 *  - which glyphs are preloaded for the lens (Hebrew letters, Spanish accents —
 *    [com.openmemo.glasses.protocol.HebrewGlyphEngine.coreCodepoints]),
 *  - the language-specific settings fieldset on the same screen (Hebrew's RTL shaping),
 *  - the example teleprompter script and the quick replies a new install starts with.
 *
 * The glasses' own menu language is a separate firmware setting that OpenMemo only reads; see
 * [com.openmemo.glasses.protocol.reportedFirmwareLanguage] and Settings → Language.
 */
enum class AppLanguage(
    /** English name, for lists and notes written in English. */
    val label: String,
    /** The name written in the language itself, which is how the picker shows it. */
    val nativeLabel: String,
    /** ISO 639-1 code. */
    val languageCode: String,
    /** BCP-47 tag for the recognizers and for the AI service's `lang`. */
    val speechTag: String,
    /** Language code for whisper.cpp and the cloud transcription providers. */
    val sttCode: String,
    /** True when the language reads right-to-left. */
    val rtl: Boolean
) {
    ENGLISH("English", "English", "en", "en-US", "en", false),
    HEBREW("Hebrew", "עברית", "he", "he-IL", "he", true),
    SPANISH("Spanish", "Español", "es", "es-MX", "es", false);

    companion object {
        /**
         * The phone's language, for a first run. Anything OpenMemo doesn't speak starts in English.
         * `iw` is the legacy ISO code for Hebrew that some devices still report.
         */
        fun fromDevice(locale: Locale = Locale.getDefault()): AppLanguage =
            when (locale.language.lowercase()) {
                "iw", "he" -> HEBREW
                "es" -> SPANISH
                else -> ENGLISH
            }

        /**
         * The language an existing install was using, from its stored speech tag ("he-IL", "es-MX") or
         * transcription code ("he", "es"). Null for a fresh install or a code that says nothing ("auto").
         */
        fun fromStored(speechTag: String?, transcriptionCode: String?): AppLanguage? {
            val stored = listOf(twoLetter(speechTag), twoLetter(transcriptionCode)).filterNotNull()
            return entries.firstOrNull { it.languageCode in stored }
        }

        private fun twoLetter(tag: String?): String? =
            tag?.substringBefore('-')?.substringBefore('_')?.lowercase()?.takeIf { it.length == 2 }
    }
}

/**
 * Applying a language: the per-feature settings follow it, except the choices that say "don't pick one" —
 * mixed speech and detection for recordings — which stay as the user left them.
 */
fun AppSettings.withAppLanguage(language: AppLanguage): AppSettings = copy(
    appLanguage = language,
    aiLanguage = if (aiLanguage == AppSettings.MIXED_SPEECH) AppSettings.MIXED_SPEECH else language.speechTag,
    transcriptionLanguage = if (transcriptionLanguage == AppSettings.DETECT_LANGUAGE) AppSettings.DETECT_LANGUAGE else language.sttCode
)

/** The quick replies a new install offers: English plus the chosen language. */
object QuickReplies {
    private val ENGLISH = listOf("On my way!", "Call you soon", "In a meeting, text me", "Give me 5 mins", "OK", "Thanks!")
    private val HEBREW = listOf("אני בדרך!", "אחזור אליך תכף", "אני בפגישה, שלח הודעה", "עוד 5 דקות", "מעולה, תודה!", "סגור")
    private val SPANISH = listOf("¡Voy para allá!", "Te marco en un momento", "Estoy en una junta, mándame mensaje", "Dame 5 minutos", "Va, gracias", "Sale")

    fun defaults(language: AppLanguage): List<String> = ENGLISH + when (language) {
        AppLanguage.ENGLISH -> emptyList()
        AppLanguage.HEBREW -> HEBREW
        AppLanguage.SPANISH -> SPANISH
    }
}

/** The example script the scripts library starts with, in the chosen language. */
fun demoTeleprompterScript(language: AppLanguage): TeleprompterScript = when (language) {
    AppLanguage.ENGLISH -> TeleprompterScript(
        id = "demo_en",
        title = "Welcome Pitch (English)",
        content = "Welcome to OpenMemo.\nYour smart glasses are now completely free.\nUse volume keys or auto-scroll to pace your delivery smoothly.\nSpeak naturally and maintain eye contact with your audience."
    )
    AppLanguage.HEBREW -> TeleprompterScript(
        id = "demo_he",
        title = "טסט טלפרומפטר בעברית",
        content = "שלום וברוכים הבאים ל-OpenMemo!\nהמשקפיים מציגים עברית בצורה טבעית לחלוטין.\nאפשר לעבור עמוד עם כפתורי הווליום או לגלול אוטומטית.\nכל השליטה בידיים שלך בלי שרתים חיצוניים."
    )
    AppLanguage.SPANISH -> TeleprompterScript(
        id = "demo_es",
        title = "Bienvenida (español)",
        content = "Bienvenidos a OpenMemo.\nTus lentes inteligentes ahora son completamente libres.\nUsa las teclas de volumen o el desplazamiento automático para marcar tu ritmo.\nHabla con naturalidad y mantén el contacto visual con tu público."
    )
}
