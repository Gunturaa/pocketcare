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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.ChipGlyph
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.EyeToggleIcon
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalAppLang
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    state: PocketUiState,
    onQuickTalkXiaozhi: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onToggleHideBalance: () -> Unit,
    onOpenMealScreen: () -> Unit,
    onOpenLaptopScreen: () -> Unit,
    onOpenSecurityScreen: () -> Unit,
    onOpenHealthScreen: () -> Unit,
    onOpenDeviceSubTab: (subTab: Int, triggerScan: Boolean) -> Unit,
    onDownloadUpdate: () -> Unit,
    onOpenTab: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    val lang = LocalAppLang.current
    val tel = state.telemetry
    val hide = state.hideBalance
    val totalBalance = state.walletAccounts.sumOf { it.balance }
    val todayOut = state.financeEntries.filter { it.direction == "OUT" }.take(20).sumOf { it.amount }
    val targetCal = BulkingPlanner.computeTargetCalories(state.bulkingProfile)
    val eatenCal = state.todayMeals.sumOf { it.calories }
    val upd = state.availableUpdate

    val dateEyebrow = remember(lang) {
        val loc = if (lang == AppLanguage.EN) Locale.ENGLISH else Locale("id", "ID")
        SimpleDateFormat("EEEE, d MMMM", loc).format(Date()).uppercase(loc)
    }

    val storageUsedBytes = tel?.storageUsedBytes ?: 0L
    val storageTotalBytes = tel?.storageTotalBytes ?: 1L
    val storageFreeBytes = tel?.storageAvailBytes ?: 0L
    val storageFrac = (tel?.storageUsedFraction ?: 0f).coerceIn(0f, 1f)
    val storagePct = (storageFrac * 100).toInt()

    val ramTotalBytes = tel?.ramTotalBytes ?: 1L
    val ramAvailBytes = tel?.ramAvailBytes ?: 0L
    val ramUsedBytes = (ramTotalBytes - ramAvailBytes).coerceAtLeast(0L)
    val ramFrac = (tel?.ramUsedFraction ?: 0f).coerceIn(0f, 1f)
    val isHealthy = (tel?.isLowMemory != true) && storagePct < 90

    val scanFiles = state.scanResult?.files.orEmpty()
    val apkFiles = scanFiles.filter { it.category == StorageCategory.APK }
    val waFiles = scanFiles.filter { it.category == StorageCategory.WHATSAPP }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // In-App Update Banner (only when newer release exists)
        if (upd != null && upd.isNewer) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.invertedSurface)
                        .clickable(enabled = !state.isDownloadingUpdate) { onDownloadUpdate() }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Update v${upd.latestVersion} tersedia", "Update v${upd.latestVersion} available"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onInvertedPrimary
                            )
                            Text(
                                text = if (state.isDownloadingUpdate) {
                                    tr("Mengunduh ${state.updateDownloadProgress}%...", "Downloading ${state.updateDownloadProgress}%...")
                                } else {
                                    tr("Ketuk untuk update langsung di aplikasi", "Tap to update in-app")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onInvertedSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.onInvertedPrimary)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (state.isDownloadingUpdate) "${state.updateDownloadProgress}%" else "Update",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.invertedSurface
                            )
                        }
                    }
                }
            }
        }

        // 1. Editorial Hero Greeting + Waving 3D Obsidian Droplet Pita
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    EditorialEyebrow(text = dateEyebrow)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isHealthy) {
                            tr("HP-mu aman,\n${state.userName}.", "Phone is safe,\n${state.userName}.")
                        } else {
                            tr("Perlu cek HP,\n${state.userName}.", "Needs a check,\n${state.userName}.")
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr(
                            "Semua terkendali. Yuk, jaga performa HP-mu hari ini.",
                            "Everything is under control. Keep your phone running light today."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                XiaozhiMascot(
                    state = state.xiaozhiState,
                    emotion = state.xiaozhiEmotion,
                    size = 96.dp,
                    avatarStyle = state.pitaStyle,
                    avatarColor = state.pitaColor,
                    waving = true,
                    onClick = onQuickTalkXiaozhi
                )
            }
        }

        // 2. Signature Jet-Black Obsidian Storage Hero Card (exact match to mockup #2)
        item {
            val heroBg = if (colors.isDark) colors.surface else Color(0xFF0C0C0E)
            val heroBorder = if (colors.isDark) colors.border else Color.Transparent
            val heroFg = Color(0xFFFFFFFF)
            val heroMuted = Color(0xFF9C9BA3)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(heroBg)
                    .border(1.dp, heroBorder, RoundedCornerShape(26.dp))
                    .clickable { onOpenDeviceSubTab(0, false) }
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TabGlyph(tab = AppTab.STORAGE, color = heroMuted, modifier = Modifier.size(16.dp))
                            Text(
                                text = tr("PENYIMPANAN", "STORAGE"),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                letterSpacing = 1.6.sp,
                                color = heroMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("->", color = heroFg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (tel != null) ByteFormatter.formatBytes(storageUsedBytes) else "...",
                        fontSize = 46.sp,
                        lineHeight = 50.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.6).sp,
                        color = heroFg
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (tel != null) {
                                tr(
                                    "dari ${ByteFormatter.formatBytes(storageTotalBytes)} terpakai",
                                    "of ${ByteFormatter.formatBytes(storageTotalBytes)} used"
                                )
                            } else {
                                tr("Memuat memori...", "Reading storage...")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = heroMuted
                        )
                        Text(
                            text = "$storagePct%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = heroMuted
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    // Crisp thin white progress bar on dark track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(storageFrac)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(heroFg)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (tel != null) tr("${ByteFormatter.formatBytes(storageTotalBytes)} total", "${ByteFormatter.formatBytes(storageTotalBytes)} total") else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = heroMuted
                        )
                        Text(
                            text = if (tel != null) tr("${ByteFormatter.formatBytes(storageFreeBytes)} tersisa", "${ByteFormatter.formatBytes(storageFreeBytes)} left") else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = heroMuted
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tr(
                                    "+ ${ByteFormatter.formatBytes(storageFreeBytes)} bebas",
                                    "+ ${ByteFormatter.formatBytes(storageFreeBytes)} free"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = heroFg
                            )
                        }
                        Text(
                            text = tr("Lihat detail", "View details"),
                            style = MaterialTheme.typography.labelMedium,
                            color = heroMuted,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }
            }
        }

        // 3. 2-Column Editorial Metric Cards: RAM & KEUANGAN (exact match to mockup #2)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // RAM Card
                PocketCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenDeviceSubTab(1, false) },
                    radius = 22.dp,
                    padding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                ChipGlyph(color = colors.textPrimary, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = "RAM",
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = if (tel != null) tr("dari ${ByteFormatter.formatBytes(ramTotalBytes)}", "of ${ByteFormatter.formatBytes(ramTotalBytes)}") else "",
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (tel != null) ByteFormatter.formatBytes(ramUsedBytes) else "...",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = tr("terpakai sekarang", "used right now"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ramFrac)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(colors.textPrimary)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (tel != null) tr("Sisa ${ByteFormatter.formatBytes(ramAvailBytes)}", "Free ${ByteFormatter.formatBytes(ramAvailBytes)}") else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                // KEUANGAN Card (with Eye Privacy Toggle + Mini Dotted Sparkline!)
                PocketCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenTab(AppTab.FINANCE) },
                    radius = 22.dp,
                    padding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                TabGlyph(tab = AppTab.FINANCE, color = colors.textPrimary, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = tr("KEUANGAN", "FINANCE"),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                letterSpacing = 1.0.sp,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                        }
                        EyeToggleIcon(
                            hidden = hide,
                            color = colors.textSecondary,
                            onClick = onToggleHideBalance,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    val mainRp = if (totalBalance > 0L) totalBalance else todayOut
                    Text(
                        text = if (hide) "Rp ••••••" else ByteFormatter.formatRupiah(mainRp),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (totalBalance > 0L) {
                            tr("total saldo aktif", "active balance")
                        } else {
                            tr("pengeluaran tercatat", "logged spending")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(10.dp))
                    // Mini editorial dotted trend sparkline (exact match to mockup #2)
                    MiniEditorialSparkline(
                        lineColor = colors.textPrimary,
                        fillColor = colors.textPrimary.copy(alpha = 0.08f)
                    )
                }
            }
        }

        // 4. "Perlu perhatian" Editorial Attention List (keeps Storage, Bulking Meal, and Laptop 1 tap away!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Perlu perhatian", "Needs attention"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = tr("Lihat semua ->", "View all ->"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.clickable { onOpenDeviceSubTab(0, false) }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val apkTitle = if (apkFiles.isNotEmpty()) {
                    tr("${apkFiles.size} file APK bekas", "${apkFiles.size} leftover APK files")
                } else {
                    tr("Pindai APK & WhatsApp media", "Scan APKs & WhatsApp media")
                }
                val apkSub = if (apkFiles.isNotEmpty()) {
                    "${ByteFormatter.formatBytes(apkFiles.sumOf { it.sizeBytes })} · ${tr("Jarang dipakai", "Rarely used")}"
                } else if (waFiles.isNotEmpty()) {
                    "${ByteFormatter.formatBytes(waFiles.sumOf { it.sizeBytes })} · WhatsApp media"
                } else {
                    tr("Bersihkan file besar atau offload Drive", "Clean large files or offload to Drive")
                }

                AttentionEditorialRow(
                    badgeText = "APK",
                    title = apkTitle,
                    subtitle = apkSub,
                    onClick = { onOpenDeviceSubTab(0, scanFiles.isEmpty()) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)

                AttentionEditorialRow(
                    badgeText = "BB",
                    title = tr("Atur Makan · Bulking", "Meal Planner · Bulking"),
                    subtitle = "$eatenCal / $targetCal kcal · ${state.bulkingProfile.currentWeightKg.toInt()} -> ${state.bulkingProfile.targetWeightKg.toInt()} kg",
                    onClick = onOpenMealScreen
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)

                AttentionEditorialRow(
                    badgeText = "PC",
                    title = tr("Remote Laptop Linux", "Linux Laptop Remote"),
                    subtitle = if (state.linuxConfig.isConfigured) {
                        tr("Terhubung · Musik, Volume, Slide, Kirim File", "Connected · Music, Volume, Slides, Files")
                    } else {
                        tr("Belum diatur · Ketuk untuk atur", "Not configured · Tap to set up")
                    },
                    onClick = onOpenLaptopScreen
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)

                AttentionEditorialRow(
                    badgeText = "SEC",
                    title = tr("Penjaga Keamanan & Phishing", "Security & Phishing Guard"),
                    subtitle = if (state.securityAlerts.isEmpty()) {
                        tr("Aktif menjaga WhatsApp, SMS & APK", "Protecting WhatsApp, SMS & APKs")
                    } else {
                        tr("${state.securityAlerts.size} peringatan tercatat", "${state.securityAlerts.size} alerts recorded")
                    },
                    onClick = onOpenSecurityScreen
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)

                AttentionEditorialRow(
                    badgeText = "HP",
                    title = tr("Kesehatan Perangkat", "Device Health Score"),
                    subtitle = tr("Skor baterai, RAM, memori & rekomendasi", "Battery, RAM, storage score & tips"),
                    onClick = onOpenHealthScreen
                )
            }
        }

        // 5. Full-Width Signature Jet-Black Pill CTA ("+ Bersihkan Sekarang ->")
        item {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.accent)
                    .clickable { onOpenDeviceSubTab(0, true) }
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("Bersihkan Sekarang  ->", "Clean Now  ->"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onAccent
                )
            }
        }
    }
}

@Composable
private fun AttentionEditorialRow(
    badgeText: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = ">",
            style = MaterialTheme.typography.titleSmall,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun MiniEditorialSparkline(
    lineColor: Color,
    fillColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
    ) {
        val w = size.width
        val h = size.height
        val pts = listOf(0.85f, 0.78f, 0.72f, 0.60f, 0.48f, 0.34f, 0.22f)
        val stepX = w / (pts.size - 1)
        val area = Path().apply {
            moveTo(0f, h)
            pts.forEachIndexed { i, yf -> lineTo(i * stepX, h * yf) }
            lineTo(w, h)
            close()
        }
        drawPath(area, color = fillColor)

        val line = Path().apply {
            pts.forEachIndexed { i, yf ->
                if (i == 0) moveTo(0f, h * yf) else lineTo(i * stepX, h * yf)
            }
        }
        drawPath(line, color = lineColor.copy(alpha = 0.45f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
        pts.forEachIndexed { i, yf ->
            drawCircle(
                color = lineColor,
                radius = if (i == pts.lastIndex) 4.2f else 2.6f,
                center = Offset(i * stepX, h * yf)
            )
        }
    }
}
