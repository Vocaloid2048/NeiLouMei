package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.economy.GiftRules
import com.voc2048.neiloumei.core.economy.ShopCategory
import com.voc2048.neiloumei.core.economy.ShopItem
import com.voc2048.neiloumei.core.expedition.ActivityRules
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.LoadedMod
import com.voc2048.neiloumei.core.mod.ModActivityDef
import com.voc2048.neiloumei.core.mod.ModFeature
import com.voc2048.neiloumei.core.mod.ModManifest
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.AccessorySlot
import com.voc2048.neiloumei.core.model.OfflineActivityResumeMode
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.schedule.ScheduleActionKind
import com.voc2048.neiloumei.core.schedule.ScheduleCodec
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import com.voc2048.neiloumei.core.schedule.ScheduleOverlapResolver
import com.voc2048.neiloumei.core.state.PetStateMachine
import com.voc2048.neiloumei.render.skins.PetSkinRegistry
import com.voc2048.neiloumei.render.skins.SkinSeries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GiftAndExpeditionTest {

    @Test
    fun inputCounterGrantsGiftWithThirtyMinuteCooldownAndCap() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock)

        assertFalse(machine.recordInputActivity(999))
        assertTrue(machine.recordInputActivity(1))
        assertEquals(1, machine.state.pendingGifts)

        // 滿 5 個格前可連續獲得，滿 5 個格後才開始 30 分鐘冷卻
        repeat(4) {
            assertTrue(machine.recordInputActivity(1000))
        }
        assertEquals(5, machine.state.pendingGifts)

        val reward = machine.openGift(seed = 2)
        assertNotNull(reward)
        assertEquals(4, machine.state.pendingGifts)

        // 冷卻 30 分鐘內不可再產出
        clock.advanceMs(10 * 60_000L)
        assertFalse(machine.recordInputActivity(1000))
        assertEquals(4, machine.state.pendingGifts)

        // 過了 30 分鐘可產出補滿第 5 格
        clock.advanceMs(25 * 60_000L)
        assertTrue(machine.recordInputActivity(1000))
        assertEquals(5, machine.state.pendingGifts)
    }

    @Test
    fun expeditionLifecycleSettlementAndRecall() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 85.0, broth = 100, totalEarnedBroth = 100, lastTickMs = 0L),
        )

        assertTrue(machine.startExpedition(ExpeditionLocation.STOVE_EDGE, 60))
        assertEquals(Presence.EXPEDITION, machine.state.presence)
        assertEquals(90, machine.state.broth)

        // 60 分鐘後返程溫度 85 - 12 = 73 (>=70, 1.0 倍率)
        clock.advanceMs(60 * 60_000L)
        val settlement = machine.checkExpeditionCompletion(rollFraction = 0.5)
        assertNotNull(settlement)
        assertEquals(Presence.IN_POT, machine.state.presence)
        assertFalse(settlement.failedMarkAdded)
        assertEquals(23, settlement.earnedBroth)

        // 提前召回測試
        assertTrue(machine.startExpedition(ExpeditionLocation.STOVE_EDGE, 60))
        clock.advanceMs(30 * 60_000L)
        val recall = machine.recallExpeditionEarly()
        assertNotNull(recall)
        assertTrue(recall.recalledEarly)
        assertEquals(Presence.IN_POT, machine.state.presence)
    }

    @Test
    fun threeFailuresEnterChilledThroughAndRevive() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 40.0, broth = 500, totalEarnedBroth = 500, lastTickMs = 0L),
        )

        repeat(ExpeditionRules.MAX_FAIL_MARKS) {
            machine.setPresence(Presence.IN_POT)
            machine.tick()
            // 模擬出發，出遊 8 小時後返程溫度必 < 15
            machine.startExpedition(ExpeditionLocation.STOVE_EDGE, 60)
            clock.advanceMs(480 * 60_000L)
            machine.checkExpeditionCompletion()
            // 恢復溫度準備下一次觸發失敗
            if (!machine.state.chilledThrough) {
                machine.buyItem("fuel_charcoal", 2)
                machine.useItem("fuel_charcoal", 2)
            }
        }
        assertTrue(machine.state.chilledThrough)
        assertTrue(machine.reviveWithBroth())
        assertFalse(machine.state.chilledThrough)
    }

    @Test
    fun activityCurveMultiplierAndEndlessStopWork() {
        assertEquals(1, ActivityRules.maxMultiplier(1))
        assertEquals(2, ActivityRules.maxMultiplier(10))
        assertEquals(3, ActivityRules.maxMultiplier(25))

        val d1 = ActivityRules.costFactor(2) - ActivityRules.costFactor(1)
        val d2 = ActivityRules.costFactor(3) - ActivityRules.costFactor(2)
        assertTrue(d1 > 0.0 && d2 > 0.0 && d2 < d1)

        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 90.0, mood = 80, broth = 50, totalEarnedBroth = 50, lastTickMs = 0L),
        )
        assertTrue(machine.startActivity(ActivityType.ENDLESS, 30, multiplier = 1))
        assertEquals(Presence.IN_POT, machine.state.presence)
        clock.advanceMs(5 * 60_000L)
        machine.tick()
        assertNull(machine.checkExpeditionCompletion())
        assertTrue((machine.state.activeExpedition?.earnedBroth ?: 0) >= 10)
        assertTrue(machine.state.temperature < 90.0)
        assertEquals(80, machine.state.mood)

        val stopped = machine.recallExpeditionEarly()
        assertNotNull(stopped)
        assertNull(machine.state.activeExpedition)
        assertEquals(Presence.IN_POT, machine.state.presence)
    }

    @Test
    fun lowHeatDrainsMoodToDeathAndCanRevive() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 10.0, mood = 10, broth = 0, totalEarnedBroth = 300, lastTickMs = 0L),
        )
        clock.advanceMs(120 * 60_000L)
        machine.tick()
        assertTrue(machine.state.mood <= -100)
        assertTrue(machine.state.isDead)
        // Lv 2 -> 免費復活，扣 1 等回到 Lv 1 (totalEarnedBroth = 0)
        assertEquals(2, machine.state.levelProgress.level)
        assertTrue(machine.reviveWithBroth())
        assertFalse(machine.state.isDead)
        assertEquals(1, machine.state.levelProgress.level)
        assertTrue(machine.state.mood > 0)
    }

    @Test
    fun autoBuyGiftTriggersWhenMoodLow() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(
                mood = -10,
                broth = 100,
                totalEarnedBroth = 100,
                autoBuyGiftEnabled = true,
                lastTickMs = 0L,
            ),
        )
        clock.advanceMs(1_000L)
        machine.tick()
        assertTrue(machine.state.mood > -10)
        assertTrue(machine.state.broth < 100)
    }

    @Test
    fun keystrokesGrantOneBrothPer100WithoutTouchingSessionOrCounter() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock, PetState(broth = 10, totalEarnedBroth = 10, lastTickMs = 0L))
        assertEquals(0, machine.recordKeystrokes(60))
        assertEquals(1, machine.recordKeystrokes(50))
        assertEquals(11, machine.state.broth)
        assertEquals(110L, machine.state.totalKeystrokes)
        assertEquals(10, machine.state.keystrokeBrothRemainder)
        assertEquals(0, machine.state.sessionEarnedBroth)
        assertEquals(0, machine.state.inputCounter)
    }

    @Test
    fun accessoriesSkinsContainersAndMuteWork() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(
                broth = 200,
                totalEarnedBroth = 200,
                unlockedSkins = setOf("tea_egg", "endchi_lv1"),
                lastTickMs = 0L,
            ),
        )
        assertTrue(machine.buyItem("acc_round_glasses", 1))
        assertEquals(1, machine.useItem("acc_round_glasses", 1))
        assertEquals("acc_round_glasses", machine.state.equippedGlassesId)

        machine.equipAccessory(AccessorySlot.HAT, "acc_leaf_hat")
        assertEquals("acc_leaf_hat", machine.state.equippedHatId)

        machine.selectCharacterSkin("endchi_lv1")
        assertEquals("endchi_lv1", machine.state.characterId)

        machine.selectContainer("meadow_mat")
        assertEquals("meadow_mat", machine.state.containerId)

        machine.setSoundMuted(true)
        assertTrue(machine.state.soundMuted)
    }

    @Test
    fun externalModItemsActivitiesAndToggleWork() {
        val modItem = ShopItem(
            id = "mod_test_tea",
            name = "Mod 珍奶",
            category = ShopCategory.FOOD,
            price = 10,
            description = "測試",
            moodDelta = 15,
        )
        val modAct = ModActivityDef(
            id = "mod_act_tea",
            title = "Mod 品茶",
            brothPerMin = 3.0,
            baseHeatCostPerMin = 1.0,
        )
        ModRegistry.setExternalMods(
            listOf(
                LoadedMod(
                    manifest = ModManifest(id = "mod_test", name = "測試 Mod"),
                    items = listOf(modItem),
                    activities = listOf(modAct),
                ),
            ),
        )

        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock, PetState(broth = 50, totalEarnedBroth = 50, mood = 60, lastTickMs = 0L))
        assertTrue(machine.buyItem("mod_test_tea", 1))
        assertEquals(1, machine.useItem("mod_test_tea", 1))
        assertEquals(75, machine.state.mood)

        assertTrue(machine.startCustomActivity(modAct, 10, 1))
        clock.advanceMs(2 * 60_000L)
        machine.tick()
        assertTrue((machine.state.activeExpedition?.earnedBroth ?: 0) >= 6)

        // 停用 Mod 後無法再購買該 Mod 道具，但內建核心 Mod 不可停用
        machine.setModEnabled(ModRegistry.BUILTIN_MOD_ID, false)
        assertFalse(ModRegistry.BUILTIN_MOD_ID in machine.state.disabledModIds)
        machine.setModEnabled("mod_test", false)
        assertFalse(machine.buyItem("mod_test_tea", 1))
        ModRegistry.setExternalMods(emptyList())
    }

    @Test
    fun modDetectedCategoriesAndRestoreStateWork() {
        val mod = LoadedMod(
            manifest = ModManifest(
                id = "mod_cats",
                name = "分類測試 Mod",
                declaredFeatures = listOf(ModFeature.PET_LOGIC),
                customFeatureLabels = listOf("自訂食譜"),
            ),
            items = listOf(
                ShopItem(
                    id = "c_food",
                    name = "茶點",
                    category = ShopCategory.FOOD,
                    price = 5,
                    description = "測試",
                ),
            ),
            activities = listOf(
                ModActivityDef(id = "c_act", title = "散步", brothPerMin = 2.0, baseHeatCostPerMin = 1.0),
            ),
        )
        val tags = mod.detectedCategories()
        assertTrue("桌寵邏輯" in tags)
        assertTrue("自訂食譜" in tags)
        assertTrue("食物" in tags)
        assertTrue("活動" in tags)
        val builtinTags = ModRegistry.builtinMod.detectedCategories()
        assertFalse("核心狀態機" in builtinTags)
        assertTrue("承載物" in builtinTags)
        assertTrue("飾物" in builtinTags)

        val clock = FakeClock(50_000L)
        val machine = PetStateMachine(clock, PetState(petName = "舊名字", broth = 10))
        val backupState = PetState(petName = "新備份", broth = 777, totalEarnedBroth = 999)
        machine.restoreState(backupState)
        assertEquals("新備份", machine.state.petName)
        assertEquals(777, machine.state.broth)
        assertEquals(50_000L, machine.state.lastTickMs)

        machine.setFpsCap(24)
        assertEquals(24, machine.state.fpsCap)
        machine.setFpsCap(999)
        assertEquals(120, machine.state.fpsCap)
        machine.setFpsCap(1)
        assertEquals(10, machine.state.fpsCap)
    }

    @Test
    fun scheduleAndWindowSettingsWork() {
        val clock = FakeClock(1_000L)
        val machine = PetStateMachine(clock, PetState(temperature = 90.0, mood = 80, lastTickMs = 1_000L))
        machine.setPetScale(1.5f)
        machine.setAlwaysOnTop(false)
        machine.setHoverOpacity(0.35f)
        machine.setGameModeEnabled(true)
        machine.setAutoGameModeOnFullscreen(false)

        assertEquals(1.5f, machine.state.petScale)
        assertFalse(machine.state.alwaysOnTop)
        assertEquals(0.35f, machine.state.hoverOpacity)
        assertTrue(machine.state.gameModeEnabled)
        assertFalse(machine.state.autoGameModeOnFullscreen)

        val entry = ScheduleEntry(
            id = "sched_1",
            hour = 9,
            minute = 30,
            actionKind = ScheduleActionKind.ACTIVITY,
            targetId = ActivityType.STUDY.name,
            durationMinutes = 60,
            multiplier = 1,
            enabled = true,
            overrideActive = false,
        )
        val decoded = ScheduleCodec.decode(ScheduleCodec.encode(listOf(entry)))
        assertEquals(1, decoded.size)
        assertEquals("09:30", decoded.first().formattedTime)

        machine.upsertScheduleEntry(entry)
        // 時間未到不觸發
        assertNull(machine.checkAndRunScheduledTasks(9, 25, 20000L))
        // 09:32 在 5 分鐘觸發視窗內，應成功觸發
        val res = machine.checkAndRunScheduledTasks(9, 32, 20000L)
        assertNotNull(res)
        assertTrue(res.executed)
        assertNotNull(machine.state.activeExpedition)
        // 同一天不重複觸發
        assertNull(machine.checkAndRunScheduledTasks(9, 33, 20000L))

        // 測試重疊裁切／拆分：09:00-12:00 被 10:00-11:00 覆蓋，應拆成 09:00-10:00 與 11:00-12:00
        val longBlock = ScheduleEntry(
            id = "long",
            hour = 9,
            minute = 0,
            targetId = ActivityType.CODING.name,
            durationMinutes = 180,
            dayOfWeek = 1,
        )
        val insertMid = ScheduleEntry(
            id = "mid",
            hour = 10,
            minute = 0,
            targetId = ActivityType.GAMING.name,
            durationMinutes = 60,
            dayOfWeek = 1,
        )
        val overlaps = ScheduleOverlapResolver.findOverlaps(listOf(longBlock), insertMid)
        assertEquals(1, overlaps.size)
        val resolved = ScheduleOverlapResolver.applyWithOverlapTrim(listOf(longBlock), insertMid)
        assertEquals(3, resolved.size)
        assertEquals("09:00 - 10:00", resolved[0].formattedRange)
        assertEquals("10:00 - 11:00", resolved[1].formattedRange)
        assertEquals("11:00 - 12:00", resolved[2].formattedRange)

        // 測試修改日程後若無進行中活動且正處於時段內，應立即開始；且支援 weekStartsOnSunday 設定
        assertTrue(machine.state.weekStartsOnSunday)
        machine.setWeekStartsOnSunday(false)
        assertFalse(machine.state.weekStartsOnSunday)

        val idleMachine = PetStateMachine(clock, PetState(temperature = 90.0, mood = 80, lastTickMs = 1_000L))
        idleMachine.upsertScheduleEntry(
            ScheduleEntry(
                id = "now_slot",
                hour = 14,
                minute = 0,
                targetId = ActivityType.STUDY.name,
                durationMinutes = 120,
                dayOfWeek = 3,
            ),
        )
        val startedNow = idleMachine.checkAndRunActiveSlotNow(14, 30, 20001L, dayOfWeek = 3)
        assertNotNull(startedNow)
        assertTrue(startedNow.executed)
        assertNotNull(idleMachine.state.activeExpedition)

        // 測試時間表附加模組預設啟用與可停用、多語言與模組擴充鍵值、備份／漸變時間設定
        assertTrue(ModRegistry.isScheduleEnabled(emptySet()))
        idleMachine.setModEnabled(ModRegistry.SCHEDULE_MOD_ID, false)
        assertFalse(ModRegistry.isScheduleEnabled(idleMachine.state.disabledModIds))
        idleMachine.setModEnabled(ModRegistry.SCHEDULE_MOD_ID, true)
        assertTrue(ModRegistry.isScheduleEnabled(idleMachine.state.disabledModIds))

        assertEquals("zh_HK", I18n.resolveSystemLanguageCode("zh", "HK"))
        assertEquals("zh_CN", I18n.resolveSystemLanguageCode("zh", "CN"))
        assertEquals("en", I18n.resolveSystemLanguageCode("en", "US"))
        assertEquals("zh_TW", I18n.resolveSystemLanguageCode("zh", "TW"))
        I18n.registerModLanguage("ja", "日本語", mapOf("menu.feed" to "ごはん"))
        assertEquals("ごはん", I18n.t("menu.feed", "ja"))
        I18n.clearModOverrides()

        idleMachine.setHoverFadeSeconds(0.5f)
        idleMachine.setAutoBackupIntervalMinutes(30)
        idleMachine.setMaxBackupCount(120)
        idleMachine.setLanguageCode("en")
        idleMachine.addUptimeSeconds(42L)
        assertEquals(0.5f, idleMachine.state.hoverFadeSeconds)
        assertEquals(30, idleMachine.state.autoBackupIntervalMinutes)
        assertEquals(120, idleMachine.state.maxBackupCount)
        assertEquals("en", idleMachine.state.languageCode)
        assertEquals(42L, idleMachine.state.totalUptimeSeconds)

        // 測試 JSON 翻譯資源讀取與角色系列分類
        assertEquals("Settings", I18n.t("menu.settings", "en"))
        assertEquals("設定", I18n.t("menu.settings", "zh_TW"))
        assertEquals(SkinSeries.AHCHA, PetSkinRegistry.seriesFor("tea_egg"))
        assertTrue(PetSkinRegistry.optionsBySeries(SkinSeries.SILVER_PALACE, emptySet()).isNotEmpty())
        assertEquals("Silver Palace", I18n.t("series.silver_palace", "en"))
        assertTrue(PetSkinRegistry.optionsBySeries(SkinSeries.ENDFIELD, emptySet()).isNotEmpty())
        assertEquals(OfflineActivityResumeMode.ASK, idleMachine.state.offlineActivityResumeMode)

        idleMachine.setOwnerProfile("夜芷冰", "05-25")
        idleMachine.setVolumes(0.8f, 0.6f, 0.5f)
        idleMachine.setTheme("crimson_sunset", customPrimaryHex = 0xFFE35252L)
        assertEquals("夜芷冰", idleMachine.state.ownerName)
        assertEquals("05-25", idleMachine.state.ownerBirthday)
        assertEquals(0.8f, idleMachine.state.masterVolume)
        assertEquals(0.6f, idleMachine.state.petSoundVolume)
        assertEquals(0.5f, idleMachine.state.uiSoundVolume)
        assertEquals("crimson_sunset", idleMachine.state.themeId)

        // 測試主人生日與節日彩蛋（每年／每節日只發放一次）
        val brothBeforeBirthday = idleMachine.state.broth
        val giftsBeforeBirthday = idleMachine.state.pendingGifts
        val bdayEvent = idleMachine.checkSpecialDateEvent(year = 2026, month = 5, day = 25)
        assertTrue(bdayEvent.isBirthday)
        assertTrue(bdayEvent.grantedGiftBox)
        assertEquals(100, bdayEvent.grantedBroth)
        assertEquals(brothBeforeBirthday + 100, idleMachine.state.broth)
        assertEquals(giftsBeforeBirthday + 1, idleMachine.state.pendingGifts)

        val repeatBday = idleMachine.checkSpecialDateEvent(year = 2026, month = 5, day = 25)
        assertTrue(repeatBday.isBirthday)
        assertFalse(repeatBday.grantedGiftBox)
        assertEquals(0, repeatBday.grantedBroth)

        val xmasEvent = idleMachine.checkSpecialDateEvent(year = 2026, month = 12, day = 25)
        assertEquals("christmas", xmasEvent.holiday?.id)
        assertEquals(88, xmasEvent.grantedBroth)
        assertEquals(0, idleMachine.checkSpecialDateEvent(year = 2026, month = 12, day = 25).grantedBroth)

        // 測試成就解鎖與圖鑑收集追蹤
        idleMachine.recordInputActivity(1)
        val unlocked = idleMachine.checkAndUnlockAchievements()
        assertTrue(unlocked.any { it.id == "first_poke" })
        assertTrue("first_poke" in idleMachine.state.unlockedAchievements)
        assertTrue(idleMachine.checkAndUnlockAchievements().none { it.id == "first_poke" })
    }
}
