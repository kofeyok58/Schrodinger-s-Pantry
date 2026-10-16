package com.example.schrdingerspantry.data

data class Product(
    val id: Long,
    val name: String,
    val category: String,          // "Молочные", "Овощи"...
    val quantityText: String,      // "2 л", "800 г" — для отображения
    val expiryDate: Long,          // timestamp в миллисекундах
    val isExpired: Boolean,
    val daysLeft: Int,             // сколько дней осталось (может быть < 0)
    val batchCount: Int            // сколько партий
)