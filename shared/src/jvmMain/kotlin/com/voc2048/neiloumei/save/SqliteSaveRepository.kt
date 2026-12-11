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
                        auto_heat_unlocked INTEGER NOT NULL DEFAULT 1,
                        auto_heat_enabled INTEGER NOT NULL DEFAULT 0,
                        auto_buy_necessities INTEGER NOT NULL DEFAULT 0,
                        auto_buy_gift INTEGER NOT NULL DEFAULT 0,
                        input_counter INTEGER NOT NULL DEFAULT 0,
                        total_interactions INTEGER NOT NULL DEFAULT 0,
                        total_keystrokes INTEGER NOT NULL DEFAULT 0,
                        keystroke_remainder INTEGER NOT NULL DEFAULT 0,
                        pending_gifts INTEGER NOT NULL DEFAULT 0,
                        last_gift_generated_ms INTEGER NOT NULL DEFAULT -1,
                        is_dead INTEGER NOT NULL DEFAULT 0,
                        fail_marks INTEGER NOT NULL DEFAULT 0,
                        inventory_encoded TEXT NOT NULL DEFAULT '',
                        starred_encoded TEXT NOT NULL DEFAULT '',
                        active_expedition_encoded TEXT NOT NULL DEFAULT '',
                        last_saved_at_ms INTEGER NOT NULL,
                        last_stoke_ms INTEGER NOT NULL,
                        crc32 INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
            ensureColumn(conn, "presence_day", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "presence_earned_today", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "auto_heat_unlocked", "INTEGER NOT NULL DEFAULT 1")
            ensureColumn(conn, "auto_heat_enabled", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "auto_buy_necessities", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "auto_buy_gift", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "input_counter", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "total_interactions", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "total_keystrokes", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "keystroke_remainder", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "pending_gifts", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "last_gift_generated_ms", "INTEGER NOT NULL DEFAULT -1")
            ensureColumn(conn, "is_dead", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "fail_marks", "INTEGER NOT NULL DEFAULT 0")
            ensureColumn(conn, "inventory_encoded", "TEXT NOT NULL DEFAULT ''")
            ensureColumn(conn, "starred_encoded", "TEXT NOT NULL DEFAULT ''")
            ensureColumn(conn, "active_expedition_encoded", "TEXT NOT NULL DEFAULT ''")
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
                           auto_buy_necessities, auto_buy_gift, input_counter, total_interactions,
                           total_keystrokes, keystroke_remainder, pending_gifts, last_gift_generated_ms,
                           is_dead, fail_marks, inventory_encoded, starred_encoded, active_expedition_encoded,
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
                            autoBuyNecessitiesEnabled = rs.getInt(14) != 0,
                            autoBuyGiftEnabled = rs.getInt(15) != 0,
                            inputCounter = rs.getInt(16),
                            totalInteractions = rs.getLong(17),
                            totalKeystrokes = rs.getLong(18),
                            keystrokeBrothRemainder = rs.getInt(19),
                            pendingGifts = rs.getInt(20),
                            lastGiftGeneratedMs = rs.getLong(21),
                            isDead = rs.getInt(22) != 0,
                            failMarks = rs.getInt(23),
                            inventoryEncoded = rs.getString(24) ?: "",
                            starredEncoded = rs.getString(25) ?: "",
                            activeExpeditionEncoded = rs.getString(26) ?: "",
                            lastSavedAtMs = rs.getLong(27),
                            lastStokeMs = rs.getLong(28),
                        )
                        val storedCrc = rs.getLong(29)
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
                    auto_buy_necessities, auto_buy_gift, input_counter, total_interactions,
                    total_keystrokes, keystroke_remainder, pending_gifts, last_gift_generated_ms,
                    is_dead, fail_marks, inventory_encoded, starred_encoded, active_expedition_encoded,
                    last_saved_at_ms, last_stoke_ms, crc32
                ) VALUES (1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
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
                    auto_buy_necessities = excluded.auto_buy_necessities,
                    auto_buy_gift = excluded.auto_buy_gift,
                    input_counter = excluded.input_counter,
                    total_interactions = excluded.total_interactions,
                    total_keystrokes = excluded.total_keystrokes,
                    keystroke_remainder = excluded.keystroke_remainder,
                    pending_gifts = excluded.pending_gifts,
                    last_gift_generated_ms = excluded.last_gift_generated_ms,
                    is_dead = excluded.is_dead,
                    fail_marks = excluded.fail_marks,
                    inventory_encoded = excluded.inventory_encoded,
                    starred_encoded = excluded.starred_encoded,
                    active_expedition_encoded = excluded.active_expedition_encoded,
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
                ps.setInt(14, if (snapshot.autoBuyNecessitiesEnabled) 1 else 0)
                ps.setInt(15, if (snapshot.autoBuyGiftEnabled) 1 else 0)
                ps.setInt(16, snapshot.inputCounter)
                ps.setLong(17, snapshot.totalInteractions)
                ps.setLong(18, snapshot.totalKeystrokes)
                ps.setInt(19, snapshot.keystrokeBrothRemainder)
                ps.setInt(20, snapshot.pendingGifts)
                ps.setLong(21, snapshot.lastGiftGeneratedMs)
                ps.setInt(22, if (snapshot.isDead) 1 else 0)
                ps.setInt(23, snapshot.failMarks)
                ps.setString(24, snapshot.inventoryEncoded)
                ps.setString(25, snapshot.starredEncoded)
                ps.setString(26, snapshot.activeExpeditionEncoded)
                ps.setLong(27, snapshot.lastSavedAtMs)
                ps.setLong(28, snapshot.lastStokeMs)
                ps.setLong(29, crc)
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
                if (snapshot.autoBuyNecessitiesEnabled) "1" else "0",
                if (snapshot.autoBuyGiftEnabled) "1" else "0",
                snapshot.inputCounter.toString(),
                snapshot.totalInteractions.toString(),
                snapshot.totalKeystrokes.toString(),
                snapshot.keystrokeBrothRemainder.toString(),
                snapshot.pendingGifts.toString(),
                snapshot.lastGiftGeneratedMs.toString(),
                if (snapshot.isDead) "1" else "0",
                snapshot.failMarks.toString(),
                snapshot.characterId,
                snapshot.containerId,
                snapshot.unlockedSkinsEncoded,
                snapshot.unlockedAccessoriesEncoded,
                snapshot.equippedHatId,
                snapshot.equippedGlassesId,
                snapshot.equippedNeckId,
                if (snapshot.soundMuted) "1" else "0",
                snapshot.disabledModsEncoded,
                snapshot.inventoryEncoded,
                snapshot.starredEncoded,
                snapshot.activeExpeditionEncoded,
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
