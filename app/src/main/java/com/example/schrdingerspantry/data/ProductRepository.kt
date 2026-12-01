package com.example.schrdingerspantry.data

import com.example.schrdingerspantry.data.local.dao.AppDao
import com.example.schrdingerspantry.data.local.entity.Batch
import com.example.schrdingerspantry.data.local.entity.Product
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import kotlinx.coroutines.flow.Flow

class ProductRepository(
    private val dao: AppDao,
) {
    // Получаем все продукты с партиями
    val allProducts: Flow<List<ProductWithDetails>> = dao.getAllProductsWithDetails()

    // Добавление нового продукта и сразу первой партии для него
    suspend fun addProductWithFirstBatch(
        product: Product,
        batch: Batch,
    ) {
        // 1. Сохраняем продукт и получаем его новый ID
        val productId = dao.insertProduct(product)
        // 2. Привязываем партию к этому ID
        val newBatch = batch.copy(productId = productId)
        // 3. Сохраняем партию
        dao.insertBatch(newBatch)
    }
}
