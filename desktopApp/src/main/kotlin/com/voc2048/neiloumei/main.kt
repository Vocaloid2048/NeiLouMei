package com.voc2048.neiloumei

import com.voc2048.neiloumei.core.dialogue.DialogueTrigger
import com.voc2048.neiloumei.core.dialogue.PetDialogueRules
import androidx.compose.ui.graphics.toComposeImageBitmap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.economy.GiftReward
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.addon.AddonActivityInfo
import com.voc2048.neiloumei.addon.AddonExpeditionInfo
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.AddonMediaState
import com.voc2048.neiloumei.addon.AddonStateSnapshot
import com.voc2048.neiloumei.addon.AddonSystemStats
import com.voc2048.neiloumei.addon.AddonThemeColors
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.save.SaveSnapshot
import com.voc2048.neiloumei.core.state.PetStateMachine
import com.voc2048.neiloumei.mod.DesktopModLoader
import com.voc2048.neiloumei.mod.JarAddonManager
import com.voc2048.neiloumei.save.AppDataPaths
import com.voc2048.neiloumei.save.DatSaveRepository
import com.voc2048.neiloumei.save.DesktopBackupManager
import com.voc2048.neiloumei.platform.DEFAULT_DISCORD_APP_ID
import com.voc2048.neiloumei.platform.DesktopAutoStart
import com.voc2048.neiloumei.platform.DesktopInputEdgeCounter
import com.voc2048.neiloumei.platform.DesktopSoundEngine
import com.voc2048.neiloumei.platform.DesktopSystemProbe
import com.voc2048.neiloumei.platform.DiscordIpcClient
import com.voc2048.neiloumei.platform.SystemClock
import com.voc2048.neiloumei.tray.PetTray
import com.voc2048.neiloumei.tray.createPetBufferedImage
import com.voc2048.neiloumei.ui.AppThemeRegistry
import com.voc2048.neiloumei.ui.CategoryPopupDialog
import com.voc2048.neiloumei.ui.GiftRewardDialog
import com.voc2048.neiloumei.ui.MenuCategory
import com.voc2048.neiloumei.ui.OfflineSummaryDialog
import com.voc2048.neiloumei.ui.PetHoverMenu
import com.voc2048.neiloumei.ui.RenameDialog
import com.voc2048.neiloumei.window.BASE_PET_SIZE_DP
import com.voc2048.neiloumei.window.DesktopOs
import com.voc2048.neiloumei.window.PetWindowHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.awt.Taskbar
import java.awt.Window

fun main() {
    System.setProperty("skiko.renderApi", "SOFTWARE")

    // macOS: 不設 UIElement，並將 Dock 圖示設為阿茶、確保視窗可被 Discord 擷取
    if (DesktopOs.isMac && Taskbar.isTaskbarSupported()) {
        runCatching {
            val tb = Taskbar.getTaskbar()
            if (tb.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                tb.iconImage = createPetBufferedImage(128)
            }
        }
    }

    application {
        val saveRepo = remember {
            DatSaveRepository(
                saveFile = AppDataPaths.defaultSaveFile(),
                legacyDbFile = AppDataPaths.defaultDbFile(),
            )
        }
        val discordClient = remember { DiscordIpcClient() }
        val inputCounter = remember { DesktopInputEdgeCounter() }
        val soundEngine = remember { DesktopSoundEngine() }
        val jarAddonManager = remember { JarAddonManager() }
        var offlineSummary by remember { mutableStateOf<OfflineSummary?>(null) }
        val stateMachine = remember {
            val loaded = saveRepo.load()
            PetStateMachine(SystemClock, loaded?.toPetState()).also { machine ->
                if (loaded != null) {
                    offlineSummary = machine.settleOfflineSession()
                }
            }
        }
        var loadedMods by remember { mutableStateOf(DesktopModLoader.scanAndLoad()) }
        var jarAddons by remember { mutableStateOf(jarAddonManager.allLoaded()) }
        var petState by remember { mutableStateOf(stateMachine.state) }
        var nowMs by remember { mutableLongStateOf(SystemClock.nowMs()) }
        var userVisible by remember { mutableStateOf(true) }
        var hiddenByFullscreen by remember { mutableStateOf(false) }
        var activePopupCategory by remember { mutableStateOf<MenuCategory?>(null) }
        var showRenameDialog by remember { mutableStateOf(false) }
        var discordEnabled by remember { mutableStateOf(true) }
        var discordStatus by remember { mutableStateOf(discordClient.statusText) }
        var autoStartEnabled by remember { mutableStateOf(DesktopAutoStart.isEnabled()) }
        var idleSeconds by remember { mutableDoubleStateOf(0.0) }
        var petWindowRef by remember { mutableStateOf<Window?>(null) }
        var giftToastText by remember { mutableStateOf<String?>(null) }
        var bubbleText by remember { mutableStateOf<String?>(null) }
        var pendingGiftReward by remember { mutableStateOf<GiftReward?>(null) }
        var beatPulse by remember { mutableFloatStateOf(0f) }
        var isHoverMenuPinned by remember { mutableStateOf(false) }
        var addonSystemStats by remember { mutableStateOf<AddonSystemStats?>(null) }
        var addonMediaState by remember { mutableStateOf<AddonMediaState?>(null) }
        var mediaCommandHandler by remember { mutableStateOf<((String) -> Unit)?>(null) }

        LaunchedEffect(giftToastText) {
            if (giftToastText != null) {
                delay(3_200L)
                giftToastText = null
            }
        }
        LaunchedEffect(bubbleText) {
            if (bubbleText != null) {
                delay(4_000L)
                bubbleText = null
            }
        }

        val persistNow = {
            saveRepo.save(SaveSnapshot.fromPetState(stateMachine.state, SystemClock.nowMs()))
        }
        val exitWithSave = {
            persistNow()
            discordClient.disconnect()
            soundEngine.shutdown()
            exitApplication()
        }

        LaunchedEffect(petState.soundMuted, petState.masterVolume, petState.petSoundVolume, petState.uiSoundVolume, petState.disabledModIds) {
            soundEngine.muted = petState.soundMuted
            soundEngine.masterVolume = petState.masterVolume
            soundEngine.petVolume = petState.petSoundVolume
            soundEngine.uiVolume = petState.uiSoundVolume
            soundEngine.disabledModIds = petState.disabledModIds
        }
        DisposableEffect(Unit) {
            val spriteCache = java.util.concurrent.ConcurrentHashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
            ModRegistry.spriteImageLoader = { path ->
                spriteCache[path] ?: runCatching {
                    java.io.File(path).takeIf { it.exists() && it.isFile }?.let { f ->
                        javax.imageio.ImageIO.read(f)?.toComposeImageBitmap()
                    }
                }.getOrNull()?.also { spriteCache[path] = it }
            }
            onDispose {
                ModRegistry.spriteImageLoader = null
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                discordClient.disconnect()
                soundEngine.shutdown()
            }
        }

        val windowState = rememberWindowState(
            size = DpSize(BASE_PET_SIZE_DP.dp, BASE_PET_SIZE_DP.dp),
            position = WindowPosition(Alignment.BottomEnd),
        )

        LaunchedEffect(discordEnabled) {
            if (discordEnabled) {
                withContext(Dispatchers.IO) {
                    discordClient.updatePresence(DEFAULT_DISCORD_APP_ID, petState)
                }
                discordStatus = discordClient.statusText
            } else {
                discordClient.disconnect()
                discordStatus = discordClient.statusText
            }
        }

        // 30ms 誠實按鍵／滑鼠邊緣計數：按下瞬間更新、長按只算一次、滾輪不算，打滿 100 字額外 +1 滷汁
        val effectiveLang = I18n.effectiveLanguage(
            savedCode = petState.languageCode,
            sysLanguage = java.util.Locale.getDefault().language,
            sysCountry = java.util.Locale.getDefault().country,
            sysScript = java.util.Locale.getDefault().script,
        )
        val todayDate = java.time.LocalDate.now()
        val isBirthdayToday = PetDialogueRules.isOwnerBirthday(petState.ownerBirthday, todayDate.monthValue, todayDate.dayOfMonth)
        val showBubble: (DialogueTrigger, String?, Int) -> Unit = { trigger, holidayId, grantedBroth ->
            if (stateMachine.state.speechBubbleEnabled) {
                val modLines = ModRegistry.activeCustomDialogues(trigger, stateMachine.state.disabledModIds)
                val seed = (SystemClock.nowMs() % 1000L).toInt()
                val raw = if (modLines.isNotEmpty() && seed % 2 == 0) {
                    modLines[seed % modLines.size]
                } else {
                    val key = PetDialogueRules.dialogueKey(trigger, seed, holidayId)
                    I18n.t(key, effectiveLang)
                }
                bubbleText = raw
                    .replace("{0}", stateMachine.state.ownerName.ifBlank { "主人" })
                    .replace("{1}", "$grantedBroth")
            }
        }

        val activeTheme = AppThemeRegistry.resolve(
            themeId = petState.themeId,
            customPrimaryHex = petState.customThemePrimaryHex,
            customSecondaryHex = petState.customThemeSecondaryHex,
            customBackgroundHex = petState.customThemeBackgroundHex,
            customCardHex = petState.customThemeCardHex,
        )
        val addonHost = remember(effectiveLang, activeTheme) {
            object : AddonHostContext {
                override fun snapshot(): AddonStateSnapshot {
                    val s = stateMachine.state
                    return AddonStateSnapshot(
                        petName = s.petName,
                        level = s.levelProgress.level,
                        broth = s.broth,
                        temperature = s.temperature,
                        mood = s.mood,
                        langCode = effectiveLang,
                        weekStartsOnSunday = s.weekStartsOnSunday,
                        isActivityActive = s.activeExpedition != null,
                        theme = AddonThemeColors(
                            primary = activeTheme.primary,
                            secondary = activeTheme.secondary,
                            background = activeTheme.background,
                            card = activeTheme.card,
                            onPrimary = activeTheme.onPrimary,
                            onCard = activeTheme.onCard,
                            mutedOnCard = activeTheme.mutedOnCard,
                            borderColor = activeTheme.borderColor,
                        ),
                    )
                }

                override fun availableActivities(): List<AddonActivityInfo> =
                    ActivityType.entries.map {
                        AddonActivityInfo(it.id, I18n.t("act.${it.id}", effectiveLang), it.brothPerMin, it.isEndless)
                    }

                override fun availableExpeditions(): List<AddonExpeditionInfo> =
                    ExpeditionLocation.entries.map {
                        AddonExpeditionInfo(it.id, I18n.t("exp.${it.id}", effectiveLang), it.minTemp, it.costBroth, it.durationsMinutes.firstOrNull() ?: 60)
                    }

                override fun startActivity(activityId: String, durationMin: Int, multiplier: Int, overrideActive: Boolean): Boolean {
                    val act = ActivityType.entries.firstOrNull { it.id == activityId } ?: return false
                    if (overrideActive && stateMachine.state.activeExpedition != null) {
                        stateMachine.recallExpeditionEarly()
                    }
                    val ok = stateMachine.startActivity(act, durationMin, multiplier)
                    if (ok) {
                        petState = stateMachine.state
                        persistNow()
                    }
                    return ok
                }

                override fun startExpedition(locationId: String, durationMin: Int, overrideActive: Boolean): Boolean {
                    val loc = ExpeditionLocation.entries.firstOrNull { it.id == locationId } ?: return false
                    if (overrideActive && stateMachine.state.activeExpedition != null) {
                        stateMachine.recallExpeditionEarly()
                    }
                    val ok = stateMachine.startExpedition(loc, durationMin)
                    if (ok) {
                        petState = stateMachine.state
                        persistNow()
                    }
                    return ok
                }

                override fun stopActivityEarly() {
                    stateMachine.recallExpeditionEarly()
                    petState = stateMachine.state
                    persistNow()
                }

                override fun grantBroth(amount: Int) {
                    if (amount > 0) {
                        stateMachine.earnBroth(amount)
                        petState = stateMachine.state
                        persistNow()
                    }
                }

                override fun showBubble(text: String) {
                    if (stateMachine.state.speechBubbleEnabled) bubbleText = text
                }

                override fun showToast(text: String) {
                    giftToastText = text
                }

                override fun i18n(key: String): String = I18n.t(key, effectiveLang)

                override fun readAddonData(fileName: String): String? {
                    val f = java.io.File(DesktopModLoader.modsDirectory(), "addon_data/$fileName")
                    return if (f.exists() && f.isFile) runCatching { f.readText() }.getOrNull() else null
                }

                override fun writeAddonData(fileName: String, content: String) {
                    val f = java.io.File(DesktopModLoader.modsDirectory(), "addon_data/$fileName")
                    f.parentFile?.mkdirs()
                    runCatching { f.writeText(content) }
                }

                override fun setBeatPulse(intensity: Float) {
                    beatPulse = intensity.coerceIn(0f, 1f)
                }

                override fun updateSystemStats(stats: AddonSystemStats?) {
                    addonSystemStats = stats
                }

                override fun updateMediaState(media: AddonMediaState?, onCommand: ((String) -> Unit)?) {
                    addonMediaState = media
                    mediaCommandHandler = onCommand
                }
            }
        }

        LaunchedEffect(Unit) {
            while (isActive) {
                val counts = inputCounter.pollNewPresses(includeController = stateMachine.state.controllerInputEnabled)
                if (counts.total > 0) {
                    stateMachine.recordInputActivity(counts.total)
                    if (counts.keyPresses > 0) {
                        stateMachine.recordKeystrokes(counts.keyPresses)
                    }
                    petState = stateMachine.state
                }
                delay(30)
            }
        }

        LaunchedEffect(Unit) {
            var probeTicks = 0
            var lastPresenceCheckMs = SystemClock.nowMs()
            var lastAutoBackupMs = SystemClock.nowMs()
            var uptimeAccumMs = 0L
            var lastUptimeCheckMs = SystemClock.nowMs()
            while (isActive) {
                nowMs = SystemClock.nowMs()
                uptimeAccumMs += (nowMs - lastUptimeCheckMs).coerceAtLeast(0L)
                lastUptimeCheckMs = nowMs
                if (uptimeAccumMs >= 10_000L) {
                    val addSec = uptimeAccumMs / 1000L
                    uptimeAccumMs %= 1000L
                    stateMachine.addUptimeSeconds(addSec)
                }
                val backupIntervalMin = stateMachine.state.autoBackupIntervalMinutes
                if (backupIntervalMin > 0 && nowMs - lastAutoBackupMs >= backupIntervalMin * 60_000L) {
                    lastAutoBackupMs = nowMs
                    withContext(Dispatchers.IO) {
                        DesktopBackupManager.createBackup(
                            state = stateMachine.state,
                            customPrefix = "auto",
                            maxBackups = stateMachine.state.maxBackupCount,
                        )
                    }
                }
                petState = stateMachine.tick()
                stateMachine.checkExpeditionCompletion(rollFraction = ((nowMs % 100) / 100.0))?.let {
                    petState = stateMachine.state
                    showBubble(DialogueTrigger.ACTIVITY_DONE, null, 0)
                    persistNow()
                }
                if (probeTicks > 0 && probeTicks % 300 == 0 && bubbleText == null) {
                    when {
                        petState.temperature < 25.0 -> showBubble(DialogueTrigger.LOW_HEAT, null, 0)
                        petState.mood < 0 -> showBubble(DialogueTrigger.LOW_MOOD, null, 0)
                    }
                }
                if (probeTicks % 20 == 0) {
                    val unlockedNow = stateMachine.checkAndUnlockAchievements()
                    if (unlockedNow.isNotEmpty()) {
                        petState = stateMachine.state
                        val firstAch = I18n.t("ach.${unlockedNow.first().id}.title", effectiveLang)
                        giftToastText = I18n.t("codex.ach_unlocked_toast", effectiveLang).replace("{0}", firstAch)
                        persistNow()
                    }
                }
                if (probeTicks % 7 == 0) {
                    val elapsedPresenceMs = (nowMs - lastPresenceCheckMs).coerceAtLeast(0L)
                    lastPresenceCheckMs = nowMs
                    idleSeconds = DesktopSystemProbe.getIdleSeconds()
                    stateMachine.recordPresenceTick(idleSeconds, elapsedPresenceMs)
                    val localNow = java.time.ZonedDateTime.now()
                    stateMachine.checkAndRunScheduledTasks(
                        currentHour = localNow.hour,
                        currentMinute = localNow.minute,
                        epochDay = localNow.toLocalDate().toEpochDay(),
                        dayOfWeek = localNow.dayOfWeek.value,
                    )?.let { result ->
                        if (result.executed) {
                            giftToastText = "日程觸發：${result.entry.formattedTime}"
                        }
                    }
                    petState = stateMachine.state
                    hiddenByFullscreen = DesktopSystemProbe.isFullscreenAppActive(petWindowRef)
                    jarAddonManager.tickAll(addonHost, nowMs, stateMachine.state.disabledModIds)
                }
                if (probeTicks % 33 == 0 && discordEnabled) {
                    withContext(Dispatchers.IO) {
                        discordClient.updatePresence(DEFAULT_DISCORD_APP_ID, petState)
                    }
                    discordStatus = discordClient.statusText
                }
                if (probeTicks % 55 == 0 && petState.temperatureTier == TemperatureTier.BOILING) {
                    soundEngine.playBubbleSoft()
                }
                if (probeTicks % 67 == 0) {
                    persistNow()
                }
                probeTicks++
                delay(150)
            }
        }

        val doStoke = {
            if (stateMachine.stoke()) {
                petState = stateMachine.state
                persistNow()
            }
        }
        val doUseCharcoal = {
            if (stateMachine.useCharcoal()) {
                petState = stateMachine.state
                persistNow()
            }
        }
        val doRename: (String) -> Unit = { newName ->
            petState = stateMachine.rename(newName)
            persistNow()
        }

        LaunchedEffect(petState.ownerBirthday) {
            val d = java.time.LocalDate.now()
            val ev = stateMachine.checkSpecialDateEvent(d.year, d.monthValue, d.dayOfMonth)
            petState = stateMachine.state
            val holiday = ev.holiday
            when {
                ev.isBirthday -> showBubble(DialogueTrigger.BIRTHDAY, null, ev.grantedBroth)
                holiday != null -> showBubble(DialogueTrigger.HOLIDAY, holiday.id, ev.grantedBroth)
                bubbleText == null -> showBubble(DialogueTrigger.GREETING, null, 0)
            }
        }

        PetTray(
            petName = petState.petName,
            temperature = petState.temperature,
            broth = petState.broth,
            idleSeconds = idleSeconds,
            userVisible = userVisible,
            scheduleEnabled = ModRegistry.isScheduleEnabled(petState.disabledModIds),
            onOpenCategory = { category -> activePopupCategory = category },
            onToggleVisible = { userVisible = !userVisible },
            onResetPosition = {
                userVisible = true
                windowState.position = WindowPosition(Alignment.BottomEnd)
            },
            onExit = exitWithSave,
        )

        val gameModeActive = petState.gameModeEnabled || (petState.autoGameModeOnFullscreen && hiddenByFullscreen)
        LaunchedEffect(gameModeActive) {
            soundEngine.gameModePaused = gameModeActive
        }
        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                jarAddonManager.ensureBundledAddonsExtracted(DesktopModLoader.modsDirectory())
                jarAddonManager.reloadAll(DesktopModLoader.modsDirectory(), addonHost, stateMachine.state.disabledModIds)
            }
            jarAddons = jarAddonManager.allLoaded()
        }
        val petCardTheme = com.voc2048.neiloumei.ui.PetCardTheme(
            card = activeTheme.card,
            onCard = activeTheme.onCard,
            mutedOnCard = activeTheme.mutedOnCard,
            primary = activeTheme.primary,
            onPrimary = activeTheme.onPrimary,
            secondary = activeTheme.secondary,
            borderColor = activeTheme.borderColor,
            background = activeTheme.background,
        )
        val sysmonEnabled = "builtin.system_monitor" !in petState.disabledModIds
        val musicEnabled = "builtin.music_rhythm" !in petState.disabledModIds
        val visibleSysStats = if (sysmonEnabled) addonSystemStats else null
        val visibleMedia = if (musicEnabled) addonMediaState else null
        val hasFourthBar = (petState.activeExpedition?.let { !it.isEndless } == true) || petState.chilledThrough
        PetWindowHost(
            langCode = effectiveLang,
            visible = userVisible && !gameModeActive,
            petScale = petState.petScale,
            alwaysOnTop = petState.alwaysOnTop && (!hiddenByFullscreen || petState.alwaysOnTopInFullscreen),
            hoverOpacity = petState.hoverOpacity,
            hoverFadeSeconds = petState.hoverFadeSeconds,
            toastText = giftToastText,
            bubbleText = bubbleText,
            hasFourthBar = hasFourthBar,
            hasSystemStats = visibleSysStats != null,
            isHoverMenuPinned = isHoverMenuPinned,
            windowState = windowState,
            onWindowReady = { petWindowRef = it },
            onHoverChanged = { hovered -> petState = stateMachine.onHoverChanged(hovered) },
            onPoke = {
                stateMachine.poke()
                petState = stateMachine.state
                soundEngine.playPoke()
                showBubble(DialogueTrigger.POKE, null, 0)
            },
            onDragStart = { petState = stateMachine.startDrag() },
            onDragEnd = { petState = stateMachine.endDrag() },
            onCloseRequest = exitWithSave,
            hoverMenuContent = { menuVisible ->
                PetHoverMenu(
                    visible = menuVisible,
                    state = petState,
                    nowMs = nowMs,
                    langCode = effectiveLang,
                    cardTheme = petCardTheme,
                    isPinned = isHoverMenuPinned,
                    onTogglePin = { isHoverMenuPinned = !isHoverMenuPinned },
                    systemStats = visibleSysStats?.let { st ->
                        com.voc2048.neiloumei.ui.HoverSystemStats(
                            cpuPercent = st.cpuPercent,
                            cpuTempC = st.cpuTempC,
                            ramUsedGb = st.ramUsedGb,
                            ramTotalGb = st.ramTotalGb,
                            gpuPercent = st.gpuPercent,
                            gpuTempC = st.gpuTempC,
                            vramUsedGb = st.vramUsedGb,
                            vramTotalGb = st.vramTotalGb,
                        )
                    },
                    onOpenCategory = { category -> activePopupCategory = category },
                    onOpenGift = {
                        val reward = stateMachine.openGift(seed = (nowMs % 1000).toInt())
                        if (reward != null) {
                            petState = stateMachine.state
                            pendingGiftReward = reward
                            soundEngine.playGift()
                            persistNow()
                        }
                    },
                )
            },
        ) {
            App(
                state = petState,
                nowMs = nowMs,
                langCode = effectiveLang,
                cardTheme = petCardTheme,
                isBirthdayToday = isBirthdayToday,
                beatPulse = if (musicEnabled) beatPulse else 0f,
                mediaInfo = visibleMedia?.let { m ->
                    com.voc2048.neiloumei.ui.HoverMediaInfo(
                        title = m.title,
                        artist = m.artist,
                        sourceApp = m.sourceApp,
                        isPlaying = m.isPlaying,
                    )
                },
                onMediaCommand = { cmd -> mediaCommandHandler?.invoke(cmd) },
                onStopActivity = {
                    stateMachine.recallExpeditionEarly()
                    petState = stateMachine.state
                    persistNow()
                },
            )
        }

        activePopupCategory?.let { category ->
            CategoryPopupDialog(
                initialCategory = category,
                state = petState,
                nowMs = nowMs,
                petScale = petState.petScale,
                theme = activeTheme,
                discordEnabled = discordEnabled,
                discordStatus = discordStatus,
                autoStartEnabled = autoStartEnabled,
                loadedMods = loadedMods,
                jarAddons = jarAddons,
                jarAddonManager = jarAddonManager,
                addonHost = addonHost,
                onToggleAutoFeed = { enabled ->
                    petState = stateMachine.setAutoHeatEnabled(enabled)
                    persistNow()
                },
                onToggleAutoBuyNecessities = { enabled ->
                    petState = stateMachine.setAutoBuyNecessitiesEnabled(enabled)
                    persistNow()
                },
                onToggleAutoBuyGift = { enabled ->
                    petState = stateMachine.setAutoBuyGiftEnabled(enabled)
                    persistNow()
                },
                onToggleStar = { itemId ->
                    petState = stateMachine.toggleStarItem(itemId)
                },
                onBuyItem = { itemId, qty ->
                    if (stateMachine.buyItem(itemId, qty)) {
                        petState = stateMachine.state
                        persistNow()
                    }
                },
                onUseItem = { itemId, qty ->
                    if (stateMachine.useItem(itemId, qty) > 0) {
                        petState = stateMachine.state
                        soundEngine.playStoke()
                        showBubble(DialogueTrigger.FEED, null, 0)
                        persistNow()
                    }
                },
                onStartActivity = { activity, durationMin, multiplier ->
                    if (stateMachine.startActivity(activity, durationMin, multiplier)) {
                        petState = stateMachine.state
                        persistNow()
                    }
                },
                onStartCustomActivity = { modAct, durationMin, multiplier ->
                    if (stateMachine.startCustomActivity(modAct, durationMin, multiplier)) {
                        petState = stateMachine.state
                        persistNow()
                    }
                },
                onStartExpedition = { loc, durationMin ->
                    if (stateMachine.startExpedition(loc, durationMin)) {
                        petState = stateMachine.state
                        persistNow()
                    }
                },
                onRecallExpedition = {
                    stateMachine.recallExpeditionEarly()
                    petState = stateMachine.state
                    persistNow()
                },
                onReviveWithBroth = {
                    if (stateMachine.reviveWithBroth()) {
                        petState = stateMachine.state
                        persistNow()
                    }
                },
                onChangePetScale = { newScale ->
                    petState = stateMachine.setPetScale(newScale)
                    persistNow()
                },
                onToggleDiscord = { enabled -> discordEnabled = enabled },
                onSelectSkin = { skinId ->
                    petState = stateMachine.selectCharacterSkin(skinId)
                    persistNow()
                },
                onSelectContainer = { containerId ->
                    petState = stateMachine.selectContainer(containerId)
                    persistNow()
                },
                onEquipAccessory = { slot, itemId ->
                    petState = stateMachine.equipAccessory(slot, itemId)
                    persistNow()
                },
                onToggleMod = { modId, enabled ->
                    petState = stateMachine.setModEnabled(modId, enabled)
                    jarAddonManager.onModToggled(modId, enabled, addonHost)
                    persistNow()
                },
                onRescanMods = {
                    loadedMods = DesktopModLoader.scanAndLoad()
                    jarAddonManager.reloadAll(DesktopModLoader.modsDirectory(), addonHost, stateMachine.state.disabledModIds)
                    jarAddons = jarAddonManager.allLoaded()
                },
                onRestoreState = { restored ->
                    petState = stateMachine.restoreState(restored)
                    persistNow()
                },
                onSaveOwnerProfile = { name, birthday ->
                    petState = stateMachine.setOwnerProfile(name, birthday)
                    persistNow()
                },
                onChangeVolumes = { master, pet, ui ->
                    petState = stateMachine.setVolumes(master, pet, ui)
                    persistNow()
                },
                onChangeFpsCap = { fps ->
                    petState = stateMachine.setFpsCap(fps)
                    persistNow()
                },
                onToggleAlwaysOnTop = { enabled ->
                    petState = stateMachine.setAlwaysOnTop(enabled)
                    persistNow()
                },
                onToggleAlwaysOnTopInFullscreen = { enabled ->
                    petState = stateMachine.setAlwaysOnTopInFullscreen(enabled)
                    persistNow()
                },
                onChangeHoverOpacity = { opacity ->
                    petState = stateMachine.setHoverOpacity(opacity)
                    persistNow()
                },
                onChangeHoverFadeSeconds = { seconds ->
                    petState = stateMachine.setHoverFadeSeconds(seconds)
                    persistNow()
                },
                onChangeBackupInterval = { mins ->
                    petState = stateMachine.setAutoBackupIntervalMinutes(mins)
                    persistNow()
                },
                onChangeMaxBackupCount = { count ->
                    petState = stateMachine.setMaxBackupCount(count)
                    persistNow()
                },
                onChangeLanguageCode = { code ->
                    petState = stateMachine.setLanguageCode(code)
                    persistNow()
                },
                onSelectTheme = { themeId, pHex, sHex, bHex, cHex ->
                    petState = stateMachine.setTheme(themeId, pHex, sHex, bHex, cHex)
                    persistNow()
                },
                onToggleGameMode = { enabled ->
                    petState = stateMachine.setGameModeEnabled(enabled)
                    persistNow()
                },
                onToggleAutoGameModeFullscreen = { enabled ->
                    petState = stateMachine.setAutoGameModeOnFullscreen(enabled)
                    persistNow()
                },
                onToggleWeekStartsOnSunday = { startsOnSunday ->
                    petState = stateMachine.setWeekStartsOnSunday(startsOnSunday)
                    persistNow()
                },
                onChangeOfflineResumeMode = { mode ->
                    petState = stateMachine.setOfflineActivityResumeMode(mode)
                    persistNow()
                },
                onToggleSpeechBubble = { enabled ->
                    petState = stateMachine.setSpeechBubbleEnabled(enabled)
                    if (!enabled) bubbleText = null
                    persistNow()
                },
                onToggleControllerInput = { enabled ->
                    petState = stateMachine.setControllerInputEnabled(enabled)
                    persistNow()
                },
                onChangeHoverMenuCategories = { categories ->
                    petState = stateMachine.setHoverMenuCategories(categories)
                    persistNow()
                },
                onToggleReceiveBetaUpdates = { enabled ->
                    petState = stateMachine.setReceiveBetaUpdates(enabled)
                    persistNow()
                },
                onRequestAppExitForUpdate = exitWithSave,
                onUpsertSchedule = { entry ->
                    stateMachine.upsertScheduleEntry(entry)
                    val localNow = java.time.ZonedDateTime.now()
                    stateMachine.checkAndRunActiveSlotNow(
                        currentHour = localNow.hour,
                        currentMinute = localNow.minute,
                        epochDay = localNow.toLocalDate().toEpochDay(),
                        dayOfWeek = localNow.dayOfWeek.value,
                    )?.let { res ->
                        if (res.executed) giftToastText = "日程立即開始：${res.entry.formattedTime}"
                    }
                    petState = stateMachine.state
                    persistNow()
                },
                onReplaceSchedule = { entries ->
                    stateMachine.replaceScheduleEntries(entries)
                    val localNow = java.time.ZonedDateTime.now()
                    stateMachine.checkAndRunActiveSlotNow(
                        currentHour = localNow.hour,
                        currentMinute = localNow.minute,
                        epochDay = localNow.toLocalDate().toEpochDay(),
                        dayOfWeek = localNow.dayOfWeek.value,
                    )?.let { res ->
                        if (res.executed) giftToastText = "日程立即開始：${res.entry.formattedTime}"
                    }
                    petState = stateMachine.state
                    persistNow()
                },
                onRemoveSchedule = { id ->
                    petState = stateMachine.removeScheduleEntry(id)
                    persistNow()
                },
                onToggleSchedule = { id, enabled ->
                    petState = stateMachine.toggleScheduleEntry(id, enabled)
                    persistNow()
                },
                onToggleAutoStart = { enabled ->
                    if (DesktopAutoStart.setEnabled(enabled)) {
                        autoStartEnabled = enabled
                    }
                },
                onRename = doRename,
                onHide = { userVisible = false },
                onExit = exitWithSave,
                onDismiss = { activePopupCategory = null },
            )
        }

        offlineSummary?.let { summary ->
            OfflineSummaryDialog(
                petName = petState.petName,
                summary = summary,
                theme = activeTheme,
                langCode = effectiveLang,
                onResumeInterrupted = {
                    petState = stateMachine.resumeInterruptedActivity()
                    persistNow()
                },
                onSettleInterrupted = {
                    petState = stateMachine.settleInterruptedActivity()
                    persistNow()
                },
                onDismiss = { offlineSummary = null },
            )
        }

        pendingGiftReward?.let { reward ->
            GiftRewardDialog(
                petName = petState.petName,
                reward = reward,
                theme = activeTheme,
                langCode = effectiveLang,
                onDismiss = { pendingGiftReward = null },
            )
        }

        if (showRenameDialog) {
            RenameDialog(
                currentName = petState.petName,
                theme = activeTheme,
                onConfirm = { newName ->
                    doRename(newName)
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false },
            )
        }
    }
}
