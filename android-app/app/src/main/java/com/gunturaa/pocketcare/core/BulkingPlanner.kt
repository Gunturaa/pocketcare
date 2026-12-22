package com.gunturaa.pocketcare.core

import com.gunturaa.pocketcare.data.BulkingProfile

enum class MealSlot(val id: String, val label: String, val labelEn: String, val suggestedTime: String) {
    BREAKFAST("BREAKFAST", "Sarapan", "Breakfast", "07:00"),
    SNACK_AM("SNACK_AM", "Cemilan Pagi", "Morning Snack", "10:30"),
    LUNCH("LUNCH", "Makan Siang", "Lunch", "13:00"),
    SNACK_PM("SNACK_PM", "Cemilan Sore", "Afternoon Snack", "16:30"),
    DINNER("DINNER", "Makan Malam", "Dinner", "19:30")
}

data class MealSuggestion(
    val slot: MealSlot,
    val title: String,
    val detail: String,
    val calories: Int,
    val proteinG: Int,
    val estCostRp: Int
)

data class QuickFoodPreset(
    val name: String,
    val calories: Int,
    val proteinG: Int,
    val estCostRp: Int
)

/**
 * Realistic Jogja / Indonesian student & daily bulking planner.
 * Tiers:
 * - Rp35.000/day: Masak sendiri / stok bahan kos (telur per kg, beras, tempe, pisang, susu literan)
 * - Rp50.000/day: Warteg / Warmindo Jogja (nasi telur ~Rp11-12rb, nasi ayam/lele ~Rp15-17rb)
 * - Rp70.000/day: Bulking maksimal / porsi besar + shake penuh
 */
object BulkingPlanner {

    val BUDGET_TIERS = listOf(35_000, 50_000, 70_000)

    val QUICK_FOODS = listOf(
        QuickFoodPreset("Nasi + 2 Telur (Warmindo/Warteg)", 590, 19, 12_000),
        QuickFoodPreset("Nasi + Paha Ayam + Tempe", 740, 34, 17_000),
        QuickFoodPreset("Pecel Lele + Nasi Tambah + Tahu", 720, 32, 16_000),
        QuickFoodPreset("Indomie Goreng + 2 Telur Warmindo", 580, 21, 13_000),
        QuickFoodPreset("Shake Susu Full Cream + Pisang + Selai Kacang", 450, 16, 10_000),
        QuickFoodPreset("Roti Tawar 2 Lbr + Selai Kacang Tebal", 350, 12, 7_000)
    )

    fun tierLabel(budgetRp: Int): String = when {
        budgetRp <= 40_000 -> "Rp35rb (Masak)"
        budgetRp <= 58_000 -> "Rp50rb (Warteg)"
        else -> "Rp70rb (Max)"
    }

    fun computeTargetCalories(profile: BulkingProfile): Int {
        val bmr = (10f * profile.currentWeightKg) + (6.25f * profile.heightCm) - 115f
        val tdee = bmr * 1.45f
        return (tdee + 400f).toInt().coerceIn(2100, 3600)
    }

    fun computeTargetProteinG(profile: BulkingProfile): Int {
        return (profile.currentWeightKg * 1.8f).toInt().coerceIn(85, 160)
    }

    fun getDailyPlan(budgetRp: Int, variant: Int): List<MealSuggestion> {
        val tier = when {
            budgetRp <= 40_000 -> 35_000
            budgetRp <= 58_000 -> 50_000
            else -> 70_000
        }
        val idx = ((variant % 3) + 3) % 3
        return when (tier) {
            35_000 -> PLANS_35K_COOK[idx]
            50_000 -> PLANS_50K_WARTEG[idx]
            else -> PLANS_70K_MAX[idx]
        }
    }

    // Tier 1: ~Rp35.000/day (Masak sendiri / beli bahan mentah stok kos)
    private val PLANS_35K_COOK = listOf(
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi + 2 Telur Dadar + Tempe (Masak)", "Beras & telur stok kos, tempe 2 potong", 640, 23, 8_000),
            MealSuggestion(MealSlot.SNACK_AM, "2 Pisang + Kacang Tanah", "Beli sesisir pisang lebih hemat", 320, 8, 5_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Paha Ayam Ungkep + Tahu", "Masak paha ayam 1/2 kg untuk 3-4 porsi", 740, 34, 11_000),
            MealSuggestion(MealSlot.SNACK_PM, "Roti Tawar 2 Lbr + Selai Kacang", "Stok roti tawar & selai kacang 1 toples", 350, 12, 4_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + 2 Telur Orak-Arik + Orek Tempe", "Tutup protein malam dengan hemat", 610, 23, 7_500)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Goreng 2 Telur (Masak)", "Nasi 1,5 porsi + 2 telur + kecap", 650, 19, 8_000),
            MealSuggestion(MealSlot.SNACK_AM, "Oat + Susu Full Cream 1L (Tuang)", "Susu kotak 1 liter dibagi 4 gelas", 360, 12, 5_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Hati Ampela + Tempe Goreng", "Hati ampela tinggi protein & ramah kantong", 700, 31, 10_000),
            MealSuggestion(MealSlot.SNACK_PM, "2 Pisang + 1 sdm Selai Kacang", "Kalori padat cepat saji", 330, 8, 4_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + 2 Telur Rebus + Tahu Tumis", "Porsi nasi penuh + tahu 2 potong", 600, 24, 7_500)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Oat Susu + 2 Telur Rebus", "4 sdm oat + susu full cream + 2 telur", 580, 22, 8_000),
            MealSuggestion(MealSlot.SNACK_AM, "Roti Tawar 2 Lbr + Selai Kacang", "Cemilan padat energi pagi", 350, 12, 4_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ikan Tongkol/Kembung + Tempe", "Beli ikan pasar + goreng di kos", 710, 33, 11_000),
            MealSuggestion(MealSlot.SNACK_PM, "Singkong / Ubi Rebus + Susu", "Karbohidrat lokal murah meriah", 340, 8, 4_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + Tahu Telur Kecap", "2 telur + 2 tahu + nasi hangat", 620, 24, 7_500)
        )
    )

    // Tier 2: ~Rp50.000/day (Harga realistis Warteg / Warmindo Jogja)
    private val PLANS_50K_WARTEG = listOf(
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Telur Dadar + Tempe (Warmindo)", "Harga Jogja ~Rp11.000-12.000", 630, 22, 12_000),
            MealSuggestion(MealSlot.SNACK_AM, "2 Pisang / Roti Selai Kacang", "Cemilan di antara makan", 340, 10, 6_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Paha Ayam + Tahu (Warteg)", "Porsi nasi tambah + lauk protein", 760, 35, 16_000),
            MealSuggestion(MealSlot.SNACK_PM, "Susu UHT Full Cream 250ml + Pisang", "Minimarket Jogja ~Rp7.000 + pisang", 360, 11, 8_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Telur Balado + Orek Tempe", "Warteg malam ~Rp11.000-12.000", 610, 22, 11_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Uduk / Kuning + Telur + Tempe", "Sarapan pinggir jalan Jogja", 670, 20, 11_000),
            MealSuggestion(MealSlot.SNACK_AM, "Roti Tawar 2 Lbr + Selai Kacang", "Stok cemilan di kamar kos", 350, 12, 5_000),
            MealSuggestion(MealSlot.LUNCH, "Pecel Lele + Nasi + Tahu Tempe", "Warung tenda Jogja ~Rp16.000", 740, 33, 16_000),
            MealSuggestion(MealSlot.SNACK_PM, "Susu Full Cream 250ml + Oat", "Kalori cair biar gampang surplus", 390, 13, 8_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Ayam Suwir + Telur (Burjo)", "Warmindo / Burjo malam", 640, 28, 13_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Magelangan / Nasi Goreng Telur", "Porsi kenyang Warmindo Jogja", 680, 19, 13_000),
            MealSuggestion(MealSlot.SNACK_AM, "Susu UHT Full Cream + 1 Pisang", "Booster kalori pagi", 330, 10, 8_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ikan Kembung + Tempe", "Warteg/Ramesan Jogja ~Rp15.000", 720, 34, 15_000),
            MealSuggestion(MealSlot.SNACK_PM, "Roti Selai Kacang / Kacang Rebus", "Cemilan sore anti-lapar", 350, 12, 6_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + 2 Telur Dadar + Sayur", "Tutup target harian ~Rp11.000", 600, 21, 11_000)
        )
    )

    // Tier 3: ~Rp70.000/day (Bulking Maksimal)
    private val PLANS_70K_MAX = listOf(
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi + 2 Telur + Ayam + Susu", "Sarapan padat protein & kalori", 790, 34, 17_000),
            MealSuggestion(MealSlot.SNACK_AM, "Roti Selai Kacang + 2 Pisang", "Cemilan 460+ kkal", 460, 14, 9_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi Padang Ayam Bakar + Telur", "Porsi besar tinggi kalori", 880, 42, 20_000),
            MealSuggestion(MealSlot.SNACK_PM, "Shake Bulking (Susu+Oat+Pisang+Selai)", "Kalori cair ~510 kkal", 510, 18, 10_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Ayam Geprek + Tahu Tempe", "Tutup surplus harian", 760, 36, 16_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Goreng Ayam + 2 Telur", "Kalori cepat pagi hari", 770, 32, 16_000),
            MealSuggestion(MealSlot.SNACK_AM, "Susu Full Cream + Oat + Kacang", "Lemak sehat & karbo kompleks", 440, 15, 10_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ikan Kembung + 2 Telur", "Tinggi protein & Omega-3", 810, 41, 19_000),
            MealSuggestion(MealSlot.SNACK_PM, "Roti 2 Lbr + Selai Kacang + Keju", "Padat kalori sore hari", 450, 16, 9_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Sate Ayam / Pecel Ayam", "Protein maksimal malam hari", 760, 38, 18_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Soto/Bubur + 2 Telur + Sate Ati", "Mudah dicerna & tinggi gizi", 740, 31, 16_000),
            MealSuggestion(MealSlot.SNACK_AM, "Shake Susu + Pisang + Selai Kacang", "Booster kalori cair", 470, 16, 10_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ayam Bakar + Tempe + Telur", "Surplus kalori cepat", 860, 42, 20_000),
            MealSuggestion(MealSlot.SNACK_PM, "2 Pisang + Kacang Panggang", "Lemak sehat sore", 390, 12, 8_000),
            MealSuggestion(MealSlot.DINNER, "Pecel Lele 2 Ekor / Ayam + Nasi", "Protein ekstra sebelum tidur", 790, 40, 18_000)
        )
    )
}
