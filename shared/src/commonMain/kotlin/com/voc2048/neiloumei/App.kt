package com.voc2048.neiloumei

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.ui.PetRoot

/**
 * 各平台共用入口 Composable。
 * Cross-platform entry Composable.
 */
@Composable
fun App(
    state: PetState = PetState(),
    showHoverMenu: Boolean = false,
    onStoke: () -> Unit = {},
    onUseCharcoal: () -> Unit = {},
    onRename: () -> Unit = {},
    onHide: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    PetRoot(
        state = state,
        showHoverMenu = showHoverMenu,
        onStoke = onStoke,
        onUseCharcoal = onUseCharcoal,
        onRename = onRename,
        onHide = onHide,
        modifier = modifier,
    )
}
