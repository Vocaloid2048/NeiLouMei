package com.voc2048.neiloumei

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.save.SaveSnapshot
import com.voc2048.neiloumei.core.state.PetStateMachine
import com.voc2048.neiloumei.platform.DesktopSystemProbe
import com.voc2048.neiloumei.platform.DiscordIpcClient
import com.voc2048.neiloumei.platform.SystemClock
import com.voc2048.neiloumei.save.AppDataPaths
import com.voc2048.neiloumei.save.SqliteSaveRepository
import com.voc2048.neiloumei.tray.PetTray
import com.voc2048.neiloumei.ui.CategoryPopupDialog
import com.voc2048.neiloumei.ui.MenuCategory
import com.voc2048.neiloumei.ui.OfflineSummaryDialog
import com.voc2048.neiloumei.ui.RenameDialog
import com.voc2048.neiloumei.ui.StreamPetWindow
import com.voc2048.neiloumei.window.HOST_HEIGHT_DP
import com.voc2048.neiloumei.window.HOST_WIDTH_DP
import com.voc2048.neiloumei.window.PetWindowHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.awt.Window

fun main() {
    // macOS: 隱藏 Dock 圖示，僅保留選單列托盤 (必須在 AWT 初始化前設定)
    System.setProperty("apple.awt.UIElement", "true")

    application {
        val saveRepo = remember { SqliteSaveRepository(AppDataPaths.defaultDbFile()) }
        val discordClient = remember { DiscordIpcClient() }
        var offlineSummary by remember { mutableStateOf<OfflineSummary?>(null) }
        val stateMachine = remember {
            val loaded = saveRepo.load()
            PetStateMachine(SystemClock, loaded?.toPetState()).also { machine ->
                if (loaded != null) {
                    offlineSummary = machine.settleOfflineSession()
                }
            }
        }
        var petState by remember { mutableStateOf(stateMachine.state) }
        var userVisible by remember { mutableStateOf(true) }
        var hiddenByFullscreen by remember { mutableStateOf(false) }
        var activePopupCategory by remember { mutableStateOf<MenuCategory?>(null) }
        var showRenameDialog by remember { mutableStateOf(false) }
        var streamWindowOpen by remember { mutableStateOf(false) }
        var discordEnabled by remember { mutableStateOf(false) }
        var discordClientId by remember { mutableStateOf("") }
        var idleSeconds by remember { mutableDoubleStateOf(0.0) }
        var petWindowRef by remember { mutableStateOf<Window?>(null) }

        val persistNow = {
            saveRepo.save(SaveSnapshot.fromPetState(stateMachine.state, SystemClock.nowMs()))
        }
        val exitWithSave = {
            persistNow()
            discordClient.disconnect()
            exitApplication()
        }

        DisposableEffect(Unit) {
            onDispose { discordClient.disconnect() }
        }

        val windowState = rememberWindowState(
            size = DpSize(HOST_WIDTH_DP.dp, HOST_HEIGHT_DP.dp),
            position = WindowPosition(Alignment.BottomEnd),
        )

        LaunchedEffect(Unit) {
            var probeTicks = 0
            var lastPresenceCheckMs = SystemClock.nowMs()
            while (isActive) {
                petState = stateMachine.tick()
                if (probeTicks % 7 == 0) {
                    val now = SystemClock.nowMs()
                    val elapsedPresenceMs = (now - lastPresenceCheckMs).coerceAtLeast(0L)
                    lastPresenceCheckMs = now
                    idleSeconds = DesktopSystemProbe.getIdleSeconds()
                    stateMachine.recordPresenceTick(idleSeconds, elapsedPresenceMs)
                    petState = stateMachine.state
                    hiddenByFullscreen = DesktopSystemProbe.isFullscreenAppActive(petWindowRef)
                }
                if (probeTicks % 33 == 0 && discordEnabled) {
                    withContext(Dispatchers.IO) {
                        discordClient.updatePresence(discordClientId, petState)
                    }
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
        val doBuyCharcoal = {
            if (stateMachine.buyCharcoal()) {
                petState = stateMachine.state
                persistNow()
            }
        }
        val doFeedSnack = {
            if (stateMachine.feedSnack()) {
                petState = stateMachine.state
                persistNow()
            }
        }
        val doRename: (String) -> Unit = { newName ->
            petState = stateMachine.rename(newName)
            persistNow()
        }

        PetTray(
            petName = petState.petName,
            temperature = petState.temperature,
            broth = petState.broth,
            charcoalCount = petState.charcoalCount,
            idleSeconds = idleSeconds,
            userVisible = userVisible,
            onToggleVisible = { userVisible = !userVisible },
            onResetPosition = {
                userVisible = true
                windowState.position = WindowPosition(Alignment.BottomEnd)
            },
            onStoke = doStoke,
            onUseCharcoal = doUseCharcoal,
            onRename = { showRenameDialog = true },
            onExit = exitWithSave,
        )

        PetWindowHost(
            visible = userVisible && !hiddenByFullscreen,
            windowState = windowState,
            onWindowReady = { petWindowRef = it },
            onHoverChanged = { hovered -> petState = stateMachine.onHoverChanged(hovered) },
            onPoke = { petState = stateMachine.poke() },
            onDragStart = { petState = stateMachine.startDrag() },
            onDragEnd = { petState = stateMachine.endDrag() },
            onCloseRequest = exitWithSave,
        ) { showHoverMenu ->
            App(
                state = petState,
                showHoverMenu = showHoverMenu,
                onOpenCategory = { category -> activePopupCategory = category },
            )
        }

        activePopupCategory?.let { category ->
            CategoryPopupDialog(
                initialCategory = category,
                state = petState,
                streamWindowOpen = streamWindowOpen,
                discordEnabled = discordEnabled,
                discordClientId = discordClientId,
                onStoke = doStoke,
                onUseCharcoal = doUseCharcoal,
                onBuyCharcoal = doBuyCharcoal,
                onFeedSnack = doFeedSnack,
                onUnlockAutoHeat = {
                    if (stateMachine.unlockAutoHeat()) {
                        petState = stateMachine.state
                        persistNow()
                    }
                },
                onToggleAutoHeat = { enabled ->
                    petState = stateMachine.setAutoHeatEnabled(enabled)
                    persistNow()
                },
                onToggleStreamWindow = { streamWindowOpen = it },
                onToggleDiscord = { enabled ->
                    discordEnabled = enabled
                    if (!enabled) {
                        discordClient.disconnect()
                    }
                },
                onUpdateDiscordClientId = { discordClientId = it },
                onRename = doRename,
                onHide = { userVisible = false },
                onExit = exitWithSave,
                onDismiss = { activePopupCategory = null },
            )
        }

        if (streamWindowOpen) {
            StreamPetWindow(
                state = petState,
                onCloseRequest = { streamWindowOpen = false },
            )
        }

        offlineSummary?.let { summary ->
            OfflineSummaryDialog(
                petName = petState.petName,
                summary = summary,
                onDismiss = { offlineSummary = null },
            )
        }

        if (showRenameDialog) {
            RenameDialog(
                currentName = petState.petName,
                onConfirm = { newName ->
                    doRename(newName)
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false },
            )
        }
    }
}
