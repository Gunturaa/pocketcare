package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.InstrumentBar
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun HomeScreen(
    state: PocketUiState,
    onStartScan: () -> Unit,
    onOpenTab: (AppTab) -> Unit,
    onSyncNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshTelemetry: () -> Unit
) {
    val colors = LocalPocketColors.current
    val tel = state.telemetry

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Minimalist Mascot Hero + 1 Direct Voice CTA
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    XiaozhiMascot(
                        state = state.xiaozhiState,
                        emotion = state.xiaozhiEmotion,
                        size = 74.dp,
                        onClick = { onOpenTab(AppTab.VOICE) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val headline = when {
                            state.xiaozhiState == XiaozhiState.LISTENING -> "Xiaozhi mendengarkan."
                            state.xiaozhiState == XiaozhiState.SPEAKING -> "Xiaozhi menjawab."
                            tel == null -> "Halo."
                            tel.isLowMemory -> "RAM mulai penuh."
                            else -> "Ruang bebas\n${ByteFormatter.formatBytes(tel.storageAvailBytes)}."
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                PrimaryActionButton(
                    text = if (state.xiaozhiState == XiaozhiState.READY) "Ngobrol dengan Xiaozhi" else "Buka Xiaozhi AI",
                    onClick = { onOpenTab(AppTab.VOICE) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Single Clean Inverted Summary Card (Storage + RAM only, zero noise)
        item {
            if (tel == null) {
                StateNoticeCard(
                    title = "Memuat kondisi perangkat",
                    description = "Membaca memori dan RAM.",
                    isLoading = true
                )
            } else {
                PocketCard(radius = 24.dp, padding = 20.dp, inverted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Memori",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onInvertedPrimary
                        )
                        Text(
                            text = "${ByteFormatter.formatBytes(tel.storageAvailBytes)} bebas",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onInvertedSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    InstrumentBar(fraction = tel.storageUsedFraction, barHeight = 8.dp, onInverted = true)

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RAM",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onInvertedPrimary
                        )
                        Text(
                            text = "${ByteFormatter.formatBytes(tel.ramAvailBytes)} bebas",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onInvertedSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 8.dp, onInverted = true)

                    Spacer(Modifier.height(20.dp))

                    PrimaryActionButton(
                        text = "Bersihkan Memori",
                        onInverted = true,
                        onClick = {
                            onOpenTab(AppTab.STORAGE)
                            onStartScan()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2 Simple Quick Action Tiles (Cloud + Laptop)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PocketCard(
                    radius = 20.dp,
                    padding = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (state.cloudConfig.isConfigured) onSyncNow() else onOpenSettings()
                        }
                ) {
                    Text(
                        text = "Cloud",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            state.isSyncingCloud -> "Menyinkron..."
                            state.cloudConfig.isConfigured -> "Sinkron sekarang"
                            else -> "Belum diatur"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                PocketCard(
                    radius = 20.dp,
                    padding = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenTab(AppTab.AUTO) }
                ) {
                    Text(
                        text = "Laptop",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.linuxConfig.isConfigured) "Terhubung" else "Atur Linux",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Compact Recent Activity (max 3 clean entries)
        if (state.activityLogs.isNotEmpty()) {
            item {
                SectionHeader(title = "Terbaru")
            }
            item {
                PocketCard(radius = 20.dp, padding = 16.dp) {
                    val itemsToShow = state.activityLogs.take(3)
                    itemsToShow.forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(color = colors.border, thickness = 1.dp)
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        if (entry.detail.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = entry.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        if (idx < itemsToShow.lastIndex) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }
}
