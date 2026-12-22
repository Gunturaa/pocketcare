package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.MealSuggestion
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.BulkingProfile
import com.gunturaa.pocketcare.data.WeightLogEntry
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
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
    val nextMeal = remember(plan, completedSlots) {
        plan.firstOrNull { !completedSlots.contains(it.slot.id) } ?: plan.last()
    }

    var autoLogFinance by remember { mutableStateOf(true) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showCustomMealDialog by remember { mutableStateOf(false) }
    var confirmingMeal by remember { mutableStateOf<MealSuggestion?>(null) }

    val budgetRp = profile.dailyBudgetRp.toLong().coerceAtLeast(1L)
    val budgetFrac = (eatenCost.toFloat() / budgetRp.toFloat()).coerceIn(0f, 1f)
    val remainingBudget = (budgetRp - eatenCost).coerceAtLeast(0L)
    val remainingSlots = (plan.size - completedSlots.size).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Subpage Header (< Back | Atur Makan | Target BB)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("<", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = tr("Atur Makan", "Meal Planner"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                        .clickable { showProfileDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(tr("Target BB", "Target"), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                }
            }
        }

        // 2. Editorial Headline ("Jangan lupa makan, bos." exact match to 07-atur-makan.webp!)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                EditorialEyebrow(text = tr("PENGINGAT MAKAN", "MEAL REMINDER"), withLeadingDash = true)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr("Jangan lupa\nmakan, bos.", "Don't forget\nto eat, boss."),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
            }
        }

        // 3. Signature Pita Holding Rice Bowl + Next Meal Obsidian Hero Card (exact match to 07-atur-makan.webp!)
        item {
            val nextSlotLabel = if (lang == AppLanguage.EN) nextMeal.slot.labelEn else nextMeal.slot.label
            val nextDone = completedSlots.contains(nextMeal.slot.id)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PitaBowlMascot(modifier = Modifier.size(104.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (colors.isDark) colors.surface else Color(0xFF0E0E10))
                        .border(1.dp, if (colors.isDark) colors.border else Color.Transparent, RoundedCornerShape(26.dp))
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = nextSlotLabel.uppercase(),
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFA09FA6)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (nextDone) tr("Selesai", "Done") else tr("Berikutnya", "Next"),
                                    fontSize = 10.sp,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = nextMeal.slot.suggestedTime.replace(":", "."),
                            fontSize = 40.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-1.4).sp,
                            color = Color.White
                        )
                        Text(
                            text = "${nextMeal.title} · ${ByteFormatter.formatRupiah(nextMeal.estCostRp.toLong())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC4C3CA),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White)
                                .clickable { confirmingMeal = nextMeal },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (nextDone) tr("✓ Tambah Porsi", "+ Log Another") else tr("✓ Sudah makan", "✓ Eaten"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0E0E10)
                            )
                        }
                    }
                }
            }
        }

        // 4. Jogja Budget Tier Pills (Rp35rb Masak | Rp50rb Warteg | Rp70rb Max) + Shuffle + Timbang
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (tier in BulkingPlanner.BUDGET_TIERS) {
                        val active = profile.dailyBudgetRp == tier
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .background(if (active) colors.accent else colors.surface)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(19.dp))
                                .clickable { onSaveProfile(profile.copy(dailyBudgetRp = tier)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = BulkingPlanner.tierLabel(tier),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) colors.onAccent else colors.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryActionButton(text = tr("Acak Menu", "Shuffle"), onClick = onShuffleMenu, modifier = Modifier.weight(1f))
                    SecondaryActionButton(text = tr("+ Catat Bebas", "+ Custom"), onClick = { showCustomMealDialog = true }, modifier = Modifier.weight(1f))
                    PrimaryActionButton(text = tr("+ Timbang", "+ Weigh"), onClick = { showWeightDialog = true }, modifier = Modifier.weight(1f))
                }
            }
        }

        // 5. "JADWAL HARI INI" Timeline (exact match to 07-atur-makan.webp!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorialEyebrow(text = tr("JADWAL HARI INI", "TODAY'S SCHEDULE"))
                Text(
                    text = "$eatenCal / $targetCal kcal · ${eatenPro}g/${targetPro}g P",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
            }
        }

        items(plan, key = { it.slot.id }) { meal ->
            val done = completedSlots.contains(meal.slot.id)
            val isNext = meal.slot.id == nextMeal.slot.id && !done
            val slotTitle = if (lang == AppLanguage.EN) meal.slot.labelEn else meal.slot.label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isNext) colors.surfaceVariant else colors.surface)
                    .border(1.dp, if (isNext) colors.accent.copy(alpha = 0.35f) else colors.border, RoundedCornerShape(18.dp))
                    .clickable { confirmingMeal = meal }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = meal.slot.suggestedTime.replace(":", "."),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.width(42.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slotTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${meal.title} · ${meal.calories} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isNext) colors.accent else colors.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = ByteFormatter.formatRupiah(meal.estCostRp.toLong()),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isNext) colors.onAccent else colors.textPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (done) colors.accent else Color.Transparent)
                        .border(1.5.dp, if (done) colors.accent else colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Text("✓", color = colors.onAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    } else if (isNext) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
                    }
                }
            }
        }

        // 6. Bottom Daily Budget Card (exact match to 07-atur-makan.webp!)
        item {
            PocketCard(radius = 22.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Budget makan hari ini", "Today's meal budget"), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = ByteFormatter.formatRupiah(budgetRp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = tr("/ terpakai ${ByteFormatter.formatRupiah(eatenCost)}", "/ spent ${ByteFormatter.formatRupiah(eatenCost)}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Text(
                        text = "${(budgetFrac * 100).toInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(budgetFrac)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(colors.accent)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        "Sisa ${ByteFormatter.formatRupiah(remainingBudget)} untuk $remainingSlots waktu makan · BB ${profile.currentWeightKg} -> ${profile.targetWeightKg} kg",
                        "${ByteFormatter.formatRupiah(remainingBudget)} left for $remainingSlots meals · ${profile.currentWeightKg} -> ${profile.targetWeightKg} kg"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }

        // 7. Weekly Weight Progress Chart (preserved from v3.0!)
        if (state.weightLogs.isNotEmpty()) {
            item {
                WeightProgressCard(
                    logs = state.weightLogs,
                    targetKg = profile.targetWeightKg
                )
            }
        }

        // Logged Meals Today (with delete button)
        if (state.todayMeals.isNotEmpty()) {
            item {
                EditorialEyebrow(text = tr("SUDAH DIMAKAN HARI INI", "LOGGED TODAY"))
            }
            items(state.todayMeals, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.foodName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(
                            "${item.calories} kcal · ${item.proteinG}g P · ${ByteFormatter.formatRupiah(item.costRp)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    TextButton(onClick = { onDeleteMeal(item.id) }) {
                        Text(tr("Hapus", "Remove"), color = colors.danger)
                    }
                }
            }
        }
    }

    confirmingMeal?.let { meal ->
        ConfirmMealPriceDialog(
            meal = meal,
            autoLogFinance = autoLogFinance,
            onToggleAutoFinance = { autoLogFinance = it },
            onDismiss = { confirmingMeal = null },
            onConfirm = { realCost ->
                onLogMeal(meal.slot.id, meal.title, meal.calories, meal.proteinG, realCost, autoLogFinance)
                confirmingMeal = null
            }
        )
    }

    if (showProfileDialog) {
        BulkingProfileDialog(
            profile = profile,
            onDismiss = { showProfileDialog = false },
            onSave = {
                onSaveProfile(it)
                showProfileDialog = false
            }
        )
    }

    if (showWeightDialog) {
        LogWeightDialog(
            currentWeightKg = profile.currentWeightKg,
            onDismiss = { showWeightDialog = false },
            onSave = {
                onLogWeight(it)
                showWeightDialog = false
            }
        )
    }

    if (showCustomMealDialog) {
        CustomMealDialog(
            autoLogFinance = autoLogFinance,
            onDismiss = { showCustomMealDialog = false },
            onSave = { name, cal, pro, cost ->
                onLogMeal("CUSTOM", name, cal, pro, cost, autoLogFinance)
                showCustomMealDialog = false
            }
        )
    }
}

@Composable
private fun PitaBowlMascot(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.48f
        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(cx - w * 0.28f, h * 0.86f),
            size = Size(w * 0.56f, h * 0.09f)
        )
        // Glossy 3D obsidian droplet body
        val droplet = Path().apply {
            moveTo(cx + w * 0.04f, h * 0.08f)
            cubicTo(cx + w * 0.14f, h * 0.24f, cx + w * 0.34f, h * 0.42f, cx + w * 0.32f, h * 0.64f)
            cubicTo(cx + w * 0.30f, h * 0.81f, cx + w * 0.16f, h * 0.86f, cx, h * 0.86f)
            cubicTo(cx - w * 0.18f, h * 0.86f, cx - w * 0.34f, h * 0.78f, cx - w * 0.35f, h * 0.60f)
            cubicTo(cx - w * 0.36f, h * 0.40f, cx - w * 0.14f, h * 0.20f, cx + w * 0.04f, h * 0.08f)
            close()
        }
        drawPath(
            droplet,
            brush = Brush.radialGradient(
                listOf(Color(0xFF3E3E48), Color(0xFF141418), Color(0xFF050507)),
                center = Offset(cx - w * 0.12f, h * 0.36f),
                radius = w * 0.52f
            )
        )
        // Happy curved ^ ^ eyes
        val eyeStroke = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        for (ex in listOf(cx - w * 0.11f, cx + w * 0.10f)) {
            val arc = Path().apply {
                moveTo(ex - w * 0.055f, h * 0.47f)
                quadraticTo(ex, h * 0.39f, ex + w * 0.055f, h * 0.47f)
            }
            drawPath(arc, color = Color.White, style = eyeStroke)
        }
        // Cute smile
        val smile = Path().apply {
            moveTo(cx - w * 0.045f, h * 0.53f)
            quadraticTo(cx, h * 0.57f, cx + w * 0.045f, h * 0.53f)
        }
        drawPath(smile, color = Color.White, style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))

        // Chopsticks sticking out right
        drawLine(Color(0xFF1A1A1E), Offset(cx + w * 0.18f, h * 0.67f), Offset(cx + w * 0.44f, h * 0.50f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
        drawLine(Color(0xFF1A1A1E), Offset(cx + w * 0.20f, h * 0.70f), Offset(cx + w * 0.46f, h * 0.57f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)

        // Steaming white rice mound
        drawOval(
            color = Color(0xFFFDFCF9),
            topLeft = Offset(cx - w * 0.14f, h * 0.58f),
            size = Size(w * 0.42f, h * 0.19f)
        )
        // Ceramic bowl
        val bowl = Path().apply {
            moveTo(cx - w * 0.16f, h * 0.68f)
            lineTo(cx + w * 0.30f, h * 0.68f)
            cubicTo(cx + w * 0.27f, h * 0.85f, cx - w * 0.13f, h * 0.85f, cx - w * 0.16f, h * 0.68f)
            close()
        }
        drawPath(bowl, color = Color(0xFFE8E4DC))
        drawPath(bowl, color = Color(0xFF1A1A1E), style = Stroke(width = w * 0.025f, join = StrokeJoin.Round))
    }
}

@Composable
private fun WeightProgressCard(logs: List<WeightLogEntry>, targetKg: Float) {
    val colors = LocalPocketColors.current
    val ordered = remember(logs) { logs.takeLast(10) }
    val latest = ordered.last().weightKg
    val first = ordered.first().weightKg
    val delta = latest - first

    PocketCard(radius = 22.dp, padding = 16.dp) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("Progres Berat Badan", "Weight Progress"), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(
                text = "${if (delta >= 0f) "+" else ""}${"%.1f".format(delta)} kg",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (delta >= 0f) colors.success else colors.warning
            )
        }
        Spacer(Modifier.height(12.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
            val minW = (ordered.minOf { it.weightKg } - 1f)
            val maxW = (maxOf(ordered.maxOf { it.weightKg }, targetKg) + 1f)
            val span = (maxW - minW).coerceAtLeast(1f)
            val stepX = if (ordered.size > 1) size.width / (ordered.size - 1) else size.width / 2f
            val path = Path()
            ordered.forEachIndexed { idx, entry ->
                val x = if (ordered.size == 1) size.width / 2f else idx * stepX
                val y = size.height - ((entry.weightKg - minW) / span) * size.height
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = colors.textPrimary, style = Stroke(width = 4f, cap = StrokeCap.Round))
            ordered.forEachIndexed { idx, entry ->
                val x = if (ordered.size == 1) size.width / 2f else idx * stepX
                val y = size.height - ((entry.weightKg - minW) / span) * size.height
                drawCircle(color = colors.textPrimary, radius = 6f, center = Offset(x, y))
            }
        }
    }
}

@Composable
private fun ConfirmMealPriceDialog(
    meal: MealSuggestion,
    autoLogFinance: Boolean,
    onToggleAutoFinance: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val colors = LocalPocketColors.current
    var costText by remember(meal) { mutableStateOf(meal.estCostRp.toString()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Catat Makan", "Log Meal"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                Text("${meal.title} (${meal.calories} kcal · ${meal.proteinG}g P)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(tr("Harga asli dibayar (Rp)", "Actual price paid (Rp)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Catat juga ke Dompet", "Also log to Wallet"), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Switch(checked = autoLogFinance, onCheckedChange = onToggleAutoFinance)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        onClick = { onConfirm(costText.toLongOrNull() ?: meal.estCostRp.toLong()) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BulkingProfileDialog(profile: BulkingProfile, onDismiss: () -> Unit, onSave: (BulkingProfile) -> Unit) {
    val colors = LocalPocketColors.current
    var curKg by remember { mutableStateOf(profile.currentWeightKg.toString()) }
    var tgtKg by remember { mutableStateOf(profile.targetWeightKg.toString()) }
    var heightCm by remember { mutableStateOf(profile.heightCm.toString()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Target Bulking", "Bulking Target"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                OutlinedTextField(value = curKg, onValueChange = { curKg = it }, label = { Text(tr("Berat sekarang (kg)", "Current weight (kg)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tgtKg, onValueChange = { tgtKg = it }, label = { Text(tr("Target berat (kg)", "Target weight (kg)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = heightCm, onValueChange = { heightCm = it.filter { c -> c.isDigit() } }, label = { Text(tr("Tinggi badan (cm)", "Height (cm)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        onClick = {
                            onSave(
                                profile.copy(
                                    currentWeightKg = curKg.toFloatOrNull() ?: profile.currentWeightKg,
                                    targetWeightKg = tgtKg.toFloatOrNull() ?: profile.targetWeightKg,
                                    heightCm = heightCm.toIntOrNull() ?: profile.heightCm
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
private fun LogWeightDialog(currentWeightKg: Float, onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    val colors = LocalPocketColors.current
    var weightText by remember { mutableStateOf(currentWeightKg.toString()) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Catat Timbang Mingguan", "Log Weekly Weight"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text(tr("Berat badan hari ini (kg)", "Today's weight (kg)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        enabled = (weightText.toFloatOrNull() ?: 0f) in 25f..200f,
                        onClick = { onSave(weightText.toFloatOrNull() ?: currentWeightKg) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomMealDialog(autoLogFinance: Boolean, onDismiss: () -> Unit, onSave: (String, Int, Int, Long) -> Unit) {
    val colors = LocalPocketColors.current
    var name by remember { mutableStateOf("") }
    var cal by remember { mutableStateOf("550") }
    var pro by remember { mutableStateOf("22") }
    var cost by remember { mutableStateOf("14000") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Catat Makanan Bebas", "Log Custom Meal"), style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr("Nama makanan", "Meal name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() } }, label = { Text("Kkal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pro, onValueChange = { pro = it.filter { c -> c.isDigit() } }, label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = cost, onValueChange = { cost = it.filter { c -> c.isDigit() } }, label = { Text(tr("Harga (Rp)", "Price (Rp)")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(text = tr("Batal", "Cancel"), onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        enabled = name.isNotBlank(),
                        onClick = { onSave(name.trim(), cal.toIntOrNull() ?: 500, pro.toIntOrNull() ?: 20, cost.toLongOrNull() ?: 0L) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
