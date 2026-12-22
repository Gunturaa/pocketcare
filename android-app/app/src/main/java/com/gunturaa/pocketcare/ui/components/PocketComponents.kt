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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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

/**
 * Draws a crisp zero-blur Neo-Brutalist hard offset block behind any composable.
 */
fun Modifier.brutalShadow(
    color: Color,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 4.dp,
    cornerRadius: Dp = 4.dp
): Modifier = this.drawBehind {
    val ox = offsetX.toPx()
    val oy = offsetY.toPx()
    val r = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(ox, oy),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(r, r)
    )
}

@Composable
fun PocketCard(
    modifier: Modifier = Modifier,
    radius: Dp = 4.dp,
    padding: Dp = 16.dp,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    shadowOffset: Dp = 4.dp,
    shadowColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalPocketColors.current
    val effectiveShadow = shadowColor ?: colors.shadow
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = shadowOffset, bottom = shadowOffset)
            .brutalShadow(
                color = effectiveShadow,
                offsetX = shadowOffset,
                offsetY = shadowOffset,
                cornerRadius = radius
            )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(radius),
            color = backgroundColor ?: colors.surface,
            border = BorderStroke(2.dp, borderColor ?: colors.border)
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    }
}

@Composable
fun InstrumentBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    barHeight: Dp = 14.dp
) {
    val colors = LocalPocketColors.current
    val clamped = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 220),
        label = "brutal_gauge"
    )
    val fillColor = when {
        clamped >= 0.88f -> colors.dangerBg
        clamped >= 0.72f -> colors.warningBg
        else -> colors.successBg
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(2.dp))
            .background(colors.surfaceVariant)
            .border(2.dp, colors.border, RoundedCornerShape(2.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(barHeight)
                .background(fillColor)
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            val tickColor = colors.border.copy(alpha = 0.45f)
            for (step in listOf(0.25f, 0.50f, 0.75f)) {
                val x = size.width * step
                drawLine(tickColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5.dp.toPx())
            }
        }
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
        fontWeight = FontWeight.ExtraBold,
        fontSize = fontSizeSp.sp
    )
}

enum class StampKind { NEUTRAL, ACCENT, SUCCESS, WARNING, DANGER }

@Composable
fun StatusTag(
    label: String,
    kind: StampKind = StampKind.ACCENT,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    val bg = when (kind) {
        StampKind.NEUTRAL -> colors.surfaceVariant
        StampKind.ACCENT -> colors.accent
        StampKind.SUCCESS -> colors.successBg
        StampKind.WARNING -> colors.warningBg
        StampKind.DANGER -> colors.dangerBg
    }
    val fg = if (kind == StampKind.NEUTRAL) colors.textPrimary else colors.inkOnStamp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bg)
            .border(1.5.dp, colors.border, RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp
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
    val bg = if (enabled) colors.accent else colors.surfaceVariant
    val fg = if (enabled) colors.onAccent else colors.textSecondary
    val offset = if (enabled) 3.dp else 0.dp

    Box(
        modifier = modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .brutalShadow(color = colors.shadow, offsetX = offset, offsetY = offset, cornerRadius = 4.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(2.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp
        )
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false
) {
    val colors = LocalPocketColors.current
    val bg = when {
        !enabled -> colors.surfaceVariant
        danger -> colors.dangerBg
        else -> colors.surface
    }
    val fg = when {
        !enabled -> colors.textSecondary
        danger -> colors.inkOnStamp
        else -> colors.textPrimary
    }
    val offset = if (enabled) 3.dp else 0.dp

    Box(
        modifier = modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .brutalShadow(color = colors.shadow, offsetX = offset, offsetY = offset, cornerRadius = 4.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(2.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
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
                fontWeight = FontWeight.Black,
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
        backgroundColor = if (isError) colors.dangerBg else colors.surface,
        shadowOffset = 4.dp
    ) {
        val primaryFg = if (isError) colors.inkOnStamp else colors.textPrimary
        val secondaryFg = if (isError) colors.inkOnStamp.copy(alpha = 0.85f) else colors.textSecondary
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = colors.border
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = primaryFg
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryFg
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
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Square)
        when (tab) {
            AppTab.HOME -> {
                drawRect(
                    color = color,
                    topLeft = Offset(w * 0.14f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.72f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.3f, h * 0.58f), Offset(w * 0.7f, h * 0.58f), strokeWidth = w * 0.12f)
                drawLine(color, Offset(w * 0.3f, h * 0.38f), Offset(w * 0.56f, h * 0.38f), strokeWidth = w * 0.12f)
            }
            AppTab.STORAGE -> {
                drawRect(
                    color = color,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.64f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.14f, h * 0.58f), Offset(w * 0.86f, h * 0.58f), strokeWidth = w * 0.11f)
                drawRect(color = color, topLeft = Offset(w * 0.64f, h * 0.67f), size = Size(w * 0.11f, h * 0.08f))
            }
            AppTab.RAM -> {
                drawRect(
                    color = color,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    style = stroke
                )
                for (p in listOf(0.38f, 0.62f)) {
                    drawLine(color, Offset(w * p, h * 0.06f), Offset(w * p, h * 0.22f), strokeWidth = w * 0.11f)
                    drawLine(color, Offset(w * p, h * 0.78f), Offset(w * p, h * 0.94f), strokeWidth = w * 0.11f)
                    drawLine(color, Offset(w * 0.06f, h * p), Offset(w * 0.22f, h * p), strokeWidth = w * 0.11f)
                    drawLine(color, Offset(w * 0.78f, h * p), Offset(w * 0.94f, h * p), strokeWidth = w * 0.11f)
                }
            }
            AppTab.AUTO -> {
                drawRect(
                    color = color,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.54f), strokeWidth = w * 0.12f)
                drawLine(color, Offset(w * 0.5f, h * 0.54f), Offset(w * 0.68f, h * 0.64f), strokeWidth = w * 0.12f)
            }
            AppTab.VOICE -> {
                drawRect(
                    color = color,
                    topLeft = Offset(w * 0.34f, h * 0.12f),
                    size = Size(w * 0.32f, h * 0.44f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.22f, h * 0.44f), Offset(w * 0.22f, h * 0.64f), strokeWidth = w * 0.11f)
                drawLine(color, Offset(w * 0.78f, h * 0.44f), Offset(w * 0.78f, h * 0.64f), strokeWidth = w * 0.11f)
                drawLine(color, Offset(w * 0.22f, h * 0.64f), Offset(w * 0.78f, h * 0.64f), strokeWidth = w * 0.11f)
                drawLine(color, Offset(w * 0.5f, h * 0.64f), Offset(w * 0.5f, h * 0.88f), strokeWidth = w * 0.11f)
                drawLine(color, Offset(w * 0.32f, h * 0.88f), Offset(w * 0.68f, h * 0.88f), strokeWidth = w * 0.11f)
            }
        }
    }
}

@Composable
fun MonogramBadge(modifier: Modifier = Modifier.size(38.dp)) {
    val colors = LocalPocketColors.current
    Box(
        modifier = modifier
            .padding(end = 3.dp, bottom = 3.dp)
            .brutalShadow(color = colors.shadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 4.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.accent)
            .border(2.dp, colors.border, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PC",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            color = colors.onAccent
        )
    }
}
