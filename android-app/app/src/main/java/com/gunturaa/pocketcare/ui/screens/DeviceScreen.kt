package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun DeviceScreen(
    state: PocketUiState,
    onSelectSubTab: (Int) -> Unit,
    onRunScan: () -> Unit,
    onSelectCategory: (StorageCategory?) -> Unit,
    onToggleFile: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onOffloadSelected: (Boolean) -> Unit,
    onRequestStoragePermission: () -> Unit,
    onOpenSystemStorageSettings: () -> Unit,
    onRefreshRam: () -> Unit,
    onHibernateApp: (String, String) -> Unit,
    onSetLowRamThreshold: (Int) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    val showRam = state.deviceSubTab == 1

    Column(modifier = Modifier.fillMaxSize()) {
        // Editorial Pill Segmented Switcher (Penyimpanan | RAM Guard)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                .padding(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SubTabSegment(
                    label = tr("Penyimpanan", "Storage"),
                    selected = !showRam,
                    onClick = { onSelectSubTab(0) },
                    modifier = Modifier.weight(1f)
                )
                SubTabSegment(
                    label = "RAM Guard",
                    selected = showRam,
                    onClick = { onSelectSubTab(1) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!showRam) {
            StorageScreen(
                state = state,
                onRunScan = onRunScan,
                onSelectCategory = onSelectCategory,
                onToggleFile = onToggleFile,
                onDeleteSelected = onDeleteSelected,
                onOffloadSelected = onOffloadSelected,
                onRequestStoragePermission = onRequestStoragePermission,
                onOpenSystemStorageSettings = onOpenSystemStorageSettings
            )
        } else {
            RamScreen(
                state = state,
                onRefreshRam = onRefreshRam,
                onHibernateApp = onHibernateApp,
                onSetLowRamThreshold = onSetLowRamThreshold,
                onOpenUsageAccess = onOpenUsageAccess,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings
            )
        }
    }
}

@Composable
private fun SubTabSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colors.onAccent else colors.textSecondary
        )
    }
}
