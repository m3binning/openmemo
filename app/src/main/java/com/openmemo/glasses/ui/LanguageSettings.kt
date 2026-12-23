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
import com.openmemo.glasses.protocol.HebrewGlyphEngine

/**
 * Settings → Language: the one choice that decides what OpenMemo listens for, answers in, transcribes to,
 * and can draw on the lens. Picking a language moves the per-feature settings with it; the deliberate
 * "mixed" and "detect" choices are left alone (see [com.openmemo.glasses.data.withAppLanguage]).
 *
 * Languages only the glasses' firmware knows are listed greyed out. OpenMemo reads the firmware's language
 * index out of the 0x01/0x06 status reply and has no documented command to change it
 * ([com.openmemo.glasses.protocol.reportedFirmwareLanguage]), so that choice stays with the official app.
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
            Text(glasses.firmwareLanguage?.toString() ?: "—", color = TextMuted, fontSize = 13.sp)
        }
    }

    Text(
        "A fresh install also takes its quick replies and its example teleprompter script from this " +
            "language; what you edited yourself is left alone. The official MemoMind app lists more " +
            "languages for firmware 1.0.127: those set the glasses' own menus, which this protocol reports " +
            "but cannot be asked to change, so they stay read-only here — file an issue with the names " +
            "MemoMind shows you and OpenMemo will grey them into this list.",
        color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp)
    )
}

/**
 * The picker: the three languages OpenMemo speaks, then one greyed row for the ones only the glasses'
 * firmware speaks (issue #5 asks for those as disabled options).
 *
 * What OpenMemo can prove about the firmware's list is that the setting exists and which index it is on
 * ([com.openmemo.glasses.protocol.reportedFirmwareLanguage]); it has no published name for those indices and
 * no command to write one. So this row says exactly that rather than inventing names. The languages the
 * MemoMind app shows for firmware 1.0.127 belong here with `enabled = false`, and nothing else needs to
 * change once someone has written them down.
 */
private fun languageOptions(firmwareIndex: Int?): List<SettingOption<AppLanguage?>> =
    AppLanguage.entries.map { SettingOption<AppLanguage?>(it, it.nativeLabel, "${it.speechTag} · ${lensGlyphsNote(it)}") } +
        SettingOption<AppLanguage?>(null, "Glasses firmware languages", firmwareMenuNote(firmwareIndex))

/** What the greyed row can honestly say about the glasses' own menu language. */
private fun firmwareMenuNote(index: Int?): String =
    "The glasses keep their own menu language in firmware" +
        (if (index == null) ", one OpenMemo has not read yet. " else ", index $index now. ") +
        "The protocol reports it and has no command to set it, so change it in the MemoMind app."

/** What [com.openmemo.glasses.protocol.HebrewGlyphEngine.coreCodepoints] preloads for this language. */
private fun lensGlyphsNote(language: AppLanguage): String {
    val pack = HebrewGlyphEngine.coreCodepoints(language)
    if (pack.isEmpty()) return "Nothing extra; the lens font already has plain ASCII"
    return "${pack.size} letters: " + pack.joinToString("") { String(Character.toChars(it)) }
}

/** The glasses answer with a firmware language index; the manufacturer publishes neither names nor a setter. */
private fun glassesMenuLanguage(index: Int?): String = when (index) {
    null -> "Not read yet — the glasses answer it when they connect"
    else -> "Index $index reported by the glasses. OpenMemo reads it; set it in the MemoMind app."
}
