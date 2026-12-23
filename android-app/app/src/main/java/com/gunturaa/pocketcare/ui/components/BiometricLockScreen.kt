package com.gunturaa.pocketcare.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.PitaAvatarColor
import com.gunturaa.pocketcare.data.PitaAvatarStyle
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun BiometricLockScreen(
    userName: String,
    scopeLabel: String,
    avatarStyle: PitaAvatarStyle,
    avatarColor: PitaAvatarColor,
    autoPromptKey: Any,
    onRequestUnlock: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current

    LaunchedEffect(autoPromptKey) {
        onRequestUnlock()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .padding(horizontal = 28.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center
        ) {
            val ringColor = colors.textSecondary
            Canvas(modifier = Modifier.size(160.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(
                    color = ringColor.copy(alpha = 0.16f),
                    radius = size.width * 0.46f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f)
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.10f),
                    radius = size.width * 0.36f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.0f)
                )
            }
            XiaozhiMascot(
                state = XiaozhiState.READY,
                size = 96.dp,
                avatarStyle = avatarStyle,
                avatarColor = avatarColor
            )
            // Mini padlock badge in bottom-right corner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .border(2.dp, colors.bg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PadlockGlyph(color = colors.onAccent, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(Modifier.height(18.dp))
        EditorialEyebrow(text = tr("PRIVASI TERKUNCI", "PRIVACY LOCKED"))
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("Verifikasi\ndulu, $userName.", "Verify\nfirst, $userName."),
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = tr(
                "Gunakan sidik jari, wajah, atau PIN HP untuk membuka $scopeLabel.",
                "Use fingerprint, face unlock, or device PIN to access $scopeLabel."
            ),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = colors.textSecondary
        )
        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.accent)
                .clickable(onClick = onRequestUnlock)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tr("Buka dengan Sidik Jari / PIN", "Unlock with Biometrics / PIN"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.onAccent
            )
        }
        if (onBack != null) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("Kembali", "Go Back"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun PadlockGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.14f),
            size = Size(w * 0.44f, h * 0.42f),
            style = stroke
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.44f),
            size = Size(w * 0.64f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
    }
}
