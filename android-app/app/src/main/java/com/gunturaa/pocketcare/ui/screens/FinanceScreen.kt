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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.WalletAccount
import com.gunturaa.pocketcare.data.WalletCatalog
import com.gunturaa.pocketcare.data.WalletKind
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.EyeToggleIcon
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
    onExportMonthlyPdf: () -> Unit,
    onOpenSecurity: () -> Unit
) {
    val colors = LocalPocketColors.current
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var editingWallet by remember { mutableStateOf<WalletAccount?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }

    val hide = state.hideBalance
    val totalBalance = state.walletAccounts.sumOf { it.balance }
    val outEntries = remember(state.financeEntries) { state.financeEntries.filter { it.direction == "OUT" } }
    val totalOut = outEntries.sumOf { it.amount }
    val totalIn = state.financeEntries.filter { it.direction == "IN" }.sumOf { it.amount }
    val monthlyBudget = (state.bulkingProfile.dailyBudgetRp.toLong() * 30L).coerceAtLeast(1_500_000L)
    val budgetPct = ((totalOut.toFloat() / monthlyBudget.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val avgPerDay = if (outEntries.isNotEmpty()) (totalOut / 30L).coerceAtLeast(1L) else 0L

    val monthLabel = remember {
        SimpleDateFormat("MMM yyyy", Locale("id", "ID")).format(Date())
    }

    // 7-day spending bar data (exact match to 05-dompet.webp)
    val weekBars = remember(outEntries) {
        val fmtDay = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayLabels = listOf("S", "S", "R", "K", "J", "S", "M")
        val cal = Calendar.getInstance()
        val list = mutableListOf<Triple<String, Long, Boolean>>()
        for (offset in 6 downTo 0) {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = fmtDay.format(c.time)
            val sum = outEntries.filter { it.timestamp.startsWith(key) }.sumOf { it.amount }
            val dow = ((c.get(Calendar.DAY_OF_WEEK) + 5) % 7).coerceIn(0, 6)
            list += Triple(dayLabels[dow], sum, offset == 0)
        }
        list
    }
    val weekTotal = weekBars.sumOf { it.second }
    val maxDayAmt = (weekBars.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)

    val filteredEntries = remember(state.financeEntries, selectedAccountId) {
        val acc = selectedAccountId
        if (acc == null) state.financeEntries
        else state.financeEntries.filter { WalletCatalog.matchAccountId(it.sourceApp) == acc }
    }

    val heroBg = if (colors.isDark) colors.surface else Color(0xFF0E0E10)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Header ("Uangmu tercatat sendiri." exact match to 05-dompet.webp)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorialEyebrow(text = tr("• KEUANGAN OTOMATIS", "• AUTO FINANCE"))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Uangmu\ntercatat sendiri.", "Your money,\ntracked itself."),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        "Otomatis terbaca dari notifikasi e-wallet dan bank tanpa input manual.",
                        "Automatically parsed from bank & e-wallet alerts without manual typing."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // 2. Obsidian Finance Hero Card (Total Saldo + Spending vs Budget + 3-Col Metrics + Eye Toggle)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(heroBg)
                    .border(1.dp, if (colors.isDark) colors.border else Color.Transparent, RoundedCornerShape(26.dp))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (totalBalance > 0L) tr("TOTAL SALDO AKTIF", "ACTIVE BALANCE") else tr("PENGELUARAN", "SPENDING"),
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA09FA6)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(monthLabel, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            EyeToggleIcon(
                                hidden = hide,
                                color = Color.White,
                                onClick = onToggleHideBalance,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (hide) "Rp ••••••••" else ByteFormatter.formatRupiah(if (totalBalance > 0L) totalBalance else totalOut),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.2).sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((budgetPct / 100f).coerceIn(0.05f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hide) tr("Keluar Rp •••••", "Spent Rp •••••") else tr("Keluar ${ByteFormatter.formatRupiah(totalOut)} / ${ByteFormatter.formatRupiah(monthlyBudget)}", "Spent ${ByteFormatter.formatRupiah(totalOut)}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA09FA6)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = tr("$budgetPct% budget", "$budgetPct% used"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E0E10)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Spacer(Modifier.height(12.dp))

                    // Bottom 3-Column Metrics Strip (exact match to 05-dompet.webp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.1f)) {
                            Text(tr("RATA-RATA / HARI", "AVG / DAY"), fontSize = 10.sp, letterSpacing = 0.8.sp, color = Color(0xFF908F96))
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (hide) "Rp ••••" else ByteFormatter.formatRupiah(avgPerDay),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        Column(modifier = Modifier.weight(0.75f)) {
                            Text(tr("TRANSAKSI", "TXNS"), fontSize = 10.sp, letterSpacing = 0.8.sp, color = Color(0xFF908F96))
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${state.financeEntries.size}x",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1.15f)) {
                            Text(tr("TERDETEKSI DARI", "SOURCES"), fontSize = 10.sp, letterSpacing = 0.8.sp, color = Color(0xFF908F96))
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                SourceMiniBadge("G", Color(0xFF00AA13))
                                SourceMiniBadge("D", Color(0xFF118EEA))
                                SourceMiniBadge("O", Color(0xFF5F33A8))
                                SourceMiniBadge("B", Color(0xFF00529C))
                                Text("+7", fontSize = 11.sp, color = Color(0xFFA09FA6))
                            }
                        }
                    }
                }
            }
        }

        // 3. Action Buttons Row (+ Catat, Transfer, Sync, PDF)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryActionButton(
                    text = tr("+ Catat", "+ Add"),
                    onClick = onOpenAddFinance,
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = "Transfer",
                    onClick = { showTransferDialog = true },
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = if (state.isSyncingCloud) "..." else "Sync",
                    enabled = !state.isSyncingCloud,
                    onClick = onSyncNow,
                    modifier = Modifier.weight(0.75f)
                )
                SecondaryActionButton(
                    text = "PDF",
                    onClick = onExportMonthlyPdf,
                    modifier = Modifier.weight(0.70f)
                )
            }
        }

        // 4. "7 HARI TERAKHIR" Bar Chart (exact match to 05-dompet.webp!)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialEyebrow(text = tr("7 HARI TERAKHIR", "LAST 7 DAYS"))
                    Text(
                        text = if (hide) "Total Rp •••••" else "Total ${ByteFormatter.formatRupiah(weekTotal)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    weekBars.forEach { (dayLabel, amount, isToday) ->
                        val frac = if (weekTotal > 0L) {
                            (amount.toFloat() / maxDayAmt.toFloat()).coerceIn(0.14f, 1f)
                        } else {
                            0.22f
                        }
                        val barColor = if (isToday) {
                            colors.surfaceVariant
                        } else {
                            colors.textPrimary
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (amount > 0L && amount == maxDayAmt && !hide) {
                                Text(
                                    text = "${amount / 1000}rb",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(3.dp))
                            } else if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(colors.textPrimary)
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((74f * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(barColor)
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isToday) colors.accent else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayLabel,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isToday) colors.onAccent else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Horizontal Wallet Balance Strip (tap to filter, hold/tap edit balance!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Dompet & Bank", "Wallets & Banks"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = tr("Ketuk kartu untuk ubah saldo", "Tap card to edit"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedAccountId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (allSelected) colors.accent else colors.surface)
                            .border(1.dp, if (allSelected) colors.accent else colors.border, RoundedCornerShape(16.dp))
                            .clickable { selectedAccountId = null }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column {
                            Text(
                                text = tr("Semua", "All"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (allSelected) colors.onAccent else colors.textPrimary
                            )
                            Text(
                                text = if (hide) "••••" else ByteFormatter.formatRupiah(totalBalance),
                                fontSize = 11.sp,
                                color = if (allSelected) colors.onAccent.copy(alpha = 0.8f) else colors.textSecondary
                            )
                        }
                    }
                    for (wallet in state.walletAccounts) {
                        val sel = selectedAccountId == wallet.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (sel) colors.accent else colors.surface)
                                .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(16.dp))
                                .clickable {
                                    if (sel) editingWallet = wallet else selectedAccountId = wallet.id
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = wallet.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) colors.onAccent else colors.textPrimary
                                )
                                Text(
                                    text = if (hide) "••••" else ByteFormatter.formatRupiah(wallet.balance),
                                    fontSize = 11.sp,
                                    color = if (sel) colors.onAccent.copy(alpha = 0.8f) else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. "Transaksi terakhir" Section (exact match to 05-dompet.webp!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Transaksi terakhir", "Recent transactions"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                if (selectedAccountId != null) {
                    Text(
                        text = tr("Ubah saldo ->", "Edit balance ->"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.clickable {
                            editingWallet = state.walletAccounts.firstOrNull { it.id == selectedAccountId }
                        }
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                StateNoticeCard(
                    title = tr("Belum ada transaksi", "No transactions yet"),
                    description = tr("Ketuk + Catat atau aktifkan akses notifikasi agar transaksi BCA, BRI, DANA, GoPay, dan OVO masuk otomatis.", "Tap + Add or enable notification access to auto-track bank & e-wallet transactions.")
                )
            }
        } else {
            items(filteredEntries.take(25), key = { it.id }) { entry ->
                EditorialFinanceRow(entry = entry, hide = hide)
                HorizontalDivider(color = colors.border, thickness = 1.dp)
            }
        }

        // 7. Bottom Phishing Guard Banner (exact match to 05-dompet.webp -> opens 08-penjaga-keamanan!)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSecurity)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.successBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = colors.success, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                Text(
                    text = if (state.securityAlerts.isEmpty()) {
                        tr("Penjaga Phishing aktif menjaga notifikasi", "Phishing Guard is protecting your alerts")
                    } else {
                        tr("${state.securityAlerts.size} notifikasi mencurigakan diblokir", "${state.securityAlerts.size} suspicious alerts blocked")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(">", color = colors.textSecondary, fontWeight = FontWeight.Bold)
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
            wallets = state.walletAccounts,
            onDismiss = { showTransferDialog = false },
            onTransfer = { fromId, toId, amt ->
                onTransferWallets(fromId, toId, amt)
                showTransferDialog = false
            }
        )
    }

    editingWallet?.let { w ->
        EditWalletBalanceDialog(
            wallet = w,
            onDismiss = { editingWallet = null },
            onSave = { amt ->
                onUpdateWalletBalance(w.id, amt)
                editingWallet = null
            }
        )
    }
}

@Composable
private fun SourceMiniBadge(letter: String, bg: Color) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable
private fun EditorialFinanceRow(entry: FinanceEntry, hide: Boolean) {
    val colors = LocalPocketColors.current
    val isIn = entry.direction == "IN" || entry.direction == "TRANSFER_IN"
    val isTransfer = entry.direction.startsWith("TRANSFER")
    val sign = if (isIn) "+" else "-"
    val shortTime = entry.timestamp.takeLast(8).take(5)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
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
                text = when {
                    isTransfer -> "<>"
                    isIn -> "IN"
                    else -> entry.sourceApp.take(2).uppercase()
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.merchant.ifBlank { entry.category },
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.sourceApp} · $shortTime",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
        if (isIn && !isTransfer) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.successBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(tr("• Masuk", "• In"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.success)
            }
        }
        Text(
            text = if (hide) "${sign}Rp ••••" else "$sign${ByteFormatter.formatRupiah(entry.amount)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isIn) colors.success else colors.textPrimary
        )
    }
}

@Composable
private fun TransferWalletDialog(
    wallets: List<WalletAccount>,
    onDismiss: () -> Unit,
    onTransfer: (fromId: String, toId: String, amount: Long) -> Unit
) {
    val colors = LocalPocketColors.current
    var fromId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: "BCA") }
    var toId by remember { mutableStateOf(wallets.getOrNull(6)?.id ?: "DANA") }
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
                Text(tr("Transfer Antar Dompet", "Transfer Between Wallets"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text(tr("Dari akun", "From account"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (w in wallets) {
                        if (fromId == w.id) PrimaryActionButton(text = w.name, onClick = {})
                        else SecondaryActionButton(text = w.name, onClick = { fromId = w.id })
                    }
                }
                Text(tr("Ke akun", "To account"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (w in wallets) {
                        if (toId == w.id) PrimaryActionButton(text = w.name, onClick = {})
                        else SecondaryActionButton(text = w.name, onClick = { toId = w.id })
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = "Transfer",
                        enabled = (amountText.toLongOrNull() ?: 0L) > 0L && fromId != toId,
                        onClick = { onTransfer(fromId, toId, amountText.toLongOrNull() ?: 0L) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditWalletBalanceDialog(
    wallet: WalletAccount,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val colors = LocalPocketColors.current
    var balanceText by remember(wallet) { mutableStateOf(if (wallet.balance > 0L) wallet.balance.toString() else "") }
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
                Text(tr("Atur Saldo ${wallet.name}", "Set ${wallet.name} Balance"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Saldo saat ini (Rp)", "Current balance (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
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
    var direction by remember { mutableStateOf("OUT") }
    var amountText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Makan") }
    var accountId by remember { mutableStateOf("TUNAI") }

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
                Text(tr("Catat Transaksi", "Log Transaction"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (direction == "OUT") {
                        PrimaryActionButton(text = tr("Keluar", "Expense"), onClick = {}, modifier = Modifier.weight(1f))
                        SecondaryActionButton(text = tr("Masuk", "Income"), onClick = { direction = "IN" }, modifier = Modifier.weight(1f))
                    } else {
                        SecondaryActionButton(text = tr("Keluar", "Expense"), onClick = { direction = "OUT" }, modifier = Modifier.weight(1f))
                        PrimaryActionButton(text = tr("Masuk", "Income"), onClick = {}, modifier = Modifier.weight(1f))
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
                    label = { Text(tr("Keterangan / Merchant", "Merchant / Note")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (spec in WalletCatalog.ALL) {
                        if (accountId == spec.id) PrimaryActionButton(text = spec.name, onClick = {})
                        else SecondaryActionButton(text = spec.name, onClick = { accountId = spec.id })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        enabled = (amountText.toLongOrNull() ?: 0L) > 0L,
                        onClick = {
                            onSubmit(amountText.toLongOrNull() ?: 0L, direction, merchant.ifBlank { category }, category, accountId)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
