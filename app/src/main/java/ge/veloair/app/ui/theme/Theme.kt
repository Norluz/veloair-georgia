package ge.veloair.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ge.veloair.app.R

val NotoSansGeorgian = FontFamily(
    Font(R.font.firago_regular, FontWeight.Normal),
    Font(R.font.firago_medium, FontWeight.Medium),
    Font(R.font.firago_semibold, FontWeight.SemiBold),
    Font(R.font.firago_bold, FontWeight.Bold)
)

// Reactive IQAir-inspired light ("თეთრი") and dark ("შავი") palettes
object VeloColors {
    var isDark by mutableStateOf(false)
        internal set

    val Background: Color get() = if (isDark) Color(0xFF0A0F1A) else Color(0xFFF7F8FA)
    val Surface: Color get() = if (isDark) Color(0xFF131B2E) else Color(0xFFFFFFFF)
    val SurfaceElevated: Color get() = if (isDark) Color(0xFF1C2740) else Color(0xFFF2F5F9)
    val Border: Color get() = if (isDark) Color(0xFF283552) else Color(0xFFEAEEF4)
    val TextPrimary: Color get() = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val TextSecondary: Color get() = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
    val TextMuted: Color get() = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val AccentTeal: Color get() = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val AccentGreen: Color get() = if (isDark) Color(0xFF34D399) else Color(0xFF10B981)
    val AccentBlue: Color get() = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
}

private val VeloLightScheme = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    secondary = Color(0xFF10B981),
    onSecondary = Color.White,
    tertiary = Color(0xFF0284C7),
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF2F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFEAEEF4)
)

private val VeloDarkScheme = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    tertiary = Color(0xFF38BDF8),
    background = Color(0xFF0A0F1A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF131B2E),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1C2740),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF283552)
)

private val VeloTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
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
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = NotoSansGeorgian,
        fontWeight = FontWeight.Normal,
        fontSize = 10.5.sp,
        lineHeight = 14.sp
    )
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun VeloAirTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    VeloColors.isDark = darkTheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) VeloDarkScheme else VeloLightScheme,
        typography = VeloTypography,
        content = content
    )
}
