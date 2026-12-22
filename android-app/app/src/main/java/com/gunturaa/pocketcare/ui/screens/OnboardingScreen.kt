package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.data.PitaAvatarColor
import com.gunturaa.pocketcare.data.PitaAvatarStyle
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun OnboardingScreen(
    onStart: () -> Unit
) {
    val colors = LocalPocketColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Centerpiece Happy Waving 3D Obsidian Droplet inside Concentric Rings (exact match to 11-onboarding.webp!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            val ringColor = colors.textSecondary
            Canvas(modifier = Modifier.size(216.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                listOf(0.32f, 0.42f, 0.50f).forEachIndexed { i, frac ->
                    drawCircle(
                        color = ringColor.copy(alpha = 0.16f - i * 0.04f),
                        radius = size.width * frac,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2f)
                    )
                }
            }
            XiaozhiMascot(
                state = XiaozhiState.READY,
                emotion = "happy",
                size = 132.dp,
                avatarStyle = PitaAvatarStyle.DROPLET,
                avatarColor = PitaAvatarColor.AUTO,
                waving = true
            )
        }

        // 2. Editorial Headline ("HP kentang, rasa flagship.")
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EditorialEyebrow(text = tr("SELAMAT DATANG DI POCKETCARE", "WELCOME TO POCKETCARE"))
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr("HP kentang,\nrasa flagship.", "Budget phone,\nflagship feel."),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(
                    "PocketCare menjaga storage, RAM, keuangan, dan keamanan HP 3 GB kamu, otomatis.",
                    "PocketCare keeps your storage, RAM, finances, and security effortless on 3 GB devices."
                ),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = colors.textSecondary
            )
        }

        // 3. Three Core Highlights (exact match to 11-onboarding.webp!)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OnboardingFeatureRow("01", tr("Bersihkan dan offload storage ke Drive", "Clean and offload storage to Google Drive"))
            OnboardingFeatureRow("02", tr("Tidurkan aplikasi boros RAM & kontrol laptop", "Hibernate heavy RAM apps & control your laptop"))
            OnboardingFeatureRow("03", tr("Catat pengeluaran otomatis & ngobrol dengan Pita", "Auto-track expenses & talk with Pita voice AI"))
        }

        // 4. Full-Width Obsidian Pill CTA ("Mulai Sekarang ->")
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.accent)
                    .clickable(onClick = onStart)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("Mulai Sekarang  ->", "Get Started  ->"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onAccent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(22.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(colors.accent))
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(colors.border))
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(colors.border))
            }
        }
    }
}

@Composable
private fun OnboardingFeatureRow(num: String, text: String) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(num, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
