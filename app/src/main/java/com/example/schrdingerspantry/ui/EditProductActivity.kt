package com.example.schrdingerspantry.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.data.local.entity.Batch
import com.example.schrdingerspantry.data.local.entity.Category
import com.example.schrdingerspantry.data.local.entity.Product
import com.example.schrdingerspantry.data.local.entity.StorageLocation
import com.example.schrdingerspantry.data.local.entity.Unit
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class EditProductActivity : AppCompatActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private var productId: Long = -1
    private var batchId: Long = -1

    private var categoriesList: List<Category> = emptyList()
    private var unitsList: List<Unit> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_product)

        productId = intent.getLongExtra("product_id", -1)
        batchId = intent.getLongExtra("batch_id", -1)

        if (productId == -1L || batchId == -1L) {
            finish()
            return
        }

        // Находим все поля
        val editName = findViewById<TextInputEditText>(R.id.editEditName)
        val editBrand = findViewById<TextInputEditText>(R.id.editEditBrand)
        val editCategory = findViewById<MaterialAutoCompleteTextView>(R.id.editEditCategory)
        val editBarcode = findViewById<TextInputEditText>(R.id.editBarcode)
        val editQuantity = findViewById<TextInputEditText>(R.id.editEditQuantity)
        val editUnit = findViewById<MaterialAutoCompleteTextView>(R.id.editEditUnit)
        val editManufactureDate = findViewById<TextInputEditText>(R.id.editEditManufactureDate)
        val editExpiryDate = findViewById<TextInputEditText>(R.id.editEditExpiryDate)
        val editStorageLocation = findViewById<MaterialAutoCompleteTextView>(R.id.editEditStorageLocation)
        val editNote = findViewById<TextInputEditText>(R.id.editEditNote)

        findViewById<ImageView>(R.id.btnCloseEdit).setOnClickListener { finish() }

        // Загружаем справочники для автокомплита
        lifecycleScope.launch {
            database.appDao().getCategories().collect { cats ->
                categoriesList = cats
                editCategory.setAdapter(ArrayAdapter(this@EditProductActivity, android.R.layout.simple_dropdown_item_1line, cats.map { it.name }))
            }
        }
        lifecycleScope.launch {
            database.appDao().getUnits().collect { units ->
                unitsList = units
                editUnit.setAdapter(ArrayAdapter(this@EditProductActivity, android.R.layout.simple_dropdown_item_1line, units.map { it.name }))
            }
        }
        lifecycleScope.launch {
            database.appDao().getStorageLocations().collect { locs ->
                editStorageLocation.setAdapter(ArrayAdapter(this@EditProductActivity, android.R.layout.simple_dropdown_item_1line, locs.map { it.name }))
            }
        }

        // Загружаем данные продукта и партии для заполнения
        lifecycleScope.launch {
            val item = database.appDao().getProductWithDetailsById(productId)
            if (item != null) {
                val batch = item.batches.find { it.batch.id == batchId }?.batch
                if (batch != null) {
                    // Заполняем ОБЩИЕ поля
                    editName.setText(item.product.name)
                    editBrand.setText(item.product.brand ?: "")
                    editCategory.setText(item.category.name)
                    editBarcode.setText(item.product.barcode)

                    // Заполняем поля ПАРТИИ
                    editQuantity.setText(if (batch.quantity % 1.0 == 0.0) batch.quantity.toInt().toString() else batch.quantity.toString())
                    editUnit.setText(item.unit.name)
                    editNote.setText(batch.note ?: "")

                    val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    editExpiryDate.setText(format.format(Date(batch.expiryDate)))
                    if (batch.manufactureDate != null) {
                        editManufactureDate.setText(format.format(Date(batch.manufactureDate)))
                    }
                    // Место хранения
                    if (batch.storageLocationId != null) {
                        val location = database.appDao().getStorageLocationById(batch.storageLocationId)
                        editStorageLocation.setText(location?.name ?: "")
                    }
                }
            }
        }

        // Календари
        editExpiryDate.setOnClickListener { showDatePicker(editExpiryDate) }
        editManufactureDate.setOnClickListener { showDatePicker(editManufactureDate) }

        // Кнопка Сохранить
        findViewById<MaterialButton>(R.id.btnSaveChanges).setOnClickListener {
            saveChanges(editName, editBrand, editCategory, editBarcode, editQuantity,
                editUnit, editManufactureDate, editExpiryDate, editStorageLocation, editNote)
        }
    }

    private fun saveChanges(
        editName: TextInputEditText, editBrand: TextInputEditText,
        editCategory: MaterialAutoCompleteTextView, editBarcode: TextInputEditText,  editQuantity: TextInputEditText,
        editUnit: MaterialAutoCompleteTextView, editManufactureDate: TextInputEditText,
        editExpiryDate: TextInputEditText, editStorageLocation: MaterialAutoCompleteTextView,
        editNote: TextInputEditText
    ) {
        val name = editName.text.toString().trim()
        val brand = editBrand.text.toString().trim()
        val categoryText = editCategory.text.toString().trim()
        val barcode = editBarcode.text.toString().trim()
        val qtyStr = editQuantity.text.toString().trim()
        val unitText = editUnit.text.toString().trim()
        val dateStr = editExpiryDate.text.toString().trim()
        val mDateStr = editManufactureDate.text.toString().trim()
        val locText = editStorageLocation.text.toString().trim()
        val noteStr = editNote.text.toString().trim()


        if (name.isEmpty() || qtyStr.isEmpty() || dateStr.isEmpty() || unitText.isEmpty()) {
            Toast.makeText(this, "Заполните обязательные поля", Toast.LENGTH_SHORT).show()
            return
        }

        val quantity = qtyStr.toDoubleOrNull() ?: return
        val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val expiryMillis = format.parse(dateStr)?.time ?: return
        val mfgMillis = if (mDateStr.isNotEmpty()) format.parse(mDateStr)?.time else null

        lifecycleScope.launch {
            // 1. Обновляем КАТЕГОРИЮ (если новая)
            var category = categoriesList.find { it.name.equals(categoryText, true) }
            if (category == null) {
                val newId = database.appDao().insertCategoryAndGetId(Category(name = categoryText))
                category = Category(id = newId, name = categoryText)
            }

            var unit = unitsList.find { it.name.equals(unitText, ignoreCase = true) }
            if (unit == null) {
                val newId = database.appDao().insertUnitAndGetId(Unit(name = unitText))
                unit = Unit(id = newId, name = unitText)
            }

            // 2. Обновляем ПРОДУКТ (общие данные)
//            val currentProduct = database.appDao().getProductById(productId)!! // Получаем текущий продукт
            val currentProduct = database.appDao().getProductWithDetailsById(productId)!! // Получаем текущий продукт
            val updatedProduct = currentProduct.product.copy(
                name = name,
                brand = brand.ifEmpty { null },
                categoryId = category.id,
                barcode = barcode,
                unitId = unit.id
            )
            database.appDao().updateProduct(updatedProduct) // Нужен метод @Update

            // 3. Обновляем МЕСТО ХРАНЕНИЯ
            var locId: Long? = 1L // По умолчанию Холодильник
            if (locText.isNotEmpty()) {
                // Ищем место в базе
                var location = database.appDao().getAllStorageLocationsSync().find { it.name.equals(locText, true) }
                if (location == null) {
                    // Если нет — создаем новое
                    val newLoc = StorageLocation(name = locText)
                    val newLocId = database.appDao().insertStorageLocationAndGetId(newLoc)
                    location = StorageLocation(id = newLocId, name = locText)
                }
                locId = location.id
            }

            // 4. Обновляем ПАРТИЮ
            val currentBatch = database.appDao().getBatchById(batchId)!! // Нужен метод
            val updatedBatch = currentBatch.copy(
                quantity = quantity,
                manufactureDate = mfgMillis,
                expiryDate = expiryMillis,
                storageLocationId = locId,
                note = noteStr.ifEmpty { null }
            )
            database.appDao().updateBatch(updatedBatch)

            Toast.makeText(this@EditProductActivity, "Изменения сохранены", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        }
    }

    private fun showDatePicker(editText: TextInputEditText) {
        val calendar = Calendar.getInstance()
        val datePicker = android.app.DatePickerDialog(this, { _, y, m, d ->
            val cal = Calendar.getInstance(); cal.set(y, m, d)
            editText.setText(SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(cal.time))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        datePicker.show()
    }
}