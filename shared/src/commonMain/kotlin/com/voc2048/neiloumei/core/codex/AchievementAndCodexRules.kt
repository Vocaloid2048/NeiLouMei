package com.voc2048.neiloumei.core.codex

import com.voc2048.neiloumei.core.model.PetState

/**
 * 成就與圖鑑系統規則：定義成就條件、獎勵滷汁與圖鑑收集追蹤。
 * Achievement & Codex rules: defines unlock conditions, broth rewards, and collection tracking.
 */
data class AchievementDef(
    val id: String,
    val rewardBroth: Int,
    val condition: (PetState) -> Boolean,
)

object AchievementAndCodexRules {
    val allAchievements: List<AchievementDef> = listOf(
        AchievementDef("first_poke", 10) { it.totalInteractions >= 1L },
        AchievementDef("inputs_1000", 30) { it.totalInteractions >= 1000L },
        AchievementDef("inputs_10000", 100) { it.totalInteractions >= 10000L },
        AchievementDef("broth_1000", 50) { it.totalEarnedBroth >= 1000 },
        AchievementDef("lv_5", 80) { it.levelProgress.level >= 5 },
        AchievementDef("lv_10", 200) { it.levelProgress.level >= 10 },
        AchievementDef("exp_first", 30) { it.completedExpeditionsCount >= 1 },
        AchievementDef("exp_all_locs", 100) { it.discoveredLocationIds.size >= 3 },
        AchievementDef("collector_5", 50) { it.discoveredItemIds.size >= 5 },
        AchievementDef("uptime_1h", 40) { it.totalUptimeSeconds >= 3600L },
    )

    fun newlyUnlocked(state: PetState): List<AchievementDef> =
        allAchievements.filter { it.id !in state.unlockedAchievements && it.condition(state) }
}
