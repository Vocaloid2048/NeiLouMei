package com.voc2048.neiloumei

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.ui.HoverMediaInfo
import com.voc2048.neiloumei.ui.PetCardTheme
import com.voc2048.neiloumei.ui.PetRoot

/**
 * 各平台共用入口 Composable。
 * Cross-platform entry Composable.
 */
@Composable
fun App(
    state: PetState = PetState(),
    nowMs: Long = 0L,
    langCode: String = state.languageCode.ifBlank { "zh_TW" },
    cardTheme: PetCardTheme = PetCardTheme(),
    isBirthdayToday: Boolean = false,
    beatPulse: Float = 0f,
    mediaInfo: HoverMediaInfo? = null,
    onMediaCommand: (String) -> Unit = {},
    onStopActivity: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    PetRoot(
        state = state,
        nowMs = nowMs,
        langCode = langCode,
        cardTheme = cardTheme,
        isBirthdayToday = isBirthdayToday,
        beatPulse = beatPulse,
        mediaInfo = mediaInfo,
        onMediaCommand = onMediaCommand,
        onStopActivity = onStopActivity,
        modifier = modifier,
    )
}
