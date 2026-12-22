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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.data.AutomationSettings
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun SecurityScreen(
    state: PocketUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateAutomation: (AutomationSettings) -> Unit
) {
    val colors = LocalPocketColors.current
    val auto = state.automation
    val alerts = state.securityAlerts
    var dismissedAlertIds by remember { mutableStateOf(setOf<String>()) }
    val visibleAlerts = alerts.filterNot { dismissedAlertIds.contains(it.id) }
    val heroBg = if (colors.isDark) colors.surface else Color(0xFF0E0E10)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Subpage Top Row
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
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
                EditorialEyebrow(text = tr("PENJAGA KEAMANAN", "SECURITY GUARD"))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Text("···", color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // 1. Editorial Headline ("Kamu terlindungi." exact match to 08-penjaga-keamanan.webp!)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr("Kamu\nterlindungi.", "You are\nprotected."),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        "Pindai, blokir, dan peringati tautan & file APK berbahaya sebelum kamu ketuk.",
                        "Scan, block, and warn on suspicious links & APK files before you tap."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // 2. Jet-Black Shield Hero Card (exact match to 08-penjaga-keamanan.webp!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(heroBg)
                    .border(1.dp, if (colors.isDark) colors.border else Color.Transparent, RoundedCornerShape(26.dp))
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        ShieldCheckGlyph(color = Color.White, modifier = Modifier.size(46.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (auto.phishingGuardEnabled) Color(0xFF132D1E) else Color(0xFF33260D))
                                .border(
                                    1.dp,
                                    if (auto.phishingGuardEnabled) Color(0xFF4ADE80).copy(alpha = 0.35f) else Color(0xFFFBBF24).copy(alpha = 0.35f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (auto.phishingGuardEnabled) tr("• Aktif menjaga", "• Active guard") else tr("• Nonaktif", "• Paused"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (auto.phishingGuardEnabled) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${alerts.size}",
                            fontSize = 54.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-2).sp,
                            color = Color.White
                        )
                        Text(
                            text = tr("ancaman\ndiblokir tercatat", "threats\nblocked so far"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB5B4BC),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SecurityMetricCol("${state.scanResult?.scannedCount ?: 0}", tr("FILE DIPINDAI", "FILES SCANNED"))
                        SecurityMetricCol("${alerts.size}", tr("PERINGATAN", "ALERTS"))
                        SecurityMetricCol("0", tr("DATA BOCOR", "DATA LEAKED"))
                    }
                }
            }
        }

        // 3. "Peringatan terakhir"
        item {
            Text(
                text = tr("Peringatan terakhir", "Recent alerts"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
        }

        if (visibleAlerts.isEmpty()) {
            item {
                PocketCard(radius = 20.dp, padding = 16.dp) {
                    Text(
                        text = tr("Tidak ada ancaman aktif saat ini", "No active threats detected"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(
                            "PocketCare memantau notifikasi WhatsApp, SMS, dan file APK undangan palsu secara otomatis di latar belakang.",
                            "PocketCare continuously monitors WhatsApp, SMS, and suspicious APK files in the background."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            items(visibleAlerts, key = { it.id }) { alert ->
                val high = alert.severity.equals("HIGH", ignoreCase = true) || alert.severity.equals("CRITICAL", ignoreCase = true)
                if (high) {
                    // Highlighted soft blush-danger warning card (exact match to 08-penjaga-keamanan.webp!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.dangerBg)
                            .border(1.dp, colors.danger.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(alert.reason, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("${alert.snippet} · ${alert.sourceApp}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrimaryActionButton(
                                    text = tr("Blokir", "Block"),
                                    onClick = { dismissedAlertIds = dismissedAlertIds + alert.id },
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryActionButton(
                                    text = tr("Abaikan", "Dismiss"),
                                    onClick = { dismissedAlertIds = dismissedAlertIds + alert.id },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    PocketCard(radius = 18.dp, padding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.reason, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text("${alert.sourceApp} · ${alert.snippet}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(tr("✓ Diblokir", "✓ Blocked"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // 4. Security Toggle Switches (exact match to 08-penjaga-keamanan.webp!)
        item {
            PocketCard(radius = 22.dp, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecurityToggleRow(
                        title = tr("Pindai lampiran & tautan chat", "Scan chat links & attachments"),
                        subtitle = tr("Otomatis cek notifikasi WhatsApp, Telegram & SMS", "Auto-check WhatsApp, Telegram & SMS alerts"),
                        checked = auto.phishingGuardEnabled,
                        onCheckedChange = { onUpdateAutomation(auto.copy(phishingGuardEnabled = it)) }
                    )
                    HorizontalDivider(color = colors.border)
                    SecurityToggleRow(
                        title = tr("Catat transaksi keuangan aman", "Safe auto-finance parser"),
                        subtitle = tr("Hanya baca notifikasi resmi bank & e-wallet", "Only parse official bank & e-wallet alerts"),
                        checked = auto.financeListenerEnabled,
                        onCheckedChange = { onUpdateAutomation(auto.copy(financeListenerEnabled = it)) }
                    )
                    HorizontalDivider(color = colors.border)
                    SecurityToggleRow(
                        title = tr("Ringkasan harian 21.00", "Daily summary at 21:00"),
                        subtitle = tr("Laporan singkat memori & keamanan setiap malam", "Short storage & security digest every evening"),
                        checked = auto.dailyCleanupReminder,
                        onCheckedChange = { onUpdateAutomation(auto.copy(dailyCleanupReminder = it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityMetricCol(value: String, label: String) {
    Column {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(label, fontSize = 10.sp, letterSpacing = 0.8.sp, color = Color(0xFF9A9AA2))
    }
}

@Composable
private fun SecurityToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ShieldCheckGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.52f)
            cubicTo(w * 0.86f, h * 0.74f, w * 0.68f, h * 0.88f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.32f, h * 0.88f, w * 0.14f, h * 0.74f, w * 0.14f, h * 0.52f)
            lineTo(w * 0.14f, h * 0.22f)
            close()
        }
        drawPath(shield, color = color, style = stroke)
        val check = Path().apply {
            moveTo(w * 0.34f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(check, color = color, style = stroke)
    }
}
