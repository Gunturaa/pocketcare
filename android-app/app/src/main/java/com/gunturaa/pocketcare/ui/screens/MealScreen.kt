package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.MealSuggestion
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.BulkingProfile
import com.gunturaa.pocketcare.data.WeightLogEntry
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.InstrumentBar
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.theme.LocalAppLang
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun MealScreen(
    state: PocketUiState,
    onBack: () -> Unit,
    onSaveProfile: (BulkingProfile) -> Unit,
    onLogWeight: (Float) -> Unit,
    onShuffleMenu: () -> Unit,
    onLogMeal: (slotId: String, foodName: String, calories: Int, proteinG: Int, costRp: Long, alsoLogFinance: Boolean) -> Unit,
    onDeleteMeal: (String) -> Unit
) {
    val colors = LocalPocketColors.current
    val lang = LocalAppLang.current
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
    var showWeightDialog by remember { mutableStateOf(false) }
    var showCustomMealDialog by remember { mutableStateOf(false) }
    var confirmingMeal by remember { mutableStateOf<MealSuggestion?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Subpage Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(tr("< Beranda", "< Home"), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = tr("Atur Makan", "Bulking Plan"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                TextButton(onClick = { showProfileDialog = true }) {
                    Text(tr("Target BB", "Target"), color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Gradient Bulking Progress Hero Card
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
                            text = "BB ${formatKg(profile.currentWeightKg)} -> ${formatKg(profile.targetWeightKg)} kg",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFEDE9FE)
                        )
                        StatusTag(
                            label = if (eatenCal >= targetCal) tr("Target Tercapai", "Goal Reached") else "Surplus +400",
                            kind = if (eatenCal >= targetCal) StampKind.SUCCESS else StampKind.NEUTRAL
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    MonoValueText(
                        text = "$eatenCal / $targetCal kkal",
                        fontSizeSp = 24,
                        color = Color.White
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Protein: ${eatenPro}g / ${targetPro}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEDE9FE)
                        )
                        Text(
                            text = "${tr("Biaya", "Spent")}: ${ByteFormatter.formatRupiah(eatenCost)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEDE9FE)
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrimaryActionButton(
                            text = tr("+ Makan", "+ Meal"),
                            onInverted = true,
                            onClick = { showCustomMealDialog = true },
                            modifier = Modifier.weight(1.05f)
                        )
                        SecondaryActionButton(
                            text = tr("+ Timbang", "+ Weight"),
                            onInverted = true,
                            onClick = { showWeightDialog = true },
                            modifier = Modifier.weight(1.05f)
                        )
                        SecondaryActionButton(
                            text = tr("Acak", "Shuffle"),
                            onInverted = true,
                            onClick = onShuffleMenu,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                }
            }
        }

        // Weekly Weight Progression Chart Card
        item {
            WeightProgressCard(
                logs = state.weightLogs,
                currentKg = profile.currentWeightKg,
                targetKg = profile.targetWeightKg,
                onLogWeightClick = { showWeightDialog = true }
            )
        }

        // Realistic Jogja Daily Budget Selector (Rp35rb Masak / Rp50rb Warteg / Rp70rb Max)
        item {
            SectionHeader(
                title = tr("Budget Harian (Patokan Jogja)", "Daily Budget (Jogja Rates)"),
                subtitle = tr("Harga real warmindo/warteg atau masak stok kos", "Realistic local canteen or self-cook rates")
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (budget in BulkingPlanner.BUDGET_TIERS) {
                    val label = when (budget) {
                        35_000 -> tr("35rb Masak", "35k Cook")
                        50_000 -> tr("50rb Warteg", "50k Local")
                        else -> "70rb Max"
                    }
                    if (profile.dailyBudgetRp == budget) {
                        PrimaryActionButton(text = label, onClick = {}, modifier = Modifier.weight(1f))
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

        // Auto-log finance toggle
        item {
            PocketCard(radius = 18.dp, padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Sekalian catat ke Keuangan", "Also log cost to Finance"),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = tr("Harga bisa disesuaikan saat klik Sudah Makan", "You can edit the exact price when logging"),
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
            SectionHeader(title = tr("Jadwal Makan 5x Sehari", "5x Daily Meal Plan"))
        }

        items(plan, key = { it.slot.id }) { item ->
            val isDone = completedSlots.contains(item.slot.id)
            val slotLabel = if (lang == AppLanguage.EN) item.slot.labelEn else item.slot.label
            PocketCard(radius = 20.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$slotLabel · ${item.slot.suggestedTime}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    if (isDone) {
                        StatusTag(label = tr("Sudah", "Done"), kind = StampKind.SUCCESS)
                    } else {
                        Text(
                            text = "~${ByteFormatter.formatRupiah(item.estCostRp.toLong())}",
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
                            text = tr("Sudah Makan", "Log Meal"),
                            onClick = { confirmingMeal = item }
                        )
                    }
                }
            }
        }

        // Logged today
        if (state.todayMeals.isNotEmpty()) {
            item {
                SectionHeader(title = tr("Tercatat Hari Ini", "Logged Today"))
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
                                text = "${meal.calories} kkal · ${meal.proteinG}g protein" +
                                    if (meal.costRp > 0L) " · ${ByteFormatter.formatRupiah(meal.costRp)}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        TextButton(onClick = { onDeleteMeal(meal.id) }) {
                            Text(tr("Hapus", "Remove"), color = colors.danger)
                        }
                    }
                }
            }
        }
    }

    val mealToConfirm = confirmingMeal
    if (mealToConfirm != null) {
        ConfirmMealPriceDialog(
            suggestion = mealToConfirm,
            defaultLogFinance = autoLogFinance,
            onDismiss = { confirmingMeal = null },
            onConfirm = { realCost, logFin ->
                onLogMeal(
                    mealToConfirm.slot.id,
                    mealToConfirm.title,
                    mealToConfirm.calories,
                    mealToConfirm.proteinG,
                    realCost,
                    logFin
                )
                confirmingMeal = null
            }
        )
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

    if (showWeightDialog) {
        LogWeightDialog(
            currentKg = profile.currentWeightKg,
            onDismiss = { showWeightDialog = false },
            onSave = { kg ->
                onLogWeight(kg)
                showWeightDialog = false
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

@Composable
private fun WeightProgressCard(
    logs: List<WeightLogEntry>,
    currentKg: Float,
    targetKg: Float,
    onLogWeightClick: () -> Unit
) {
    val colors = LocalPocketColors.current
    PocketCard(radius = 22.dp, padding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = tr("Grafik Berat Badan", "Weight Trend"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                val diff = (targetKg - currentKg).coerceAtLeast(0f)
                Text(
                    text = tr(
                        "Sekarang ${formatKg(currentKg)} kg · Kurang ${formatKg(diff)} kg lagi",
                        "Now ${formatKg(currentKg)} kg · ${formatKg(diff)} kg to goal"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            TextButton(onClick = onLogWeightClick) {
                Text(tr("+ Timbang", "+ Log"), color = colors.accent, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(10.dp))
        val points = if (logs.size >= 2) logs.map { it.weightKg } else listOf(currentKg, currentKg)
        val minW = (points.minOrNull() ?: currentKg) - 1.5f
        val maxW = maxOf(points.maxOrNull() ?: currentKg, targetKg) + 1.0f
        val span = (maxW - minW).coerceAtLeast(1f)
        val accentColor = colors.accent
        val guideColor = colors.border

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            val w = size.width
            val h = size.height
            val targetY = h - ((targetKg - minW) / span) * h
            drawLine(
                color = guideColor,
                start = Offset(0f, targetY),
                end = Offset(w, targetY),
                strokeWidth = 2f
            )
            val path = Path()
            val stepX = if (points.size > 1) w / (points.size - 1) else w
            points.forEachIndexed { idx, kg ->
                val x = idx * stepX
                val y = h - ((kg - minW) / span) * h
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = accentColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            points.forEachIndexed { idx, kg ->
                val x = idx * stepX
                val y = h - ((kg - minW) / span) * h
                drawCircle(color = accentColor, radius = 8f, center = Offset(x, y))
            }
        }
    }
}

private fun formatKg(v: Float): String {
    return if (v % 1f == 0f) v.toInt().toString() else "%.1f".format(v)
}

@Composable
private fun ConfirmMealPriceDialog(
    suggestion: MealSuggestion,
    defaultLogFinance: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (costRp: Long, logFinance: Boolean) -> Unit
) {
    val colors = LocalPocketColors.current
    var costText by remember(suggestion) { mutableStateOf(suggestion.estCostRp.toString()) }
    var logFin by remember { mutableStateOf(defaultLogFinance) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(suggestion.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    "${suggestion.calories} kkal · ${suggestion.proteinG}g protein",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Harga real yang dibayar (Rp)", "Actual cost paid (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Catat ke Keuangan", "Log to Finance"), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = logFin, onCheckedChange = { logFin = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        onClick = { onConfirm(costText.toLongOrNull() ?: 0L, logFin) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun LogWeightDialog(
    currentKg: Float,
    onDismiss: () -> Unit,
    onSave: (Float) -> Unit
) {
    val colors = LocalPocketColors.current
    var kgText by remember(currentKg) { mutableStateOf(formatKg(currentKg)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Catat Timbangan Hari Ini", "Log Today's Weight"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                OutlinedTextField(
                    value = kgText,
                    onValueChange = { kgText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(tr("Berat badan (kg)", "Weight (kg)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        enabled = (kgText.toFloatOrNull() ?: 0f) >= 25f,
                        onClick = { kgText.toFloatOrNull()?.let(onSave) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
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
                Text(tr("Target Berat Badan", "Weight Goal"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text(
                    text = tr(
                        "Kalori harian (surplus +400 kkal) dan target protein otomatis dihitung dari data ini.",
                        "Daily calories (+400 surplus) and protein target are calculated automatically."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(tr("Berat sekarang (kg)", "Current weight (kg)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(tr("Target berat (kg)", "Target weight (kg)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Tinggi badan (cm)", "Height (cm)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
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
    var calories by remember { mutableStateOf("550") }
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
                    Text(tr("Catat Makan", "Log Meal"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                    TextButton(onClick = onDismiss) {
                        Text(tr("Tutup", "Close"), color = colors.textSecondary)
                    }
                }

                Text(tr("Pilih cepat menu Jogja", "Quick meal presets"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                    label = { Text(tr("Nama makanan", "Meal name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter { ch -> ch.isDigit() } },
                        label = { Text(tr("Kalori (kkal)", "Calories")) },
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
                    label = { Text(tr("Harga Rp (opsional)", "Cost Rp (optional)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("Catat biaya ke Keuangan", "Log cost to Finance"), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(checked = logFinance, onCheckedChange = { logFinance = it })
                }

                PrimaryActionButton(
                    text = tr("Simpan Makan", "Save Meal"),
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
