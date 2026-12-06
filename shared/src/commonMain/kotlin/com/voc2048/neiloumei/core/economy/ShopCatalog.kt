package com.voc2048.neiloumei.core.economy

import com.voc2048.neiloumei.core.model.AccessorySlot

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
    ACCESSORY("飾物"),
    MYSTERY("？？"),
}

/**
 * 商店道具定義：所有物品皆可購買與使用（含效果數值、飾物槽位與簡介）。
 * Shop item definition supporting bulk purchase, usage, and accessory slot equipping.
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
    val accessorySlot: AccessorySlot? = null,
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
            id = "fuel_briquette",
            name = "龍眼炭餅",
            category = ShopCategory.FUEL,
            price = 12,
            description = "緊實耐燒的小炭餅，升溫平穩。",
            tempDelta = 20.0,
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
            id = "fuel_magma_stone",
            name = "火山石炭",
            category = ShopCategory.FUEL,
            price = 42,
            description = "超高熱石炭，瞬間讓冷鍋沸騰。",
            tempDelta = 48.0,
        ),
        ShopItem(
            id = "broth_bay_leaf",
            name = "香葉桂皮",
            category = ShopCategory.BROTH_BASE,
            price = 10,
            description = "基礎辛香湯料，微微提溫解膩。",
            tempDelta = 5.0,
            moodDelta = 5,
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
            id = "broth_aged_master",
            name = "百年老滷引",
            category = ShopCategory.BROTH_BASE,
            price = 45,
            description = "傳承秘方老滷精華，香氣四溢。",
            tempDelta = 15.0,
            moodDelta = 22,
        ),
        ShopItem(
            id = "food_emergency_broth",
            name = "應急滷水包",
            category = ShopCategory.FOOD,
            price = 1,
            description = "只需 1 滷汁的應急食品，關鍵時刻救救急。",
            tempDelta = 4.0,
            moodDelta = 8,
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
            id = "food_duck_wing",
            name = "蜜汁滷鴨翅",
            category = ShopCategory.FOOD,
            price = 24,
            description = "鹹香帶甜的零嘴，讓心情大幅好轉。",
            tempDelta = 4.0,
            moodDelta = 22,
        ),
        ShopItem(
            id = "food_braised_pork",
            name = "秘製東坡肉",
            category = ShopCategory.FOOD,
            price = 38,
            description = "入口即化的豪華滷味大餐。",
            tempDelta = 8.0,
            moodDelta = 35,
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
        ShopItem(
            id = "acc_leaf_hat",
            name = "茶葉小芽",
            category = ShopCategory.ACCESSORY,
            price = 30,
            description = "頭頂冒出可愛嫩綠茶芽（頭飾）。",
            moodDelta = 8,
            accessorySlot = AccessorySlot.HAT,
        ),
        ShopItem(
            id = "acc_chef_hat",
            name = "廚師小帽",
            category = ShopCategory.ACCESSORY,
            price = 45,
            description = "滷水大師專屬高帽（頭飾）。",
            moodDelta = 10,
            accessorySlot = AccessorySlot.HAT,
        ),
        ShopItem(
            id = "acc_round_glasses",
            name = "金絲圓框鏡",
            category = ShopCategory.ACCESSORY,
            price = 50,
            description = "散發書卷氣息的像素眼鏡（眼鏡）。",
            moodDelta = 12,
            accessorySlot = AccessorySlot.GLASSES,
        ),
        ShopItem(
            id = "acc_cool_shades",
            name = "酷炫墨鏡",
            category = ShopCategory.ACCESSORY,
            price = 65,
            description = "黑框像素墨鏡，氣場滿點（眼鏡）。",
            moodDelta = 15,
            accessorySlot = AccessorySlot.GLASSES,
        ),
        ShopItem(
            id = "acc_red_scarf",
            name = "暖茶小圍巾",
            category = ShopCategory.ACCESSORY,
            price = 40,
            description = "暖呼呼的小紅圍巾（頸飾）。",
            moodDelta = 10,
            accessorySlot = AccessorySlot.NECK,
        ),
        ShopItem(
            id = "acc_gold_bell_neck",
            name = "金鈴鐺項圈",
            category = ShopCategory.ACCESSORY,
            price = 55,
            description = "晃動時會清脆作響（頸飾）。",
            moodDelta = 14,
            accessorySlot = AccessorySlot.NECK,
        ),
    )

    private val byId = items.associateBy { it.id }

    fun findById(id: String): ShopItem? = byId[id]
}
