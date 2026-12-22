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
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.brutalShadow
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.permissions.storageAccess) {
                item {
                    StateNoticeCard(
                        title = "Izin Akses Penyimpanan Diperlukan",
                        description = "Aktifkan izin All Files Access agar PocketCare bisa memindai folder Download, WhatsApp Media, APK bekas, dan file duplikat.",
                        actionLabel = "BUKA IZIN PENYIMPANAN",
                        onAction = onRequestStoragePermission
                    )
                }
            }

            item {
                PocketCard(
                    radius = 4.dp,
                    padding = 16.dp,
                    backgroundColor = colors.heroBg,
                    shadowOffset = 5.dp,
                    shadowColor = if (colors.isDark) colors.accent else colors.shadow
                ) {
                    SectionHeader(
                        title = "PEMBERSIH & DRIVE OFFLOAD",
                        subtitle = "Pindahkan file penting ke Google Drive lalu kosongkan memori 32GB",
                        trailing = state.scanResult?.let { "${it.durationMs} ms" }
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.scanResult != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Potensi Ruang Kosong", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                MonoValueText(
                                    text = ByteFormatter.formatBytes(state.scanResult.totalReclaimableBytes),
                                    fontSizeSp = 22,
                                    color = colors.accentText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("File Terdeteksi", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                MonoValueText(
                                    text = "${state.scanResult.files.size} / ${state.scanResult.scannedCount}",
                                    fontSizeSp = 16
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
                            text = if (state.isScanningStorage) "MEMINDAI..." else "PINDAI SEKARANG",
                            onClick = onRunScan,
                            enabled = !state.isScanningStorage && !state.isOffloading,
                            modifier = Modifier.weight(1.25f)
                        )
                        SecondaryActionButton(
                            text = "CACHE SISTEM",
                            onClick = onOpenSystemStorageSettings,
                            modifier = Modifier.weight(1f)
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
                        CategoryChip(
                            label = "Semua (${allFiles.size})",
                            selected = state.selectedCategory == null,
                            onClick = { onSelectCategory(null) }
                        )
                        for (cat in StorageCategory.entries) {
                            val count = allFiles.count { it.category == cat }
                            if (count > 0) {
                                CategoryChip(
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
                            description = "Memeriksa Download, WhatsApp Media, Screenshot lama, APK bekas, dan hash file duplikat.",
                            isLoading = true
                        )
                    }
                }
                state.isOffloading -> {
                    item {
                        StateNoticeCard(
                            title = "Mengunggah file ke Google Drive",
                            description = "Menunggu verifikasi ID file dari Google Apps Script sebelum menghapus salinan lokal.",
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
                            actionLabel = if (!state.permissions.storageAccess) "AKTIFKAN IZIN" else "COBA LAGI",
                            onAction = if (!state.permissions.storageAccess) onRequestStoragePermission else onRunScan
                        )
                    }
                }
                state.scanResult == null -> {
                    item {
                        StateNoticeCard(
                            title = "Belum ada hasil pemindaian",
                            description = "Tekan PINDAI SEKARANG untuk mendeteksi file besar (>20 MB), APK bekas, screenshot >7 hari, media WhatsApp, dan file duplikat."
                        )
                    }
                }
                visibleFiles.isEmpty() -> {
                    item {
                        StateNoticeCard(
                            title = "Tidak ada temuan di kategori ini",
                            description = "Penyimpanan terlihat bersih untuk filter ini. Pilih kategori lain atau pindai ulang."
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
                HorizontalDivider(color = colors.border, thickness = 2.dp)
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedFiles.size} FILE DIPILIH",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        MonoValueText(
                            text = ByteFormatter.formatBytes(selectedBytes),
                            fontSizeSp = 15,
                            color = colors.accentText
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionButton(
                            text = "HAPUS LOKAL",
                            onClick = { showDeleteConfirm = true },
                            danger = true,
                            enabled = !state.isOffloading,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = "OFFLOAD DRIVE",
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
            shape = RoundedCornerShape(4.dp),
            title = { Text("Hapus ${selectedFiles.size} file permanen?", color = colors.textPrimary, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "Total ${ByteFormatter.formatBytes(selectedBytes)} akan dibebaskan dari penyimpanan HP. File yang dihapus tidak masuk ke tempat sampah.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteSelected()
                }) {
                    Text("HAPUS", color = colors.danger, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("BATAL", color = colors.textSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showOffloadConfirm) {
        AlertDialog(
            onDismissRequest = { showOffloadConfirm = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(4.dp),
            title = { Text("Offload ke Google Drive", color = colors.textPrimary, fontWeight = FontWeight.Black) },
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
                            text = "Hapus file lokal otomatis setelah aman tersimpan di Drive",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showOffloadConfirm = false
                    onOffloadSelected(deleteLocalAfterOffload)
                }) {
                    Text("MULAI OFFLOAD", color = colors.accentText, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOffloadConfirm = false }) {
                    Text("BATAL", color = colors.textSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalPocketColors.current
    val bg = if (selected) colors.accent else colors.surface
    val fg = if (selected) colors.onAccent else colors.textPrimary
    Box(
        modifier = Modifier
            .padding(end = 2.dp, bottom = 2.dp)
            .brutalShadow(color = colors.shadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 4.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(2.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = fg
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 3.dp, bottom = 3.dp)
            .brutalShadow(color = colors.shadow, offsetX = 3.dp, offsetY = 3.dp, cornerRadius = 4.dp)
    ) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(4.dp),
            color = if (checked) colors.heroBg else colors.surface,
            border = BorderStroke(2.dp, colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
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
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusTag(label = file.category.label, kind = StampKind.ACCENT)
                        Text(
                            text = ByteFormatter.formatBytes(file.sizeBytes),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}
