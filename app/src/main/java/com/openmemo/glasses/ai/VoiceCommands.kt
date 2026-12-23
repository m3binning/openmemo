package com.openmemo.glasses.ai

/**
 * Actions you can trigger by voice after a glasses long-press. Each can be turned off in Settings;
 * a disabled action's words go to the AI service instead. [canonical] is the phrase handed to plugins.
 *
 * Each command answers in English, Hebrew and Spanish — the languages of Settings → Language — whichever
 * one is selected, because a command is given in whatever language the user happens to be speaking.
 */
enum class VoiceCommand(val label: String, val canonical: String, val phrases: List<String>) {
    START_MEETING("Start meeting recording", "record meeting", listOf(
        "record meeting", "record the meeting", "start recording", "start meeting", "record a meeting",
        // Spanish. Lower case and no punctuation: VoiceCommands.normalize lowercases before comparing.
        "grabar reunion", "grabar reunión", "grabar la reunion", "grabar la reunión", "grabar junta",
        "iniciar reunion", "iniciar reunión", "iniciar la reunión", "comenzar reunión", "empezar a grabar",
        "inicia la grabación", "graba la reunión",
        "הקלט פגישה", "תקליט פגישה", "התחל הקלטה", "תתחיל הקלטה", "תתחיל להקליט", "הקלטת פגישה")),
    STOP_MEETING("Stop meeting recording", "stop recording", listOf(
        "stop recording", "stop meeting", "end meeting", "end recording", "finish recording",
        // Spanish. Multi-word only: match() looks for these inside a short sentence.
        "detener grabacion", "detener grabación", "detener la grabación", "detén la grabación",
        "parar la grabación", "terminar la grabación", "termina la grabación", "finalizar la grabación",
        "dejar de grabar", "para de grabar", "fin de la grabación",
        "cerrar la reunión", "terminar la reunión", "termina la reunión", "acabar la reunión",
        "עצור הקלטה", "תעצור הקלטה", "סיים הקלטה", "תסיים הקלטה", "הפסק הקלטה", "סיום פגישה", "סיים פגישה")),
    NEXT_SONG("Next song", "next song", listOf(
        "next song", "next track", "skip song", "skip", "next", "שיר הבא", "הבא", "דלג", "נקסט", "סקיפ",
        "siguiente canción", "siguiente cancion", "canción siguiente", "siguiente", "saltar canción",
        "saltar cancion", "siguiente pista", "cambia de canción", "pon la siguiente")),
    PREVIOUS_SONG("Previous song", "previous song", listOf(
        "previous song", "previous track", "last song", "go back", "previous", "back", "שיר קודם", "הקודם", "אחורה", "פרוויוס", "בק",
        "canción anterior", "cancion anterior", "anterior", "pista anterior", "retrocede una canción", "vuelve a la anterior")),
    PAUSE_MUSIC("Pause music", "pause music", listOf(
        "pause music", "stop music", "pause", "stop", "השהה", "עצור מוזיקה", "עצור שיר", "עצור", "פוז", "סטופ",
        "pausa", "pausar", "pausar la música", "pausa la música", "detener la música", "detén la música",
        "para la música", "silenciar la música")),
    PLAY_MUSIC("Play music", "play music", listOf(
        "play music", "resume music", "play", "resume", "continue", "נגן", "המשך לנגן", "המשך", "פליי", "ריזיום",
        "reproducir", "reproduce", "reproducir música", "pon música", "poner música", "continua",
        "continúa", "reanudar la música", "sigue con la música"));

    val isMeeting get() = this == START_MEETING || this == STOP_MEETING
}

/**
 * Command or AI question? A bare command phrase runs at once. Anything else is decided by the on-phone
 * model; without a model, short utterances are matched against the phrases.
 */
object VoiceCommands {
    /** [model] returns null for "this is not a command", and that answer is final. */
    fun decide(utterance: String, model: ((String) -> VoiceCommand?)?): VoiceCommand? =
        exact(utterance) ?: if (model == null) match(utterance) else model(utterance)

    /** The utterance is nothing but a command phrase ("next", "הקלט פגישה"). */
    fun exact(utterance: String): VoiceCommand? {
        val text = normalize(utterance)
        return VoiceCommand.entries.firstOrNull { text in it.phrases }
    }

    // "נקסט נקסט נקסט" -> "נקסט": people repeat the command word.
    private fun normalize(utterance: String): String =
        utterance.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), " ").trim()
            .split(Regex("\\s+")).fold(listOf<String>()) { acc, w -> if (acc.lastOrNull() == w) acc else acc + w }
            .joinToString(" ")

    /** Only short utterances count, so questions *about* recordings or songs still reach the AI. */
    fun match(utterance: String): VoiceCommand? {
        val text = normalize(utterance)
        if (text.isEmpty() || text.split(" ").size > 5) return null
        // Meeting phrases first: "stop recording" must not become "stop" (pause music).
        val meeting = VoiceCommand.entries.filter { it.isMeeting }.firstOrNull { c -> c.phrases.any { text.contains(it) } }
        if (meeting != null) return meeting
        if (text.split(" ").size > 4) return null
        return VoiceCommand.entries.filterNot { it.isMeeting }.firstOrNull { c -> c.phrases.any { matches(text, it) } }
    }

    /** One-word commands ("next", "play") must be the whole utterance; phrases may have words around them. */
    private fun matches(text: String, phrase: String): Boolean {
        if (text == phrase) return true
        if (!phrase.contains(' ')) return false
        return text.startsWith("$phrase ") || text.endsWith(" $phrase")
    }
}
