package com.openmemo.glasses.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openmemo.glasses.OpenMemoApp
import com.openmemo.glasses.data.AppLanguage
import com.openmemo.glasses.data.AppSettings
import com.openmemo.glasses.data.withAppLanguage
import com.openmemo.glasses.protocol.FirmwareLanguages
import com.openmemo.glasses.protocol.HebrewGlyphEngine

/**
 * Settings → Language: the one choice that decides what OpenMemo listens for, answers in, transcribes to,
 * and can draw on the lens. Picking a language moves the per-feature settings with it; the deliberate
 * "mixed" and "detect" choices are left alone (see [com.openmemo.glasses.data.withAppLanguage]).
 *
 * The glasses' own menu languages are listed under it, greyed out: OpenMemo reads the firmware's choice out
 * of the 0x01/0x06 status reply and has no command to change it
 * ([com.openmemo.glasses.protocol.reportedFirmwareLanguage]), so that list stays with the official app — see
 * [FirmwareLanguages] for where the eleven names came from and how sure the index is.
 */
@Composable
fun LanguageSettings(app: OpenMemoApp) {
    val s by app.settingsStore.settings.collectAsState()
    val glasses by app.transport.status.collectAsState()
    val language = s.appLanguage

    SectionLabel("Language")
    GroupCard {
        OptionChoiceRow(
            "Language",
            languageOptions(glasses.firmwareLanguage),
            language,
            subtitle = "What OpenMemo listens for, answers in, and can draw on the lens"
        ) { chosen ->
            if (chosen != null) app.settingsStore.update { it.withAppLanguage(chosen) }
        }
    }

    SectionLabel("Where the language goes")
    GroupCard {
        SettingRow("Listening and speaking", "Override it in Settings → AI service → Speech language") {
            Text(if (s.aiLanguage == AppSettings.MIXED_SPEECH) "Mixed" else s.aiLanguage, color = TextMuted, fontSize = 13.sp)
        }
        RowDivider()
        SettingRow("Answers are written in", "Sent to the AI service as lang") {
            Text(s.aiAnswerLanguage, color = TextMuted, fontSize = 13.sp)
        }
        RowDivider()
        SettingRow("Recordings transcribe to", "Override it in Settings → Recordings → Transcription") {
            Text(
                if (s.transcriptionLanguage == AppSettings.DETECT_LANGUAGE) "Detect" else s.transcriptionLanguage,
                color = TextMuted, fontSize = 13.sp
            )
        }
        RowDivider()
        SettingRow("Letters preloaded for the lens", lensGlyphsNote(language)) {
            Text("${HebrewGlyphEngine.coreCodepoints(language).size}", color = TextMuted, fontSize = 13.sp)
        }
        RowDivider()
        SettingRow("Reads right-to-left", "The glasses' LVGL firmware does BiDi itself; OpenMemo follows it") {
            Text(if (language.rtl) "Yes" else "No", color = TextMuted, fontSize = 13.sp)
        }
    }

    // The Hebrew-only switches, out of Advanced and into the language they belong to.
    if (language.rtl) {
        SectionLabel("Hebrew")
        GroupCard {
            SwitchRow(
                "Visual RTL shaping", s.visualRtlOrder,
                "Reorders Hebrew into right-to-left display order in the app. The glasses' LVGL firmware does " +
                    "BiDi itself, so leave this off unless the lens shows Hebrew backwards."
            ) { v -> app.settingsStore.update { it.copy(visualRtlOrder = v) } }
            RowDivider()
            SettingRow(
                "Offline speech pack",
                "Android usually has no offline Hebrew pack, so recognition without a network fails; " +
                    "a cloud speech provider (Settings → AI service) works."
            )
        }
    }

    SectionLabel("On the glasses")
    GroupCard {
        SwitchRow(
            "Send the language's letters on connect", s.autoUploadLanguageGlyphs,
            "Anything else the lens is missing is sent the first time it is needed"
        ) { v -> app.settingsStore.update { it.copy(autoUploadLanguageGlyphs = v) } }
        RowDivider()
        SettingRow("Glasses menu language", glassesMenuLanguage(glasses.firmwareLanguage)) {
            Text(
                FirmwareLanguages.label(glasses.firmwareLanguage) ?: "—",
                color = TextMuted, fontSize = 13.sp
            )
        }
    }

    Text(
        "A fresh install also takes its quick replies and its example teleprompter script from this " +
            "language; what you edited yourself is left alone. The greyed rows are the eleven menu " +
            "languages the official MemoMind app offers for firmware 1.0.127. Those are the glasses' own " +
            "menus: OpenMemo reads which one is set, and it is changed in the MemoMind app. Hebrew is not " +
            "one of them — the Hebrew above is OpenMemo's own rendering, so it works whatever the glasses' " +
            "menu is set to.",
        color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp)
    )
}

/**
 * The picker: the three languages OpenMemo speaks, then [FirmwareLanguages] greyed out underneath — issue #5
 * asks for the firmware's own languages as disabled options, and [SettingOption.enabled] is what keeps them
 * unselectable. Their `value` is null on purpose: only the app's own languages can be chosen here.
 */
private fun languageOptions(firmwareIndex: Int?): List<SettingOption<AppLanguage?>> =
    AppLanguage.entries.map { SettingOption<AppLanguage?>(it, it.nativeLabel, "${it.speechTag} · ${lensGlyphsNote(it)}") } +
        FirmwareLanguages.LIST.mapIndexed { index, firmware ->
            SettingOption<AppLanguage?>(null, firmware.label, firmwareRowNote(index, firmwareIndex))
        }

/** The note on a greyed firmware row, saying which one these glasses report (on the index base [FirmwareLanguages.at]). */
private fun firmwareRowNote(index: Int, reportedIndex: Int?): String = when (index) {
    reportedIndex -> "The glasses' own menus, and these glasses report this one (index $index). " +
        "OpenMemo reads it; change it in the MemoMind app."
    else -> "The glasses' own menus, index $index. Read-only here — set it in the MemoMind app."
}

/** What [com.openmemo.glasses.protocol.HebrewGlyphEngine.coreCodepoints] preloads for this language. */
private fun lensGlyphsNote(language: AppLanguage): String {
    val pack = HebrewGlyphEngine.coreCodepoints(language)
    if (pack.isEmpty()) return "Nothing extra; the lens font already has plain ASCII"
    return "${pack.size} letters: " + pack.joinToString("") { String(Character.toChars(it)) }
}

/**
 * The glasses answer with a firmware language index; [FirmwareLanguages] gives it a name, on the base that
 * MemoMind's list counts from 0. The index is printed as well so the reading can be checked against the
 * official app.
 */
private fun glassesMenuLanguage(index: Int?): String = when {
    index == null -> "Not read yet — the glasses answer it when they connect"
    FirmwareLanguages.at(index) == null ->
        "Index $index, outside the ${FirmwareLanguages.LIST.size} languages MemoMind lists. OpenMemo reads it; set it in the MemoMind app."
    else -> "Index $index of ${FirmwareLanguages.LIST.size}, the way MemoMind lists them. " +
        "OpenMemo reads it; set it in the MemoMind app."
}
