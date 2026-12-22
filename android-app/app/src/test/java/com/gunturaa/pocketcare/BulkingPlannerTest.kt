package com.gunturaa.pocketcare

import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.data.BulkingProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BulkingPlannerTest {

    @Test
    fun computesReasonableBulkingTargets() {
        val profile = BulkingProfile(currentWeightKg = 52f, targetWeightKg = 62f, heightCm = 170, dailyBudgetRp = 30_000)
        val cal = BulkingPlanner.computeTargetCalories(profile)
        val pro = BulkingPlanner.computeTargetProteinG(profile)
        assertTrue(cal in 2200..3000)
        assertTrue(pro in 85..130)
    }

    @Test
    fun generatesFiveMealsAcrossAllBudgetsAndVariants() {
        for (budget in BulkingPlanner.BUDGET_TIERS) {
            for (variant in 0..2) {
                val plan = BulkingPlanner.getDailyPlan(budget, variant)
                assertEquals(5, plan.size)
                assertTrue(plan.sumOf { it.calories } >= 2200)
                assertTrue(plan.sumOf { it.proteinG } >= 75)
            }
        }
    }
}
