package com.example.schrdingerspantry

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.data.Product
import com.example.schrdingerspantry.ui.ProductAdapter
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: ProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // RecyclerView
        val recycler: RecyclerView = findViewById(R.id.recyclerProducts)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = ProductAdapter(emptyList()) { product ->
            // TODO: открыть карточку продукта
        }
        recycler.adapter = adapter

        // Меню навигации
        val bottomNav: BottomNavigationView = findViewById(R.id.bottomNav)
        bottomNav.selectedItemId = R.id.nav_stock
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_scan -> { /* TODO: открыть сканер */ true }
                R.id.nav_reminders -> { /* TODO */ true }
                R.id.nav_settings -> { /* TODO */ true }
                else -> true
            }
        }

        // FAB
        val fab: ExtendedFloatingActionButton = findViewById(R.id.fabAdd)
        fab.setOnClickListener {
            // TODO: открыть экран "Новый обитатель"
        }

        // Фильтры
        val chipAll: TextView = findViewById(R.id.chipAll)
        val chipSoon: TextView = findViewById(R.id.chipSoon)
        val chipByDate: TextView = findViewById(R.id.chipByDate)
        chipAll.setOnClickListener { /* фильтр "Все" */ }
        chipSoon.setOnClickListener { /* фильтр "Скоро" */ }
        chipByDate.setOnClickListener { /* сортировка по сроку */ }

        // Загружаем демо-данные
        loadDemoData()
    }

    private fun loadDemoData() {
        val day = 24L * 60 * 60 * 1000
        val now = System.currentTimeMillis()

        val demo = listOf(
            Product(1, "Молоко 2,5%", "Молочные", "2 л",
                now - 2 * day, isExpired = true, daysLeft = -2, batchCount = 2),
            Product(2, "Йогурт натуральный", "Молочные", "3 шт.",
                now + 1 * day, isExpired = false, daysLeft = 1, batchCount = 1),
            Product(3, "Яйца С1", "Яйца", "6 шт.",
                now + 5 * day, isExpired = false, daysLeft = 5, batchCount = 1),
            Product(4, "Морковь", "Овощи", "800 г",
                now + 10 * day, isExpired = false, daysLeft = 10, batchCount = 1),
            Product(5, "Рис длиннозёрный", "Крупы", "1 кг",
                now + 200 * day, isExpired = false, daysLeft = 200, batchCount = 1)
        )
        adapter.submitList(demo)

        // Обновляем строку информации
        val summary: TextView = findViewById(R.id.textSummary)
        val expired = demo.count { it.isExpired }
        val soon = demo.count { !it.isExpired && it.daysLeft <= 5 }
        val totalBatches = demo.sumOf { it.batchCount }
        summary.text = "${demo.size} продуктов · $totalBatches партий\n" +
                "$expired просрочена · $soon истекают ≤ 5 дней"

        // Дата в подзаголовке
        val dateView: TextView = findViewById(R.id.textDate)
        val dateFmt = java.text.SimpleDateFormat("d MMMM yyyy, EEEE", java.util.Locale("ru"))
        dateView.text = "Демо · ${dateFmt.format(java.util.Date())}"
    }
}