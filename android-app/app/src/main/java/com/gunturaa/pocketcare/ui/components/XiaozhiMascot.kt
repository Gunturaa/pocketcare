package com.gunturaa.pocketcare.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.PitaAvatarColor
import com.gunturaa.pocketcare.data.PitaAvatarStyle
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import kotlinx.coroutines.delay

enum class MascotMood {
    IDLE,
    SLEEPY,
    LISTENING,
    SPEAKING,
    THINKING,
    HAPPY,
    SAD,
    ANGRY,
    SURPRISED,
    WINK
}

fun resolveMascotMood(state: XiaozhiState, emotion: String): MascotMood {
    val em = emotion.lowercase().trim()
    return when {
        state == XiaozhiState.LISTENING -> MascotMood.LISTENING
        state == XiaozhiState.SPEAKING -> when {
            em.contains("happy") || em.contains("laugh") || em.contains("excited") -> MascotMood.HAPPY
            em.contains("sad") || em.contains("cry") -> MascotMood.SAD
            em.contains("angry") -> MascotMood.ANGRY
            em.contains("surpris") || em.contains("shock") -> MascotMood.SURPRISED
            em.contains("wink") || em.contains("love") -> MascotMood.WINK
            else -> MascotMood.SPEAKING
        }
        state == XiaozhiState.CHECKING_OTA || state == XiaozhiState.CONNECTING -> MascotMood.THINKING
        state == XiaozhiState.AWAITING_ACTIVATION -> MascotMood.SURPRISED
        em.contains("happy") || em.contains("laugh") || em.contains("excited") -> MascotMood.HAPPY
        em.contains("sad") || em.contains("cry") -> MascotMood.SAD
        em.contains("angry") -> MascotMood.ANGRY
        em.contains("surpris") || em.contains("shock") -> MascotMood.SURPRISED
        em.contains("wink") || em.contains("love") -> MascotMood.WINK
        else -> MascotMood.IDLE
    }
}

/**
 * Glossy 3D sculpted mascot for assistant "Pita".
 * Default DROPLET matches the editorial 3D obsidian droplet character with
 * curved top tip, soft specular lighting, vertical white pill eyes, subtle smile,
 * optional waving arm (Home), and sleepy mode (RAM Guard).
 */
@Composable
fun XiaozhiMascot(
    state: XiaozhiState,
    emotion: String = "",
    size: Dp = 84.dp,
    inverted: Boolean = false,
    avatarStyle: PitaAvatarStyle = PitaAvatarStyle.DROPLET,
    avatarColor: PitaAvatarColor = PitaAvatarColor.AUTO,
    waving: Boolean = false,
    forceSleepy: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    val mood = if (forceSleepy) MascotMood.SLEEPY else resolveMascotMood(state, emotion)

    val baseBodyColor = when {
        avatarColor != PitaAvatarColor.AUTO -> Color(avatarColor.hex)
        avatarStyle == PitaAvatarStyle.ROBOT -> Color(0xFFEFF2FA)
        avatarStyle == PitaAvatarStyle.DROPLET -> Color(0xFF141418)
        inverted && !colors.isDark -> Color(0xFFFAF9F6)
        inverted && colors.isDark -> Color(0xFF111113)
        else -> colors.accent
    }
    val isLightBody = (baseBodyColor.red * 0.299f + baseBodyColor.green * 0.587f + baseBodyColor.blue * 0.114f) > 0.62f
    val eyeColor = if (isLightBody) Color(0xFF111113) else Color(0xFFFFFFFF)
    val highlightColor = when {
        avatarStyle == PitaAvatarStyle.DROPLET && !isLightBody -> Color(0xFF45454E)
        isLightBody -> lerp(baseBodyColor, Color.White, 0.72f)
        else -> lerp(baseBodyColor, Color.White, 0.36f)
    }
    val shadowBodyColor = when {
        avatarStyle == PitaAvatarStyle.DROPLET && !isLightBody -> Color(0xFF040406)
        avatarStyle == PitaAvatarStyle.ROBOT -> Color(0xFF7B86B8)
        else -> lerp(baseBodyColor, Color.Black, if (isLightBody) 0.35f else 0.50f)
    }

    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(mood) {
        while (true) {
            delay(3400)
            if (mood == MascotMood.IDLE || mood == MascotMood.SPEAKING || mood == MascotMood.LISTENING) {
                blinking = true
                delay(125)
                blinking = false
            }
        }
    }

    val eyeOpenScale by animateFloatAsState(
        targetValue = if (blinking) 0.12f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "pita_blink"
    )

    val infinite = rememberInfiniteTransition(label = "pita_3d_motion")
    val floatBob by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pita_float"
    )
    val speakBounce by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pita_speak"
    )
    val listenRing by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pita_listen"
    )
    val thinkLook by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pita_think"
    )
    val waveAngle by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pita_wave"
    )

    val boxMod = if (onClick != null) {
        modifier.size(size).clickable(onClick = onClick)
    } else {
        modifier.size(size)
    }

    Box(modifier = boxMod, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Expanding sonic ring while listening
            if (mood == MascotMood.LISTENING) {
                val ringRadius = (w * 0.34f) + (w * 0.16f * listenRing)
                val ringAlpha = (1f - listenRing) * 0.42f
                drawCircle(
                    color = colors.textPrimary.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = Offset(cx, cy * 1.02f),
                    style = Stroke(width = w * 0.025f)
                )
            }

            // Soft 3D ambient ground shadow
            val shadowScale = 1f - 0.10f * floatBob
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.91f),
                    radius = w * 0.34f * shadowScale
                ),
                topLeft = Offset(cx - w * 0.32f * shadowScale, h * 0.86f),
                size = Size(w * 0.64f * shadowScale, h * 0.10f)
            )

            val yShift = when (mood) {
                MascotMood.SPEAKING -> -h * 0.042f * speakBounce - h * 0.015f
                MascotMood.HAPPY -> -h * 0.038f * speakBounce
                MascotMood.SLEEPY -> h * 0.01f
                else -> -h * 0.028f * floatBob
            }
            val scaleX = when (mood) {
                MascotMood.SPEAKING -> 1f + 0.03f * speakBounce
                MascotMood.LISTENING -> 1.04f
                else -> 1f
            }
            val scaleY = when (mood) {
                MascotMood.SPEAKING -> 1f - 0.02f * speakBounce
                MascotMood.SLEEPY -> 0.97f
                else -> 1f
            }

            val body3dBrush = Brush.radialGradient(
                colors = listOf(highlightColor, baseBodyColor, shadowBodyColor),
                center = Offset(cx - w * 0.15f, h * 0.38f),
                radius = w * 0.56f
            )

            withTransform({
                translate(top = yShift)
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(cx, cy))
            }) {
                when (avatarStyle) {
                    PitaAvatarStyle.DROPLET -> {
                        if (waving) {
                            drawDropletWaveArm(w, h, cx, body3dBrush, waveAngle, colors.textSecondary)
                        }
                        draw3dDropletBody(w, h, cx, body3dBrush, colors.isDark)
                    }
                    PitaAvatarStyle.CAT -> draw3dCatBody(w, h, cx, body3dBrush, highlightColor)
                    PitaAvatarStyle.ROBOT -> draw3dRobotBody(w, h, cx, body3dBrush, baseBodyColor)
                    PitaAvatarStyle.ORB -> draw3dOrbBody(w, h, cx, cy, body3dBrush, highlightColor)
                }

                // Soft ceramic specular gloss on upper-left cheek
                if (avatarStyle == PitaAvatarStyle.DROPLET) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (colors.isDark) 0.36f else 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(cx - w * 0.13f, h * 0.42f),
                            radius = w * 0.16f
                        ),
                        topLeft = Offset(cx - w * 0.24f, h * 0.31f),
                        size = Size(w * 0.20f, h * 0.20f)
                    )
                } else if (avatarStyle != PitaAvatarStyle.ROBOT) {
                    drawOval(
                        color = Color.White.copy(alpha = if (isLightBody) 0.55f else 0.28f),
                        topLeft = Offset(cx - w * 0.20f, h * 0.34f),
                        size = Size(w * 0.11f, h * 0.055f)
                    )
                }

                // Expressive eyes
                val eyeShiftX = if (mood == MascotMood.THINKING) w * 0.045f * thinkLook else 0f
                val eyeShiftY = if (mood == MascotMood.LISTENING) -h * 0.018f else 0f
                val eyeCenterY = when (avatarStyle) {
                    PitaAvatarStyle.ROBOT -> h * 0.54f
                    PitaAvatarStyle.ORB -> h * 0.52f
                    PitaAvatarStyle.CAT -> h * 0.56f
                    PitaAvatarStyle.DROPLET -> h * 0.585f
                } + eyeShiftY
                val effectiveEyeColor = if (avatarStyle == PitaAvatarStyle.ROBOT) Color(0xFFFFFFFF) else eyeColor
                val leftX = cx - w * 0.11f + eyeShiftX
                val rightX = cx + w * 0.11f + eyeShiftX
                val capW = w * 0.088f
                val capH = h * 0.178f * eyeOpenScale

                drawMascotEyes(
                    mood = mood,
                    leftX = leftX,
                    rightX = rightX,
                    eyeY = eyeCenterY,
                    capW = capW,
                    capH = capH,
                    w = w,
                    h = h,
                    eyeColor = effectiveEyeColor
                )

                // Cute tiny smile arc on Droplet when awake & friendly
                if (avatarStyle == PitaAvatarStyle.DROPLET &&
                    (mood == MascotMood.IDLE || mood == MascotMood.HAPPY || mood == MascotMood.SPEAKING)
                ) {
                    val smile = Path().apply {
                        moveTo(cx - w * 0.048f, eyeCenterY + h * 0.125f)
                        quadraticTo(cx, eyeCenterY + h * 0.158f, cx + w * 0.048f, eyeCenterY + h * 0.125f)
                    }
                    drawPath(
                        smile,
                        color = effectiveEyeColor.copy(alpha = 0.85f),
                        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDropletWaveArm(
    w: Float,
    h: Float,
    cx: Float,
    brush: Brush,
    angle: Float,
    waveLineColor: Color
) {
    withTransform({
        rotate(degrees = angle, pivot = Offset(cx + w * 0.25f, h * 0.65f))
    }) {
        drawLine(
            brush = brush,
            start = Offset(cx + w * 0.26f, h * 0.66f),
            end = Offset(cx + w * 0.43f, h * 0.54f),
            strokeWidth = w * 0.105f,
            cap = StrokeCap.Round
        )
    }
    // Two delicate motion arcs above waving hand
    for (i in 0..1) {
        val off = i * w * 0.055f
        val arc = Path().apply {
            moveTo(cx + w * 0.34f + off, h * 0.38f - off * 0.3f)
            quadraticTo(cx + w * 0.43f + off, h * 0.41f, cx + w * 0.45f + off, h * 0.48f)
        }
        drawPath(
            arc,
            color = waveLineColor.copy(alpha = 0.45f - i * 0.15f),
            style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.draw3dDropletBody(w: Float, h: Float, cx: Float, brush: Brush, isDark: Boolean) {
    // Organic sculpted teardrop curving gently toward upper-right like the PocketCare editorial reference
    val droplet = Path().apply {
        moveTo(cx + w * 0.09f, h * 0.09f)
        cubicTo(cx + w * 0.14f, h * 0.25f, cx + w * 0.35f, h * 0.42f, cx + w * 0.33f, h * 0.64f)
        cubicTo(cx + w * 0.31f, h * 0.81f, cx + w * 0.17f, h * 0.88f, cx, h * 0.88f)
        cubicTo(cx - w * 0.18f, h * 0.88f, cx - w * 0.33f, h * 0.80f, cx - w * 0.34f, h * 0.62f)
        cubicTo(cx - w * 0.35f, h * 0.42f, cx - w * 0.14f, h * 0.22f, cx + w * 0.09f, h * 0.09f)
        close()
    }
    drawPath(droplet, brush = brush)
    if (isDark) {
        // Subtle rim glow on dark mode so obsidian droplet separates crisply from #08080A canvas
        drawPath(
            droplet,
            color = Color.White.copy(alpha = 0.18f),
            style = Stroke(width = w * 0.018f)
        )
    }
}

private fun DrawScope.draw3dCatBody(w: Float, h: Float, cx: Float, brush: Brush, highlight: Color) {
    val leftEar = Path().apply {
        moveTo(cx - w * 0.29f, h * 0.40f)
        lineTo(cx - w * 0.24f, h * 0.15f)
        lineTo(cx - w * 0.06f, h * 0.30f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + w * 0.29f, h * 0.40f)
        lineTo(cx + w * 0.24f, h * 0.15f)
        lineTo(cx + w * 0.06f, h * 0.30f)
        close()
    }
    drawPath(leftEar, brush = brush)
    drawPath(rightEar, brush = brush)
    drawCircle(color = highlight.copy(alpha = 0.45f), radius = w * 0.045f, center = Offset(cx - w * 0.21f, h * 0.28f))
    drawCircle(color = highlight.copy(alpha = 0.45f), radius = w * 0.045f, center = Offset(cx + w * 0.21f, h * 0.28f))
    drawRoundRect(
        brush = brush,
        topLeft = Offset(cx - w * 0.34f, h * 0.26f),
        size = Size(w * 0.68f, h * 0.59f),
        cornerRadius = CornerRadius(w * 0.30f, w * 0.30f)
    )
}

private fun DrawScope.draw3dRobotBody(w: Float, h: Float, cx: Float, brush: Brush, accent: Color) {
    val antennaTint = lerp(accent, Color.White, 0.35f)
    drawLine(
        color = antennaTint,
        start = Offset(cx - w * 0.22f, h * 0.16f),
        end = Offset(cx - w * 0.14f, h * 0.28f),
        strokeWidth = w * 0.04f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = antennaTint,
        start = Offset(cx + w * 0.22f, h * 0.16f),
        end = Offset(cx + w * 0.14f, h * 0.28f),
        strokeWidth = w * 0.04f,
        cap = StrokeCap.Round
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFFC4B5FD)), center = Offset(cx - w * 0.23f, h * 0.14f), radius = w * 0.07f),
        radius = w * 0.052f,
        center = Offset(cx - w * 0.23f, h * 0.14f)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, Color(0xFFC4B5FD)), center = Offset(cx + w * 0.23f, h * 0.14f), radius = w * 0.07f),
        radius = w * 0.052f,
        center = Offset(cx + w * 0.23f, h * 0.14f)
    )
    drawOval(brush = brush, topLeft = Offset(cx - w * 0.43f, h * 0.44f), size = Size(w * 0.13f, h * 0.22f))
    drawOval(brush = brush, topLeft = Offset(cx + w * 0.30f, h * 0.44f), size = Size(w * 0.13f, h * 0.22f))
    drawOval(brush = brush, topLeft = Offset(cx - w * 0.37f, h * 0.24f), size = Size(w * 0.74f, h * 0.60f))
    drawOval(color = Color.White.copy(alpha = 0.55f), topLeft = Offset(cx - w * 0.18f, h * 0.27f), size = Size(w * 0.32f, h * 0.07f))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF141226), Color(0xFF07070F)), startY = h * 0.38f, endY = h * 0.72f),
        topLeft = Offset(cx - w * 0.27f, h * 0.39f),
        size = Size(w * 0.54f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.26f),
        start = Offset(cx - w * 0.17f, h * 0.43f),
        end = Offset(cx + w * 0.07f, h * 0.43f),
        strokeWidth = w * 0.025f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.draw3dOrbBody(w: Float, h: Float, cx: Float, cy: Float, brush: Brush, highlight: Color) {
    drawOval(
        color = highlight.copy(alpha = 0.45f),
        topLeft = Offset(cx - w * 0.44f, cy - h * 0.06f),
        size = Size(w * 0.88f, h * 0.22f),
        style = Stroke(width = w * 0.045f)
    )
    drawCircle(brush = brush, radius = w * 0.34f, center = Offset(cx, cy + h * 0.02f))
}

private fun DrawScope.drawMascotEyes(
    mood: MascotMood,
    leftX: Float,
    rightX: Float,
    eyeY: Float,
    capW: Float,
    capH: Float,
    w: Float,
    h: Float,
    eyeColor: Color
) {
    when (mood) {
        MascotMood.HAPPY -> {
            val arcStroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            for (ex in listOf(leftX, rightX)) {
                val arc = Path().apply {
                    moveTo(ex - capW * 0.65f, eyeY + capH * 0.15f)
                    quadraticTo(ex, eyeY - capH * 0.55f, ex + capW * 0.65f, eyeY + capH * 0.15f)
                }
                drawPath(arc, color = eyeColor, style = arcStroke)
            }
        }
        MascotMood.SLEEPY -> {
            for (ex in listOf(leftX, rightX)) {
                drawLine(
                    color = eyeColor,
                    start = Offset(ex - capW * 0.58f, eyeY),
                    end = Offset(ex + capW * 0.58f, eyeY),
                    strokeWidth = w * 0.055f,
                    cap = StrokeCap.Round
                )
            }
        }
        MascotMood.WINK -> {
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(leftX - capW / 2f, eyeY - capH / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capW / 2f, capW / 2f)
            )
            drawLine(
                color = eyeColor,
                start = Offset(rightX - capW * 0.55f, eyeY),
                end = Offset(rightX + capW * 0.55f, eyeY),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
        }
        MascotMood.SURPRISED -> {
            val r = w * 0.064f
            drawCircle(color = eyeColor, radius = r, center = Offset(leftX, eyeY))
            drawCircle(color = eyeColor, radius = r, center = Offset(rightX, eyeY))
        }
        MascotMood.ANGRY -> {
            drawRoundRect(color = eyeColor, topLeft = Offset(leftX - capW / 2f, eyeY - capH * 0.35f), size = Size(capW, capH * 0.72f), cornerRadius = CornerRadius(capW / 2f, capW / 2f))
            drawRoundRect(color = eyeColor, topLeft = Offset(rightX - capW / 2f, eyeY - capH * 0.35f), size = Size(capW, capH * 0.72f), cornerRadius = CornerRadius(capW / 2f, capW / 2f))
        }
        MascotMood.SAD -> {
            drawRoundRect(color = eyeColor, topLeft = Offset(leftX - capW / 2f, eyeY - capH * 0.25f), size = Size(capW, capH * 0.65f), cornerRadius = CornerRadius(capW / 2f, capW / 2f))
            drawRoundRect(color = eyeColor, topLeft = Offset(rightX - capW / 2f, eyeY - capH * 0.25f), size = Size(capW, capH * 0.65f), cornerRadius = CornerRadius(capW / 2f, capW / 2f))
        }
        else -> {
            val finalH = if (mood == MascotMood.SPEAKING) capH * 1.06f else capH
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(leftX - capW / 2f, eyeY - finalH / 2f),
                size = Size(capW, finalH),
                cornerRadius = CornerRadius(capW / 2f, capW / 2f)
            )
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(rightX - capW / 2f, eyeY - finalH / 2f),
                size = Size(capW, finalH),
                cornerRadius = CornerRadius(capW / 2f, capW / 2f)
            )
        }
    }
}
