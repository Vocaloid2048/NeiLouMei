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
    nowMs: Long = 0L,
    onStopActivity: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    PetRoot(
        state = state,
        nowMs = nowMs,
        onStopActivity = onStopActivity,
        modifier = modifier,
    )
}
