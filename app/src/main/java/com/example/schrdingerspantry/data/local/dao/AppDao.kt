package com.example.schrdingerspantry.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.schrdingerspantry.data.local.entity.Batch
import com.example.schrdingerspantry.data.local.entity.Category
import com.example.schrdingerspantry.data.local.entity.NotificationSettings
import com.example.schrdingerspantry.data.local.entity.Product
import com.example.schrdingerspantry.data.local.entity.StorageLocation
import com.example.schrdingerspantry.data.local.entity.Unit
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // --- СПРАВОЧНИКИ ---
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: Category)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnit(unit: Unit)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStorageLocation(location: StorageLocation)

    @Query("SELECT * FROM categories ORDER BY name")
    fun getCategories(): Flow<List<Category>>

    @Query("SELECT * FROM units ORDER BY id")
    fun getUnits(): Flow<List<Unit>>

    @Query("SELECT * FROM storage_locations ORDER BY name")
    fun getStorageLocations(): Flow<List<StorageLocation>>

    @Transaction
    @Query("SELECT * FROM products ORDER BY name")
    fun getAllProductsWithDetails(): Flow<List<ProductWithDetails>>

    @Insert
    suspend fun insertProduct(product: Product): Long

    @Insert
    suspend fun insertBatch(batch: Batch): Long

    @Update
    suspend fun updateBatch(batch: Batch)

    // Поиск по штрихкоду
    @Transaction
    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductWithDetails?

    // --- НАСТРОЙКИ ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: NotificationSettings)

    @Query("SELECT * FROM notification_settings WHERE id = 1")
    fun getSettings(): Flow<NotificationSettings?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoryAndGetId(category: Category): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnitAndGetId(unit: Unit): Long

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id")
    fun getProductByIdFlow(id: Long): Flow<ProductWithDetails?>

    @Delete
    suspend fun deleteBatch(batch: Batch)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    @Transaction
    @Query("SELECT * FROM products")
    suspend fun getAllProductsWithDetailsSync(): List<ProductWithDetails>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStorageLocationAndGetId(name: StorageLocation): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Query("SELECT * FROM batches WHERE id = :id")
    suspend fun getBatchById(id: Long): Batch?

    @Transaction
    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductWithDetailsById(id: Long): ProductWithDetails?

    @Query("SELECT * FROM storage_locations WHERE id = :id")
    suspend fun getStorageLocationById(id: Long): StorageLocation?

    @Query("SELECT * FROM storage_locations")
    suspend fun getAllStorageLocationsSync(): List<StorageLocation>
}
