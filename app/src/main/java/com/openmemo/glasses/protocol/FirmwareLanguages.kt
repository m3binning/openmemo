package com.openmemo.glasses.protocol

/**
 * One menu language of the official MemoMind app, as it reads there. [label] writes it the same way
 * (`简体中文 (Simplified Chinese)`), and drops the bracket when both names are the same word.
 */
data class FirmwareLanguage(val nativeLabel: String, val englishLabel: String) {
    val label: String get() = if (nativeLabel == englishLabel) nativeLabel else "$nativeLabel ($englishLabel)"
}

/**
 * The menu languages the official MemoMind app offers for firmware 1.0.127, in the order it lists them.
 *
 * Reported from the running official app while implementing issue #5. OpenMemo has not checked the names
 * against a device, and it has no firmware to test against: the one thing it can read is the index.
 *
 * OpenMemo cannot choose one. `0x01/0x06` answers with the firmware's choice as an index
 * ([reportedFirmwareLanguage]), and no command that writes it has been found, so Settings → Language lists
 * these greyed out.
 *
 * The order is how the official app displays them, and Settings → Language counts them from 0; see [at].
 *
 * Hebrew is not among the eleven. Whatever the glasses' menus offer, Hebrew on the lens is therefore
 * OpenMemo's own work - [HebrewGlyphEngine] glyphs plus BiDi shaping on the phone - not a firmware setting.
 */
object FirmwareLanguages {

    val LIST: List<FirmwareLanguage> = listOf(
        FirmwareLanguage("简体中文", "Simplified Chinese"),
        FirmwareLanguage("繁體中文", "Traditional Chinese"),
        FirmwareLanguage("English", "English"),
        FirmwareLanguage("日本語", "Japanese"),
        FirmwareLanguage("한국어", "Korean"),
        FirmwareLanguage("Deutsch", "German"),
        FirmwareLanguage("Français", "French"),
        FirmwareLanguage("Español", "Spanish"),
        FirmwareLanguage("Italiano", "Italian"),
        FirmwareLanguage("Русский", "Russian"),
        FirmwareLanguage("Português", "Portuguese")
    )

    /**
     * The name for an index the glasses reported, counting [LIST] the way MemoMind displays it, from 0.
     *
     * The order is the official app's own; the zero base is not measured. It is what a list numbered from 0
     * in that order would mean, and nothing contradicts it — the one reply ever captured says `"lang":0`
     * (app/src/test/resources/native-settings/stock-status.json). To settle it: pick a language in MemoMind
     * and read the index Settings → Language prints beside the name. Null when the firmware answers with a
     * number outside the list.
     */
    fun at(index: Int?): FirmwareLanguage? = index?.let { LIST.getOrNull(it) }

    /** The label for a reported index, or null when the firmware answered with something off the list. */
    fun label(index: Int?): String? = at(index)?.label
}
