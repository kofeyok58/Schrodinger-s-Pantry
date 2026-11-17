package com.example.schrdingerspantry.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.data.local.entity.Batch
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ProductDetailsActivity : AppCompatActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { ProductRepository(database.appDao()) }

    private var productId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_details)

        // Получаем ID продукта, переданный из списка
        productId = intent.getLongExtra("product_id", -1)
        if (productId == -1L) {
            finish()
            return
        }

        findViewById<ImageView>(R.id.btnCloseDetails).setOnClickListener { finish() }

        findViewById<MaterialButton>(R.id.btnDeleteProduct).setOnClickListener {
            // Показываем окно подтверждения
            android.app.AlertDialog.Builder(this)
                .setTitle("Удалить продукт?")
                .setMessage("Все партии этого продукта будут удалены безвозвратно.")
                .setPositiveButton("Удалить") { _, _ ->
                    lifecycleScope.launch {
                        // Нам нужен метод в DAO для удаления продукта по ID
                        database.appDao().deleteProductById(productId)
                        Toast.makeText(this@ProductDetailsActivity, "Продукт удален", Toast.LENGTH_SHORT).show()
                        finish() // Закрываем экран и возвращаемся к списку
                    }
                }
                .setNegativeButton("Отмена", null)
                .show()
        }

        // Загружаем данные из БД
        loadProductDetails()
    }

    private fun loadProductDetails() {
        lifecycleScope.launch {
            // Наблюдаем за продуктом (если количество изменится, экран обновится сам)
            database.appDao().getProductByIdFlow(productId).collect { productWithDetails ->
                if (productWithDetails != null) {
                    updateUi(productWithDetails)
                }
            }
        }
    }

    private fun updateUi(item: com.example.schrdingerspantry.data.local.relation.ProductWithDetails) {
        // 1. Заголовки
        findViewById<TextView>(R.id.textProductName).text = item.product.name
        findViewById<TextView>(R.id.textProductBrand).text =
            "${item.product.brand ?: ""} · ${item.category.name}"

        // 2. Общий остаток
        val totalQty = item.batches.sumOf { it.batch.quantity }
        findViewById<TextView>(R.id.textTotalQuantity).text = "$totalQty ${item.unit.name}"

        // 3. Отрисовываем партии
        val container = findViewById<LinearLayout>(R.id.containerBatches)
        container.removeAllViews() // Очищаем старые карточки

        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

        for (batchWithLoc in item.batches) {
            val batchView = LayoutInflater.from(this).inflate(R.layout.item_batch_details, container, false)
            val batch = batchWithLoc.batch

            // Количество
            batchView.findViewById<TextView>(R.id.textBatchQuantity).text =
                "${batch.quantity} ${item.unit.name}"

            // Дата
            batchView.findViewById<TextView>(R.id.textBatchExpiry).text =
                "Годен до ${dateFormat.format(Date(batch.expiryDate))}"

            // Заметка
            val noteView = batchView.findViewById<TextView>(R.id.textBatchNote)
            if (!batch.note.isNullOrEmpty()) {
                noteView.visibility = android.view.View.VISIBLE
                noteView.text = batch.note
            }

            // Статус
            val statusView = batchView.findViewById<TextView>(R.id.textBatchStatus)
            val daysLeft = ((batch.expiryDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)).toInt()

            if (daysLeft < 0) {
                statusView.text = "Просрочено"
                statusView.setTextColor(getColor(R.color.status_expired))
                statusView.setBackgroundColor(getColor(R.color.status_expired_bg))
            } else {
                statusView.text = "Осталось $daysLeft дн."
                statusView.setTextColor(getColor(R.color.status_soon))
                statusView.setBackgroundColor(getColor(R.color.status_soon_bg))
            }

            // Кнопки
            val btnEat = batchView.findViewById<MaterialButton>(R.id.btnEat)
            val btnWriteOff = batchView.findViewById<MaterialButton>(R.id.btnWriteOff)

            // Если просрочено, то "Съесть" нельзя (только списать)
            if (daysLeft < 0) {
                btnEat.isEnabled = false
                btnEat.alpha = 0.5f
            }

            btnEat.setOnClickListener {
                // уменьшаем количество на 1 единицу
                eatBatch(batch, item.unit.name)
            }

            btnWriteOff.setOnClickListener {
                deleteBatch(batch, item.unit.name)
            }

            container.addView(batchView)
        }
    }

    private fun eatBatch(batch: Batch, unitName: String) {
        // если съели, то уменьшаем на 1 (или удаляем, если осталось < 1)
        lifecycleScope.launch {
            if (batch.quantity > 1.0) {
                val updatedBatch = batch.copy(quantity = batch.quantity - 1.0)
                database.appDao().updateBatch(updatedBatch)
                Toast.makeText(this@ProductDetailsActivity, "Съедено 1 $unitName", Toast.LENGTH_SHORT).show()
            } else {
                database.appDao().deleteBatch(batch)
                Toast.makeText(this@ProductDetailsActivity, "Партия съедена полностью", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteBatch(batch: Batch, unitName: String) {
        // Списание — полностью удаляем партию
        lifecycleScope.launch {
            database.appDao().deleteBatch(batch)
            Toast.makeText(this@ProductDetailsActivity, "Партия списана (${batch.quantity} $unitName)", Toast.LENGTH_SHORT).show()
        }
    }
}