package com.example.schrdingerspantry.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.ui.ProductAdapter
import kotlinx.coroutines.launch

class RemindersActivity : AppCompatActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { ProductRepository(database.appDao()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reminders)

        // Кнопка "Назад" (если есть в твоем XML)
        // Если нет, можно добавить в разметку или просто использовать системную кнопку "Назад"

        val recycler = findViewById<RecyclerView>(R.id.recyclerReminders)
        recycler.layoutManager = LinearLayoutManager(this)

        // Используем твой существующий ProductAdapter
        val adapter = ProductAdapter(emptyList()) { productDetails ->
            // Клик по продукту (можно открыть карточку)
            val intent = android.content.Intent(this, ProductDetailsActivity::class.java)
            intent.putExtra("product_id", productDetails.product.id)
            startActivity(intent)
        }
        recycler.adapter = adapter

        // Загружаем данные и фильтруем
        lifecycleScope.launch {
            repository.allProducts.collect { allProducts ->
                // Оставляем только те, у которых есть партия со сроком <= 7 дней (или просроченные)
                val soonProducts = allProducts.filter { product ->
                    product.batches.any { batch ->
                        val daysLeft = (batch.batch.expiryDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24) - 1
                        daysLeft <= 7
                    }
                }
                adapter.submitList(soonProducts)
            }
        }
    }
}