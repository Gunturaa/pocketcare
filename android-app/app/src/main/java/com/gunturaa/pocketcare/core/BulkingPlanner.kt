package com.gunturaa.pocketcare.core

import com.gunturaa.pocketcare.data.BulkingProfile

enum class MealSlot(val id: String, val label: String, val suggestedTime: String) {
    BREAKFAST("BREAKFAST", "Sarapan", "07:00"),
    SNACK_AM("SNACK_AM", "Cemilan Pagi", "10:30"),
    LUNCH("LUNCH", "Makan Siang", "13:00"),
    SNACK_PM("SNACK_PM", "Cemilan Sore", "16:30"),
    DINNER("DINNER", "Makan Malam", "19:30")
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

object BulkingPlanner {

    val BUDGET_TIERS = listOf(20_000, 30_000, 40_000)

    val QUICK_FOODS = listOf(
        QuickFoodPreset("Nasi 1,5 porsi + 2 Telur", 580, 18, 8_000),
        QuickFoodPreset("Nasi + Paha Ayam + Tempe", 740, 34, 14_000),
        QuickFoodPreset("Shake Susu + Pisang + Selai Kacang", 430, 15, 7_000),
        QuickFoodPreset("Roti Tawar 2 Lbr + Selai Kacang", 340, 12, 5_000),
        QuickFoodPreset("Nasi + Lele / Kembung + Tahu", 680, 30, 13_000),
        QuickFoodPreset("Tempe Orek + 2 Tahu Goreng", 320, 19, 5_000)
    )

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
            budgetRp <= 22_000 -> 20_000
            budgetRp <= 34_000 -> 30_000
            else -> 40_000
        }
        val idx = ((variant % 3) + 3) % 3
        return when (tier) {
            20_000 -> PLANS_20K[idx]
            30_000 -> PLANS_30K[idx]
            else -> PLANS_40K[idx]
        }
    }

    private val PLANS_20K = listOf(
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi + 2 Telur Dadar + Tempe", "1,5 porsi nasi hangat, 2 telur, 2 potong tempe", 620, 22, 6_000),
            MealSuggestion(MealSlot.SNACK_AM, "2 Buah Pisang + Kacang", "Pisang ambon/kepok + segenggam kacang goreng", 310, 8, 3_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Tahu Tempe + Telur Rebus", "Warteg/masak sendiri porsi nasi tambah", 670, 25, 6_000),
            MealSuggestion(MealSlot.SNACK_PM, "Roti Tawar + Selai Kacang", "2 lembar roti + 1,5 sdm selai kacang", 330, 11, 2_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + Orek Tempe + 1 Telur", "Nasi 1,5 porsi + sayur tumis", 540, 19, 4_500)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Goreng 2 Telur", "Masak minyak cukup + 2 telur orak-arik", 640, 19, 6_000),
            MealSuggestion(MealSlot.SNACK_AM, "Singkong / Ubi Rebus + Keju", "Karbohidrat padat murah", 320, 7, 3_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Hati Ampela + Tahu", "Protein tinggi harga ekonomis", 660, 29, 6_500),
            MealSuggestion(MealSlot.SNACK_PM, "Susu UHT + 1 Pisang", "Kalori cair mudah masuk", 310, 10, 3_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + 2 Telur Balado + Tempe", "Porsi nasi penuh + tempe goreng", 590, 23, 5_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Oat Susu + 2 Telur Rebus", "4 sdm oat + susu kental/UHT + 2 telur", 550, 21, 5_500),
            MealSuggestion(MealSlot.SNACK_AM, "2 Lembar Roti + Selai Kacang", "Cemilan padat energi", 340, 11, 2_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ikan Tongkol + Tempe", "Tinggi protein & omega-3", 680, 31, 6_500),
            MealSuggestion(MealSlot.SNACK_PM, "2 Pisang + 1 sdm Selai Kacang", "Cepat & mengenyangkan", 310, 7, 3_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Tahu Telur Kecap", "2 telur + 2 tahu + nasi hangat", 610, 24, 5_000)
        )
    )

    private val PLANS_30K = listOf(
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi + 2 Telur Dadar + Tempe", "Nasi 1,5 porsi + 2 telur + 2 tempe", 650, 24, 7_000),
            MealSuggestion(MealSlot.SNACK_AM, "Roti Selai Kacang + Pisang", "2 lembar roti + selai kacang tebal + 1 pisang", 410, 13, 4_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Paha Ayam + Tahu Tempe", "Nasi 1,5-2 porsi + paha ayam goreng/bakar", 760, 36, 11_000),
            MealSuggestion(MealSlot.SNACK_PM, "Shake Susu Full Cream + Pisang", "250ml susu full cream + pisang + 2 sdm oat", 420, 15, 5_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + 2 Telur Balado + Orek Tempe", "Nasi 1,5 porsi + sayur tumis", 610, 23, 6_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Uduk + 2 Telur + Tempe", "Karbo + lemak gurih tinggi kalori", 690, 22, 8_000),
            MealSuggestion(MealSlot.SNACK_AM, "Susu Full Cream + 2 Pisang", "Kalori cair praktis", 380, 11, 5_000),
            MealSuggestion(MealSlot.LUNCH, "Pecel Lele + Nasi Tambah + Tahu", "1 ekor lele + nasi 1,5 porsi + tahu", 740, 33, 11_000),
            MealSuggestion(MealSlot.SNACK_PM, "Roti Tawar 2 Lbr + Selai Kacang", "Tambahan lemak sehat & protein", 350, 12, 3_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Ayam Suwir + 1 Telur", "Protein padat sebelum tidur", 620, 30, 7_500)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi + 3 Telur Orak-Arik", "Protein tinggi pagi hari", 660, 24, 7_500),
            MealSuggestion(MealSlot.SNACK_AM, "Oat + Susu Full Cream + Pisang", "Semangkuk oat hangat padat kalori", 420, 14, 5_000),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ikan Kembung + Tempe", "Tinggi protein & kalori sehat", 730, 35, 11_000),
            MealSuggestion(MealSlot.SNACK_PM, "Kacang Rebus / Roti Selai Kacang", "Cemilan sore anti-lapar", 360, 13, 3_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + Hati Ampela + Tahu", "Murah, padat zat besi & protein", 630, 28, 7_000)
        )
    )

    private val PLANS_40K = listOf(
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi + 3 Telur + Tempe + Susu", "Sarapan lengkap 3 telur + 200ml susu full cream", 780, 32, 10_000),
            MealSuggestion(MealSlot.SNACK_AM, "Roti Selai Kacang + 2 Pisang", "Cemilan padat 450+ kkal", 460, 14, 5_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi Padang Ayam Bakar + Telur", "Porsi besar protein tinggi", 860, 42, 14_000),
            MealSuggestion(MealSlot.SNACK_PM, "Shake Bulking (Susu+Oat+Pisang+Selai)", "Kalori cair ~500 kkal", 510, 18, 7_000),
            MealSuggestion(MealSlot.DINNER, "Nasi + Dada/Paha Ayam + Tahu", "Tutup target protein harian", 720, 38, 10_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Nasi Goreng Ayam + 2 Telur", "Kalori cepat + protein tinggi", 760, 31, 10_000),
            MealSuggestion(MealSlot.SNACK_AM, "Yogurt / Susu Full Cream + Oat", "Lemak sehat & probiotik", 420, 15, 6_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ikan Kembung + 2 Tahu Tempe", "Tinggi protein & Omega-3", 780, 38, 12_000),
            MealSuggestion(MealSlot.SNACK_PM, "Roti 2 Lbr + Selai Kacang + Keju", "Padat kalori untuk bulking", 450, 16, 5_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + Sate Ayam / Pecel Ayam", "Porsi protein maksimal", 740, 37, 12_000)
        ),
        listOf(
            MealSuggestion(MealSlot.BREAKFAST, "Bubur/Nasi + 2 Telur + Ayam + Susu", "Mudah dicerna & padat gizi", 740, 30, 10_000),
            MealSuggestion(MealSlot.SNACK_AM, "Shake Susu + Pisang + Selai Kacang", "Booster kalori pagi", 470, 16, 6_500),
            MealSuggestion(MealSlot.LUNCH, "Nasi + Ayam Geprek + Tempe + Telur", "Surplus kalori cepat", 850, 41, 14_000),
            MealSuggestion(MealSlot.SNACK_PM, "2 Pisang + Kacang Panggang", "Lemak sehat sore hari", 390, 12, 4_500),
            MealSuggestion(MealSlot.DINNER, "Nasi + Lele Goreng + Tahu + Sayur", "Protein tinggi malam hari", 710, 34, 11_000)
        )
    )
}
