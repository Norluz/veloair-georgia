package ge.veloair.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.veloair.app.data.AqiLevel
import ge.veloair.app.data.UserContextMode
import ge.veloair.app.ui.theme.VeloColors

@Composable
fun Animated3DMascotBadge(
    mode: UserContextMode,
    level: AqiLevel,
    mascotEmoji: String,
    accentHex: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "mascot_3d")
    val bob by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )
    val rotY by inf.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_rotY"
    )
    val rotX by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_rotX"
    )

    var tapped by remember { mutableStateOf(false) }
    val tapScale by animateFloatAsState(
        targetValue = if (tapped) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        finishedListener = { tapped = false },
        label = "mascot_tap"
    )
    val density = LocalDensity.current.density
    val accentColor = Color(accentHex)
    val shadowScale = (1f - (bob + 5f) * 0.025f).coerceIn(0.72f, 1.0f)

    Column(
        modifier = modifier
            .clickable {
                tapped = true
                onClick()
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            // Dynamic floor drop shadow (shrinks as orb rises)
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = 48.dp, height = 10.dp)
            ) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.28f * shadowScale),
                    topLeft = Offset(
                        x = size.width * (1f - shadowScale) / 2f,
                        y = size.height * 0.15f
                    ),
                    size = Size(size.width * shadowScale, size.height * 0.72f)
                )
            }

            // 3D glossy floating sphere with perspective rotation
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        translationY = bob * density
                        rotationY = rotY
                        rotationX = rotX
                        scaleX = tapScale
                        scaleY = tapScale
                        cameraDistance = 12f * density
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val r = size.minDimension / 2f
                    // Soft rim aura
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f),
                        radius = r,
                        center = center
                    )
                    // 3D radial glossy sphere body
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                accentColor.copy(alpha = 0.55f),
                                Color(0xFF0F172A).copy(alpha = 0.32f)
                            ),
                            center = Offset(size.width * 0.32f, size.height * 0.28f),
                            radius = r * 1.15f
                        ),
                        radius = r * 0.92f,
                        center = center
                    )
                    // Crisp top-left specular candy highlight
                    drawOval(
                        color = Color.White.copy(alpha = 0.60f),
                        topLeft = Offset(size.width * 0.18f, size.height * 0.14f),
                        size = Size(size.width * 0.34f, size.height * 0.20f)
                    )
                    // Status ring accent if air is poor
                    if (level.rank >= AqiLevel.POOR.rank) {
                        drawCircle(
                            color = Color(0xFFFDE047).copy(alpha = 0.65f),
                            radius = r * 0.94f,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f)
                        )
                    }
                }

                Text(
                    text = mascotEmoji,
                    fontSize = 27.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.22f),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f))
        ) {
            Text(
                text = "${mode.shortKa} ▾",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContextPickerSheet(
    currentMode: UserContextMode,
    onSelectMode: (UserContextMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeloColors.Surface,
        contentColor = VeloColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "სად ხარ ახლა? 👋",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = VeloColors.TextPrimary
            )
            Text(
                text = "აირჩიე შენი მდგომარეობა და ihaeri ზუსტად შენზე მორგებულ რეკომენდაციებსა და 3D ინდიკატორს მოგცემს.",
                style = MaterialTheme.typography.bodySmall,
                color = VeloColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            UserContextMode.entries.forEach { mode ->
                val selected = mode == currentMode
                val tint = when (mode) {
                    UserContextMode.HOME -> Color(0xFF0EA5E9)
                    UserContextMode.CYCLING -> Color(0xFF10B981)
                    UserContextMode.WALKING -> Color(0xFF0D9488)
                    UserContextMode.TRANSPORT -> Color(0xFFD97706)
                    UserContextMode.OUTDOOR_SPORT -> Color(0xFF6366F1)
                }

                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) tint.copy(alpha = 0.11f) else VeloColors.SurfaceElevated,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) tint else VeloColors.Border
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color.White, tint.copy(alpha = 0.25f)),
                                        center = Offset(14f, 12f),
                                        radius = 52f
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = mode.emoji, fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.titleKa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = VeloColors.TextPrimary
                            )
                            Text(
                                text = mode.subtitleKa,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeloColors.TextSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "არჩეულია",
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("გამოტოვება", color = VeloColors.TextMuted)
                }
            }
        }
    }
}
