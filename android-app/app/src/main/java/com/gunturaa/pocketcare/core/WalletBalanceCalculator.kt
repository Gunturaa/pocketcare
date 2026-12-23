package com.gunturaa.pocketcare.core

import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.PocketCarePrefs
import com.gunturaa.pocketcare.data.WalletAccount
import com.gunturaa.pocketcare.data.WalletCatalog

/**
 * Shared calculator so UI ViewModel and background CloudSyncWorker
 * always compute identical wallet balances.
 */
object WalletBalanceCalculator {

    fun compute(prefs: PocketCarePrefs, entries: List<FinanceEntry>): List<WalletAccount> {
        return WalletCatalog.ALL.map { spec ->
            val base = prefs.getWalletBaseBalance(spec.id)
            val updatedAt = prefs.getWalletUpdatedAt(spec.id)
            val configured = prefs.isWalletConfigured(spec.id)
            val matching = entries.filter { WalletCatalog.matchAccountId(it.sourceApp) == spec.id }
            val delta = matching
                .filter { updatedAt.isBlank() || it.timestamp > updatedAt }
                .sumOf {
                    when (it.direction) {
                        "IN", "TRANSFER_IN" -> it.amount
                        else -> -it.amount
                    }
                }
            WalletAccount(
                id = spec.id,
                name = spec.name,
                kind = spec.kind,
                balance = (base + delta).coerceAtLeast(0L),
                isConfigured = configured,
                txCount = matching.size
            )
        }
    }
}
