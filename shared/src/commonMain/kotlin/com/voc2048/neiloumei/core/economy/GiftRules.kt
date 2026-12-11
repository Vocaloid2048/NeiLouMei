package com.voc2048.neiloumei.core.economy

/**
 * 禮物開箱獎勵結果（涵蓋燃料、湯料、食物、禮物、補品、？？、飾物、承載物；不包含皮膚）。
 * Gift box opening reward covering shop items, accessories, and containers (excludes skins).
 */
data class GiftReward(
    val label: String,
    val itemId: String? = null,
    val brothBonus: Int = 0,
    val unlockedSkinId: String? = null,
    val unlockedContainerId: String? = null,
    val i18nKey: String? = null,
)

/**
 * 打字／點擊計數禮物常數與獎勵表（對齊需求：滿 1000 次得 1 份禮物、CD 30 分鐘、同時可存 5 個、最高支援 8 個）。
 * Input-counter gift constants and reward table.
 */
object GiftRules {
    const val INPUT_THRESHOLD = 1000
    const val COOLDOWN_MS = 30 * 60_000L
    const val MAX_ACTIVE_GIFTS = 5
    const val MAX_SUPPORTED_GIFTS = 8

    val activeCap: Int
        get() = MAX_ACTIVE_GIFTS.coerceIn(1, MAX_SUPPORTED_GIFTS)

    fun rollReward(seed: Int): GiftReward {
        val idx = (seed.let { if (it < 0) -it else it }) % 8
        return when (idx) {
            0 -> GiftReward(label = "燃料：相思木柴 x1", itemId = ShopCatalog.WOOD_ID, i18nKey = "item.${ShopCatalog.WOOD_ID}")
            1 -> GiftReward(label = "湯料：八角滷包 x1", itemId = "broth_star_anise", i18nKey = "item.broth_star_anise")
            2 -> GiftReward(label = "食物：滷豆干 x1", itemId = "food_tofu", i18nKey = "item.food_tofu")
            3 -> GiftReward(label = "禮物：小銅鈴 x1", itemId = "gift_bell", i18nKey = "item.gift_bell")
            4 -> GiftReward(label = "補品：老薑精華 x1", itemId = "tonic_ginger", i18nKey = "item.tonic_ginger")
            5 -> GiftReward(label = "？？：秘製粉包 x1", itemId = "mystery_spice", i18nKey = "item.mystery_spice")
            6 -> GiftReward(label = "飾物：暖茶貝雷帽", itemId = "acc_beret", i18nKey = "item.acc_beret")
            else -> GiftReward(label = "承載物：溫泉木桶", unlockedContainerId = "hot_spring", i18nKey = "container.hot_spring")
        }
    }
}
