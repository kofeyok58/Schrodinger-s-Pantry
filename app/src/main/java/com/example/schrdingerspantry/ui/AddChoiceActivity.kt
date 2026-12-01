package com.example.schrdingerspantry.ui

import android.os.Bundle
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.R
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class AddChoiceActivity : AppCompatActivity() {
    private val database by lazy {
        com.example.schrdingerspantry.data.local.AppDatabase
            .getDatabase(this)
    }
    private val scanLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts
                .StartActivityForResult(),
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val barcode = result.data?.getStringExtra("barcode")
                if (barcode != null) {
                    // Поиск продукта в интернете по штрихкоду
                    searchProductInOpenFoodFacts(barcode)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_choice)

        // Кнопка закрытия (крестик / стрелочка)
        findViewById<ImageView>(R.id.btnClose).setOnClickListener {
            finish() // Закрывает этот экран и возвращает на главный
        }

        // Кнопка "По штрихкоду"
        findViewById<MaterialButton>(R.id.btnScanBarcode).setOnClickListener {
            val intent = android.content.Intent(this, ScannerActivity::class.java)
            scanLauncher.launch(intent)
        }

        // Кнопка "Ввести вручную"
        findViewById<MaterialButton>(R.id.btnEnterManually).setOnClickListener {
            val intent = android.content.Intent(this, AddProductActivity::class.java)
            startActivity(intent)
        }
    }

    private fun searchProductInOpenFoodFacts(barcode: String) {
        android.widget.Toast
            .makeText(this, "Ищем продукт...", android.widget.Toast.LENGTH_SHORT)
            .show()

        lifecycleScope.launch {
            // 1. Сначала поиск по локальной базе
            val localProduct = database.appDao().getProductByBarcode(barcode)

            if (localProduct != null) {
                // Товар есть, открываем форму для новой партии
                android.widget.Toast
                    .makeText(this@AddChoiceActivity, "Товар найден в кладовке", android.widget.Toast.LENGTH_SHORT)
                    .show()

                val intent = android.content.Intent(this@AddChoiceActivity, AddProductActivity::class.java)
                intent.putExtra("barcode", barcode)
                intent.putExtra("existing_product_id", localProduct.product.id) // Передаем ID существующего продукта

                // Передаем данные для автозаполнения (они будут неактивны)
                intent.putExtra("name", localProduct.product.name)
                intent.putExtra("brand", localProduct.product.brand)
                startActivity(intent)
                finish()
            } else {
                // 2. Если в базе нет - поиск в интернете
                try {
                    val response =
                        com.example.schrdingerspantry.data.remote.RetrofitClient.api
                            .getProductByBarcode(barcode)

                    if (response.status == 1 && response.product != null) {
                        val intent = android.content.Intent(this@AddChoiceActivity, AddProductActivity::class.java)
                        intent.putExtra("barcode", barcode)
                        intent.putExtra("name", response.product.productName)
                        intent.putExtra("brand", response.product.brands)
                        startActivity(intent)
                        finish()
                    } else {
                        // Не нашли нигде — ручной ввод
                        val intent = android.content.Intent(this@AddChoiceActivity, AddProductActivity::class.java)
                        intent.putExtra("barcode", barcode)
                        startActivity(intent)
                        finish()
                    }
                } catch (_: Exception) {
                    val intent = android.content.Intent(this@AddChoiceActivity, AddProductActivity::class.java)
                    intent.putExtra("barcode", barcode)
                    startActivity(intent)
                    finish()
                }
            }
        }
    }
}
