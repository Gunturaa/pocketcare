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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.WalletAccount
import com.gunturaa.pocketcare.data.WalletCatalog
import com.gunturaa.pocketcare.data.WalletKind
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.EyeToggleIcon
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun FinanceScreen(
    state: PocketUiState,
    onToggleHideBalance: () -> Unit,
    onOpenAddFinance: () -> Unit,
    onDismissAddFinance: () -> Unit,
    onSubmitManualFinance: (amount: Long, direction: String, merchant: String, category: String, accountId: String) -> Unit,
    onTransferWallets: (fromId: String, toId: String, amount: Long) -> Unit,
    onUpdateWalletBalance: (accountId: String, balance: Long) -> Unit,
    onSyncNow: () -> Unit,
    onExportMonthlyPdf: () -> Unit
) {
    val colors = LocalPocketColors.current
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var editingWallet by remember { mutableStateOf<WalletAccount?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }

    val hide = state.hideBalance
    val totalBalance = state.walletAccounts.sumOf { it.balance }
    val totalOut = state.financeEntries.filter { it.direction == "OUT" }.sumOf { it.amount }
    val totalIn = state.financeEntries.filter { it.direction == "IN" }.sumOf { it.amount }

    val bankAccounts = state.walletAccounts.filter { it.kind == WalletKind.BANK }
    val ewalletAccounts = state.walletAccounts.filter { it.kind == WalletKind.EWALLET || it.kind == WalletKind.CASH }

    val filteredEntries = remember(state.financeEntries, selectedAccountId) {
        val acc = selectedAccountId
        if (acc == null) {
            state.financeEntries
        } else {
            state.financeEntries.filter { WalletCatalog.matchAccountId(it.sourceApp) == acc }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorialEyebrow(text = tr("KEUANGAN", "FINANCE"))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Dompet\nterkendali.", "Wallets\nin control."),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
            }
        }

        // Editorial Obsidian Total Balance Hero Card with Eye Sensor Toggle
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(colors.heroStart, colors.heroEnd)))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("TOTAL SALDO", "TOTAL BALANCE"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFA09FA6)
                        )
                        EyeToggleIcon(
                            hidden = hide,
                            color = Color.White,
                            onClick = onToggleHideBalance
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    MonoValueText(
                        text = if (hide) "Rp ••••••••" else ByteFormatter.formatRupiah(totalBalance),
                        fontSizeSp = 28,
                        color = Color.White
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Masuk", "Income"), style = MaterialTheme.typography.bodySmall, color = Color(0xFFA09FA6))
                            Text(
                                text = if (hide) "Rp •••••" else ByteFormatter.formatRupiah(totalIn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Keluar", "Expense"), style = MaterialTheme.typography.bodySmall, color = Color(0xFFA09FA6))
                            Text(
                                text = if (hide) "Rp •••••" else ByteFormatter.formatRupiah(totalOut),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrimaryActionButton(
                            text = tr("+ Catat", "+ Add"),
                            onInverted = true,
                            onClick = onOpenAddFinance,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = "Transfer",
                            onInverted = true,
                            onClick = { showTransferDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryActionButton(
                            text = if (state.isSyncingCloud) "..." else tr("Sinkron", "Sync"),
                            onInverted = true,
                            enabled = !state.isSyncingCloud,
                            onClick = onSyncNow,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    SecondaryActionButton(
                        text = tr("Ekspor Laporan PDF Bulanan", "Export Monthly PDF Report"),
                        onInverted = true,
                        enabled = !state.isSyncingCloud,
                        onClick = onExportMonthlyPdf,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Bank Accounts Section
        item {
            SectionHeader(
                title = tr("Bank", "Banks"),
                subtitle = tr("Ketuk kartu untuk atur saldo real", "Tap any card to set real balance")
            )
        }
        item {
            WalletGrid(
                accounts = bankAccounts,
                selectedId = selectedAccountId,
                hideBalance = hide,
                onTapAccount = { editingWallet = it }
            )
        }

        // E-Wallet & Cash Section
        item {
            SectionHeader(title = tr("E-Wallet & Tunai", "E-Wallets & Cash"))
        }
        item {
            WalletGrid(
                accounts = ewalletAccounts,
                selectedId = selectedAccountId,
                hideBalance = hide,
                onTapAccount = { editingWallet = it }
            )
        }

        // Filter Pills + Transaction History
        item {
            SectionHeader(title = tr("Mutasi & Transaksi", "Transactions"))
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPill(
                    label = tr("Semua", "All"),
                    selected = selectedAccountId == null,
                    onClick = { selectedAccountId = null }
                )
                for (acc in state.walletAccounts) {
                    FilterPill(
                        label = acc.name,
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = if (selectedAccountId == acc.id) null else acc.id }
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                StateNoticeCard(
                    title = tr("Belum ada transaksi", "No transactions yet"),
                    description = tr(
                        "Catat lewat tombol + Catat, bilang ke Pita, atau aktifkan izin notifikasi di Atur agar mutasi BCA, BRI, DANA, dan GoPay masuk otomatis.",
                        "Add via + Add, tell Pita by voice, or enable notification access in Settings to auto-track bank & e-wallet alerts."
                    ),
                    actionLabel = tr("+ Catat Transaksi", "+ Add Transaction"),
                    onAction = onOpenAddFinance
                )
            }
        } else {
            items(filteredEntries.take(40), key = { it.id }) { entry ->
                FinanceEntryRowCard(entry = entry, hideBalance = hide)
            }
        }
    }

    if (state.showAddFinanceModal) {
        AddFinanceDialog(
            onDismiss = onDismissAddFinance,
            onSubmit = onSubmitManualFinance
        )
    }

    if (showTransferDialog) {
        TransferWalletDialog(
            onDismiss = { showTransferDialog = false },
            onTransfer = { fromId, toId, amt ->
                onTransferWallets(fromId, toId, amt)
                showTransferDialog = false
            }
        )
    }

    val targetWallet = editingWallet
    if (targetWallet != null) {
        EditWalletBalanceDialog(
            wallet = targetWallet,
            onDismiss = { editingWallet = null },
            onSave = { amount ->
                onUpdateWalletBalance(targetWallet.id, amount)
                editingWallet = null
            },
            onFilterHistory = {
                selectedAccountId = targetWallet.id
                editingWallet = null
            }
        )
    }
}

@Composable
private fun WalletGrid(
    accounts: List<WalletAccount>,
    selectedId: String?,
    hideBalance: Boolean,
    onTapAccount: (WalletAccount) -> Unit
) {
    val colors = LocalPocketColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        accounts.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (acc in pair) {
                    val isSelected = selectedId == acc.id
                    PocketCard(
                        radius = 20.dp,
                        padding = 14.dp,
                        borderColor = if (isSelected) colors.accent else colors.border,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTapAccount(acc) }
                    ) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (hideBalance) "Rp ••••••" else ByteFormatter.formatRupiah(acc.balance),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (acc.balance > 0L) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) colors.accent else colors.surfaceVariant)
            .border(1.dp, if (selected) colors.accent else colors.border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.onAccent else colors.textPrimary
        )
    }
}

@Composable
private fun FinanceEntryRowCard(entry: FinanceEntry, hideBalance: Boolean) {
    val colors = LocalPocketColors.current
    val isIn = entry.direction == "IN" || entry.direction == "TRANSFER_IN"
    val sign = if (isIn) "+" else "-"
    val amountColor = when {
        entry.direction.startsWith("TRANSFER") -> colors.textSecondary
        isIn -> colors.success
        else -> colors.danger
    }

    PocketCard(radius = 18.dp, padding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.merchant,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${WalletCatalog.displayName(WalletCatalog.matchAccountId(entry.sourceApp))} · ${entry.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (hideBalance) "$sign Rp ••••" else "$sign${ByteFormatter.formatRupiah(entry.amount)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun TransferWalletDialog(
    onDismiss: () -> Unit,
    onTransfer: (fromId: String, toId: String, amount: Long) -> Unit
) {
    val colors = LocalPocketColors.current
    var fromId by remember { mutableStateOf("BCA") }
    var toId by remember { mutableStateOf("DANA") }
    var amountText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Transfer Rekening", "Transfer Balance"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    TextButton(onClick = onDismiss) { Text(tr("Tutup", "Close"), color = colors.textSecondary) }
                }
                Text(
                    text = tr("Pindahkan saldo antar bank/e-wallet tanpa mengubah laporan pengeluaran.", "Move funds between accounts without affecting expense totals."),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Text(tr("Dari Rekening", "From Account"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (spec in WalletCatalog.ALL) {
                        FilterPill(label = spec.name, selected = fromId == spec.id, onClick = { fromId = spec.id })
                    }
                }
                Text(tr("Ke Rekening", "To Account"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (spec in WalletCatalog.ALL) {
                        FilterPill(label = spec.name, selected = toId == spec.id, onClick = { toId = spec.id })
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Nominal (Rp)", "Amount (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryActionButton(
                    text = tr("Transfer Sekarang", "Transfer Now"),
                    enabled = fromId != toId && (amountText.toLongOrNull() ?: 0L) > 0L,
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt > 0L && fromId != toId) onTransfer(fromId, toId, amt)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EditWalletBalanceDialog(
    wallet: WalletAccount,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
    onFilterHistory: () -> Unit
) {
    val colors = LocalPocketColors.current
    var balanceText by remember(wallet) {
        mutableStateOf(if (wallet.balance > 0L) wallet.balance.toString() else "")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${tr("Saldo", "Balance")} ${wallet.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = tr(
                        "Masukkan saldo saat ini. Transaksi baru dari notifikasi atau input manual akan otomatis menyesuaikan saldo ini.",
                        "Enter current balance. New notifications or manual transactions will adjust it automatically."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Saldo saat ini (Rp)", "Current balance (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryActionButton(
                        text = tr("Mutasi", "History"),
                        onClick = onFilterHistory,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        onClick = { onSave(balanceText.toLongOrNull() ?: 0L) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddFinanceDialog(
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, direction: String, merchant: String, category: String, accountId: String) -> Unit
) {
    val colors = LocalPocketColors.current
    var amountText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Harian") }
    var direction by remember { mutableStateOf("OUT") }
    var accountId by remember { mutableStateOf("BCA") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Catat Transaksi", "Add Transaction"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    TextButton(onClick = onDismiss) {
                        Text(tr("Tutup", "Close"), color = colors.textSecondary)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (direction == "OUT") {
                        PrimaryActionButton(text = tr("Keluar", "Expense"), onClick = { direction = "OUT" }, modifier = Modifier.weight(1f))
                        SecondaryActionButton(text = tr("Masuk", "Income"), onClick = { direction = "IN" }, modifier = Modifier.weight(1f))
                    } else {
                        SecondaryActionButton(text = tr("Keluar", "Expense"), onClick = { direction = "OUT" }, modifier = Modifier.weight(1f))
                        PrimaryActionButton(text = tr("Masuk", "Income"), onClick = { direction = "IN" }, modifier = Modifier.weight(1f))
                    }
                }

                Text(tr("Rekening / Dompet", "Account / Wallet"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (spec in WalletCatalog.ALL) {
                        FilterPill(
                            label = spec.name,
                            selected = accountId == spec.id,
                            onClick = { accountId = spec.id }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Nominal (Rp)", "Amount (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text(tr("Keterangan / Merchant", "Note / Merchant")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(tr("Kategori", "Category")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = colors.border)
                PrimaryActionButton(
                    text = tr("Simpan Transaksi", "Save Transaction"),
                    enabled = (amountText.toLongOrNull() ?: 0L) > 0L && merchant.isNotBlank(),
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (amt > 0L && merchant.isNotBlank()) {
                            onSubmit(amt, direction, merchant, category, accountId)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
