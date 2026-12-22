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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.BackgroundAppInfo
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.MoonGlyph
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun RamScreen(
    state: PocketUiState,
    onRefreshRam: () -> Unit,
    onHibernateApp: (String, String) -> Unit,
    onSetLowRamThreshold: (Int) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    val tel = state.telemetry
    val ramTotal = tel?.ramTotalBytes ?: 1L
    val ramAvail = tel?.ramAvailBytes ?: 0L
    val ramUsed = (ramTotal - ramAvail).coerceAtLeast(0L)
    val ramFrac = (tel?.ramUsedFraction ?: 0f).coerceIn(0.04f, 1f)
    val ramPct = (ramFrac * 100).toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Header ("Napas lega lagi.")
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorialEyebrow(text = "RAM GUARD")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (tel?.isLowMemory == true) {
                        tr("RAM mulai\npadat.", "RAM is getting\ntight.")
                    } else {
                        tr("Napas\nlega lagi.", "Breathing\nlightly again.")
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (tel != null) {
                        tr(
                            "RAM ${ByteFormatter.formatBytes(ramTotal)} kamu dipantau secara real-time.",
                            "Your ${ByteFormatter.formatBytes(ramTotal)} RAM is monitored live."
                        )
                    } else {
                        tr("Membaca kapasitas RAM perangkat...", "Reading device RAM...")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // 2. Hero Circular 270-deg Glowing Arc Gauge + Perched Sleepy 3D Pita (exact match to mockup #5!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF0A0A0D))
                    .border(1.dp, Color(0xFF202028), RoundedCornerShape(28.dp))
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(230.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(220.dp)) {
                            val strokeW = 14f
                            val inset = 22f
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            val topLeft = Offset(inset, inset)
                            // Dark background 270-deg arc
                            drawArc(
                                color = Color.White.copy(alpha = 0.12f),
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            val sweep = (270f * ramFrac).coerceIn(12f, 270f)
                            // Soft luminous outer halo glow
                            drawArc(
                                color = Color.White.copy(alpha = 0.18f),
                                startAngle = 135f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW + 14f, cap = StrokeCap.Round)
                            )
                            // Crisp glowing white foreground arc
                            drawArc(
                                color = Color(0xFFFFFFFF),
                                startAngle = 135f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }

                        // Cute sleepy mini 3D Pita droplet perched on top-right of the arc!
                        XiaozhiMascot(
                            state = state.xiaozhiState,
                            size = 56.dp,
                            avatarStyle = state.pitaStyle,
                            avatarColor = state.pitaColor,
                            forceSleepy = true,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-22).dp, y = (-4).dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (tel != null) ByteFormatter.formatBytes(ramUsed) else "...",
                                fontSize = 40.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-1.4).sp,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (tel != null) {
                                    tr(
                                        "dari ${ByteFormatter.formatBytes(ramTotal)} · ${ByteFormatter.formatBytes(ramAvail)} bebas",
                                        "of ${ByteFormatter.formatBytes(ramTotal)} · ${ByteFormatter.formatBytes(ramAvail)} free"
                                    )
                                } else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9C9BA3)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = tr("• $ramPct% TERPAKAI", "• $ramPct% USED"),
                                fontSize = 11.sp,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD6D5DC)
                            )
                        }
                        Text(
                            text = tr("Perbarui", "Refresh"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onRefreshRam)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 3. Signature Cream "Mode Hibernasi" Callout Card with Crescent Moon Orbital Art (exact match to mockup #5!)
        item {
            val topApp = state.recentApps.firstOrNull()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFF4F1EA))
                    .border(1.dp, Color(0xFFE3DED4), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                // Orbital crescent moon artwork on the right
                Canvas(
                    modifier = Modifier
                        .size(110.dp)
                        .align(Alignment.CenterEnd)
                ) {
                    val cx = size.width * 0.56f
                    val cy = size.height * 0.50f
                    for (r in listOf(0.28f, 0.42f, 0.56f)) {
                        drawCircle(
                            color = Color(0xFF111113).copy(alpha = 0.14f),
                            radius = size.width * r,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.6f)
                        )
                    }
                    // Filled sleek dark crescent moon
                    val moon = Path().apply {
                        moveTo(cx + 10f, cy - 16f)
                        cubicTo(cx - 12f, cy - 12f, cx - 12f, cy + 16f, cx + 12f, cy + 16f)
                        cubicTo(cx - 2f, cy + 20f, cx - 22f, cy + 8f, cx - 18f, cy - 8f)
                        cubicTo(cx - 14f, cy - 22f, cx + 2f, cy - 22f, cx + 10f, cy - 16f)
                        close()
                    }
                    drawPath(moon, color = Color(0xFF111113))
                }

                Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                    Text(
                        text = tr("Mode Hibernasi", "Hibernate Mode"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF111113)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.recentApps.isNotEmpty()) {
                            tr("Tidurkan ${state.recentApps.size} aplikasi latar", "Sleep ${state.recentApps.size} background apps")
                        } else if (!state.permissions.accessibilityHibernate) {
                            tr("Aktifkan Aksesibilitas untuk Auto-Hibernate", "Enable Accessibility for Auto-Hibernate")
                        } else {
                            tr("Auto-Hibernate siap membersihkan RAM", "Auto-Hibernate ready to free RAM")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5A5854)
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF0E0E10))
                            .clickable {
                                when {
                                    !state.permissions.usageStatsAccess -> onOpenUsageAccess()
                                    topApp != null -> onHibernateApp(topApp.packageName, topApp.appName)
                                    !state.permissions.accessibilityHibernate -> onOpenAccessibilitySettings()
                                    else -> onRefreshRam()
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (!state.permissions.accessibilityHibernate && topApp == null) {
                                tr("Aktifkan Aksesibilitas ->", "Enable Accessibility ->")
                            } else {
                                tr("Mulai Hibernasi  ->", "Start Hibernate  ->")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Low-RAM Alert Threshold Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Batas alert:", "Alert:"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                for (mb in listOf(300, 450, 600)) {
                    val active = state.automation.lowRamThresholdMb == mb
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(if (active) colors.accent else colors.surface)
                            .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(19.dp))
                            .clickable { onSetLowRamThreshold(mb) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "< $mb MB",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) colors.onAccent else colors.textPrimary
                        )
                    }
                }
            }
        }

        // 4. "Aplikasi aktif" Section (exact match to mockup #5!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Aplikasi aktif", "Active apps"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (!state.permissions.accessibilityHibernate) {
                    Text(
                        text = tr("Auto-Hibernate ->", "Auto-Hibernate ->"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.clickable(onClick = onOpenAccessibilitySettings)
                    )
                } else {
                    Text(
                        text = "${state.recentApps.size} ${tr("app", "apps")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        when {
            !state.permissions.usageStatsAccess -> {
                item {
                    StateNoticeCard(
                        title = tr("Izin Akses Penggunaan belum aktif", "Usage Access not enabled"),
                        description = tr("Android membutuhkan izin Usage Access untuk membaca aplikasi aktif.", "Android requires Usage Access to read active apps."),
                        actionLabel = tr("Buka Izin Penggunaan", "Open Usage Access"),
                        onAction = onOpenUsageAccess
                    )
                }
            }
            state.isLoadingApps -> {
                item {
                    StateNoticeCard(
                        title = tr("Memuat daftar aplikasi aktif", "Loading active apps"),
                        description = tr("Mengambil statistik pemakaian 24 jam terakhir.", "Fetching 24h usage stats."),
                        isLoading = true
                    )
                }
            }
            state.recentApps.isEmpty() -> {
                item {
                    StateNoticeCard(
                        title = tr("Belum ada aplikasi tercatat", "No active apps recorded yet"),
                        description = tr("Buka beberapa aplikasi lalu ketuk Perbarui.", "Open a few apps then tap Refresh."),
                        actionLabel = tr("Muat Ulang", "Reload"),
                        onAction = onRefreshRam
                    )
                }
            }
            else -> {
                items(state.recentApps, key = { it.packageName }) { app ->
                    EditorialAppHibernateRow(
                        app = app,
                        onHibernate = { onHibernateApp(app.packageName, app.appName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialAppHibernateRow(
    app: BackgroundAppInfo,
    onHibernate: () -> Unit
) {
    val colors = LocalPocketColors.current
    val (tagLabel, tagBg, tagFg) = when {
        app.packageName.contains("whatsapp", ignoreCase = true) -> Triple(
            tr("• Penting", "• Essential"),
            colors.successBg,
            colors.success
        )
        app.foregroundMinutes24h >= 45 -> Triple(
            tr("• Boros", "• Heavy"),
            colors.warningBg,
            colors.warning
        )
        else -> Triple(
            tr("• Tidurkan", "• Sleep"),
            colors.dangerBg,
            colors.danger
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onHibernate)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.appName.take(2).uppercase(),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${app.foregroundMinutes24h} ${tr("mnt aktif", "min active")}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(tagBg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = tagLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = tagFg
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant)
                .border(1.dp, colors.border, CircleShape)
                .clickable(onClick = onHibernate),
            contentAlignment = Alignment.Center
        ) {
            MoonGlyph(color = colors.textPrimary, modifier = Modifier.size(16.dp))
        }
    }
}
