package com.openmemo.glasses.ai

import kotlin.math.sqrt

/**
 * Example phrases per command, in the languages of Settings → Language (English, Hebrew, Spanish),
 * and the nearest-example rule used with EmbeddingGemma.
 */
object CommandExamples {
    data class Command(val command: VoiceCommand, val examples: List<String>)

    val COMMANDS = listOf(
        Command(VoiceCommand.NEXT_SONG, listOf("next song", "skip this song", "next track", "skip", "play the next song", "change the song",
            "skip to the next one", "I don't like this song", "שיר הבא", "תעביר שיר", "דלג על השיר", "no me gusta esta canción", "cambia de canción", "la siguiente", "pasa de canción", "siguiente", "siguiente canción")),
        Command(VoiceCommand.PREVIOUS_SONG, listOf("previous song", "go back one song", "previous track", "play the last song again",
            "back to the previous track", "השיר הקודם", "שיר קודם", "תחזור לשיר הקודם", "la canción anterior", "la anterior", "vuelve a la canción anterior", "canción anterior")),
        Command(VoiceCommand.PAUSE_MUSIC, listOf("pause the music", "stop the music", "pause", "mute the music", "stop playing",
            "תעצור את המוזיקה", "השהה", "detén la música", "para la música", "pausa la música", "silencia la música", "pausa")),
        Command(VoiceCommand.PLAY_MUSIC, listOf("play music", "resume the music", "resume", "unpause", "continue playing", "start the music",
            "תמשיך לנגן", "תנגן מוזיקה", "pon música", "reanuda la música", "sigue con la música", "reproducir")),
        Command(VoiceCommand.START_MEETING, listOf("record the meeting", "start recording", "record meeting", "start a meeting recording",
            "תקליט את הפגישה", "תתחיל להקליט", "הקלט פגישה", "graba la reunión", "empieza a grabar", "inicia la grabación", "graba la junta")),
        Command(VoiceCommand.STOP_MEETING, listOf("stop recording", "stop the meeting recording", "end recording", "finish the recording",
            "תפסיק להקליט", "עצור הקלטה", "סיים הקלטה", "detén la grabación", "para de grabar", "termina la grabación", "deja de grabar"))
    )

    /**
     * Below this cosine similarity the sentence is treated as a question for the AI. Tuned on the phone with
     * EmbeddingGemma (seq256): commands scored 0.73+, questions 0.73 or less. The Spanish examples joined the
     * list for issue #5, after that measurement — the margin is worth re-checking on a device with Spanish
     * speech before changing this number again.
     */
    const val THRESHOLD = 0.76f

    /** Returns the command of the closest example, or null when nothing is close enough. */
    fun <T> nearest(query: FloatArray, examples: List<Pair<T, FloatArray>>, threshold: Float = THRESHOLD): T? =
        best(query, examples).takeIf { it.second >= threshold }?.first

    /** The closest example's command and its similarity. */
    fun <T> best(query: FloatArray, examples: List<Pair<T, FloatArray>>): Pair<T, Float> =
        examples.map { it.first to cosine(query, it.second) }.maxBy { it.second }

    fun cosine(a: FloatArray, b: FloatArray): Float {
        var dot = 0f; var na = 0f; var nb = 0f
        for (i in a.indices) { dot += a[i] * b[i]; na += a[i] * a[i]; nb += b[i] * b[i] }
        return dot / sqrt(na * nb)
    }
}
