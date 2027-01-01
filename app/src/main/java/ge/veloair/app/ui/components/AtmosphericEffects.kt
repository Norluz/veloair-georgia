package ge.veloair.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.WeatherSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AtmosphereMode(val labelKa: String) {
    AUTO("ავტო"),
    CLEAR_FRESH("✨ სუფთა ჰაერი"),
    WIND("💨 ქარი"),
    RAIN("🌧️ წვიმა"),
    SNOW("❄️ თოვლი"),
    BAD_AIR("🌫️ ცუდი ჰაერი")
}

fun resolveLiveAtmosphere(weather: WeatherSnapshot?, aqiLevel: AqiLevel): AtmosphereMode {
    val code = weather?.weatherCode ?: -1
    val wind = weather?.windKmh ?: 0.0
    return when {
        code in 51..67 || code in 80..82 || code in 95..99 -> AtmosphereMode.RAIN
        code in 71..77 || code in 85..86 -> AtmosphereMode.SNOW
        aqiLevel == AqiLevel.POOR || aqiLevel == AqiLevel.VERY_POOR || code == 45 || code == 48 -> AtmosphereMode.BAD_AIR
        wind >= 15.0 -> AtmosphereMode.WIND
        aqiLevel == AqiLevel.MODERATE -> AtmosphereMode.BAD_AIR
        else -> AtmosphereMode.CLEAR_FRESH
    }
}

@Composable
fun AtmosphericBackdropAnimation(
    mode: AtmosphereMode,
    windKmh: Double,
    isStorm: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "atmo_anim")
    val fastPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_phase"
    )
    val slowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_phase"
    )
    val breathePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Ambient soft atmospheric depth orbs
        drawCircle(
            color = Color.White.copy(alpha = 0.08f + 0.03f * breathePhase),
            radius = size.minDimension * 0.62f,
            center = Offset(w * 0.92f, h * 0.14f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.05f),
            radius = size.minDimension * 0.45f,
            center = Offset(w * 0.08f, h * 0.95f)
        )

        when (mode) {
            AtmosphereMode.RAIN -> {
                val slant = (12f + (windKmh.toFloat().coerceIn(0f, 35f) * 0.6f))
                val dropCount = 26
                for (i in 0 until dropCount) {
                    val seedX = ((i * 37) % 100) / 100f
                    val speedMul = 0.85f + (i % 4) * 0.18f
                    val progress = ((fastPhase * speedMul + (i * 0.137f)) % 1f)
                    val x = (seedX * (w + 60f) - 30f) - progress * slant
                    val y = progress * (h + 50f) - 30f
                    val len = 16f + (i % 3) * 8f
                    drawLine(
                        color = Color.White.copy(alpha = 0.24f + (i % 3) * 0.09f),
                        start = Offset(x, y),
                        end = Offset(x - slant * 0.22f, y + len),
                        strokeWidth = 2.0f + (i % 2) * 0.8f,
                        cap = StrokeCap.Round
                    )
                }
                // Subtle storm lightning shimmer
                if (isStorm && fastPhase > 0.88f && fastPhase < 0.93f) {
                    drawRect(color = Color.White.copy(alpha = 0.18f))
                }
            }

            AtmosphereMode.SNOW -> {
                val flakeCount = 24
                for (i in 0 until flakeCount) {
                    val seedX = ((i * 43) % 100) / 100f
                    val progress = ((slowPhase + i * 0.091f) % 1f)
                    val sway = sin((progress * 2f * PI + i).toDouble()).toFloat() * 18f
                    val x = seedX * w + sway
                    val y = progress * (h + 24f) - 12f
                    val r = 2.5f + (i % 4) * 1.4f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f + (i % 3) * 0.14f),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }

            AtmosphereMode.WIND -> {
                // Aerodynamic sweeping wind ribbons
                for (row in 0 until 5) {
                    val yBase = h * (0.18f + row * 0.17f)
                    val shift = ((fastPhase + row * 0.23f) % 1f) * (w + 180f) - 140f
                    val ribbonLen = 85f + (row % 3) * 42f
                    val path = Path().apply {
                        moveTo(shift, yBase)
                        cubicTo(
                            shift + ribbonLen * 0.33f, yBase - 14f,
                            shift + ribbonLen * 0.66f, yBase + 14f,
                            shift + ribbonLen, yBase - 4f
                        )
                    }
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.22f + (row % 2) * 0.12f),
                        style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                    )
                }
                // Fast-moving air dust streaks
                for (i in 0 until 10) {
                    val p = ((fastPhase * 1.4f + i * 0.17f) % 1f)
                    val x = p * (w + 60f) - 30f
                    val y = h * (((i * 29) % 85 + 8) / 100f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.26f),
                        start = Offset(x, y),
                        end = Offset(x + 22f, y - 2f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            AtmosphereMode.BAD_AIR -> {
                // Drifting smog / haze clouds
                for (c in 0 until 4) {
                    val drift = ((slowPhase + c * 0.27f) % 1f) * (w + 220f) - 110f
                    val cy = h * (0.25f + c * 0.20f)
                    drawCircle(
                        color = Color(0xFFFFF7ED).copy(alpha = 0.09f + 0.03f * breathePhase),
                        radius = 58f + (c % 2) * 24f,
                        center = Offset(drift, cy)
                    )
                }
                // Floating PM2.5 / dust particles
                for (i in 0 until 22) {
                    val angle = (slowPhase * 2f * PI + i * 0.7).toDouble()
                    val baseX = ((i * 53) % 100) / 100f * w
                    val baseY = ((i * 31) % 100) / 100f * h
                    val x = (baseX + cos(angle).toFloat() * 16f + w) % w
                    val y = (baseY + sin(angle).toFloat() * 10f + h) % h
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = 0.30f + (i % 3) * 0.10f),
                        radius = 2.2f + (i % 3) * 1.1f,
                        center = Offset(x, y)
                    )
                }
            }

            AtmosphereMode.CLEAR_FRESH, AtmosphereMode.AUTO -> {
                // Rising crisp fresh-air sparkles + gentle breeze arc
                for (i in 0 until 16) {
                    val seedX = ((i * 61) % 94 + 3) / 100f
                    val progress = ((slowPhase + i * 0.11f) % 1f)
                    val x = seedX * w + sin((progress * 2f * PI + i).toDouble()).toFloat() * 10f
                    val y = h - progress * (h + 20f) + 10f
                    val alpha = sin((progress * PI).toDouble()).toFloat().coerceIn(0f, 1f) * 0.38f
                    drawCircle(
                        color = Color(0xFFD1FAE5).copy(alpha = alpha),
                        radius = 2.2f + (i % 3) * 1.3f,
                        center = Offset(x, y)
                    )
                }
                // Subtle shimmering sunbeam halo
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f + 0.04f * breathePhase),
                    radius = size.minDimension * (0.34f + 0.06f * breathePhase),
                    center = Offset(w * 0.88f, h * 0.18f)
                )
            }
        }
    }
}
