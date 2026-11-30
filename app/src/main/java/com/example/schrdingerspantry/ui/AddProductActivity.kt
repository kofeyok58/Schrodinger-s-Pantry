package com.example.schrdingerspantry.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.ProductRepository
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
import java.util.Locale

class AddProductActivity : AppCompatActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { ProductRepository(database.appDao()) }

    private var categoriesList: List<Category> = emptyList()
    private var unitsList: List<Unit> = emptyList()

    private var storageLocationsList: List<StorageLocation> = emptyList()

    private var existingProductId: Long = -1L

    private val expiryDateLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val expiryMillis = result.data?.getLongExtra("expiry_date", 0L) ?: 0L
            if (expiryMillis > 0) {
                val format = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
                val dateStr = format.format(java.util.Date(expiryMillis))

                // Находим поле и устанавливаем дату
                findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.editExpiryDate)
                    .setText(dateStr)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_product)


        // 1. Находим поля ввода
        val editName = findViewById<TextInputEditText>(R.id.editName)
        val editBrand = findViewById<TextInputEditText>(R.id.editBrand)
        val editQuantity = findViewById<TextInputEditText>(R.id.editQuantity)

        val editExpiryDate = findViewById<TextInputEditText>(R.id.editExpiryDate)
        val editManufactureDate = findViewById<TextInputEditText>(R.id.editManufactureDate)

        val editBarcode = findViewById<TextInputEditText>(R.id.editBarcode)
        val editStorageLocation = findViewById<MaterialAutoCompleteTextView>(R.id.editStorageLocation)
        val editNote = findViewById<TextInputEditText>(R.id.editNote)

        val editCategory = findViewById<MaterialAutoCompleteTextView>(R.id.editCategory)
        val editUnit = findViewById<MaterialAutoCompleteTextView>(R.id.editUnit)

        // 2. Загружаем категории и подключаем адаптер
        lifecycleScope.launch {
            database.appDao().getCategories().collect { categories ->
                categoriesList = categories
                val adapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_dropdown_item_1line, categories.map { it.name })
                editCategory.setAdapter(adapter)
            }
        }

        // 3. Загружаем единицы и подключаем адаптер
        lifecycleScope.launch {
            database.appDao().getUnits().collect { units ->
                unitsList = units
                val adapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_dropdown_item_1line, units.map { it.name })
                editUnit.setAdapter(adapter)
            }
        }

//        место хранения
        lifecycleScope.launch {
            database.appDao().getStorageLocations().collect { locations ->
                storageLocationsList = locations
                val adapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_dropdown_item_1line, locations.map { it.name })
                editStorageLocation.setAdapter(adapter)
            }
        }

        // 4. АВТОЗАПОЛНЕНИЕ ИЗ СКАНЕРА
        val scannedBarcode = intent.getStringExtra("barcode")
        val scannedName = intent.getStringExtra("name")
        val scannedBrand = intent.getStringExtra("brand")

        existingProductId = intent.getLongExtra("existing_product_id", -1L)

        val textTitle = findViewById<TextView>(R.id.textTitle)
        val textSubtitle = findViewById<TextView>(R.id.textSubtitle)

        if (!scannedBarcode.isNullOrEmpty()) {
            // Если штрихкод есть — мы пришли из сканера
            textTitle.text = "Новый продукт"
            textSubtitle.text = "Продукт найден по штрихкоду"

            // Подставляем штрихкод в поле
            editBarcode.setText(scannedBarcode)

            // Блокируем поле штрихкода, чтобы пользователь случайно его не стер
            editBarcode.isEnabled = false
        } else {
            // Если штрихкода нет — ручной ввод
            textTitle.text = "Добавить вручную"
            textSubtitle.text = "Без штрихкода — тоже можно"
        }

        if (existingProductId != -1L) {
            // Мы добавляем партию к существующему продукту!
            textTitle.text = "Новая партия"
            textSubtitle.text = "Количество и срок добавим следом"

            // Блокируем поля, которые относятся к самому продукту, а не к партии
            editName.isEnabled = false
            editBrand.isEnabled = false
            editCategory.isEnabled = false
            editUnit.isEnabled = false
            editBarcode.isEnabled = false

            // Визуально делаем их "серыми", чтобы было понятно, что их нельзя менять
            editName.alpha = 0.5f
            editBrand.alpha = 0.5f
            editCategory.alpha = 0.5f
            editUnit.alpha = 0.5f
            editBarcode.alpha = 0.5f
        }

        if (!scannedName.isNullOrEmpty()) {
            editName.setText(scannedName)
        }
        if (!scannedBrand.isNullOrEmpty()) {
            editBrand.setText(scannedBrand)
        }

        // 1. Календарь для "Годен до"
//        editExpiryDate.setOnClickListener {
//            showDatePicker(editExpiryDate)
//        }

        editExpiryDate.setOnClickListener {
            val intent = android.content.Intent(this, ExpiryDateActivity::class.java)
            // Передаем дату изготовления, если она уже введена
            val mfgDateStr = editManufactureDate.text.toString().trim()
            if (mfgDateStr.isNotEmpty()) {
                val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                val mfgDate = format.parse(mfgDateStr)?.time
                if (mfgDate != null) {
                    intent.putExtra("manufacture_date", mfgDate)
                }
            }
            expiryDateLauncher.launch(intent)
        }

        // 2. Календарь для "Дата изготовления"
        editManufactureDate.setOnClickListener {
            showDatePicker(editManufactureDate)
        }




        // 5. Кнопка "Назад"
        findViewById<ImageView>(R.id.btnClose).setOnClickListener { finish() }

        // 6. Кнопка "Сохранить" (передаем переменные в метод)
        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            saveProduct(
                editName, editBrand, editQuantity, editExpiryDate, editManufactureDate,
                editBarcode, editStorageLocation, editNote, editCategory, editUnit
            )
        }
    }

    private fun saveProduct(
        editName: TextInputEditText,
        editBrand: TextInputEditText,
        editQuantity: TextInputEditText,
        editExpiryDate: TextInputEditText,
        editManufactureDate: TextInputEditText,
        editBarcode: TextInputEditText,
        editStorageLocation: MaterialAutoCompleteTextView,
        editNote: TextInputEditText,
        editCategory: MaterialAutoCompleteTextView,
        editUnit: MaterialAutoCompleteTextView
    ) {
        val name = editName.text.toString().trim()
        val brand = editBrand.text.toString().trim()
        val quantityStr = editQuantity.text.toString().trim()
        val dateStr = editExpiryDate.text.toString().trim()
        val barcodeStr = editBarcode.text.toString().trim()
        val storageText = editStorageLocation.text.toString().trim()
        val noteStr = editNote.text.toString().trim()

        val categoryText = editCategory.text.toString().trim()
        val unitText = editUnit.text.toString().trim()

        // Валидация
        if (name.isEmpty() || quantityStr.isEmpty() || dateStr.isEmpty() || categoryText.isEmpty() || unitText.isEmpty()) {
            Toast.makeText(this, "Заполните обязательные поля (включая категорию и единицу)", Toast.LENGTH_SHORT).show()
            return
        }

        val quantity = quantityStr.toDoubleOrNull()
        if (quantity == null) {
            Toast.makeText(this, "Неверный формат количества", Toast.LENGTH_SHORT).show()
            return
        }

        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val expiryDateMillis = try {
            dateFormat.parse(dateStr)?.time ?: throw Exception()
        } catch (e: Exception) {
            Toast.makeText(this, "Введите дату в формате ДД.ММ.ГГГГ", Toast.LENGTH_SHORT).show()
            return
        }

        // Парсим дату изготовления (если она есть)
        val manufactureDateStr = editManufactureDate.text.toString().trim()
        var manufactureDateMillis: Long? = null
        if (manufactureDateStr.isNotEmpty()) {
            try {
                manufactureDateMillis = dateFormat.parse(manufactureDateStr)?.time
            } catch (e: Exception) {
                Toast.makeText(this, "Неверный формат даты изготовления", Toast.LENGTH_SHORT).show()
                return
            }
        }


        // Сохраняем в БД в фоне (нужна корутина)
        lifecycleScope.launch {
            // Проверяем, не пришли ли мы из сканера существующего продукта
            if (existingProductId != -1L) {
                // ДОБАВЛЯЕМ ТОЛЬКО НОВУЮ ПАРТИЮ
                val newBatch = Batch(
                    productId = existingProductId,
                    quantity = quantity,
                    manufactureDate = null,
                    expiryDate = expiryDateMillis,
                    storageLocationId = 1,
                    note = noteStr.ifEmpty { null }
                )
                database.appDao().insertBatch(newBatch)
                Toast.makeText(this@AddProductActivity, "Партия добавлена!", Toast.LENGTH_SHORT).show()
            } else {
                // СОЗДАЕМ НОВЫЙ ПРОДУКТ И ПЕРВУЮ ПАРТИЮ

                // 1. Ищем или создаем Категорию
                var category = categoriesList.find { it.name.equals(categoryText, ignoreCase = true) }
                if (category == null) {
                    val newCategory = Category(name = categoryText)
                    val newId = database.appDao().insertCategoryAndGetId(newCategory)
                    category = Category(id = newId, name = categoryText)
                }

                // 2. Ищем или создаем Единицу измерения
                var unit = unitsList.find { it.name.equals(unitText, ignoreCase = true) }
                if (unit == null) {
                    val newUnit = Unit(name = unitText)
                    val newId = database.appDao().insertUnitAndGetId(newUnit)
                    unit = Unit(id = newId, name = unitText)
                }

                var location = storageLocationsList.find { it.name.equals(storageText, ignoreCase = true) }
                if (location == null && storageText.isNotEmpty()) {
                    val newLoc = StorageLocation(name = storageText)
                    val newId = database.appDao().insertStorageLocationAndGetId(newLoc)
                    location = StorageLocation(id = newId, name = storageText)
                }

                // 3. Создаем продукт
                val newProduct = Product(
                    barcode = if (barcodeStr.isNotEmpty()) barcodeStr else intent.getStringExtra("barcode"),
                    name = name,
                    brand = brand.ifEmpty { null },
                    categoryId = category.id,
                    unitId = unit.id,
                    photoUrl = null
                )

                // 4. Создаем партию
                val newBatch = Batch(
                    productId = 0,
                    quantity = quantity,
                    manufactureDate = manufactureDateMillis,
                    expiryDate = expiryDateMillis,
                    storageLocationId = location?.id ?: 1,
                    note = noteStr.ifEmpty { null }
                )

                // 5. Сохраняем всё вместе
                repository.addProductWithFirstBatch(newProduct, newBatch)
                Toast.makeText(this@AddProductActivity, "Продукт добавлен!", Toast.LENGTH_SHORT).show()
            }

            finish()
        }
    }

    private fun showDatePicker(editText: TextInputEditText) {
        val calendar = java.util.Calendar.getInstance()

        // Если в поле уже есть дата, открываем календарь на этой дате
        val currentText = editText.text.toString()
        if (currentText.isNotEmpty()) {
            try {
                val format = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
                val date = format.parse(currentText)
                if (date != null) {
                    calendar.time = date
                }
            } catch (e: Exception) { /* Игнорируем ошибки парсинга */ }
        }

        val datePicker = android.app.DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val selectedDate = java.util.Calendar.getInstance()
                selectedDate.set(year, month, dayOfMonth)
                val format = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
                editText.setText(format.format(selectedDate.time))
            },
            calendar.get(java.util.Calendar.YEAR),
            calendar.get(java.util.Calendar.MONTH),
            calendar.get(java.util.Calendar.DAY_OF_MONTH)
        )

        // Запрещаем выбирать даты в прошлом (для срока годности это логично)
        // Если нужно разрешить, просто удали эту строчку
        // datePicker.datePicker.minDate = System.currentTimeMillis()



        datePicker.show()
    }
}