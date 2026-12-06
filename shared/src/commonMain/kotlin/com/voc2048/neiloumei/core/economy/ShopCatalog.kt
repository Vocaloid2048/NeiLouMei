package com.voc2048.neiloumei.core.economy

/**
 * 商店與背包物品分類。
 * Shop and inventory item categories.
 */
enum class ShopCategory(val title: String) {
    FUEL("燃料"),
    BROTH_BASE("湯料"),
    FOOD("食物"),
    GIFT("禮物"),
    TONIC("補品"),
    MYSTERY("？？"),
}

/**
 * 商店道具定義：所有物品皆可購買與使用（含效果數值與簡介）。
 * Shop item definition supporting bulk purchase and usage.
 */
data class ShopItem(
    val id: String,
    val name: String,
    val category: ShopCategory,
    val price: Int,
    val description: String,
    val tempDelta: Double = 0.0,
    val moodDelta: Int = 0,
    val brothBonus: Int = 0,
)

object ShopCatalog {
    const val CHARCOAL_ID = "fuel_charcoal"
    const val WOOD_ID = "fuel_wood"

    val items: List<ShopItem> = listOf(
        ShopItem(
            id = WOOD_ID,
            name = "相思木柴",
            category = ShopCategory.FUEL,
            price = 1,
            description = "穩定添火升溫，鍋底暖呼呼。",
            tempDelta = 12.0,
        ),
        ShopItem(
            id = CHARCOAL_ID,
            name = "備長炭",
            category = ShopCategory.FUEL,
            price = 25,
            description = "高熱耐燒，能快速拉高滷鍋熱度。",
            tempDelta = 30.0,
        ),
        ShopItem(
            id = "broth_star_anise",
            name = "八角滷包",
            category = ShopCategory.BROTH_BASE,
            price = 18,
            description = "老滷靈魂香料，提鮮又暖胃。",
            tempDelta = 8.0,
            moodDelta = 8,
        ),
        ShopItem(
            id = "broth_tea_leaf",
            name = "烏龍茶葉",
            category = ShopCategory.BROTH_BASE,
            price = 22,
            description = "讓蛋殼紋路更入味，心情跟著變好。",
            tempDelta = 5.0,
            moodDelta = 12,
        ),
        ShopItem(
            id = "food_tofu",
            name = "滷豆干",
            category = ShopCategory.FOOD,
            price = 15,
            description = "阿茶最愛的小點心，咬起來很有彈性。",
            moodDelta = 15,
        ),
        ShopItem(
            id = "food_kelp",
            name = "滷海帶結",
            category = ShopCategory.FOOD,
            price = 12,
            description = "清爽解膩，讓鍋裡多點熱鬧感。",
            moodDelta = 10,
        ),
        ShopItem(
            id = "gift_ribbon",
            name = "紅繩結",
            category = ShopCategory.GIFT,
            price = 12,
            description = "討喜的小紅繩，能讓阿茶心情穩定下來。",
            moodDelta = 12,
        ),
        ShopItem(
            id = "gift_bell",
            name = "小銅鈴",
            category = ShopCategory.GIFT,
            price = 35,
            description = "清脆響亮的小飾品，阿茶會開心搖晃。",
            moodDelta = 24,
        ),
        ShopItem(
            id = "tonic_ginger",
            name = "老薑精華",
            category = ShopCategory.TONIC,
            price = 28,
            description = "驅寒補氣，熱度與心情一起回升。",
            tempDelta = 20.0,
            moodDelta = 10,
        ),
        ShopItem(
            id = "mystery_spice",
            name = "秘製粉包",
            category = ShopCategory.MYSTERY,
            price = 40,
            description = "不知從哪飄來的神秘配方，效果出人意料。",
            tempDelta = 18.0,
            moodDelta = 20,
        ),
    )

    private val byId = items.associateBy { it.id }

    fun findById(id: String): ShopItem? = byId[id]
}
