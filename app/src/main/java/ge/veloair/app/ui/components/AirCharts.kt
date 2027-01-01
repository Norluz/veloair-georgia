package ge.veloair.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.HourlyPoint
import ge.veloair.app.data.PieSummary365
import ge.veloair.app.data.formatHourShort
import ge.veloair.app.ui.theme.VeloColors
import java.time.format.DateTimeFormatter

@Composable
fun CyclingScoreGauge(
    score: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 122.dp,
    label: String = "ველო-ქულა"
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "cycling_score_anim"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 11.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Background track
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor.copy(alpha = 0.65f), accentColor)
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (score > 0) "$score" else "—",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = VeloColors.TextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextSecondary
            )
        }
    }
}

@Composable
fun TrendLineChart(
    points: List<HourlyPoint>,
    lineColor: Color,
    unitKa: String,
    is30Day: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "გრაფიკისთვის საკმარისი მონაცემი არ არის",
                style = MaterialTheme.typography.bodySmall,
                color = VeloColors.TextMuted
            )
        }
        return
    }

    val sampled = if (points.size > 90) {
        val step = (points.size / 90).coerceAtLeast(1)
        points.filterIndexed { idx, _ -> idx % step == 0 || idx == points.lastIndex }
    } else {
        points
    }

    val maxVal = (sampled.maxOf { it.value } * 1.15).coerceAtLeast(1.0)
    val minVal = (sampled.minOf { it.value } * 0.85).coerceAtLeast(0.0)
    val span = (maxVal - minVal).coerceAtLeast(0.5)

    val dayFmt = DateTimeFormatter.ofPattern("dd.MM")
    val firstLabel = if (is30Day) sampled.first().timestamp.format(dayFmt) else sampled.first().timestamp.formatHourShort()
    val midLabel = if (is30Day) sampled[sampled.size / 2].timestamp.format(dayFmt) else sampled[sampled.size / 2].timestamp.formatHourShort()
    val lastLabel = if (is30Day) sampled.last().timestamp.format(dayFmt) else sampled.last().timestamp.formatHourShort()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "მაქს: ${String.format("%.1f", sampled.maxOf { it.value })} $unitKa",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextSecondary
            )
            Text(
                text = "მინ: ${String.format("%.1f", sampled.minOf { it.value })} $unitKa",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
        ) {
            val w = size.width
            val h = size.height
            val padY = 10.dp.toPx()
            val chartH = h - padY * 2

            // Horizontal guide lines
            for (g in 0..3) {
                val y = padY + (chartH / 3f) * g
                drawLine(
                    color = Color.White.copy(alpha = 0.07f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val linePath = Path()
            val fillPath = Path()

            sampled.forEachIndexed { idx, pt ->
                val x = (idx.toFloat() / (sampled.size - 1).coerceAtLeast(1)) * w
                val norm = ((pt.value - minVal) / span).toFloat().coerceIn(0f, 1f)
                val y = padY + chartH * (1f - norm)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
                if (idx == sampled.lastIndex) {
                    fillPath.lineTo(x, h)
                    fillPath.close()
                }
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.32f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Last point dot
            val lastNorm = ((sampled.last().value - minVal) / span).toFloat().coerceIn(0f, 1f)
            val lastY = padY + chartH * (1f - lastNorm)
            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(w - 2f, lastY))
            drawCircle(color = VeloColors.Surface, radius = 2.2.dp.toPx(), center = Offset(w - 2f, lastY))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(firstLabel, style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
            Text(midLabel, style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
            Text("$lastLabel (თბილ.)", style = MaterialTheme.typography.labelSmall, color = VeloColors.TextMuted)
        }
    }
}

@Composable
fun Donut365Chart(
    summary: PieSummary365,
    modifier: Modifier = Modifier
) {
    val total = summary.total.coerceAtLeast(1)
    val slices = listOf(
        Triple(AqiLevel.GOOD, summary.good, "ძალიან კარგი"),
        Triple(AqiLevel.FAIR, summary.fair, "კარგი"),
        Triple(AqiLevel.MODERATE, summary.moderate, "საშუალო"),
        Triple(AqiLevel.POOR, summary.poor, "ცუდი"),
        Triple(AqiLevel.VERY_POOR, summary.veryPoor, "ძალიან ცუდი"),
        Triple(AqiLevel.NO_DATA, summary.noData, "უცნობი")
    ).filter { it.second > 0 }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 20.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                var startAngle = -90f
                for ((level, count, _) in slices) {
                    val sweep = (count.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = level.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${summary.total}",
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloColors.TextPrimary
                )
                Text(
                    text = "დღე",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloColors.TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.width(18.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slices.forEach { (level, count, label) ->
                val pct = (count * 100f / total).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(10.dp),
                            shape = CircleShape,
                            color = level.color
                        ) {}
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloColors.TextPrimary
                        )
                    }
                    Text(
                        text = "$count დღე ($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloColors.TextSecondary
                    )
                }
            }
        }
    }
}
