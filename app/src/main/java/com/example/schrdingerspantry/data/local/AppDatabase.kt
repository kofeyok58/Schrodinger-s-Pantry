package com.example.schrdingerspantry.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.schrdingerspantry.data.local.dao.AppDao
import com.example.schrdingerspantry.data.local.entity.Batch
import com.example.schrdingerspantry.data.local.entity.Category
import com.example.schrdingerspantry.data.local.entity.NotificationSettings
import com.example.schrdingerspantry.data.local.entity.Product
import com.example.schrdingerspantry.data.local.entity.StorageLocation
import com.example.schrdingerspantry.data.local.entity.Unit // <-- Явный импорт
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Product::class, Batch::class, Category::class,
        Unit::class, StorageLocation::class, NotificationSettings::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                val instance =
                    Room
                        .databaseBuilder(
                            context.applicationContext,
                            AppDatabase::class.java,
                            "kladovka_database",
                        ).addCallback(
                            object : Callback() {
                                override fun onCreate(db: SupportSQLiteDatabase) {
                                    super.onCreate(db)
                                    CoroutineScope(Dispatchers.IO).launch {
                                        val dao = getDatabase(context).appDao()

                                        // Заполняем справочники
                                        dao.insertUnit(Unit(name = "шт."))
                                        dao.insertUnit(Unit(name = "г"))
                                        dao.insertUnit(Unit(name = "кг"))
                                        dao.insertUnit(Unit(name = "мл"))
                                        dao.insertUnit(Unit(name = "л"))

                                        dao.insertCategory(Category(name = "Молочные"))
                                        dao.insertCategory(Category(name = "Мясо"))
                                        dao.insertCategory(Category(name = "Овощи"))
                                        dao.insertCategory(Category(name = "Крупы"))
                                        dao.insertCategory(Category(name = "Консервы"))

                                        dao.insertStorageLocation(StorageLocation(name = "Холодильник"))
                                        dao.insertStorageLocation(StorageLocation(name = "Морозилка"))
                                        dao.insertStorageLocation(StorageLocation(name = "Шкаф"))

                                        dao.saveSettings(NotificationSettings())
                                    }
                                }
                            },
                        ).fallbackToDestructiveMigration()
                        .build()
                INSTANCE = instance
                instance
            }
    }
}
