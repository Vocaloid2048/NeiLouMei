package com.voc2048.neiloumei.render.skins

/**
 * 角色皮膚註冊表：集中管理茶葉蛋阿茶與全部方團團成員，方便擴充與查表。
 * Central registry for TeaEgg and all Square-Dango character skins.
 */
object PetSkinRegistry {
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

    fun displayNameFor(id: String): String = findById(id).displayName

    internal fun findById(id: String): PetSkin = byId[id] ?: TeaEggSkin
}
