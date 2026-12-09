package com.voc2048.neiloumei.save

import com.voc2048.neiloumei.core.save.SaveSnapshot
import java.io.File
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SqliteSaveRepositoryTest {

    @Test
    fun roundTripAndRejectTamperedSave() {
        val tempDb = File.createTempFile("neiloumei-test-", ".db")
        tempDb.deleteOnExit()

        val repo = SqliteSaveRepository(tempDb)
        assertNull(repo.load())

        val snapshot = SaveSnapshot(
            petName = "阿茶二號",
            temperature = 76.5,
            cracks = 1,
            chilledThrough = false,
            mood = 88,
            broth = 120,
            totalEarnedBroth = 520,
            charcoalCount = 2,
            presenceDay = 19675L,
            presenceEarnedToday = 24,
            autoHeatUnlocked = true,
            autoHeatEnabled = true,
            lastSavedAtMs = 1_700_000_000_000L,
            lastStokeMs = 1_699_999_000_000L,
        )
        repo.save(snapshot)

        val loaded = repo.load()
        assertNotNull(loaded)
        assertEquals(snapshot, loaded)

        // 模擬直接竄改 .db 內的滷汁數量而不更新 CRC32
        DriverManager.getConnection("jdbc:sqlite:${tempDb.absolutePath}").use { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeUpdate("UPDATE pet_save SET broth = 999999 WHERE id = 1")
            }
        }
        assertNull(repo.load())
    }
}
