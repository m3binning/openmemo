package com.openmemo.glasses.protocol

import com.openmemo.glasses.data.AppSettings
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Ordinary STRING fields (e.g. AI answers) aren't metadata, even when their text looks like JSON. */
internal fun DataPackage.metadataObjects(): List<JSONObject> {
    val systemQuery = serviceId == MemoProtocol.SVC_SYSTEM && (commandId == 0x06 || commandId == 0x02)
    if (bodyFields.any { it.type == TlvType.STATUS.code && (it.length != 1 || it.asUint8() != 0) }) return emptyList()
    return bodyFields.mapNotNull { field ->
        if (field.type != TlvType.JSON.code && !(systemQuery && field.type == TlvType.STRING.code)) return@mapNotNull null
        try { JSONObject(field.asUtf8()) } catch (_: JSONException) { null } // other replies include JSON arrays
    }
}

internal fun DataPackage.reportedShortcutSlots(metadata: List<JSONObject> = metadataObjects()): List<Int>? {
    if (serviceId != MemoProtocol.SVC_SYSTEM || commandId != 0x06) return null
    val raw = metadata.singleOrNull()?.opt("hd_feature") as? String ?: return null
    val array = try { JSONArray(raw) } catch (_: JSONException) { return null }
    if (array.length() != 3) return null
    return List(3) { i -> (array.opt(i) as? Int)?.takeIf { it in 0..255 } ?: return null }
}

/**
 * The glasses' own menu language: the `lang` field of the 0x01/0x06 read-settings reply - a small index
 * rather than an ISO tag, sitting next to `font` in the captured reply
 * (app/src/test/resources/native-settings/stock-status.json: `"lang":0,"font":0`).
 *
 * Nothing writes it back. The settings commands OpenMemo has for the system service are screen height
 * `0x0A`, distance `0x0B`, brightness `0x0E`, auto-brightness `0x0F`, screen-on time `0x16` and long
 * recording `0x32` - see [MemoProtocol] - and none of them is language; docs/PROTOCOL.md lists no other
 * write either. So OpenMemo reports what the glasses say and leaves the change to the official MemoMind app,
 * whose eleven menu languages are [FirmwareLanguages] (issue #5).
 *
 * Which index means which language is still an assumption. That capture is the only index anyone here has
 * seen, and [FirmwareLanguages] holds the order the official app displays, so [FirmwareLanguages.at] counts
 * it from 0 - Settings → Language prints the index next to the name so a device can confirm or correct it.
 */
internal fun DataPackage.reportedFirmwareLanguage(metadata: List<JSONObject> = metadataObjects()): Int? {
    if (serviceId != MemoProtocol.SVC_SYSTEM || commandId != 0x06) return null
    return metadata.firstOrNull { it.opt("lang") is Int }?.getInt("lang")?.takeIf { it in 0..255 }
}

/** Keep the previous value on absent or invalid fields. The stock 01/06 reply uses the short keys. */
internal fun AppSettings.withDisplayStatus(obj: JSONObject, stock: Boolean = true): AppSettings {
    fun field(wire: String, legacy: String, range: IntRange): Int? {
        val key = if (stock && obj.has(wire)) wire else legacy
        return (obj.opt(key) as? Int)?.takeIf { it in range }
    }
    return copy(
        deviceBrightness = field("brt", "brightness", 1..10) ?: deviceBrightness,
        screenHeight = field("pos", "screenHeight", 0..8) ?: screenHeight,
        screenDistance = field("dist", "screenDistance", 0..8) ?: screenDistance,
        screenOnTimeSec = field("light_ut", "screenOnTime", 5..20) ?: screenOnTimeSec,
        autoBrightness = field("autobrt", "autoBrightness", 0..1)?.let { it == 1 } ?: autoBrightness
    )
}
