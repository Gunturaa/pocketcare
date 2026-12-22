package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun DeviceHealthScreen(
    state: PocketUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenRam: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    val tel = state.telemetry
    val ramFreeFrac = (1f - (tel?.ramUsedFraction ?: 0.5f)).coerceIn(0f, 1f)
    val storageFreeFrac = (1f - (tel?.storageUsedFraction ?: 0.5f)).coerceIn(0f, 1f)
    val batteryPct = (tel?.batteryPercent ?: 80).coerceIn(0, 100)
    val guardBonus = if (state.automation.phishingGuardEnabled) 15 else 5
    val healthScore = (
        (ramFreeFrac * 35f) +
            (storageFreeFrac * 35f) +
            ((batteryPct / 100f) * 15f) +
            guardBonus
        ).toInt().coerceIn(25, 99)

    val scoreLabel = when {
        healthScore >= 80 -> tr("sehat.", "healthy.")
        healthScore >= 60 -> tr("cukup baik.", "doing fine.")
        else -> tr("perlu cek.", "needs care.")
    }
    val scoreBadge = when {
        healthScore >= 80 -> tr("• Baik", "• Good")
        healthScore >= 60 -> tr("• Normal", "• Fair")
        else -> tr("• Padat", "• Tight")
    }

    val darkBg = Color(0xFF08080A)
    val darkCard = Color(0xFF131317)
    val darkBorder = Color(0xFF26262F)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBg),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(darkCard)
                        .border(1.dp, darkBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = tr("KESEHATAN PERANGKAT", "DEVICE HEALTH"),
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF9A9AA2)
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(darkCard)
                        .border(1.dp, darkBorder, CircleShape)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Text("···", color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // 1. Editorial Headline ("Skor 82, sehat." exact match to 12-kesehatan-perangkat-dark.webp!)
        item {
            Column {
                Text(
                    text = tr("Skor $healthScore,\n$scoreLabel", "Score $healthScore,\n$scoreLabel"),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Kondisi perangkat berdasarkan RAM, memori, baterai, dan keamanan.", "Live score from RAM, storage, battery, and security."),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9A9AA2)
                )
            }
        }

        // 2. Circular Health Score Ring + 3D Pita Character (exact match to 12-kesehatan-perangkat-dark.webp!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(168.dp)) {
                        val sw = 14f
                        val inset = 14f
                        val sz = Size(size.width - inset * 2, size.height - inset * 2)
                        val tl = Offset(inset, inset)
                        drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, tl, sz, style = Stroke(sw))
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * (healthScore / 100f),
                            useCenter = false,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$healthScore",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(tr("dari 100", "of 100"), fontSize = 12.sp, color = Color(0xFF9A9AA2))
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(darkCard)
                                .border(1.dp, darkBorder, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(scoreBadge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                XiaozhiMascot(
                    state = state.xiaozhiState,
                    emotion = "happy",
                    size = 116.dp,
                    avatarStyle = state.pitaStyle,
                    avatarColor = state.pitaColor
                )
            }
        }

        // 3. 2x2 Hardware Telemetry Grid (exact match to 12-kesehatan-perangkat-dark.webp!)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HealthMetricTile(
                    title = tr("Baterai", "Battery"),
                    badge = if (batteryPct >= 25) tr("• Sehat", "• Good") else tr("• Rendah", "• Low"),
                    badgeOk = batteryPct >= 25,
                    value = "$batteryPct%",
                    subtitle = if (tel?.isWifiConnected == true) "Wi-Fi aktif" else tr("Data seluler", "Mobile data"),
                    fraction = batteryPct / 100f,
                    modifier = Modifier.weight(1f)
                )
                HealthMetricTile(
                    title = tr("Keamanan", "Security"),
                    badge = if (state.automation.phishingGuardEnabled) tr("• Normal", "• Active") else tr("• Mati", "• Off"),
                    badgeOk = state.automation.phishingGuardEnabled,
                    value = "${state.securityAlerts.size}",
                    subtitle = tr("ancaman diblokir", "threats blocked"),
                    fraction = if (state.automation.phishingGuardEnabled) 0.9f else 0.25f,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSecurity
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HealthMetricTile(
                    title = "Storage",
                    badge = "${((tel?.storageUsedFraction ?: 0f) * 100).toInt()}%",
                    badgeOk = storageFreeFrac >= 0.15f,
                    value = if (tel != null) ByteFormatter.formatBytes(tel.storageAvailBytes) else "...",
                    subtitle = if (tel != null) tr("bebas dari ${ByteFormatter.formatBytes(tel.storageTotalBytes)}", "free of ${ByteFormatter.formatBytes(tel.storageTotalBytes)}") else "",
                    fraction = (tel?.storageUsedFraction ?: 0f).coerceIn(0.05f, 1f),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStorage
                )
                HealthMetricTile(
                    title = "RAM",
                    badge = "${((tel?.ramUsedFraction ?: 0f) * 100).toInt()}%",
                    badgeOk = tel?.isLowMemory != true,
                    value = if (tel != null) ByteFormatter.formatBytes(tel.ramAvailBytes) else "...",
                    subtitle = if (tel != null) tr("bebas dari ${ByteFormatter.formatBytes(tel.ramTotalBytes)}", "free of ${ByteFormatter.formatBytes(tel.ramTotalBytes)}") else "",
                    fraction = (tel?.ramUsedFraction ?: 0f).coerceIn(0.05f, 1f),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenRam
                )
            }
        }

        // 4. "Rekomendasi" Action Rows (exact match to 12-kesehatan-perangkat-dark.webp!)
        item {
            Text(tr("Rekomendasi", "Recommendations"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HealthRecommendRow(
                    title = tr("Bersihkan file & APK bekas", "Clean leftover files & APKs"),
                    subtitle = if (state.scanResult != null) {
                        tr("Bebaskan ${ByteFormatter.formatBytes(state.scanResult.totalReclaimableBytes)}", "Free ${ByteFormatter.formatBytes(state.scanResult.totalReclaimableBytes)}")
                    } else {
                        tr("Pindai ruang kosong memori 32 GB", "Scan for reclaimable storage")
                    },
                    actionText = tr("Bersihkan", "Clean"),
                    primary = true,
                    onClick = onOpenStorage
                )
                HealthRecommendRow(
                    title = tr("Tidurkan aplikasi boros RAM", "Hibernate heavy RAM apps"),
                    subtitle = tr("${state.recentApps.size} aplikasi latar terdeteksi", "${state.recentApps.size} background apps detected"),
                    actionText = tr("Lihat", "View"),
                    primary = false,
                    onClick = onOpenRam
                )
            }
        }
    }
}

@Composable
private fun HealthMetricTile(
    title: String,
    badge: String,
    badgeOk: Boolean,
    value: String,
    subtitle: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val mod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Box(
        modifier = mod
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF131317))
            .border(1.dp, Color(0xFF26262F), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9A9AA2))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (badgeOk) Color(0xFF132D1E) else Color(0xFF33260D))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (badgeOk) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                }
            }
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
            Text(subtitle, fontSize = 11.sp, color = Color(0xFF8C8C96), maxLines = 1)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun HealthRecommendRow(
    title: String,
    subtitle: String,
    actionText: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF131317))
            .border(1.dp, Color(0xFF26262F), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9A9AA2))
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(if (primary) Color.White else Color.Transparent)
                .border(1.dp, if (primary) Color.White else Color(0xFF3A3A46), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = actionText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (primary) Color(0xFF0E0E10) else Color.White
            )
        }
    }
}
