package com.voc2048.neiloumei.core.save

/**
 * 本機存檔讀寫介面（由平台層實作，不依賴具體資料庫技術）。
 * Persistence repository interface implemented by platform layers.
 */
interface SaveRepository {
    fun load(): SaveSnapshot?
    fun save(snapshot: SaveSnapshot)
}
