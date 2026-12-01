package com.example.schrdingerspantry.util

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.schrdingerspantry.data.local.AppDatabase

class ExpiryCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val prefs = applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

        // Получаем все продукты (нам нужен синхронный метод в DAO)
        val products = database.appDao().getAllProductsWithDetailsSync()
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000

        var soonCount = 0
        products.forEach { product ->
            product.batches.forEach { batch ->
                val daysLeft = (batch.batch.expiryDate - now) / day

                // Проверяем настройки пользователя (за 5, 3, 1 день)
                if (daysLeft == 5L && prefs.getBoolean("notify_5", true)) soonCount++
                if (daysLeft == 3L && prefs.getBoolean("notify_3", true)) soonCount++
                if (daysLeft == 1L && prefs.getBoolean("notify_1", true)) soonCount++
            }
        }

        if (soonCount > 0) {
            NotificationHelper.showNotification(
                applicationContext,
                "Пора проверить холодильник!",
                "У вас $soonCount продуктов с истекающим сроком годности.",
            )
        }

        return Result.success()
    }
}
