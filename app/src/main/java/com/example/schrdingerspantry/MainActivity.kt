package com.example.schrdingerspantry

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import com.example.schrdingerspantry.ui.AddChoiceActivity
import com.example.schrdingerspantry.ui.AddProductActivity
import com.example.schrdingerspantry.ui.MainViewModel
import com.example.schrdingerspantry.ui.ProductAdapter
import com.example.schrdingerspantry.ui.ProductDetailsActivity
import com.example.schrdingerspantry.ui.RemindersActivity
import com.example.schrdingerspantry.ui.ScannerActivity
import com.example.schrdingerspantry.ui.SettingsActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { ProductRepository(database.appDao()) }
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory(repository) }

    private lateinit var adapter: ProductAdapter
    private var currentFilter = "ALL"

    // Ссылки на чипы, чтобы менять их стили
    private lateinit var chipAll: TextView
    private lateinit var chipSoon: TextView
    private lateinit var chipByDate: TextView

    private val scanForProductLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val barcode = result.data?.getStringExtra("barcode")
            if (barcode != null) {
                // Ищем товар в нашей базе
                lifecycleScope.launch {
                    val localProduct = database.appDao().getProductByBarcode(barcode)

                    if (localProduct != null) {
                        // Если нашли — открываем карточку продукта
                        val intent = Intent(this@MainActivity, ProductDetailsActivity::class.java)
                        intent.putExtra("product_id", localProduct.product.id)
                        startActivity(intent)
                    } else {
                        // Если не нашли — предлагаем добавить
                        Toast.makeText(this@MainActivity, "Товар не найден. Добавьте его.", Toast.LENGTH_SHORT).show()

                        val intent = Intent(this@MainActivity, AddProductActivity::class.java)
                        intent.putExtra("barcode", barcode)
                        startActivity(intent)
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        chipAll = findViewById(R.id.chipAll)
        chipSoon = findViewById(R.id.chipSoon)
        chipByDate = findViewById(R.id.chipByDate)

        // 1. Настраиваем RecyclerView
        val recycler: RecyclerView = findViewById(R.id.recyclerProducts)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = ProductAdapter(emptyList()) { productDetails ->
            val intent = Intent(this, ProductDetailsActivity::class.java)
            intent.putExtra("product_id", productDetails.product.id)
            startActivity(intent)
        }
        recycler.adapter = adapter

        // 2. Подписываемся на данные из БД и применяем фильтр
        lifecycleScope.launch {
            viewModel.products.collect { productList ->
                applyFilterAndSubmit(productList)
            }
        }

        // 3. Обработчики кликов по чипам
        chipAll.setOnClickListener {
            currentFilter = "ALL"
            updateChipStyles(chipAll)
            refreshList()
        }

        chipSoon.setOnClickListener {
            currentFilter = "SOON"
            updateChipStyles(chipSoon)
            refreshList()
        }

        chipByDate.setOnClickListener {
            currentFilter = "BY_DATE"
            updateChipStyles(chipByDate)
            refreshList()
        }

        // 4. Меню навигации
        val bottomNav: BottomNavigationView = findViewById(R.id.bottomNav)
        bottomNav.selectedItemId = R.id.nav_stock
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_scan -> {
                    // Запускаем сканер в режиме поиска (просто открываем)
                    val intent = Intent(this, ScannerActivity::class.java)
                    scanForProductLauncher.launch(intent)
                    true
                }
                R.id.nav_reminders -> {
                    val intent = Intent(this, RemindersActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.nav_settings -> {
                    val intent = Intent(this, SettingsActivity::class.java)
                    startActivity(intent)
                    true
                }
                else -> true
            }
        }

        // 5. Кнопка "Добавить продукт"
        val fab: ExtendedFloatingActionButton = findViewById(R.id.fabAdd)
        fab.setOnClickListener {
            val intent = Intent(this, AddChoiceActivity::class.java)
            startActivity(intent)
        }

        // 6. Дата в подзаголовке
        val dateView: TextView = findViewById(R.id.textDate)
        val dateFmt = SimpleDateFormat("d MMMM yyyy, EEEE", Locale("ru"))
        dateView.text = "Демо · ${dateFmt.format(Date())}"

        // Уведомления
        // 1. Запуск фоновой проверки сроков (раз в 24 часа)
        val workRequest = androidx.work.PeriodicWorkRequestBuilder<com.example.schrdingerspantry.util.ExpiryCheckWorker>(
//            1, java.util.concurrent.TimeUnit.DAYS
            15, java.util.concurrent.TimeUnit.MINUTES // <-- Временно 15 минут
        ).build()

        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "expiry_check",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        // 2. Запрос разрешения на уведомления (для Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

    }

    // Обновляет список (вызывается при клике на чип или при обновлении БД)
    private fun refreshList() {
        lifecycleScope.launch {
            viewModel.products.collect { list ->
                applyFilterAndSubmit(list)
            }
        }
    }

    private fun applyFilterAndSubmit(fullList: List<ProductWithDetails>) {
        val filteredList = when (currentFilter) {
            "SOON" -> {
                fullList.filter { product ->
                    product.batches.any { batchWithLoc ->
                        val daysLeft = (batchWithLoc.batch.expiryDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
                        daysLeft in 0..5
                    }
                }
            }
            "BY_DATE" -> {
                fullList.sortedBy { product ->
                    product.batches.minOfOrNull { it.batch.expiryDate } ?: Long.MAX_VALUE
                }
            }
            else -> fullList // "ALL"
        }

        adapter.submitList(filteredList)
        updateSummary(fullList) // Сводка по полному списку
    }

    private fun updateChipStyles(activeChip: TextView) {
        // Сбрасываем все
        listOf(chipAll, chipSoon, chipByDate).forEach {
            it.setBackgroundResource(R.drawable.bg_chip_inactive)
            it.setTextColor(getColor(R.color.ink_primary))
            it.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
        // Красим активный
        activeChip.setBackgroundResource(R.drawable.bg_chip_active)
        activeChip.setTextColor(getColor(android.R.color.white))
        activeChip.setTypeface(null, android.graphics.Typeface.BOLD)
    }

    private fun updateSummary(products: List<ProductWithDetails>) {
        val summary: TextView = findViewById(R.id.textSummary)

        val totalBatches = products.sumOf { it.batches.size }
        var expiredCount = 0
        var soonCount = 0
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000

        products.forEach { product ->
            product.batches.forEach { batchWithLoc ->
                val daysLeft = (batchWithLoc.batch.expiryDate - now) / day
                if (daysLeft < 0) expiredCount++
                else if (daysLeft <= 5) soonCount++
            }
        }

        summary.text = "${products.size} продуктов · $totalBatches партий\n" +
                "$expiredCount просрочено · $soonCount истекают ≤ 5 дней"

        chipAll.text = "Все · ${products.size}"
        chipSoon.text = "Скоро · $soonCount"
    }
}