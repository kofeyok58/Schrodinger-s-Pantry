package com.example.schrdingerspantry.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.example.schrdingerspantry.data.local.entity.Batch
import com.example.schrdingerspantry.data.local.entity.Category
import com.example.schrdingerspantry.data.local.entity.Product
import com.example.schrdingerspantry.data.local.entity.StorageLocation
import com.example.schrdingerspantry.data.local.entity.Unit

data class ProductWithDetails(
    @Embedded val product: Product,

    @Relation(parentColumn = "category_id", entityColumn = "id")
    val category: Category,

    @Relation(parentColumn = "unit_id", entityColumn = "id")
    val unit: Unit,

    @Relation(
        entity = Batch::class,
        parentColumn = "id",
        entityColumn = "product_id"
    )
    val batches: List<BatchWithLocation>
)

data class BatchWithLocation(
    @Embedded val batch: Batch,

    @Relation(parentColumn = "storage_location_id", entityColumn = "id")
    val location: StorageLocation?
)