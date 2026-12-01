package com.example.schrdingerspantry.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notification_settings")
data class NotificationSettings(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "days_before_5") val daysBefore5: Boolean = true,
    @ColumnInfo(name = "days_before_3") val daysBefore3: Boolean = true,
    @ColumnInfo(name = "days_before_1") val daysBefore1: Boolean = true,
    @ColumnInfo(name = "notify_expired") val notifyExpired: Boolean = true,
    @ColumnInfo(name = "time_of_day") val timeOfDay: String = "09:00",
)
