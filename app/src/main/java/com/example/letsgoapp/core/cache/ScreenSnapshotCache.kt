package com.example.letsgoapp.core.cache

import com.example.letsgoapp.data.remote.dto.InventoryStockItemDto
import com.example.letsgoapp.data.remote.dto.MaterialItemDto
import com.example.letsgoapp.data.remote.dto.TransactionItemDto

data class TransactionListSnapshot(
    val items: List<TransactionItemDto>,
    val page: Int,
    val totalPages: Int,
    val total: Int,
    val pageSize: Int = 50
)

data class InventoryListSnapshot(
    val items: List<InventoryStockItemDto>,
    val page: Int,
    val totalPages: Int,
    val total: Int,
    val pageSize: Int = 50
)

data class ItemCatalogSnapshot(
    val items: List<MaterialItemDto>,
    val page: Int,
    val totalPages: Int,
    val total: Int,
    val pageSize: Int = 50,
    val hasMore: Boolean = false
)

object ScreenSnapshotCache {
    private const val TTL_MILLIS = 10 * 60 * 1000L
    private const val MAX_ENTRIES = 24

    private data class Entry<T>(val value: T, val savedAt: Long)

    private val transactions = lruMap<Entry<TransactionListSnapshot>>()
    private val inventories = lruMap<Entry<InventoryListSnapshot>>()
    private val itemCatalogs = lruMap<Entry<ItemCatalogSnapshot>>()

    @Synchronized
    fun transaction(key: String): TransactionListSnapshot? =
        transactions.getFresh(key)?.value

    @Synchronized
    fun putTransaction(key: String, snapshot: TransactionListSnapshot) {
        transactions[key] = Entry(
            snapshot.copy(items = snapshot.items.take(snapshot.pageSize), page = 1),
            System.currentTimeMillis()
        )
    }

    @Synchronized
    fun inventory(key: String): InventoryListSnapshot? =
        inventories.getFresh(key)?.value

    @Synchronized
    fun putInventory(key: String, snapshot: InventoryListSnapshot) {
        inventories[key] = Entry(
            snapshot.copy(items = snapshot.items.take(snapshot.pageSize), page = 1),
            System.currentTimeMillis()
        )
    }

    @Synchronized
    fun itemCatalog(key: String): ItemCatalogSnapshot? =
        itemCatalogs.getFresh(key)?.value

    @Synchronized
    fun putItemCatalog(key: String, snapshot: ItemCatalogSnapshot) {
        itemCatalogs[key] = Entry(
            snapshot.copy(
                items = snapshot.items.take(snapshot.pageSize),
                page = 1,
                hasMore = snapshot.total > snapshot.pageSize
            ),
            System.currentTimeMillis()
        )
    }

    @Synchronized
    fun clearItemCatalogs() {
        itemCatalogs.clear()
    }

    @Synchronized
    fun clear() {
        transactions.clear()
        inventories.clear()
        itemCatalogs.clear()
    }

    private fun <T> lruMap() = object : LinkedHashMap<String, T>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, T>?): Boolean =
            size > MAX_ENTRIES
    }

    private fun <T> LinkedHashMap<String, Entry<T>>.getFresh(key: String): Entry<T>? {
        val entry = this[key] ?: return null
        if (System.currentTimeMillis() - entry.savedAt > TTL_MILLIS) {
            remove(key)
            return null
        }
        return entry
    }
}
