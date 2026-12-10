package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color
import com.voc2048.neiloumei.core.mod.ModRegistry

enum class SkinSeries(val title: String) {
    ALL("全部"),
    AHCHA("阿茶"),
    ENDFIELD("明日方舟：終末地"),
    SILVER_CITY("白銀之城"),
    CUSTOM("Mod 自訂"),
}

/**
 * 角色皮膚註冊表：集中管理茶葉蛋阿茶、全部方團團成員與第三方 Mod 自訂皮膚。
 * Central registry for TeaEgg, all Square-Dango character skins, and external mod skins.
 */
object PetSkinRegistry {
    private val silverCityIds = setOf(
        MifuSkin.id,
        DetectiveSkin.id,
        TyphonSkin.id,
        SiSkin.id,
        JueSkin.id,
    )

    internal val allSkins: List<PetSkin> = listOf(
        TeaEggSkin,
        ZhuangFangYiSkin,
        AdminSkin,
        YvonneSkin,
        PerlicaSkin,
        GilbertaSkin,
        LastRiteSkin,
        CamusSkin,
        YezhimiaoSkin,
        SnowshineSkin,
        LinoSkin,
        RossiSkin,
        TangtangSkin,
        ArdeliaSkin,
        LaevatainSkin,
        ChenQianyuSkin,
        EmberSkin,
        LifengSkin,
        MifuSkin,
        DetectiveSkin,
        TyphonSkin,
        SiSkin,
        JueSkin,
    )

    private val byId = allSkins.associateBy { it.id }

    val allOptions: List<Pair<String, String>> = allSkins.map { it.id to it.displayName }

    val allSkinIds: Set<String> = byId.keys

    fun allOptionsWithMods(disabledModIds: Set<String>): List<Pair<String, String>> =
        allOptions + ModRegistry.activeCustomSkins(disabledModIds).map { it.id to it.displayName }

    fun seriesFor(id: String): SkinSeries = when {
        id == TeaEggSkin.id -> SkinSeries.AHCHA
        id in silverCityIds -> SkinSeries.SILVER_CITY
        id in byId -> SkinSeries.ENDFIELD
        else -> SkinSeries.CUSTOM
    }

    fun optionsBySeries(series: SkinSeries, disabledModIds: Set<String>): List<Pair<String, String>> {
        val all = allOptionsWithMods(disabledModIds)
        return if (series == SkinSeries.ALL) all else all.filter { seriesFor(it.first) == series }
    }

    fun displayNameFor(id: String): String =
        byId[id]?.displayName ?: ModRegistry.findCustomSkin(id)?.displayName ?: TeaEggSkin.displayName

    internal fun findById(id: String): PetSkin {
        byId[id]?.let { return it }
        val modSkin = ModRegistry.findCustomSkin(id) ?: return TeaEggSkin
        return object : SquareDangoSkinBase(
            id = modSkin.id,
            displayName = modSkin.displayName,
            bodyColor = Color(modSkin.bodyHex),
            bodyHighlight = Color(modSkin.bodyHex),
            bodyShade = Color(modSkin.bodyHex),
            eyeColor = Color(modSkin.eyeHex),
            browColor = Color(0xFF141212),
            footColor = Color(modSkin.footHex),
        ) {
            override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
                val hy = ctx.y0 - 4 + hornBob
                val ear = Color(modSkin.earHex)
                rect(ctx.x0 + 1, hy, 4, 4, ear)
                rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 4, ear)
            }
        }
    }
}
