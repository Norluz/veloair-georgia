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
    CRYSTAL_DROP("crystal_drop", "💧", "ბროლის წვეთი", "სუფთა წყლის წვეთის რბილი ხმა"),
    GLASS_CHIME("glass_chime", "✨", "მინის ზარი", "ნაზი პრემიალური კრისტალის ჟღერადობა"),
    MARIMBA_POP("marimba_pop", "🪘", "მარიმბა", "თბილი ხის ნოტების მხიარული აკორდი"),
    SPRING_BIRD("spring_bird", "🐦", "ჩიტის გალობა", "ბუნებრივი საგაზაფხულო ჭიკჭიკი"),
    MOUNTAIN_WIND("mountain_wind", "🍃", "მთის ნიავი", "ჰაეროვანი დამამშვიდებელი მელოდია"),
    ZEN_GONG("zen_gong", "🔔", "ზენ გონგი", "ღრმა, მშვიდი მედიტაციური ზარი"),
    PIANO_CHORD("piano_chord", "🎹", "როიალის აკორდი", "რბილი კლასიკური პიანინოს ხმა"),
    BIKE_BELL("bike_bell", "🚲", "ველოსიპედის ზარი", "მკაფიო მეტალის ორმაგი დინგ-დინგ"),
    BUBBLE_BLOOP("bubble_bloop", "🫧", "ჰაერის ბუშტი", "სახალისო რბილი ბუშტის პოპ-ხმა"),
    SONAR_PING("sonar_ping", "📡", "რადარის პინგი", "სუფთა ტექნოლოგიური ექო-სიგნალი"),
    CYBER_SPARK("cyber_spark", "⚡", "ელექტრო სპარკი", "თანამედროვე სწრაფი ციფრული აკორდი"),
    URGENT_ALERT("urgent_alert", "🚨", "სასწრაფო სიგნალი", "მკვეთრი გაფრთხილება დაბინძურებაზე"),
    SYSTEM("system", "📱", "ტელეფონის ხმა", "თქვენი მოწყობილობის სისტემური ხმა"),
    SILENT("silent", "🔇", "უხმო", "მხოლოდ ვიზუალური შეტყობინება ხმის გარეშე");

    companion object {
        fun fromId(raw: String?): AlertSoundPreset = when (raw) {
            "breeze" -> MOUNTAIN_WIND
            "urgent" -> URGENT_ALERT
            else -> entries.firstOrNull { it.id == raw } ?: CRYSTAL_DROP
        }
    }
}

object AlertSoundManager {

    private const val SAMPLE_RATE = 22050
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
            AlertSoundPreset.CRYSTAL_DROP -> playJob = audioScope.launch {
                playPcm(
                    buildSweepPcm(
                        segments = listOf(
                            SweepSeg(startHz = 520.0, endHz = 1240.0, durMs = 95, decay = 9.0, gain = 0.72),
                            SweepSeg(startHz = 0.0, endHz = 0.0, durMs = 35, decay = 1.0, gain = 0.0),
                            SweepSeg(startHz = 780.0, endHz = 1580.0, durMs = 140, decay = 11.0, gain = 0.55)
                        )
                    )
                )
            }
            AlertSoundPreset.GLASS_CHIME -> playJob = audioScope.launch {
                playPcm(
                    buildChordPcm(
                        freqs = listOf(1046.5, 1318.5, 1567.98, 2093.0),
                        durMs = 760,
                        decay = 4.2,
                        overtoneRatio = 2.005,
                        overtoneGain = 0.20,
                        staggerMs = 45
                    )
                )
            }
            AlertSoundPreset.MARIMBA_POP -> playJob = audioScope.launch {
                playPcm(
                    buildNotesPcm(
                        notes = listOf(392.0 to 105, 523.25 to 105, 659.25 to 160),
                        decayRate = 13.5,
                        overtoneRatio = 3.98,
                        overtoneGain = 0.16,
                        gain = 0.78
                    )
                )
            }
            AlertSoundPreset.SPRING_BIRD -> playJob = audioScope.launch {
                playPcm(
                    buildSweepPcm(
                        segments = listOf(
                            SweepSeg(startHz = 1850.0, endHz = 2780.0, durMs = 85, decay = 7.0, gain = 0.42),
                            SweepSeg(startHz = 0.0, endHz = 0.0, durMs = 45, decay = 1.0, gain = 0.0),
                            SweepSeg(startHz = 2100.0, endHz = 3150.0, durMs = 75, decay = 6.5, gain = 0.45),
                            SweepSeg(startHz = 3150.0, endHz = 2350.0, durMs = 95, decay = 9.0, gain = 0.38)
                        )
                    )
                )
            }
            AlertSoundPreset.MOUNTAIN_WIND -> playJob = audioScope.launch {
                playPcm(
                    buildNotesPcm(
                        notes = listOf(523.25 to 145, 587.33 to 145, 783.99 to 165, 1046.5 to 320),
                        decayRate = 4.8,
                        overtoneRatio = 1.5,
                        overtoneGain = 0.22,
                        gain = 0.62
                    )
                )
            }
            AlertSoundPreset.ZEN_GONG -> playJob = audioScope.launch {
                playPcm(
                    buildChordPcm(
                        freqs = listOf(220.0, 329.63, 440.0, 523.25),
                        durMs = 1100,
                        decay = 2.6,
                        overtoneRatio = 2.41,
                        overtoneGain = 0.24,
                        staggerMs = 10
                    )
                )
            }
            AlertSoundPreset.PIANO_CHORD -> playJob = audioScope.launch {
                playPcm(
                    buildChordPcm(
                        freqs = listOf(261.63, 329.63, 392.0, 493.88),
                        durMs = 880,
                        decay = 3.2,
                        overtoneRatio = 2.0,
                        overtoneGain = 0.30,
                        staggerMs = 30
                    )
                )
            }
            AlertSoundPreset.BIKE_BELL -> playJob = audioScope.launch {
                playPcm(
                    buildNotesPcm(
                        notes = listOf(2150.0 to 130, 0.0 to 55, 2150.0 to 260),
                        decayRate = 9.5,
                        overtoneRatio = 2.02,
                        overtoneGain = 0.32,
                        gain = 0.62
                    )
                )
            }
            AlertSoundPreset.BUBBLE_BLOOP -> playJob = audioScope.launch {
                playPcm(
                    buildSweepPcm(
                        segments = listOf(
                            SweepSeg(startHz = 280.0, endHz = 760.0, durMs = 100, decay = 8.5, gain = 0.78),
                            SweepSeg(startHz = 0.0, endHz = 0.0, durMs = 35, decay = 1.0, gain = 0.0),
                            SweepSeg(startHz = 360.0, endHz = 960.0, durMs = 120, decay = 10.0, gain = 0.68)
                        )
                    )
                )
            }
            AlertSoundPreset.SONAR_PING -> playJob = audioScope.launch {
                playPcm(
                    buildEchoPingPcm(
                        freqHz = 1180.0,
                        pingMs = 210,
                        echoDelayMs = 180,
                        echoes = 3
                    )
                )
            }
            AlertSoundPreset.CYBER_SPARK -> playJob = audioScope.launch {
                playPcm(
                    buildNotesPcm(
                        notes = listOf(659.25 to 65, 880.0 to 65, 1318.5 to 65, 1760.0 to 180),
                        decayRate = 8.0,
                        overtoneRatio = 2.5,
                        overtoneGain = 0.25,
                        gain = 0.56
                    )
                )
            }
            AlertSoundPreset.URGENT_ALERT -> playJob = audioScope.launch {
                playPcm(
                    buildNotesPcm(
                        notes = listOf(980.0 to 110, 0.0 to 50, 1320.0 to 110, 0.0 to 50, 980.0 to 160),
                        decayRate = 3.2,
                        overtoneRatio = 1.5,
                        overtoneGain = 0.30,
                        gain = 0.72
                    )
                )
            }
        }
    }

    private data class SweepSeg(
        val startHz: Double,
        val endHz: Double,
        val durMs: Int,
        val decay: Double,
        val gain: Double
    )

    private fun buildNotesPcm(
        notes: List<Pair<Double, Int>>,
        decayRate: Double,
        overtoneRatio: Double,
        overtoneGain: Double,
        gain: Double
    ): ShortArray {
        val totalMs = notes.sumOf { it.second }
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val pcm = ShortArray(totalSamples)
        var offset = 0
        for ((freq, durMs) in notes) {
            val count = ((SAMPLE_RATE * durMs) / 1000).coerceAtMost(totalSamples - offset)
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val sample = if (freq <= 0.0) {
                    0.0
                } else {
                    val env = exp(-decayRate * t) * (1.0 - exp(-110.0 * t))
                    val wave = (1.0 - overtoneGain) * sin(2.0 * PI * freq * t) +
                        overtoneGain * sin(2.0 * PI * freq * overtoneRatio * t)
                    wave * env * gain
                }
                pcm[offset + i] = toPcm16(sample)
            }
            offset += count
        }
        return pcm
    }

    private fun buildSweepPcm(segments: List<SweepSeg>): ShortArray {
        val totalMs = segments.sumOf { it.durMs }
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val pcm = ShortArray(totalSamples)
        var offset = 0
        for (seg in segments) {
            val count = ((SAMPLE_RATE * seg.durMs) / 1000).coerceAtMost(totalSamples - offset)
            var phase = 0.0
            for (i in 0 until count) {
                val frac = i.toDouble() / count.coerceAtLeast(1)
                val t = i.toDouble() / SAMPLE_RATE
                val freq = seg.startHz + (seg.endHz - seg.startHz) * frac
                val sample = if (freq <= 0.0) {
                    0.0
                } else {
                    phase += (2.0 * PI * freq) / SAMPLE_RATE
                    val env = exp(-seg.decay * t) * (1.0 - exp(-140.0 * t))
                    sin(phase) * env * seg.gain
                }
                pcm[offset + i] = toPcm16(sample)
            }
            offset += count
        }
        return pcm
    }

    private fun buildChordPcm(
        freqs: List<Double>,
        durMs: Int,
        decay: Double,
        overtoneRatio: Double,
        overtoneGain: Double,
        staggerMs: Int
    ): ShortArray {
        val totalSamples = (SAMPLE_RATE * durMs) / 1000
        val mix = DoubleArray(totalSamples)
        freqs.forEachIndexed { idx, freq ->
            val startSample = (SAMPLE_RATE * (idx * staggerMs)) / 1000
            for (i in startSample until totalSamples) {
                val t = (i - startSample).toDouble() / SAMPLE_RATE
                val env = exp(-decay * t) * (1.0 - exp(-85.0 * t))
                val voice = (1.0 - overtoneGain) * sin(2.0 * PI * freq * t) +
                    overtoneGain * sin(2.0 * PI * freq * overtoneRatio * t)
                mix[i] += voice * env / freqs.size.coerceAtLeast(1)
            }
        }
        return ShortArray(totalSamples) { i -> toPcm16(mix[i] * 1.15) }
    }

    private fun buildEchoPingPcm(
        freqHz: Double,
        pingMs: Int,
        echoDelayMs: Int,
        echoes: Int
    ): ShortArray {
        val totalMs = pingMs + echoDelayMs * echoes
        val totalSamples = (SAMPLE_RATE * totalMs) / 1000
        val mix = DoubleArray(totalSamples)
        val pingSamples = (SAMPLE_RATE * pingMs) / 1000
        for (e in 0..echoes) {
            val start = (SAMPLE_RATE * (e * echoDelayMs)) / 1000
            val amp = when (e) {
                0 -> 0.65
                1 -> 0.34
                2 -> 0.17
                else -> 0.08
            }
            val end = (start + pingSamples).coerceAtMost(totalSamples)
            for (i in start until end) {
                val t = (i - start).toDouble() / SAMPLE_RATE
                val env = exp(-9.5 * t) * (1.0 - exp(-120.0 * t))
                mix[i] += sin(2.0 * PI * freqHz * t) * env * amp
            }
        }
        return ShortArray(totalSamples) { i -> toPcm16(mix[i]) }
    }

    private fun toPcm16(sample: Double): Short {
        return (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
    }

    private suspend fun playPcm(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        var track: AudioTrack? = null
        try {
            val totalMs = (pcm.size * 1000L) / SAMPLE_RATE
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            delay(totalMs + 140L)
        } finally {
            track?.let {
                runCatching { it.stop() }
                runCatching { it.release() }
            }
        }
    }
}
