package com.voc2048.neiloumei.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas

/**
 * 桌寵共用 UI 組裝根節點：底部固定為 280x280 鍋與蛋區域，上方預留懸浮選單空間避免裁切。
 * Shared UI root: anchors 280x280 pet canvas at bottom and reserves top space for the hover menu.
 */
@Composable
fun PetRoot(
    state: PetState,
    showHoverMenu: Boolean = false,
    onStoke: () -> Unit = {},
    onUseCharcoal: () -> Unit = {},
    onRename: () -> Unit = {},
    onHide: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PetLayersCanvas(
            state = state,
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.BottomCenter),
        )
        PetHoverMenu(
            visible = showHoverMenu,
            state = state,
            onStoke = onStoke,
            onUseCharcoal = onUseCharcoal,
            onRename = onRename,
            onHide = onHide,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}
