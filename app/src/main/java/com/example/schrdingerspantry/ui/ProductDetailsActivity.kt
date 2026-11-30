package com.example.schrdingerspantry.ui

import android.content.Intent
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

    private val editLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            // Если вернулись с сохранением — обновляем данные
            loadProductDetails()
        }
    }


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

        // 1. Обработчик для большой кнопки "Удалить из кладовки"
        findViewById<MaterialButton>(R.id.btnDeleteProduct).setOnClickListener {
            showDeleteDialog()
        }

        // 2. ВОТ СЮДА ВСТАВЛЯЕМ ОБРАБОТЧИК ДЛЯ "ТРЕХ ТОЧЕК"
        findViewById<ImageView>(R.id.btnMoreOptions).setOnClickListener { view ->
            val popup = androidx.appcompat.widget.PopupMenu(this, view)
            popup.menu.add("Удалить продукт")
            // Сюда можно добавить "Редактировать" в будущем
            popup.setOnMenuItemClickListener { item ->
                if (item.title == "Удалить продукт") {
                    showDeleteDialog() // Вызываем тот же диалог
                }
                true
            }
            popup.show()
        }

        // Загружаем данные из БД
        loadProductDetails()
    }

    // 3. ВЫНОСИМ ДИАЛОГ В ОТДЕЛЬНЫЙ МЕТОД
    private fun showDeleteDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Удалить продукт?")
            .setMessage("Все партии этого продукта будут удалены безвозвратно.")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    database.appDao().deleteProductById(productId)
                    Toast.makeText(this@ProductDetailsActivity, "Продукт удален", Toast.LENGTH_SHORT).show()
                    finish() // Закрываем экран и возвращаемся к списку
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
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

        findViewById<MaterialButton>(R.id.btnAddNewBatch).setOnClickListener {
            val intent = Intent(this, AddProductActivity::class.java)
            intent.putExtra("existing_product_id", item.product.id)
            intent.putExtra("barcode", item.product.barcode)
            intent.putExtra("name", item.product.name)
            intent.putExtra("brand", item.product.brand)
            startActivity(intent)
        }

        // 2. Общий остаток
        val totalQty = item.batches.sumOf { it.batch.quantity }
        val cleanQty = if (totalQty % 1.0 == 0.0) totalQty.toInt().toString() else totalQty.toString()
        findViewById<TextView>(R.id.textTotalQuantity).text = "$cleanQty ${item.unit.name}"

        // 3. Отрисовываем партии
        val container = findViewById<LinearLayout>(R.id.containerBatches)
        container.removeAllViews() // Очищаем старые карточки

        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

        for (batchWithLoc in item.batches) {
            val batchView = LayoutInflater.from(this).inflate(R.layout.item_batch_details, container, false)
            val batch = batchWithLoc.batch

            // 1. КРАСИВОЕ КОЛИЧЕСТВО (убираем .0, если число целое)
            val cleanQty = if (batch.quantity % 1.0 == 0.0) {
                batch.quantity.toInt().toString()
            } else {
                batch.quantity.toString()
            }
            batchView.findViewById<TextView>(R.id.textBatchQuantity).text =
                "$cleanQty ${item.unit.name}"

            // Дата
            batchView.findViewById<TextView>(R.id.textBatchExpiry).text =
                "Годен до ${dateFormat.format(Date(batch.expiryDate))}"

            // Заметка
            val noteView = batchView.findViewById<TextView>(R.id.textBatchNote)
            if (!batch.note.isNullOrEmpty()) {
                noteView.visibility = android.view.View.VISIBLE
                noteView.text = batch.note
            }

            val nowCal = Calendar.getInstance()
            val expiryCal = Calendar.getInstance().apply { timeInMillis = batch.expiryDate }

            // Обнуляем время у обеих дат (оставляем только год, месяц, день)
            nowCal.set(Calendar.HOUR_OF_DAY, 0)
            nowCal.set(Calendar.MINUTE, 0)
            nowCal.set(Calendar.SECOND, 0)
            nowCal.set(Calendar.MILLISECOND, 0)

            expiryCal.set(Calendar.HOUR_OF_DAY, 0)
            expiryCal.set(Calendar.MINUTE, 0)
            expiryCal.set(Calendar.SECOND, 0)
            expiryCal.set(Calendar.MILLISECOND, 0)

            // Статус
            val statusView = batchView.findViewById<TextView>(R.id.textBatchStatus)
            val daysLeft = ((expiryCal.timeInMillis - nowCal.timeInMillis) / (1000 * 60 * 60 * 24)).toInt() - 1

            if (daysLeft <= 0) {
                statusView.text = "Просрочено"
                statusView.setTextColor(getColor(R.color.status_expired))
                statusView.setBackgroundColor(getColor(R.color.status_expired_bg))
            } else if (daysLeft == 1) {
                statusView.text = "Сегодня"
                statusView.setTextColor(getColor(R.color.status_soon))
                statusView.setBackgroundColor(getColor(R.color.status_soon_bg))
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
                showEatDialog(batch, item.unit.name)
            }

            btnWriteOff.setOnClickListener {
                deleteBatch(batch, item.unit.name)
            }

            val btnEditBatch = batchView.findViewById<TextView>(R.id.btnEditBatch)
            btnEditBatch.setOnClickListener {
                val intent = android.content.Intent(this, EditProductActivity::class.java)
                intent.putExtra("product_id", item.product.id)
                intent.putExtra("batch_id", batch.id)
                editLauncher.launch(intent)
            }

            container.addView(batchView)
        }
    }

    private fun showEatDialog(batch: Batch, unitName: String) {
        val input = android.widget.EditText(this)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.setText("1") // По умолчанию 1

        android.app.AlertDialog.Builder(this)
            .setTitle("Сколько съесть?")
            .setMessage("В партии есть ${batch.quantity} $unitName")
            .setView(input)
            .setPositiveButton("Съесть") { _, _ ->
                val amount = input.text.toString().toDoubleOrNull() ?: 0.0
                if (amount > 0 && amount <= batch.quantity) {
                    lifecycleScope.launch {
                        if (amount == batch.quantity) {
                            database.appDao().deleteBatch(batch)
                        } else {
                            val updated = batch.copy(quantity = batch.quantity - amount)
                            database.appDao().updateBatch(updated)
                        }
                        Toast.makeText(this@ProductDetailsActivity, "Съедено $amount $unitName", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@ProductDetailsActivity, "Неверное количество", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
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