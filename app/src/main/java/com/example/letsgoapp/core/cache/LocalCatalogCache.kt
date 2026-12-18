package com.example.letsgoapp.core.cache

import android.content.Context
import android.util.Log
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.example.letsgoapp.data.remote.dto.MaterialItemDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Entity(
    tableName = "material_catalog_rows",
    primaryKeys = ["cacheKey", "itemId"]
)
data class MaterialCatalogRow(
    val cacheKey: String,
    val itemId: String,
    val position: Int,
    val itemCode: String,
    val name: String,
    val unitOfMeasure: String,
    val standardPrice: Double?,
    val lastEvalPrice: Double?,
    val barcode: String?
)

@Entity(tableName = "material_catalog_metadata")
data class MaterialCatalogMetadata(
    @PrimaryKey val cacheKey: String,
    val totalPages: Int,
    val total: Int,
    val hasMore: Boolean,
    val updatedAt: Long
)

@Dao
interface MaterialCatalogDao {
    @Query("SELECT * FROM material_catalog_rows WHERE cacheKey = :cacheKey ORDER BY position")
    suspend fun rows(cacheKey: String): List<MaterialCatalogRow>

    @Query("SELECT * FROM material_catalog_metadata WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun metadata(cacheKey: String): MaterialCatalogMetadata?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRows(rows: List<MaterialCatalogRow>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetadata(metadata: MaterialCatalogMetadata)

    @Query("DELETE FROM material_catalog_rows WHERE cacheKey = :cacheKey")
    suspend fun deleteRows(cacheKey: String)

    @Query("DELETE FROM material_catalog_rows WHERE cacheKey NOT IN (SELECT cacheKey FROM material_catalog_metadata)")
    suspend fun deleteOrphanRows()

    @Query(
        "DELETE FROM material_catalog_metadata WHERE cacheKey NOT IN " +
            "(SELECT cacheKey FROM material_catalog_metadata ORDER BY updatedAt DESC LIMIT 20)"
    )
    suspend fun pruneMetadata()

    @Query("DELETE FROM material_catalog_metadata WHERE cacheKey = :cacheKey")
    suspend fun deleteMetadata(cacheKey: String)

    @Query("DELETE FROM material_catalog_rows")
    suspend fun clearRows()

    @Query("DELETE FROM material_catalog_metadata")
    suspend fun clearMetadata()
}

@Database(
    entities = [MaterialCatalogRow::class, MaterialCatalogMetadata::class],
    version = 1,
    exportSchema = false
)
abstract class LocalCatalogDatabase : RoomDatabase() {
    abstract fun materialCatalogDao(): MaterialCatalogDao
}

object LocalCatalogCache {
    private const val DATABASE_NAME = "letsgo_read_cache.db"
    private const val MAX_AGE_MILLIS = 24 * 60 * 60 * 1000L

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var applicationContext: Context? = null

    @Volatile
    private var database: LocalCatalogDatabase? = null

    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    suspend fun read(cacheKey: String): ItemCatalogSnapshot? {
        val dao = database().materialCatalogDao()
        val metadata = dao.metadata(cacheKey) ?: return null
        if (System.currentTimeMillis() - metadata.updatedAt > MAX_AGE_MILLIS) {
            dao.deleteRows(cacheKey)
            dao.deleteMetadata(cacheKey)
            return null
        }

        val items = dao.rows(cacheKey).map { row ->
            MaterialItemDto(
                row.itemId,
                row.itemCode,
                row.name,
                row.unitOfMeasure,
                standardPrice = row.standardPrice ?: 0.0,
                lastEvalPrice = row.lastEvalPrice ?: 0.0,
                barcode = row.barcode,
                qrCodeUrl = null,
                photoUrl = null
            )
        }
        return ItemCatalogSnapshot(
            items = items,
            page = 1,
            totalPages = metadata.totalPages,
            total = metadata.total,
            pageSize = 50,
            hasMore = metadata.hasMore
        )
    }

    suspend fun write(cacheKey: String, snapshot: ItemCatalogSnapshot) {
        if (snapshot.page != 1) return
        val db = database()
        val dao = db.materialCatalogDao()
        db.withTransaction {
            dao.deleteRows(cacheKey)
            dao.insertRows(
                snapshot.items.mapIndexed { index, item ->
                    MaterialCatalogRow(
                        cacheKey = cacheKey,
                        itemId = item.id,
                        position = index,
                        itemCode = item.itemCode,
                        name = item.name,
                        unitOfMeasure = item.unitOfMeasure,
                        standardPrice = item.standardPrice,
                        lastEvalPrice = item.lastEvalPrice,
                        barcode = item.barcode
                    )
                }
            )
            dao.insertMetadata(
                MaterialCatalogMetadata(
                    cacheKey = cacheKey,
                    totalPages = snapshot.totalPages,
                    total = snapshot.total,
                    hasMore = snapshot.hasMore,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.pruneMetadata()
            dao.deleteOrphanRows()
        }
    }

    fun clear() {
        val context = applicationContext ?: return
        cleanupScope.launch {
            try {
                database(context).materialCatalogDao().let { dao ->
                    dao.clearRows()
                    dao.clearMetadata()
                }
            } catch (error: Exception) {
                Log.w("LocalCatalogCache", "Local material cache could not be cleared.", error)
            }
        }
    }

    private fun database(): LocalCatalogDatabase =
        database ?: database(checkNotNull(applicationContext) {
            "LocalCatalogCache must be initialized before use."
        })

    private fun database(context: Context): LocalCatalogDatabase =
        database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                LocalCatalogDatabase::class.java,
                DATABASE_NAME
            ).build().also { database = it }
        }
}
