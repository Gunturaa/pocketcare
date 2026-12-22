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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
        state == XiaozhiState.DISCONNECTED -> MascotMood.SLEEPY
        em.contains("happy") || em.contains("laugh") || em.contains("excited") -> MascotMood.HAPPY
        em.contains("sad") || em.contains("cry") -> MascotMood.SAD
        em.contains("angry") -> MascotMood.ANGRY
        em.contains("surpris") || em.contains("shock") -> MascotMood.SURPRISED
        em.contains("wink") || em.contains("love") -> MascotMood.WINK
        else -> MascotMood.IDLE
    }
}

/**
 * Animated monochrome ink-droplet Xiaozhi character with expressive capsule eyes.
 * Reacts live to Xiaozhi WebSocket state and LLM emotion tags.
 */
@Composable
fun XiaozhiMascot(
    state: XiaozhiState,
    emotion: String = "",
    size: Dp = 84.dp,
    inverted: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    val mood = resolveMascotMood(state, emotion)

    // Choose body/eye ink so the character stays razor-sharp in both Light and Dark modes.
    val bodyColor = when {
        inverted && !colors.isDark -> Color(0xFFFAF9F6)
        inverted && colors.isDark -> Color(0xFF111113)
        colors.isDark -> Color(0xFFF5F4F0)
        else -> Color(0xFF111113)
    }
    val eyeColor = when {
        inverted && !colors.isDark -> Color(0xFF111113)
        inverted && colors.isDark -> Color(0xFFF5F4F0)
        colors.isDark -> Color(0xFF09090B)
        else -> Color(0xFFFFFFFF)
    }

    // Periodic organic blink (every ~3.3s)
    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(mood) {
        while (true) {
            delay(3200)
            if (mood == MascotMood.IDLE || mood == MascotMood.SPEAKING || mood == MascotMood.LISTENING) {
                blinking = true
                delay(130)
                blinking = false
            }
        }
    }

    val eyeOpenScale by animateFloatAsState(
        targetValue = if (blinking) 0.12f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "mascot_blink"
    )

    val infinite = rememberInfiniteTransition(label = "mascot_motion")
    val speakBounce by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_speak"
    )
    val listenRing by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mascot_listen_ring"
    )
    val thinkLook by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_think"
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

            // Subtle expanding wave ring while listening to mic audio
            if (mood == MascotMood.LISTENING) {
                val ringRadius = (w * 0.34f) + (w * 0.16f * listenRing)
                val ringAlpha = (1f - listenRing) * 0.45f
                drawCircle(
                    color = bodyColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = Offset(cx, cy * 1.04f),
                    style = Stroke(width = w * 0.025f)
                )
            }

            val yShift = when (mood) {
                MascotMood.SPEAKING -> -h * 0.03f * speakBounce
                MascotMood.HAPPY -> -h * 0.025f * speakBounce
                else -> 0f
            }
            val scaleX = when (mood) {
                MascotMood.SPEAKING -> 1f + 0.03f * speakBounce
                MascotMood.LISTENING -> 1.04f
                else -> 1f
            }
            val scaleY = when (mood) {
                MascotMood.SPEAKING -> 1f - 0.02f * speakBounce
                MascotMood.SLEEPY -> 0.96f
                else -> 1f
            }

            withTransform({
                translate(top = yShift)
                scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(cx, cy))
            }) {
                // Iconic soft-droplet silhouette matching reference character
                val droplet = Path().apply {
                    moveTo(cx, h * 0.11f)
                    cubicTo(
                        cx + w * 0.14f, h * 0.24f,
                        cx + w * 0.37f, h * 0.44f,
                        cx + w * 0.34f, h * 0.67f
                    )
                    cubicTo(
                        cx + w * 0.31f, h * 0.86f,
                        cx + w * 0.16f, h * 0.91f,
                        cx, h * 0.91f
                    )
                    cubicTo(
                        cx - w * 0.16f, h * 0.91f,
                        cx - w * 0.31f, h * 0.86f,
                        cx - w * 0.34f, h * 0.67f
                    )
                    cubicTo(
                        cx - w * 0.37f, h * 0.44f,
                        cx - w * 0.14f, h * 0.24f,
                        cx, h * 0.11f
                    )
                    close()
                }

                // Soft subtle bottom highlight gradient like the reference droplets
                drawPath(
                    path = droplet,
                    brush = Brush.verticalGradient(
                        colors = listOf(bodyColor, bodyColor, bodyColor.copy(alpha = 0.84f)),
                        startY = h * 0.11f,
                        endY = h * 0.92f
                    )
                )

                // Expressive eyes
                val eyeShiftX = if (mood == MascotMood.THINKING) w * 0.045f * thinkLook else 0f
                val eyeShiftY = if (mood == MascotMood.LISTENING) -h * 0.025f else 0f
                val leftX = cx - w * 0.115f + eyeShiftX
                val rightX = cx + w * 0.115f + eyeShiftX
                val eyeY = h * 0.60f + eyeShiftY
                val capW = w * 0.088f
                val capH = h * 0.19f * eyeOpenScale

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
                        val barH = h * 0.045f
                        for (ex in listOf(leftX, rightX)) {
                            drawRoundRect(
                                color = eyeColor,
                                topLeft = Offset(ex - capW * 0.65f, eyeY),
                                size = Size(capW * 1.3f, barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                            )
                        }
                    }
                    MascotMood.SURPRISED -> {
                        val r = w * 0.068f
                        drawCircle(color = eyeColor, radius = r, center = Offset(leftX, eyeY))
                        drawCircle(color = eyeColor, radius = r, center = Offset(rightX, eyeY))
                    }
                    MascotMood.WINK -> {
                        drawRoundRect(
                            color = eyeColor,
                            topLeft = Offset(leftX - capW / 2f, eyeY - capH / 2f),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
                        )
                        val arc = Path().apply {
                            moveTo(rightX - capW * 0.65f, eyeY + capH * 0.12f)
                            quadraticTo(rightX, eyeY - capH * 0.42f, rightX + capW * 0.65f, eyeY + capH * 0.12f)
                        }
                        drawPath(arc, color = eyeColor, style = Stroke(width = w * 0.052f, cap = StrokeCap.Round))
                    }
                    MascotMood.ANGRY -> {
                        val stroke = Stroke(width = w * 0.052f, cap = StrokeCap.Round)
                        drawLine(eyeColor, Offset(leftX - capW * 0.5f, eyeY - capH * 0.2f), Offset(leftX + capW * 0.55f, eyeY + capH * 0.15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                        drawLine(eyeColor, Offset(rightX + capW * 0.5f, eyeY - capH * 0.2f), Offset(rightX - capW * 0.55f, eyeY + capH * 0.15f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    }
                    MascotMood.SAD -> {
                        val stroke = Stroke(width = w * 0.052f, cap = StrokeCap.Round)
                        drawLine(eyeColor, Offset(leftX - capW * 0.55f, eyeY + capH * 0.15f), Offset(leftX + capW * 0.5f, eyeY - capH * 0.18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                        drawLine(eyeColor, Offset(rightX + capW * 0.55f, eyeY + capH * 0.15f), Offset(rightX - capW * 0.5f, eyeY - capH * 0.18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    }
                    else -> {
                        // Signature tall capsule eyes (IDLE, LISTENING, SPEAKING, THINKING)
                        val hScale = when (mood) {
                            MascotMood.LISTENING -> 1.12f
                            MascotMood.SPEAKING -> 0.85f + 0.25f * speakBounce
                            else -> 1f
                        }
                        val finalH = (capH * hScale).coerceAtLeast(w * 0.035f)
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
        }
    }
}
