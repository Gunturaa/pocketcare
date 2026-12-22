package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun DeviceScreen(
    state: PocketUiState,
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
    var showRam by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!showRam) {
                PrimaryActionButton(
                    text = tr("Memori", "Storage"),
                    onClick = { showRam = false },
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = "RAM",
                    onClick = {
                        showRam = true
                        onRefreshRam()
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                SecondaryActionButton(
                    text = tr("Memori", "Storage"),
                    onClick = { showRam = false },
                    modifier = Modifier.weight(1f)
                )
                PrimaryActionButton(
                    text = "RAM",
                    onClick = {
                        showRam = true
                        onRefreshRam()
                    },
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
