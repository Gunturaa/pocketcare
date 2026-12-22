package com.gunturaa.pocketcare.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.graphics.StrokeCap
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
    radius: Dp = 16.dp,
    padding: Dp = 16.dp,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalPocketColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = backgroundColor ?: colors.surface,
        border = BorderStroke(1.dp, borderColor ?: colors.border)
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun InstrumentBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    barHeight: Dp = 8.dp
) {
    val colors = LocalPocketColors.current
    val clamped = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 280),
        label = "instrument_bar"
    )
    val fillColor = when {
        clamped >= 0.88f -> colors.danger
        clamped >= 0.75f -> colors.warning
        else -> colors.accent
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(barHeight)
                .clip(RoundedCornerShape(4.dp))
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
        fontWeight = FontWeight.SemiBold,
        fontSize = fontSizeSp.sp
    )
}

@Composable
fun StatusTag(
    label: String,
    tone: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    val fillAlpha = if (colors.isDark) 0.14f else 0.10f
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tone.copy(alpha = fillAlpha))
            .border(1.dp, tone.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = tone,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalPocketColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.surfaceVariant,
            disabledContentColor = colors.textSecondary
        )
    ) {
        Text(text = text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null
) {
    val colors = LocalPocketColors.current
    val fg = tint ?: colors.textPrimary
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tint?.copy(alpha = 0.5f) ?: colors.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = fg)
    ) {
        Text(text = text, fontWeight = FontWeight.Medium)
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
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = colors.textSecondary
            )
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
        borderColor = if (isError) colors.danger.copy(alpha = 0.5f) else colors.border,
        backgroundColor = colors.surface
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = colors.accent
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isError) colors.danger else colors.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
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
fun TabGlyph(
    tab: AppTab,
    color: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        when (tab) {
            AppTab.HOME -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.3f, h * 0.56f), Offset(w * 0.7f, h * 0.56f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.3f, h * 0.38f), Offset(w * 0.54f, h * 0.38f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            }
            AppTab.STORAGE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.16f, h * 0.18f),
                    size = Size(w * 0.68f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.18f, h * 0.58f), Offset(w * 0.82f, h * 0.58f), strokeWidth = w * 0.08f)
                drawCircle(color = color, radius = w * 0.06f, center = Offset(w * 0.68f, h * 0.70f))
            }
            AppTab.RAM -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
                    style = stroke
                )
                val pins = listOf(0.38f, 0.62f)
                for (p in pins) {
                    drawLine(color, Offset(w * p, h * 0.08f), Offset(w * p, h * 0.22f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                    drawLine(color, Offset(w * p, h * 0.78f), Offset(w * p, h * 0.92f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                    drawLine(color, Offset(w * 0.08f, h * p), Offset(w * 0.22f, h * p), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                    drawLine(color, Offset(w * 0.78f, h * p), Offset(w * 0.92f, h * p), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                }
            }
            AppTab.AUTO -> {
                drawCircle(color = color, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(color, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.52f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.52f), Offset(w * 0.66f, h * 0.62f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun MonogramBadge(modifier: Modifier = Modifier.size(34.dp)) {
    val colors = LocalPocketColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceVariant)
            .border(1.2.dp, colors.accent, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PC",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = colors.accent
        )
    }
}
