package com.example.schrdingerspantry.data.local.entity

import androidx.room.Index
import androidx.room.ForeignKey
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "units", indices = [Index(value = ["name"], unique = true)])
data class Unit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)