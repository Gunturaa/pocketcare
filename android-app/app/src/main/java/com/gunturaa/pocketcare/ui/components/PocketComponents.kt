package com.gunturaa.pocketcare.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun PocketCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    padding: Dp = 18.dp,
    inverted: Boolean = false,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalPocketColors.current
    val bg = backgroundColor ?: if (inverted) colors.invertedSurface else colors.surface
    val stroke = borderColor ?: if (inverted) Color.Transparent else colors.border

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = bg,
        border = if (stroke == Color.Transparent) null else BorderStroke(1.dp, stroke)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun InstrumentBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    barHeight: Dp = 9.dp,
    onInverted: Boolean = false
) {
    val colors = LocalPocketColors.current
    val clamped = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 260),
        label = "editorial_bar"
    )
    val trackColor = if (onInverted) {
        colors.onInvertedPrimary.copy(alpha = 0.16f)
    } else {
        colors.surfaceVariant
    }
    val fillColor = when {
        clamped >= 0.88f -> colors.danger
        clamped >= 0.76f -> colors.warning
        onInverted -> colors.onInvertedPrimary
        else -> colors.textPrimary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(barHeight / 2))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(barHeight)
                .clip(RoundedCornerShape(barHeight / 2))
                .background(fillColor)
        )
    }
}

@Composable
fun MonoValueText(
    text: String,
    modifier: Modifier = Modifier,
    fontSizeSp: Int = 20,
    color: Color? = null
) {
    val colors = LocalPocketColors.current
    Text(
        text = text,
        modifier = modifier,
        color = color ?: colors.textPrimary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp.sp
    )
}

enum class StampKind { NEUTRAL, ACCENT, SUCCESS, WARNING, DANGER }

@Composable
fun StatusTag(
    label: String,
    kind: StampKind = StampKind.NEUTRAL,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    val (bg, fg) = when (kind) {
        StampKind.NEUTRAL -> colors.surfaceVariant to colors.textPrimary
        StampKind.ACCENT -> colors.accent to colors.onAccent
        StampKind.SUCCESS -> colors.successBg to colors.success
        StampKind.WARNING -> colors.warningBg to colors.warning
        StampKind.DANGER -> colors.dangerBg to colors.danger
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onInverted: Boolean = false
) {
    val colors = LocalPocketColors.current
    val bg = if (onInverted) colors.onInvertedPrimary else colors.accent
    val fg = if (onInverted) colors.invertedSurface else colors.onAccent

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = colors.surfaceVariant,
            disabledContentColor = colors.textSecondary
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    onInverted: Boolean = false
) {
    val colors = LocalPocketColors.current
    val bg = when {
        danger -> colors.dangerBg
        onInverted -> colors.onInvertedPrimary.copy(alpha = 0.14f)
        else -> colors.surfaceVariant
    }
    val fg = when {
        danger -> colors.danger
        onInverted -> colors.onInvertedPrimary
        else -> colors.textPrimary
    }
    val borderColor = if (onInverted) colors.onInvertedPrimary.copy(alpha = 0.25f) else colors.border

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = colors.surfaceVariant,
            disabledContentColor = colors.textSecondary
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: String? = null
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            StatusTag(label = trailing, kind = StampKind.NEUTRAL)
        }
    }
}

@Composable
fun StateNoticeCard(
    title: String,
    description: String,
    isLoading: Boolean = false,
    isError: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalPocketColors.current
    PocketCard(
        radius = 18.dp,
        padding = 16.dp,
        backgroundColor = if (isError) colors.dangerBg else colors.surface,
        borderColor = if (isError) colors.danger.copy(alpha = 0.35f) else colors.border
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colors.textPrimary
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isError) colors.danger else colors.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) colors.textPrimary else colors.textSecondary
                )
            }
        }
        if (actionLabel != null && onAction != null && !isLoading) {
            Spacer(Modifier.height(12.dp))
            SecondaryActionButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun EyeToggleIcon(
    hidden: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
            val eyePath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.08f, h * 0.5f)
                quadraticTo(w * 0.5f, h * 0.12f, w * 0.92f, h * 0.5f)
                quadraticTo(w * 0.5f, h * 0.88f, w * 0.08f, h * 0.5f)
                close()
            }
            drawPath(eyePath, color = color, style = stroke)
            drawCircle(color = color, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f))
            if (hidden) {
                drawLine(
                    color = color,
                    start = Offset(w * 0.16f, h * 0.84f),
                    end = Offset(w * 0.84f, h * 0.16f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun TabGlyph(
    tab: AppTab,
    color: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            AppTab.HOME -> {
                val house = Path().apply {
                    moveTo(w * 0.16f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.46f)
                    lineTo(w * 0.84f, h * 0.80f)
                    quadraticTo(w * 0.84f, h * 0.86f, w * 0.76f, h * 0.86f)
                    lineTo(w * 0.24f, h * 0.86f)
                    quadraticTo(w * 0.16f, h * 0.86f, w * 0.16f, h * 0.80f)
                    close()
                }
                drawPath(house, color = color, style = stroke)
                drawLine(color, Offset(w * 0.40f, h * 0.86f), Offset(w * 0.40f, h * 0.62f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.60f, h * 0.86f), Offset(w * 0.60f, h * 0.62f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.40f, h * 0.62f), Offset(w * 0.60f, h * 0.62f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            }
            AppTab.STORAGE -> {
                // Clean layered storage cylinder glyph
                drawOval(
                    color = color,
                    topLeft = Offset(w * 0.20f, h * 0.16f),
                    size = Size(w * 0.60f, h * 0.22f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.20f, h * 0.27f), Offset(w * 0.20f, h * 0.75f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.80f, h * 0.27f), Offset(w * 0.80f, h * 0.75f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                val mid = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    quadraticTo(w * 0.50f, h * 0.65f, w * 0.80f, h * 0.52f)
                }
                val bot = Path().apply {
                    moveTo(w * 0.20f, h * 0.75f)
                    quadraticTo(w * 0.50f, h * 0.88f, w * 0.80f, h * 0.75f)
                }
                drawPath(mid, color = color, style = stroke)
                drawPath(bot, color = color, style = stroke)
            }
            AppTab.RAM -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.25f, h * 0.25f),
                    size = Size(w * 0.50f, h * 0.50f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                for (p in listOf(0.38f, 0.62f)) {
                    drawLine(color, Offset(w * p, h * 0.09f), Offset(w * p, h * 0.22f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
                    drawLine(color, Offset(w * p, h * 0.78f), Offset(w * p, h * 0.91f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
                    drawLine(color, Offset(w * 0.09f, h * p), Offset(w * 0.22f, h * p), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
                    drawLine(color, Offset(w * 0.78f, h * p), Offset(w * 0.91f, h * p), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
                }
            }
            AppTab.FINANCE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.56f, h * 0.42f),
                    size = Size(w * 0.30f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawCircle(color = color, radius = w * 0.045f, center = Offset(w * 0.68f, h * 0.52f))
            }
            AppTab.CHAT -> {
                // Clean microphone glyph matching the editorial Pita bottom bar
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.34f, h * 0.14f),
                    size = Size(w * 0.32f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                    style = stroke
                )
                val cup = Path().apply {
                    moveTo(w * 0.22f, h * 0.46f)
                    quadraticTo(w * 0.22f, h * 0.74f, w * 0.50f, h * 0.74f)
                    quadraticTo(w * 0.78f, h * 0.74f, w * 0.78f, h * 0.46f)
                }
                drawPath(cup, color = color, style = stroke)
                drawLine(color, Offset(w * 0.50f, h * 0.74f), Offset(w * 0.50f, h * 0.88f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.34f, h * 0.88f), Offset(w * 0.66f, h * 0.88f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun BrandDropletGlyph(
    color: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.58f, h * 0.08f)
            cubicTo(w * 0.64f, h * 0.28f, w * 0.88f, h * 0.45f, w * 0.84f, h * 0.68f)
            cubicTo(w * 0.80f, h * 0.86f, w * 0.65f, h * 0.92f, w * 0.50f, h * 0.92f)
            cubicTo(w * 0.30f, h * 0.92f, w * 0.14f, h * 0.80f, w * 0.16f, h * 0.62f)
            cubicTo(w * 0.18f, h * 0.42f, w * 0.36f, h * 0.22f, w * 0.58f, h * 0.08f)
            close()
        }
        drawPath(p, color = color)
    }
}

@Composable
fun ChipGlyph(
    color: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.25f, h * 0.25f),
            size = Size(w * 0.50f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = stroke
        )
        for (p in listOf(0.38f, 0.62f)) {
            drawLine(color, Offset(w * p, h * 0.09f), Offset(w * p, h * 0.22f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            drawLine(color, Offset(w * p, h * 0.78f), Offset(w * p, h * 0.91f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            drawLine(color, Offset(w * 0.09f, h * p), Offset(w * 0.22f, h * p), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            drawLine(color, Offset(w * 0.78f, h * p), Offset(w * 0.91f, h * p), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun MoonGlyph(
    color: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val moon = Path().apply {
            moveTo(w * 0.72f, h * 0.64f)
            cubicTo(w * 0.50f, h * 0.76f, w * 0.24f, h * 0.56f, w * 0.34f, h * 0.30f)
            cubicTo(w * 0.38f, h * 0.22f, w * 0.45f, h * 0.16f, w * 0.52f, h * 0.14f)
            cubicTo(w * 0.24f, h * 0.18f, w * 0.12f, h * 0.48f, w * 0.24f, h * 0.72f)
            cubicTo(w * 0.36f, h * 0.92f, w * 0.66f, h * 0.90f, w * 0.82f, h * 0.70f)
            cubicTo(w * 0.79f, h * 0.68f, w * 0.75f, h * 0.66f, w * 0.72f, h * 0.64f)
            close()
        }
        drawPath(moon, color = color, style = stroke)
    }
}

@Composable
fun EditorialEyebrow(
    text: String,
    withLeadingDash: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (withLeadingDash) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(1.5.dp)
                    .background(colors.textSecondary.copy(alpha = 0.65f))
            )
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary
        )
    }
}
