package com.example.schrdingerspantry.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "batches",
    foreignKeys = [
        ForeignKey(entity = Product::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(
            entity = StorageLocation::class,
            parentColumns = ["id"],
            childColumns = ["storage_location_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("product_id"), Index("storage_location_id")],
)
data class Batch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "product_id") val productId: Long,
    val quantity: Double,
    @ColumnInfo(name = "manufacture_date") val manufactureDate: Long?,
    @ColumnInfo(name = "expiry_date") val expiryDate: Long,
    @ColumnInfo(name = "storage_location_id") val storageLocationId: Long?,
    val note: String?,
)
