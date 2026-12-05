package com.voc2048.neiloumei.save

import com.voc2048.neiloumei.core.save.SaveRepository
import com.voc2048.neiloumei.core.save.SaveSnapshot
import java.io.File
import java.nio.charset.StandardCharsets
import java.sql.Connection
import java.sql.DriverManager
import java.util.zip.CRC32

/**
 * SQLite (.db) 本機存檔實作，附帶 CRC32 校驗碼防止隨意手動修改存檔數值。
 * SQLite (.db) save repository with CRC32 checksum verification against tampering.
 */
class SqliteSaveRepository(
    private val dbFile: File,
) : SaveRepository {

    init {
        dbFile.parentFile?.mkdirs()
        withConnection { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeUpdate(
                    """
                    CREATE TABLE IF NOT EXISTS pet_save (
                        id INTEGER PRIMARY KEY CHECK (id = 1),
                        schema_version INTEGER NOT NULL,
                        pet_name TEXT NOT NULL,
                        temperature REAL NOT NULL,
                        cracks INTEGER NOT NULL,
                        chilled_through INTEGER NOT NULL,
                        mood INTEGER NOT NULL,
                        broth INTEGER NOT NULL,
                        total_earned_broth INTEGER NOT NULL,
                        charcoal_count INTEGER NOT NULL,
                        presence_day INTEGER NOT NULL DEFAULT 0,
                        presence_earned_today INTEGER NOT NULL DEFAULT 0,
                        auto_heat_unlocked INTEGER NOT NULL DEFAULT 0,
                        auto_heat_enabled INTEGER NOT NULL DEFAULT 0,
                        last_saved_at_ms INTEGER NOT NULL,
                        last_stoke_ms INTEGER NOT NULL,
                        crc32 INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
            ensureColumn(conn, "presence_day", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "presence_earned_today", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "auto_heat_unlocked", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "auto_heat_enabled", "INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun ensureColumn(conn: Connection, columnName: String, columnDef: String) {
        val exists = conn.createStatement().use { stmt ->
            stmt.executeQuery("PRAGMA table_info(pet_save)").use { rs ->
                var found = false
                while (rs.next()) {
                    if (rs.getString("name") == columnName) {
                        found = true
                        break
                    }
                }
                found
            }
        }
        if (!exists) {
            conn.createStatement().use { stmt ->
                stmt.executeUpdate("ALTER TABLE pet_save ADD COLUMN $columnName $columnDef")
            }
        }
    }

    override fun load(): SaveSnapshot? {
        return runCatching {
            withConnection { conn ->
                conn.prepareStatement(
                    """
                    SELECT schema_version, pet_name, temperature, cracks, chilled_through,
                           mood, broth, total_earned_broth, charcoal_count,
                           presence_day, presence_earned_today, auto_heat_unlocked, auto_heat_enabled,
                           last_saved_at_ms, last_stoke_ms, crc32
                    FROM pet_save WHERE id = 1
                    """.trimIndent(),
                ).use { ps ->
                    ps.executeQuery().use { rs ->
                        if (!rs.next()) return@withConnection null
                        val snapshot = SaveSnapshot(
                            schemaVersion = rs.getInt(1),
                            petName = rs.getString(2),
                            temperature = rs.getDouble(3),
                            cracks = rs.getInt(4),
                            chilledThrough = rs.getInt(5) != 0,
                            mood = rs.getInt(6),
                            broth = rs.getInt(7),
                            totalEarnedBroth = rs.getInt(8),
                            charcoalCount = rs.getInt(9),
                            presenceDay = rs.getLong(10),
                            presenceEarnedToday = rs.getInt(11),
                            autoHeatUnlocked = rs.getInt(12) != 0,
                            autoHeatEnabled = rs.getInt(13) != 0,
                            lastSavedAtMs = rs.getLong(14),
                            lastStokeMs = rs.getLong(15),
                        )
                        val storedCrc = rs.getLong(16)
                        val expectedCrc = computeCrc32(snapshot)
                        if (storedCrc != expectedCrc) null else snapshot
                    }
                }
            }
        }.getOrNull()
    }

    override fun save(snapshot: SaveSnapshot) {
        val crc = computeCrc32(snapshot)
        withConnection { conn ->
            conn.prepareStatement(
                """
                INSERT INTO pet_save (
                    id, schema_version, pet_name, temperature, cracks, chilled_through,
                    mood, broth, total_earned_broth, charcoal_count,
                    presence_day, presence_earned_today, auto_heat_unlocked, auto_heat_enabled,
                    last_saved_at_ms, last_stoke_ms, crc32
                ) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    schema_version = excluded.schema_version,
                    pet_name = excluded.pet_name,
                    temperature = excluded.temperature,
                    cracks = excluded.cracks,
                    chilled_through = excluded.chilled_through,
                    mood = excluded.mood,
                    broth = excluded.broth,
                    total_earned_broth = excluded.total_earned_broth,
                    charcoal_count = excluded.charcoal_count,
                    presence_day = excluded.presence_day,
                    presence_earned_today = excluded.presence_earned_today,
                    auto_heat_unlocked = excluded.auto_heat_unlocked,
                    auto_heat_enabled = excluded.auto_heat_enabled,
                    last_saved_at_ms = excluded.last_saved_at_ms,
                    last_stoke_ms = excluded.last_stoke_ms,
                    crc32 = excluded.crc32
                """.trimIndent(),
            ).use { ps ->
                ps.setInt(1, snapshot.schemaVersion)
                ps.setString(2, snapshot.petName)
                ps.setDouble(3, snapshot.temperature)
                ps.setInt(4, snapshot.cracks)
                ps.setInt(5, if (snapshot.chilledThrough) 1 else 0)
                ps.setInt(6, snapshot.mood)
                ps.setInt(7, snapshot.broth)
                ps.setInt(8, snapshot.totalEarnedBroth)
                ps.setInt(9, snapshot.charcoalCount)
                ps.setLong(10, snapshot.presenceDay)
                ps.setInt(11, snapshot.presenceEarnedToday)
                ps.setInt(12, if (snapshot.autoHeatUnlocked) 1 else 0)
                ps.setInt(13, if (snapshot.autoHeatEnabled) 1 else 0)
                ps.setLong(14, snapshot.lastSavedAtMs)
                ps.setLong(15, snapshot.lastStokeMs)
                ps.setLong(16, crc)
                ps.executeUpdate()
            }
        }
    }

    private fun <T> withConnection(block: (Connection) -> T): T {
        return DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use(block)
    }

    internal companion object {
        private const val CRC_SALT = "NeiLouMei_v1"

        fun computeCrc32(snapshot: SaveSnapshot): Long {
            val payload = listOf(
                snapshot.schemaVersion.toString(),
                snapshot.petName,
                snapshot.temperature.toBits().toString(),
                snapshot.cracks.toString(),
                if (snapshot.chilledThrough) "1" else "0",
                snapshot.mood.toString(),
                snapshot.broth.toString(),
                snapshot.totalEarnedBroth.toString(),
                snapshot.charcoalCount.toString(),
                snapshot.presenceDay.toString(),
                snapshot.presenceEarnedToday.toString(),
                if (snapshot.autoHeatUnlocked) "1" else "0",
                if (snapshot.autoHeatEnabled) "1" else "0",
                snapshot.lastSavedAtMs.toString(),
                snapshot.lastStokeMs.toString(),
                CRC_SALT,
            ).joinToString("|")
            val crc = CRC32()
            crc.update(payload.toByteArray(StandardCharsets.UTF_8))
            return crc.value
        }
    }
}
