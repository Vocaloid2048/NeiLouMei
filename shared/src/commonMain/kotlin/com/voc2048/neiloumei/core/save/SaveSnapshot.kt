package com.voc2048.neiloumei.core.save

import com.voc2048.neiloumei.core.model.PetState

/**
 * 本機存檔資料結構（含結構版本號）。
 * Local save snapshot with explicit schema version.
 */
data class SaveSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val petName: String,
    val temperature: Double,
    val cracks: Int,
    val chilledThrough: Boolean,
    val mood: Int,
    val broth: Int,
    val totalEarnedBroth: Int,
    val charcoalCount: Int,
    val lastSavedAtMs: Long,
    val lastStokeMs: Long,
) {
    fun toPetState(): PetState = PetState(
        petName = petName,
        temperature = temperature,
        cracks = cracks,
        chilledThrough = chilledThrough,
        mood = mood,
        broth = broth,
        totalEarnedBroth = totalEarnedBroth,
        charcoalCount = charcoalCount,
        lastTickMs = lastSavedAtMs,
        lastStokeMs = lastStokeMs,
        lastInteractionMs = lastSavedAtMs,
    )

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        fun fromPetState(state: PetState, savedAtMs: Long): SaveSnapshot = SaveSnapshot(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            petName = state.petName,
            temperature = state.temperature,
            cracks = state.cracks,
            chilledThrough = state.chilledThrough,
            mood = state.mood,
            broth = state.broth,
            totalEarnedBroth = state.totalEarnedBroth,
            charcoalCount = state.charcoalCount,
            lastSavedAtMs = savedAtMs,
            lastStokeMs = state.lastStokeMs,
        )
    }
}
