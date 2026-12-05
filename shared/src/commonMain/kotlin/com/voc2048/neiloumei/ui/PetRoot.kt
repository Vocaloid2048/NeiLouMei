package com.voc2048.neiloumei.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas

/**
 * 桌寵共用 UI 組裝根節點：視窗僅包覆阿茶與鍋體本體，懸浮選單獨立於上方視窗呈現。
 * Shared UI root: renders only the pet layers inside the tight pet window.
 */
@Composable
fun PetRoot(
    state: PetState,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PetLayersCanvas(
            state = state,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
