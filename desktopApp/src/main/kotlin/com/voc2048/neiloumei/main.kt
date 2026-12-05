package com.voc2048.neiloumei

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
import com.voc2048.neiloumei.core.state.PetStateMachine
import com.voc2048.neiloumei.platform.DesktopSystemProbe
import com.voc2048.neiloumei.platform.SystemClock
import com.voc2048.neiloumei.tray.PetTray
import com.voc2048.neiloumei.tray.showPetContextMenu
import com.voc2048.neiloumei.ui.RenameDialog
import com.voc2048.neiloumei.window.PetWindowHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.Window

fun main() {
    // macOS: 隱藏 Dock 圖示，僅保留選單列托盤 (必須在 AWT 初始化前設定)
    System.setProperty("apple.awt.UIElement", "true")

    application {
        val stateMachine = remember { PetStateMachine(SystemClock) }
        var petState by remember { mutableStateOf(stateMachine.state) }
        var userVisible by remember { mutableStateOf(true) }
        var hiddenByFullscreen by remember { mutableStateOf(false) }
        var showRenameDialog by remember { mutableStateOf(false) }
        var idleSeconds by remember { mutableDoubleStateOf(0.0) }
        var petWindowRef by remember { mutableStateOf<Window?>(null) }

        val windowState = rememberWindowState(
            size = DpSize(280.dp, 280.dp),
            position = WindowPosition(Alignment.BottomEnd),
        )

        LaunchedEffect(Unit) {
            var probeTicks = 0
            while (isActive) {
                petState = stateMachine.tick()
                if (probeTicks % 7 == 0) {
                    idleSeconds = DesktopSystemProbe.getIdleSeconds()
                    hiddenByFullscreen = DesktopSystemProbe.isFullscreenAppActive(petWindowRef)
                }
                probeTicks++
                delay(150)
            }
        }

        val doStoke = {
            if (stateMachine.stoke()) {
                petState = stateMachine.state
            }
        }
        val doUseCharcoal = {
            if (stateMachine.useCharcoal()) {
                petState = stateMachine.state
            }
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
            onExit = ::exitApplication,
        )

        PetWindowHost(
            visible = userVisible && !hiddenByFullscreen,
            windowState = windowState,
            onWindowReady = { petWindowRef = it },
            onHoverChanged = { hovered -> petState = stateMachine.onHoverChanged(hovered) },
            onPoke = { petState = stateMachine.poke() },
            onContextMenu = { localX, localY ->
                val win = petWindowRef ?: return@PetWindowHost
                showPetContextMenu(
                    owner = win,
                    localX = localX,
                    localY = localY,
                    state = petState,
                    onStoke = doStoke,
                    onUseCharcoal = doUseCharcoal,
                    onRename = { showRenameDialog = true },
                    onHide = { userVisible = false },
                    onExit = ::exitApplication,
                )
            },
            onDragStart = { petState = stateMachine.startDrag() },
            onDragEnd = { petState = stateMachine.endDrag() },
            onCloseRequest = ::exitApplication,
        ) {
            App(state = petState)
        }

        if (showRenameDialog) {
            RenameDialog(
                currentName = petState.petName,
                onConfirm = { newName ->
                    petState = stateMachine.rename(newName)
                    showRenameDialog = false
                },
                onDismiss = { showRenameDialog = false },
            )
        }
    }
}
