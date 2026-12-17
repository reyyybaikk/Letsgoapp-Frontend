package com.example.letsgoapp.core.cache

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenSnapshotCacheTest {
    @Test
    fun keepsItemPagesByQueryAndClearsSnapshots() {
        ScreenSnapshotCache.clear()
        val firstPage = ItemCatalogSnapshot(emptyList(), page = 2, totalPages = 2, total = 31, pageSize = 10)
        val secondQuery = ItemCatalogSnapshot(emptyList(), page = 1, totalPages = 1, total = 0)

        ScreenSnapshotCache.putItemCatalog("catalog:warehouse-a:bolt", firstPage)
        ScreenSnapshotCache.putItemCatalog("catalog:warehouse-a:nut", secondQuery)

        assertEquals(firstPage.copy(page = 1, hasMore = true), ScreenSnapshotCache.itemCatalog("catalog:warehouse-a:bolt"))
        assertEquals(secondQuery, ScreenSnapshotCache.itemCatalog("catalog:warehouse-a:nut"))

        ScreenSnapshotCache.clear()

        assertNull(ScreenSnapshotCache.itemCatalog("catalog:warehouse-a:bolt"))
        assertNull(ScreenSnapshotCache.itemCatalog("catalog:warehouse-a:nut"))
    }
}
