package ge.veloair.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ge.veloair.app.R

val NotoSansGeorgian = FontFamily(
    Font(R.font.firago_regular, FontWeight.Normal),
    Font(R.font.firago_medium, FontWeight.Medium),
    Font(R.font.firago_semibold, FontWeight.SemiBold),
    Font(R.font.firago_bold, FontWeight.Bold)
)

// Clean IQAir AirVisual-inspired crisp light palette
object VeloColors {
    val Background = Color(0xFFF3F6FA)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceElevated = Color(0xFFF0F4F8)
    val Border = Color(0xFFE2E8F0)
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)
    val AccentTeal = Color(0xFF0D9488)
    val AccentGreen = Color(0xFF16A34A)
    val AccentBlue = Color(0xFF0284C7)
}

private val VeloLightScheme = lightColorScheme(
    primary = VeloColors.AccentTeal,
    onPrimary = Color.White,
    secondary = VeloColors.AccentGreen,
    onSecondary = Color.White,
    tertiary = VeloColors.AccentBlue,
    background = VeloColors.Background,
    onBackground = VeloColors.TextPrimary,
    surface = VeloColors.Surface,
    onSurface = VeloColors.TextPrimary,
    surfaceVariant = VeloColors.SurfaceElevated,
    onSurfaceVariant = VeloColors.TextSecondary,
    outline = VeloColors.Border
)

private val VeloTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun VeloAirTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VeloLightScheme,
        typography = VeloTypography,
        content = content
    )
}
