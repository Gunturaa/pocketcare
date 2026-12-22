package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.MealSlot
import com.gunturaa.pocketcare.data.BulkingProfile
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.InstrumentBar
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun MealScreen(
    state: PocketUiState,
    onBack: () -> Unit,
    onSaveProfile: (BulkingProfile) -> Unit,
    onShuffleMenu: () -> Unit,
    onLogMeal: (slotId: String, foodName: String, calories: Int, proteinG: Int, costRp: Long, alsoLogFinance: Boolean) -> Unit,
    onDeleteMeal: (String) -> Unit
) {
    val colors = LocalPocketColors.current
    val profile = state.bulkingProfile
    val targetCal = BulkingPlanner.computeTargetCalories(profile)
    val targetPro = BulkingPlanner.computeTargetProteinG(profile)
    val eatenCal = state.todayMeals.sumOf { it.calories }
    val eatenPro = state.todayMeals.sumOf { it.proteinG }
    val eatenCost = state.todayMeals.sumOf { it.costRp }

    val plan = remember(profile.dailyBudgetRp, profile.menuVariant) {
        BulkingPlanner.getDailyPlan(profile.dailyBudgetRp, profile.menuVariant)
    }
    val completedSlots = remember(state.todayMeals) {
        state.todayMeals.map { it.slotId }.toSet()
    }

    var autoLogFinance by remember { mutableStateOf(true) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showCustomMealDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Clean Subpage Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("< Beranda", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Atur Makan",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                TextButton(onClick = { showProfileDialog = true }) {
                    Text("Target BB", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bulking Progress Hero Card (Inverted Monochrome)
        item {
            PocketCard(radius = 24.dp, padding = 20.dp, inverted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BB ${formatKg(profile.currentWeightKg)} -> ${formatKg(profile.targetWeightKg)} kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onInvertedSecondary
                    )
                    StatusTag(
                        label = if (eatenCal >= targetCal) "Target Tercapai" else "Surplus +400",
                        kind = if (eatenCal >= targetCal) StampKind.SUCCESS else StampKind.NEUTRAL
                    )
                }

                Spacer(Modifier.height(10.dp))
                MonoValueText(
                    text = "$eatenCal / $targetCal kkal",
                    fontSizeSp = 24,
                    color = colors.onInvertedPrimary
                )
                Spacer(Modifier.height(8.dp))
                InstrumentBar(
                    fraction = eatenCal.toFloat() / targetCal.coerceAtLeast(1).toFloat(),
                    barHeight = 8.dp,
                    onInverted = true
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Protein: ${eatenPro}g / ${targetPro}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onInvertedSecondary
                    )
                    Text(
                        text = "Biaya: ${ByteFormatter.formatRupiah(eatenCost)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onInvertedSecondary
                    )
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryActionButton(
                        text = "+ Catat Makan",
                        onInverted = true,
                        onClick = { showCustomMealDialog = true },
                        modifier = Modifier.weight(1.2f)
                    )
                    SecondaryActionButton(
                        text = "Acak Menu",
                        onInverted = true,
                        onClick = onShuffleMenu,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }

        // Daily Budget Selector (Rp20rb / Rp30rb / Rp40rb)
        item {
            SectionHeader(title = "Budget Harian")
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (budget in BulkingPlanner.BUDGET_TIERS) {
                    val label = "Rp${budget / 1000}rb"
                    if (profile.dailyBudgetRp == budget) {
                        PrimaryActionButton(
                            text = label,
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryActionButton(
                            text = label,
                            onClick = { onSaveProfile(profile.copy(dailyBudgetRp = budget)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Toggle auto-log to Keuangan
        item {
            PocketCard(radius = 18.dp, padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sekalian catat ke Keuangan",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Otomatis masuk pengeluaran saat centang makan",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(checked = autoLogFinance, onCheckedChange = { autoLogFinance = it })
                }
            }
        }

        // 5x Daily Meal Schedule Checklist
        item {
            SectionHeader(title = "Jadwal Makan 5x Sehari")
        }

        items(plan, key = { it.slot.id }) { item ->
            val isDone = completedSlots.contains(item.slot.id)
            PocketCard(radius = 20.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.slot.label} · ${item.slot.suggestedTime}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    if (isDone) {
                        StatusTag(label = "Sudah", kind = StampKind.SUCCESS)
                    } else {
                        Text(
                            text = ByteFormatter.formatRupiah(item.estCostRp.toLong()),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.calories} kkal · ${item.proteinG}g protein",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    if (!isDone) {
                        PrimaryActionButton(
                            text = "Sudah Makan",
                            onClick = {
                                onLogMeal(
                                    item.slot.id,
                                    item.title,
                                    item.calories,
                                    item.proteinG,
                                    item.estCostRp.toLong(),
                                    autoLogFinance
                                )
                            }
                        )
                    }
                }
            }
        }

        // Today's logged meals
        if (state.todayMeals.isNotEmpty()) {
            item {
                SectionHeader(title = "Tercatat Hari Ini")
            }
            items(state.todayMeals, key = { it.id }) { meal ->
                PocketCard(radius = 18.dp, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meal.foodName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${meal.calories} kkal · ${meal.proteinG}g protein",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        TextButton(onClick = { onDeleteMeal(meal.id) }) {
                            Text("Hapus", color = colors.danger)
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        EditBulkingProfileDialog(
            profile = profile,
            onDismiss = { showProfileDialog = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showProfileDialog = false
            }
        )
    }

    if (showCustomMealDialog) {
        AddCustomMealDialog(
            defaultLogFinance = autoLogFinance,
            onDismiss = { showCustomMealDialog = false },
            onSubmit = { name, cal, pro, cost, logFin ->
                onLogMeal("CUSTOM", name, cal, pro, cost, logFin)
                showCustomMealDialog = false
            }
        )
    }
}

private fun formatKg(v: Float): String {
    return if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
}

@Composable
private fun EditBulkingProfileDialog(
    profile: BulkingProfile,
    onDismiss: () -> Unit,
    onSave: (BulkingProfile) -> Unit
) {
    val colors = LocalPocketColors.current
    var weightText by remember(profile) { mutableStateOf(formatKg(profile.currentWeightKg)) }
    var targetText by remember(profile) { mutableStateOf(formatKg(profile.targetWeightKg)) }
    var heightText by remember(profile) { mutableStateOf(profile.heightCm.toString()) }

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
                Text("Target Berat Badan", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text(
                    text = "Kalori harian (surplus +400 kkal) dan target protein otomatis dihitung dari data ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Berat sekarang (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Target berat (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Tinggi badan (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryActionButton(text = "Batal", onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = "Simpan",
                        onClick = {
                            onSave(
                                profile.copy(
                                    currentWeightKg = weightText.toFloatOrNull() ?: profile.currentWeightKg,
                                    targetWeightKg = targetText.toFloatOrNull() ?: profile.targetWeightKg,
                                    heightCm = heightText.toIntOrNull() ?: profile.heightCm
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddCustomMealDialog(
    defaultLogFinance: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, calories: Int, proteinG: Int, costRp: Long, logFinance: Boolean) -> Unit
) {
    val colors = LocalPocketColors.current
    var name by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("500") }
    var protein by remember { mutableStateOf("20") }
    var cost by remember { mutableStateOf("") }
    var logFinance by remember { mutableStateOf(defaultLogFinance) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Catat Makan", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = colors.textSecondary)
                    }
                }

                Text("Pilih cepat menu hemat", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                for (preset in BulkingPlanner.QUICK_FOODS) {
                    PocketCard(
                        radius = 14.dp,
                        padding = 12.dp,
                        modifier = Modifier.clickable {
                            name = preset.name
                            calories = preset.calories.toString()
                            protein = preset.proteinG.toString()
                            cost = preset.estCostRp.toString()
                        }
                    ) {
                        Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text(
                            "${preset.calories} kkal · ${preset.proteinG}g protein · ${ByteFormatter.formatRupiah(preset.estCostRp.toLong())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                HorizontalDivider(color = colors.border)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama makanan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Kalori (kkal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Harga Rp (opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Catat biaya ke Keuangan", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = logFinance, onCheckedChange = { logFinance = it })
                }

                PrimaryActionButton(
                    text = "Simpan Makan",
                    enabled = name.isNotBlank() && (calories.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        onSubmit(
                            name.trim(),
                            calories.toIntOrNull() ?: 400,
                            protein.toIntOrNull() ?: 15,
                            cost.toLongOrNull() ?: 0L,
                            logFinance
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
