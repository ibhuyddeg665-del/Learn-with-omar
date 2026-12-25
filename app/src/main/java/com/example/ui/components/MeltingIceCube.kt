package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.GlacialCyan
import com.example.ui.theme.GlacialIce
import com.example.ui.theme.GlacialIceDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.TimerMode
import kotlin.math.sin

/**
 * Animated melting ice cube timer visualization.
 * As meltProgress goes 0f -> 1f, the faceted cube shrinks, softens its edges,
 * drips animated droplets, and widens into a glossy shimmering puddle.
 */
@Composable
fun MeltingIceCubeView(
    meltProgress: Float,
    remainingFormatted: String,
    mode: TimerMode,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
) {
    val animatedMelt by animateFloatAsState(
        targetValue = meltProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "meltProgress",
    )

    val inf = rememberInfiniteTransition(label = "iceMotion")
    val dripPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Restart),
        label = "drip",
    )
    val ripplePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple",
    )

    val accentColor = if (mode == TimerMode.BREAK) ChalkAmber else GlacialIceDeep
    val ringTrack = accentColor.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val ringPad = w * 0.06f
            val ringDiameter = w - ringPad * 2

            // Progress ring
            drawArc(
                color = ringTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(ringPad, ringPad),
                size = Size(ringDiameter, ringDiameter),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * (1f - animatedMelt),
                useCenter = false,
                topLeft = Offset(ringPad, ringPad),
                size = Size(ringDiameter, ringDiameter),
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round),
            )

            // Ceramic plate / base shadow
            val plateY = cy + h * 0.21f
            drawOval(
                color = DeepTeal.copy(alpha = 0.08f),
                topLeft = Offset(cx - w * 0.30f, plateY + h * 0.02f),
                size = Size(w * 0.60f, h * 0.11f),
            )

            // Growing melted water puddle
            val puddleFactor = (0.30f + animatedMelt * 0.68f).coerceIn(0.30f, 1.0f)
            val puddleW = w * 0.56f * puddleFactor
            val puddleH = h * 0.095f * (0.55f + animatedMelt * 0.55f)
            val shimmerShift = sin(ripplePhase) * 4f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (mode == TimerMode.BREAK) ChalkAmber.copy(alpha = 0.55f) else GlacialIceDeep.copy(alpha = 0.65f),
                        if (mode == TimerMode.BREAK) ChalkAmber.copy(alpha = 0.20f) else GlacialIce.copy(alpha = 0.50f),
                    ),
                    center = Offset(cx + shimmerShift, plateY + puddleH * 0.45f),
                    radius = puddleW * 0.6f,
                ),
                topLeft = Offset(cx - puddleW / 2f, plateY),
                size = Size(puddleW, puddleH),
            )

            // Ripple ring when melting or in break mode
            if (isRunning || animatedMelt > 0.2f) {
                val rScale = 0.45f + (dripPhase * 0.5f)
                drawOval(
                    color = Color.White.copy(alpha = (1f - dripPhase) * 0.55f),
                    topLeft = Offset(cx - (puddleW * rScale) / 2f, plateY + puddleH * (0.5f - rScale * 0.45f)),
                    size = Size(puddleW * rScale, puddleH * rScale * 0.9f),
                    style = Stroke(width = 2.5f),
                )
            }

            // Solid melting ice cube (shrinks and softens corners smoothly)
            val life = (1f - animatedMelt).coerceIn(0f, 1f)
            if (life > 0.03f && mode == TimerMode.STUDY) {
                val cubeW = w * (0.14f + 0.26f * life)
                val cubeH = h * (0.07f + 0.26f * life)
                val bob = if (isRunning) sin(ripplePhase) * 3f else 0f
                val cubeLeft = cx - cubeW / 2f
                val cubeBottom = plateY + puddleH * 0.45f
                val cubeTop = cubeBottom - cubeH + bob
                val bevelDepth = cubeW * 0.22f * life
                val cornerR = (cubeW * (0.12f + 0.22f * animatedMelt)).coerceAtLeast(6f)

                // Back/top translucent bevel face
                val topFace = Path().apply {
                    moveTo(cubeLeft + cornerR * 0.3f, cubeTop + bevelDepth * 0.3f)
                    lineTo(cubeLeft + bevelDepth * 0.9f, cubeTop - bevelDepth * 0.55f)
                    lineTo(cubeLeft + cubeW + bevelDepth * 0.75f, cubeTop - bevelDepth * 0.55f)
                    lineTo(cubeLeft + cubeW - cornerR * 0.1f, cubeTop + bevelDepth * 0.3f)
                    close()
                }
                drawPath(
                    path = topFace,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFF0FCFF), GlacialIce.copy(alpha = 0.85f)),
                    ),
                )

                // Right side translucent bevel face
                val sideFace = Path().apply {
                    moveTo(cubeLeft + cubeW, cubeTop + bevelDepth * 0.2f)
                    lineTo(cubeLeft + cubeW + bevelDepth * 0.75f, cubeTop - bevelDepth * 0.55f)
                    lineTo(cubeLeft + cubeW + bevelDepth * 0.75f, cubeBottom - bevelDepth * 0.65f)
                    lineTo(cubeLeft + cubeW, cubeBottom)
                    close()
                }
                drawPath(
                    path = sideFace,
                    brush = Brush.verticalGradient(
                        colors = listOf(GlacialIceDeep.copy(alpha = 0.55f), GlacialCyan.copy(alpha = 0.35f)),
                    ),
                )

                // Front glossy ice face
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFEAFBFE).copy(alpha = 0.95f),
                            GlacialIce.copy(alpha = 0.85f),
                            GlacialIceDeep.copy(alpha = 0.62f),
                        ),
                        start = Offset(cubeLeft, cubeTop),
                        end = Offset(cubeLeft + cubeW, cubeBottom),
                    ),
                    topLeft = Offset(cubeLeft, cubeTop),
                    size = Size(cubeW, cubeH),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                )

                // Subtle icy outline
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.8f),
                    topLeft = Offset(cubeLeft, cubeTop),
                    size = Size(cubeW, cubeH),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                    style = Stroke(width = 3f),
                )

                // Specular highlight stripes
                drawLine(
                    color = Color.White.copy(alpha = 0.75f),
                    start = Offset(cubeLeft + cubeW * 0.20f, cubeTop + cubeH * 0.22f),
                    end = Offset(cubeLeft + cubeW * 0.20f, cubeTop + cubeH * 0.66f),
                    strokeWidth = (cubeW * 0.08f).coerceAtLeast(3f),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(cubeLeft + cubeW * 0.35f, cubeTop + cubeH * 0.22f),
                    end = Offset(cubeLeft + cubeW * 0.56f, cubeTop + cubeH * 0.22f),
                    strokeWidth = (cubeW * 0.055f).coerceAtLeast(2.5f),
                    cap = StrokeCap.Round,
                )

                // Falling water droplets while running
                if (isRunning) {
                    val drop1Y = cubeBottom - 4f + dripPhase * (puddleH * 0.75f)
                    drawCircle(
                        color = GlacialIceDeep.copy(alpha = 1f - dripPhase * 0.7f),
                        radius = 4.5f,
                        center = Offset(cubeLeft + cubeW * 0.28f, drop1Y),
                    )
                    val drop2Phase = (dripPhase + 0.5f) % 1f
                    val drop2Y = cubeBottom - 6f + drop2Phase * (puddleH * 0.7f)
                    drawCircle(
                        color = GlacialIce.copy(alpha = 1f - drop2Phase * 0.6f),
                        radius = 3.8f,
                        center = Offset(cubeLeft + cubeW * 0.72f, drop2Y),
                    )
                }
            }
        }

        // Crisp time readout anchored cleanly above the plate
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Text(
                text = if (mode == TimerMode.STUDY) "تركيز ومذاكرة" else "وقت الراحة",
                style = MaterialTheme.typography.labelLarge,
                color = if (mode == TimerMode.BREAK) ChalkAmber else DeepTeal,
            )
            Text(
                text = remainingFormatted,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            val meltPercent = (animatedMelt * 100).toInt()
            Text(
                text = if (mode == TimerMode.STUDY) "ذاب $meltPercent%" else "استرخِ واشرب ماء",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
