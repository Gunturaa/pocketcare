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
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun FinanceScreen(
    state: PocketUiState,
    onOpenAddFinance: () -> Unit,
    onDismissAddFinance: () -> Unit,
    onSubmitManualFinance: (amount: Long, direction: String, merchant: String, category: String, accountId: String) -> Unit,
    onUpdateWalletBalance: (accountId: String, balance: Long) -> Unit,
    onSyncNow: () -> Unit,
    onExportMonthlyPdf: () -> Unit
) {
    val colors = LocalPocketColors.current
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var editingWallet by remember { mutableStateOf<WalletAccount?>(null) }

    val totalBalance = state.walletAccounts.sumOf { it.balance }
    val totalOut = state.financeEntries.filter { it.direction != "IN" }.sumOf { it.amount }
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Total Balance Hero Card
        item {
            PocketCard(radius = 24.dp, padding = 20.dp, inverted = true) {
                Text(
                    text = "Total Saldo",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onInvertedSecondary
                )
                Spacer(Modifier.height(6.dp))
                MonoValueText(
                    text = ByteFormatter.formatRupiah(totalBalance),
                    fontSizeSp = 28,
                    color = colors.onInvertedPrimary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Masuk", style = MaterialTheme.typography.bodySmall, color = colors.onInvertedSecondary)
                        Text(
                            text = ByteFormatter.formatRupiah(totalIn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onInvertedPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Keluar", style = MaterialTheme.typography.bodySmall, color = colors.onInvertedSecondary)
                        Text(
                            text = ByteFormatter.formatRupiah(totalOut),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onInvertedPrimary
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryActionButton(
                        text = "+ Catat",
                        onInverted = true,
                        onClick = onOpenAddFinance,
                        modifier = Modifier.weight(1.1f)
                    )
                    SecondaryActionButton(
                        text = if (state.isSyncingCloud) "Sinkron..." else "Sinkron",
                        onInverted = true,
                        enabled = !state.isSyncingCloud,
                        onClick = onSyncNow,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "PDF",
                        onInverted = true,
                        enabled = !state.isSyncingCloud,
                        onClick = onExportMonthlyPdf,
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }
        }

        // Bank Accounts Section (BCA, BRI, Mandiri, BNI, SeaBank, Jago)
        item {
            SectionHeader(
                title = "Bank",
                subtitle = "Ketuk kartu untuk atur saldo real"
            )
        }
        item {
            WalletGrid(
                accounts = bankAccounts,
                selectedId = selectedAccountId,
                onTapAccount = { editingWallet = it }
            )
        }

        // E-Wallet & Cash Section (DANA, GoPay, OVO, ShopeePay, Tunai)
        item {
            SectionHeader(title = "E-Wallet & Tunai")
        }
        item {
            WalletGrid(
                accounts = ewalletAccounts,
                selectedId = selectedAccountId,
                onTapAccount = { editingWallet = it }
            )
        }

        // Filter Pills + Transaction History
        item {
            SectionHeader(title = "Mutasi & Transaksi")
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPill(
                    label = "Semua",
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
                    title = "Belum ada transaksi",
                    description = "Catat lewat tombol + Catat, bilang ke Xiaozhi, atau aktifkan izin notifikasi di menu Atur agar mutasi BCA, BRI, DANA, dan GoPay masuk otomatis.",
                    actionLabel = "+ Catat Transaksi",
                    onAction = onOpenAddFinance
                )
            }
        } else {
            items(filteredEntries.take(40), key = { it.id }) { entry ->
                FinanceEntryRowCard(entry = entry)
            }
        }
    }

    if (state.showAddFinanceModal) {
        AddFinanceDialog(
            onDismiss = onDismissAddFinance,
            onSubmit = onSubmitManualFinance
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
                        radius = 18.dp,
                        padding = 14.dp,
                        borderColor = if (isSelected) colors.textPrimary else colors.border,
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
                            text = ByteFormatter.formatRupiah(acc.balance),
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
private fun FinanceEntryRowCard(entry: FinanceEntry) {
    val colors = LocalPocketColors.current
    val isIn = entry.direction == "IN"
    val sign = if (isIn) "+" else "-"
    val amountColor = if (isIn) colors.success else colors.danger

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
                text = "$sign${ByteFormatter.formatRupiah(entry.amount)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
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
                    text = "Saldo ${wallet.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = "Masukkan saldo saat ini. Transaksi baru dari notifikasi atau input manual akan otomatis menyesuaikan saldo ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Saldo saat ini (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryActionButton(
                        text = "Lihat Mutasi",
                        onClick = onFilterHistory,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = "Simpan",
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
                    Text("Catat Transaksi", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = colors.textSecondary)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (direction == "OUT") {
                        PrimaryActionButton(text = "Keluar", onClick = { direction = "OUT" }, modifier = Modifier.weight(1f))
                        SecondaryActionButton(text = "Masuk", onClick = { direction = "IN" }, modifier = Modifier.weight(1f))
                    } else {
                        SecondaryActionButton(text = "Keluar", onClick = { direction = "OUT" }, modifier = Modifier.weight(1f))
                        PrimaryActionButton(text = "Masuk", onClick = { direction = "IN" }, modifier = Modifier.weight(1f))
                    }
                }

                Text("Rekening / Dompet", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                    label = { Text("Nominal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Keterangan / Merchant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = colors.border)
                PrimaryActionButton(
                    text = "Simpan Transaksi",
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
