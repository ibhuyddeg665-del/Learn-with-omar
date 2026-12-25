package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.DrawElement
import com.example.data.model.DrawElementType
import com.example.data.model.WhiteboardStep
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.InkDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WhiteboardGrid
import com.example.ui.theme.WhiteboardIvory
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private fun colorForKey(key: String): Color = when (key.lowercase()) {
    "amber", "gold" -> ChalkAmber
    "coral", "red" -> ErrorCoral
    "green" -> SuccessGreen
    "ink", "dark" -> InkDark
    else -> DeepTeal
}

@Composable
fun InteractiveWhiteboardCard(
    step: WhiteboardStep,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val arabicTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.tajawal) ?: Typeface.DEFAULT_BOLD
    }

    val drawProgress = remember(step.stepNumber, step.title) { Animatable(0f) }
    val textRevealProgress = remember(step.stepNumber, step.title) { Animatable(0f) }

    LaunchedEffect(step.stepNumber, step.title) {
        drawProgress.snapTo(0f)
        textRevealProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(durationMillis = 1500, easing = FastOutSlowInEasing))
        textRevealProgress.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
    }

    val visibleChars = (step.boardText.length * textRevealProgress.value).toInt()
        .coerceIn(0, step.boardText.length)
    val revealedText = step.boardText.take(visibleChars)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(WhiteboardIvory)
            .border(3.dp, DeepTeal.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
    ) {
        // Whiteboard header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepTeal.copy(alpha = 0.08f))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(DeepTeal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${step.stepNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkDark,
                )
            }
            Text(
                text = "${step.stepNumber} / $totalSteps",
                style = MaterialTheme.typography.labelMedium,
                color = DeepTeal,
            )
        }

        // Animated Drawing Canvas (dot grid + vector elements + pen nib)
        if (step.drawings.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawDotGrid()
                    val count = step.drawings.size
                    val scaled = drawProgress.value * count
                    var penPos: Offset? = null

                    step.drawings.forEachIndexed { idx, el ->
                        val local = (scaled - idx).coerceIn(0f, 1f)
                        if (local > 0f) {
                            penPos = drawElementAnimated(el, local, arabicTypeface)
                        }
                    }

                    // Active marker nib sparkle while drawing
                    if (drawProgress.value in 0.01f..0.98f && penPos != null) {
                        val p = penPos!!
                        drawCircle(ChalkAmber.copy(alpha = 0.28f), radius = 18f, center = p)
                        drawCircle(ChalkAmber, radius = 8f, center = p)
                        drawCircle(Color.White, radius = 3.5f, center = p)
                    }
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }

        // Written Arabic explanation text (handwritten-style progressive typing)
        Text(
            text = revealedText.ifEmpty { step.boardText.take(1) },
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                color = InkDark,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
        )

        // Optional highlighted formula / key expression pill
        if (step.formula.isNotBlank()) {
            Surface(
                color = ChalkAmber.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .border(1.dp, ChalkAmber.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
            ) {
                Text(
                    text = step.formula,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = DeepTeal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        // Decorative classroom marker tray along the bottom edge
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFE7DFCF))
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MarkerChip(color = DeepTeal, widthDp = 36)
            MarkerChip(color = ChalkAmber, widthDp = 32)
            MarkerChip(color = ErrorCoral, widthDp = 28)
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF4F6973)),
            )
        }
    }
}

@Composable
private fun MarkerChip(color: Color, widthDp: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(widthDp.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp))
                .background(Color.White),
        )
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                .background(color),
        )
    }
}

private fun DrawScope.drawDotGrid() {
    val spacing = 28f
    var x = spacing
    while (x < size.width) {
        var y = spacing
        while (y < size.height) {
            drawCircle(color = WhiteboardGrid, radius = 1.6f, center = Offset(x, y))
            y += spacing
        }
        x += spacing
    }
}

private fun DrawScope.drawElementAnimated(
    el: DrawElement,
    progress: Float,
    typeface: Typeface,
): Offset {
    val sx = size.width / 1000f
    val sy = size.height / 1000f
    val p1 = Offset(el.x1 * sx, el.y1 * sy)
    val p2 = Offset(el.x2 * sx, el.y2 * sy)
    val color = colorForKey(el.colorKey)
    val strokeWidth = 5.5f

    return when (el.type) {
        DrawElementType.LINE -> {
            val end = Offset(p1.x + (p2.x - p1.x) * progress, p1.y + (p2.y - p1.y) * progress)
            drawLine(color, p1, end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            end
        }
        DrawElementType.ARROW -> {
            val end = Offset(p1.x + (p2.x - p1.x) * progress, p1.y + (p2.y - p1.y) * progress)
            drawLine(color, p1, end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            if (progress > 0.7f) {
                val angle = atan2(p2.y - p1.y, p2.x - p1.x)
                val headLen = 18f
                val left = Offset(end.x - headLen * cos(angle - 0.5f), end.y - headLen * sin(angle - 0.5f))
                val right = Offset(end.x - headLen * cos(angle + 0.5f), end.y - headLen * sin(angle + 0.5f))
                drawLine(color, end, left, strokeWidth = strokeWidth, cap = StrokeCap.Round)
                drawLine(color, end, right, strokeWidth = strokeWidth, cap = StrokeCap.Round)
            }
            if (el.text.isNotBlank() && progress > 0.5f) {
                drawRtlCanvasLabel(el.text, (p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f - 28f, color, typeface, progress)
            }
            end
        }
        DrawElementType.CIRCLE -> {
            val radius = maxOf(20f, min(kotlin.math.abs(p2.x - p1.x), kotlin.math.abs(p2.y - p1.y)) / 2f)
            val center = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            drawCircle(
                color = color.copy(alpha = 0.08f * progress),
                radius = radius,
                center = center,
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            if (el.text.isNotBlank() && progress > 0.6f) {
                drawRtlCanvasLabel(el.text, center.x, center.y - 16f, InkDark, typeface, progress)
            }
            Offset(
                center.x + radius * cos(Math.toRadians((-90f + 360f * progress).toDouble())).toFloat(),
                center.y + radius * sin(Math.toRadians((-90f + 360f * progress).toDouble())).toFloat(),
            )
        }
        DrawElementType.RECT -> {
            val left = min(p1.x, p2.x)
            val top = min(p1.y, p2.y)
            val w = kotlin.math.abs(p2.x - p1.x).coerceAtLeast(48f)
            val h = kotlin.math.abs(p2.y - p1.y).coerceAtLeast(36f)
            drawRoundRect(
                color = color.copy(alpha = 0.10f * progress),
                topLeft = Offset(left, top),
                size = Size(w * progress, h),
                cornerRadius = CornerRadius(14f, 14f),
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(w * progress, h),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = strokeWidth),
            )
            if (el.text.isNotBlank() && progress > 0.55f) {
                drawRtlCanvasLabel(el.text, left + w / 2f, top + h / 2f - 14f, InkDark, typeface, progress)
            }
            Offset(left + w * progress, top + h)
        }
        DrawElementType.HIGHLIGHT -> {
            val left = min(p1.x, p2.x)
            val top = min(p1.y, p2.y)
            val w = kotlin.math.abs(p2.x - p1.x).coerceAtLeast(80f)
            val h = kotlin.math.abs(p2.y - p1.y).coerceAtLeast(38f)
            drawRoundRect(
                color = ChalkAmber.copy(alpha = 0.28f * progress),
                topLeft = Offset(left, top),
                size = Size(w * progress, h),
                cornerRadius = CornerRadius(12f, 12f),
            )
            if (el.text.isNotBlank() && progress > 0.4f) {
                drawRtlCanvasLabel(el.text, left + w / 2f, top + h / 2f - 14f, InkDark, typeface, progress)
            }
            Offset(left + w * progress, top + h / 2f)
        }
        DrawElementType.TRIANGLE -> {
            val topX = (p1.x + p2.x) / 2f
            val path = Path().apply {
                moveTo(p1.x, p2.y)
                lineTo(p2.x, p2.y)
                lineTo(topX, p1.y)
                close()
            }
            drawPath(
                path = path,
                color = color.copy(alpha = 0.08f * progress),
            )
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = strokeWidth,
                    join = StrokeJoin.Round,
                    pathEffect = if (progress < 1f) PathEffect.dashPathEffect(floatArrayOf(1800f * progress, 1800f)) else null,
                ),
            )
            if (el.text.isNotBlank() && progress > 0.6f) {
                drawRtlCanvasLabel(el.text, topX, p2.y + 8f, InkDark, typeface, progress)
            }
            Offset(topX, p1.y)
        }
        DrawElementType.AXIS -> {
            val midX = (p1.x + p2.x) / 2f
            val midY = (p1.y + p2.y) / 2f
            val xEnd = p1.x + (p2.x - p1.x) * progress
            val yEnd = p2.y + (p1.y - p2.y) * progress
            drawLine(InkDark, Offset(p1.x, midY), Offset(xEnd, midY), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(InkDark, Offset(midX, p2.y), Offset(midX, yEnd), strokeWidth = 4f, cap = StrokeCap.Round)
            if (el.text.isNotBlank() && progress > 0.6f) {
                drawRtlCanvasLabel(el.text, p2.x - 40f, midY + 12f, InkDark, typeface, progress)
            }
            Offset(xEnd, midY)
        }
        DrawElementType.LABEL -> {
            drawRtlCanvasLabel(el.text, p1.x, p1.y, color, typeface, progress)
            p1
        }
    }
}

private fun DrawScope.drawRtlCanvasLabel(
    text: String,
    centerX: Float,
    topY: Float,
    color: Color,
    typeface: Typeface,
    alpha: Float,
) {
    if (text.isBlank()) return
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()
        textSize = (size.width * 0.036f).coerceIn(22f, 34f)
        this.typeface = typeface
    }
    val maxWidth = (size.width * 0.45f).toInt().coerceAtLeast(100)
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .build()

    val drawX = (centerX - maxWidth / 2f).coerceIn(8f, (size.width - maxWidth - 8f).coerceAtLeast(8f))
    val drawY = topY.coerceIn(8f, (size.height - layout.height - 8f).coerceAtLeast(8f))
    drawIntoCanvas { canvas ->
        canvas.nativeCanvas.save()
        canvas.nativeCanvas.translate(drawX, drawY)
        layout.draw(canvas.nativeCanvas)
        canvas.nativeCanvas.restore()
    }
}
