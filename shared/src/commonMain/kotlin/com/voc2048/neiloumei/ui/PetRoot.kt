package com.voc2048.neiloumei.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas

/**
 * 桌寵共用 UI 組裝根節點：透明背景，僅承載呈現圖層與後續氣泡面板。
 * Shared UI root: transparent container hosting layered pet rendering and future chat bubbles.
 */
@Composable
fun PetRoot(
    state: PetState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PetLayersCanvas(state = state)
    }
}
