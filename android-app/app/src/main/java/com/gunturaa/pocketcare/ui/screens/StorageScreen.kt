package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.ScannedFile
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun StorageScreen(
    state: PocketUiState,
    onRunScan: () -> Unit,
    onSelectCategory: (StorageCategory?) -> Unit,
    onToggleFile: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onOffloadSelected: (Boolean) -> Unit,
    onRequestStoragePermission: () -> Unit,
    onOpenSystemStorageSettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showOffloadConfirm by remember { mutableStateOf(false) }
    var deleteLocalAfterOffload by remember { mutableStateOf(true) }

    val allFiles = state.scanResult?.files.orEmpty()
    val visibleFiles = if (state.selectedCategory == null) {
        allFiles
    } else {
        allFiles.filter { it.category == state.selectedCategory }
    }
    val selectedFiles = allFiles.filter { state.selectedFilePaths.contains(it.path) }
    val selectedBytes = selectedFiles.sumOf { it.sizeBytes }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.permissions.storageAccess) {
                item {
                    StateNoticeCard(
                        title = "Izin Akses Penyimpanan diperlukan",
                        description = "Aktifkan izin All Files Access agar PocketCare bisa memindai folder Download, WhatsApp Media, APK bekas, dan duplikat.",
                        actionLabel = "Buka Izin Penyimpanan",
                        onAction = onRequestStoragePermission
                    )
                }
            }

            item {
                PocketCard(radius = 24.dp, padding = 20.dp, inverted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Memori & Offload.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.onInvertedPrimary
                            )
                            Text(
                                text = "Pindahkan file penting ke Google Drive lalu kosongkan 32GB",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onInvertedSecondary
                            )
                        }
                        if (state.scanResult != null) {
                            StatusTag(label = "${state.scanResult.durationMs} ms", kind = StampKind.NEUTRAL)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (state.scanResult != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Potensi Ruang Kosong", style = MaterialTheme.typography.bodySmall, color = colors.onInvertedSecondary)
                                MonoValueText(
                                    text = ByteFormatter.formatBytes(state.scanResult.totalReclaimableBytes),
                                    fontSizeSp = 22,
                                    color = colors.onInvertedPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Temuan", style = MaterialTheme.typography.bodySmall, color = colors.onInvertedSecondary)
                                MonoValueText(
                                    text = "${state.scanResult.files.size} / ${state.scanResult.scannedCount}",
                                    fontSizeSp = 15,
                                    color = colors.onInvertedPrimary
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryActionButton(
                            text = if (state.isScanningStorage) "Memindai..." else "Pindai Sekarang",
                            onInverted = true,
                            onClick = onRunScan,
                            enabled = !state.isScanningStorage && !state.isOffloading,
                            modifier = Modifier.weight(1.25f)
                        )
                        SecondaryActionButton(
                            text = "Cache Sistem",
                            onInverted = true,
                            onClick = onOpenSystemStorageSettings,
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                }
            }

            if (allFiles.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryPill(
                            label = "Semua (${allFiles.size})",
                            selected = state.selectedCategory == null,
                            onClick = { onSelectCategory(null) }
                        )
                        for (cat in StorageCategory.entries) {
                            val count = allFiles.count { it.category == cat }
                            if (count > 0) {
                                CategoryPill(
                                    label = "${cat.label} ($count)",
                                    selected = state.selectedCategory == cat,
                                    onClick = { onSelectCategory(cat) }
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.isScanningStorage -> {
                    item {
                        StateNoticeCard(
                            title = "Sedang memindai penyimpanan",
                            description = "Memeriksa Download, WhatsApp Media, Screenshot lama, APK bekas, dan hash duplikat.",
                            isLoading = true
                        )
                    }
                }
                state.isOffloading -> {
                    item {
                        StateNoticeCard(
                            title = "Mengunggah ke Google Drive",
                            description = "Menunggu verifikasi ID file dari Google Apps Script sebelum menghapus lokal.",
                            isLoading = true
                        )
                    }
                }
                state.storageError != null -> {
                    item {
                        StateNoticeCard(
                            title = "Pemindaian terhenti",
                            description = state.storageError,
                            isError = true,
                            actionLabel = if (!state.permissions.storageAccess) "Aktifkan Izin" else "Coba Lagi",
                            onAction = if (!state.permissions.storageAccess) onRequestStoragePermission else onRunScan
                        )
                    }
                }
                state.scanResult == null -> {
                    item {
                        StateNoticeCard(
                            title = "Belum ada hasil pemindaian",
                            description = "Ketuk Pindai Sekarang untuk mendeteksi file >20 MB, APK bekas, screenshot >7 hari, media WhatsApp, dan duplikat."
                        )
                    }
                }
                visibleFiles.isEmpty() -> {
                    item {
                        StateNoticeCard(
                            title = "Kategori ini bersih",
                            description = "Tidak ada temuan pada filter ini. Pilih kategori lain atau pindai ulang."
                        )
                    }
                }
                else -> {
                    items(visibleFiles, key = { it.path }) { file ->
                        ScannedFileRow(
                            file = file,
                            checked = state.selectedFilePaths.contains(file.path),
                            onToggle = { onToggleFile(file.path) }
                        )
                    }
                }
            }
        }

        if (selectedFiles.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedFiles.size} file dipilih",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        MonoValueText(text = ByteFormatter.formatBytes(selectedBytes), fontSizeSp = 15)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionButton(
                            text = "Hapus Lokal",
                            onClick = { showDeleteConfirm = true },
                            danger = true,
                            enabled = !state.isOffloading,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = "Offload Drive",
                            onClick = { showOffloadConfirm = true },
                            enabled = !state.isOffloading,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Hapus ${selectedFiles.size} file permanen?", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Total ${ByteFormatter.formatBytes(selectedBytes)} akan dibebaskan dari HP. File yang dihapus tidak masuk ke tempat sampah.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDeleteSelected() }) {
                    Text("Hapus", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal", color = colors.textSecondary)
                }
            }
        )
    }

    if (showOffloadConfirm) {
        AlertDialog(
            onDismissRequest = { showOffloadConfirm = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Offload ke Google Drive", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "${selectedFiles.size} file (${ByteFormatter.formatBytes(selectedBytes)}) akan diunggah ke folder bulanan Google Drive lewat Google Apps Script (maks 12 MB/file).",
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteLocalAfterOffload = !deleteLocalAfterOffload }
                    ) {
                        Checkbox(
                            checked = deleteLocalAfterOffload,
                            onCheckedChange = { deleteLocalAfterOffload = it },
                            colors = CheckboxDefaults.colors(checkedColor = colors.accent, checkmarkColor = colors.onAccent)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Hapus salinan lokal setelah aman tersimpan di Drive",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOffloadConfirm = false; onOffloadSelected(deleteLocalAfterOffload) }) {
                    Text("Mulai Offload", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOffloadConfirm = false }) {
                    Text("Batal", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun CategoryPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) colors.accent else colors.surfaceVariant)
            .border(1.dp, if (selected) colors.accent else colors.border, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onAccent else colors.textPrimary
        )
    }
}

@Composable
private fun ScannedFileRow(
    file: ScannedFile,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalPocketColors.current
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = if (checked) colors.surfaceVariant else colors.surface,
        border = BorderStroke(1.dp, if (checked) colors.accent else colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = colors.accent, checkmarkColor = colors.onAccent)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusTag(label = file.category.label, kind = StampKind.NEUTRAL)
                    Text(
                        text = ByteFormatter.formatBytes(file.sizeBytes),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}
