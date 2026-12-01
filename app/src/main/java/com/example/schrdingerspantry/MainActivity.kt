package com.example.schrdingerspantry

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.ui.AddProductActivity
import com.example.schrdingerspantry.ui.ProductDetailsActivity
import com.example.schrdingerspantry.ui.RemindersFragment
import com.example.schrdingerspantry.ui.ScannerActivity
import com.example.schrdingerspantry.ui.SettingsFragment
import com.example.schrdingerspantry.ui.StockFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val database by lazy { AppDatabase.getDatabase(this) }

    // Лаунчер для сканера
    private val scanLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts
                .StartActivityForResult(),
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val barcode = result.data?.getStringExtra("barcode")
                if (barcode != null) {
                    // Ищем товар в базе
                    lifecycleScope.launch {
                        val localProduct = database.appDao().getProductByBarcode(barcode)

                        if (localProduct != null) {
                            // Нашли — открываем карточку
                            val intent = Intent(this@MainActivity, ProductDetailsActivity::class.java)
                            intent.putExtra("product_id", localProduct.product.id)
                            startActivity(intent)
                        } else {
                            // Не нашли — открываем форму добавления с заполненным штрихкодом
                            Toast.makeText(this@MainActivity, "Товар не найден. Добавьте его.", Toast.LENGTH_SHORT).show()
                            val intent = Intent(this@MainActivity, AddProductActivity::class.java)
                            intent.putExtra("barcode", barcode)
                            startActivity(intent)
                        }
                    }
                }
            }
            // ВАЖНО: Возвращаем подсветку на вкладку "Запасы"
            val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
            bottomNav.selectedItemId = R.id.nav_stock
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        if (savedInstanceState == null) {
            replaceFragment(StockFragment())
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_stock -> {
                    replaceFragment(StockFragment())
                    true
                }

                R.id.nav_reminders -> {
                    replaceFragment(RemindersFragment())
                    true
                }

                R.id.nav_settings -> {
                    replaceFragment(SettingsFragment())
                    true
                }

                R.id.nav_scan -> {
                    val intent = Intent(this, ScannerActivity::class.java)
                    scanLauncher.launch(intent)
                    true
                }

                else -> {
                    false
                }
            }
        }

        val workRequest =
            androidx.work
                .PeriodicWorkRequestBuilder<com.example.schrdingerspantry.util.ExpiryCheckWorker>(
                    1,
                    java.util.concurrent.TimeUnit.DAYS,
                ).build()

        androidx.work.WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "expiry_check",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            workRequest,
        )
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
