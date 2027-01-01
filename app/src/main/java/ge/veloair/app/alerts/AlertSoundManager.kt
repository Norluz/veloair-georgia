package ge.veloair.app.alerts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.RingtoneManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class AlertSoundPreset(
    val id: String,
    val emoji: String,
    val labelKa: String,
    val descKa: String
) {
    SYSTEM("system", "🔔", "სტანდარტული", "ტელეფონის სისტემური შეტყობინების ხმა"),
    BREEZE("breeze", "🎵", "სუფთა ნიავი", "რბილი, სასიამოვნო მელოდიური აკორდი"),
    BIKE_BELL("bike_bell", "🚲", "ველოსიპედის ზარი", "მკაფიო ორმაგი დინგ-დინგ ზარი"),
    URGENT("urgent", "⚡", "მკვეთრი სიგნალი", "ყურადღების მისაქცევი სწრაფი სიგნალი"),
    SILENT("silent", "🔇", "უხმო", "მხოლოდ ვიზუალური Popup ხმის გარეშე");

    companion object {
        fun fromId(raw: String?): AlertSoundPreset =
            entries.firstOrNull { it.id == raw } ?: BIKE_BELL
    }
}

object AlertSoundManager {

    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playJob: Job? = null

    fun play(context: Context, preset: AlertSoundPreset) {
        playJob?.cancel()
        when (preset) {
            AlertSoundPreset.SILENT -> return
            AlertSoundPreset.SYSTEM -> {
                runCatching {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    RingtoneManager.getRingtone(context.applicationContext, uri)?.play()
                }
            }
            AlertSoundPreset.BREEZE -> playJob = audioScope.launch {
                playSynthesizedChime(
                    notes = listOf(523.25 to 140, 659.25 to 140, 783.99 to 260),
                    decayRate = 5.5
                )
            }
            AlertSoundPreset.BIKE_BELL -> playJob = audioScope.launch {
                playSynthesizedChime(
                    notes = listOf(2150.0 to 130, 0.0 to 55, 2150.0 to 240),
                    decayRate = 10.0,
                    overtoneRatio = 2.02
                )
            }
            AlertSoundPreset.URGENT -> playJob = audioScope.launch {
                playSynthesizedChime(
                    notes = listOf(980.0 to 110, 0.0 to 50, 1280.0 to 110, 0.0 to 50, 980.0 to 150),
                    decayRate = 3.5
                )
            }
        }
    }

    private suspend fun playSynthesizedChime(
        notes: List<Pair<Double, Int>>,
        decayRate: Double,
        overtoneRatio: Double = 1.5
    ) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 22050
            val totalMs = notes.sumOf { it.second }
            val totalSamples = (sampleRate * totalMs) / 1000
            val pcm = ShortArray(totalSamples)
            var offset = 0

            for ((freq, durMs) in notes) {
                val count = ((sampleRate * durMs) / 1000).coerceAtMost(totalSamples - offset)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val sample = if (freq <= 0.0) {
                        0.0
                    } else {
                        val env = exp(-decayRate * t) * (1.0 - exp(-90.0 * t))
                        val wave = 0.72 * sin(2.0 * PI * freq * t) +
                            0.28 * sin(2.0 * PI * freq * overtoneRatio * t)
                        wave * env * 0.65
                    }
                    pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
                }
                offset += count
            }

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            delay((totalMs + 120).toLong())
        } finally {
            track?.let {
                runCatching { it.stop() }
                runCatching { it.release() }
            }
        }
    }
}
