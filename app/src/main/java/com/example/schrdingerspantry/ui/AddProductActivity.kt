package com.example.schrdingerspantry.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.data.local.entity.Batch
import com.example.schrdingerspantry.data.local.entity.Category
import com.example.schrdingerspantry.data.local.entity.Product
import com.example.schrdingerspantry.data.local.entity.StorageLocation
import com.example.schrdingerspantry.data.local.entity.Unit
import com.example.schrdingerspantry.util.applyDateMask
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddProductActivity : AppCompatActivity() {
    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { ProductRepository(database.appDao()) }

    private var categoriesList: List<Category> = emptyList()
    private var unitsList: List<Unit> = emptyList()

    private var storageLocationsList: List<StorageLocation> = emptyList()

    private var existingProductId: Long = -1L
    private var selectedShelfLifeDays: Int? = null

    // Обработка результата экрана выбора срока годности
    private val expiryDateLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts
                .StartActivityForResult(),
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val expiryMillis = result.data?.getLongExtra("expiry_date", 0L) ?: 0L
                if (expiryMillis > 0) {
                    val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    val dateStr = format.format(Date(expiryMillis))

                    // Подставляем выбранную дату в поле "Годен до"
                    findViewById<TextInputEditText>(R.id.editExpiryDate)
                        .setText(dateStr)

                    // Ловим срок хранения, если он был указан
                    selectedShelfLifeDays = result.data?.getIntExtra("shelf_life_days", 0)
                    if (selectedShelfLifeDays == 0) selectedShelfLifeDays = null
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

        // 2. Загружаем категории
        lifecycleScope.launch {
            database.appDao().getCategories().collect { categories ->
                categoriesList = categories
                val adapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_dropdown_item_1line, categories.map { it.name })
                editCategory.setAdapter(adapter)
            }
        }

        // 3. Загружаем единицы измерения
        lifecycleScope.launch {
            database.appDao().getUnits().collect { units ->
                unitsList = units
                val adapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_dropdown_item_1line, units.map { it.name })
                editUnit.setAdapter(adapter)
            }
        }

        // 4. Загружаем места хранения
        lifecycleScope.launch {
            database.appDao().getStorageLocations().collect { locations ->
                storageLocationsList = locations
                val adapter = ArrayAdapter(this@AddProductActivity, android.R.layout.simple_dropdown_item_1line, locations.map { it.name })
                editStorageLocation.setAdapter(adapter)
            }
        }

        // 5. АВТОЗАПОЛНЕНИЕ ИЗ СКАНЕРА / СУЩЕСТВУЮЩЕГО ПРОДУКТА
        val scannedBarcode = intent.getStringExtra("barcode")
        val scannedName = intent.getStringExtra("name")
        val scannedBrand = intent.getStringExtra("brand")
        val existingCategory = intent.getStringExtra("category_name")
        val existingUnit = intent.getStringExtra("unit_name")

        if (!existingCategory.isNullOrEmpty()) {
            editCategory.setText(existingCategory)
        }
        if (!existingUnit.isNullOrEmpty()) {
            editUnit.setText(existingUnit)
        }

        existingProductId = intent.getLongExtra("existing_product_id", -1L)

        val textTitle = findViewById<TextView>(R.id.textTitle)
        val textSubtitle = findViewById<TextView>(R.id.textSubtitle)

        // 5.1. Заголовок зависит от того, как попали на экран
        if (!scannedBarcode.isNullOrEmpty()) {
            // Пришли из сканера со штрихкодом
            textTitle.text = "Новый продукт"
            textSubtitle.text = "Продукт найден по штрихкоду"
            editBarcode.setText(scannedBarcode)
            editBarcode.isEnabled = false
        } else {
            // Ручной ввод без штрихкода
            textTitle.text = "Добавить вручную"
            textSubtitle.text = "Без штрихкода — тоже можно"
        }

        // 5.2. Режим "новая партия": блокируем поля продукта и подтягиваем его данные из БД
        if (existingProductId != -1L) {
            textTitle.text = "Новая партия"
            textSubtitle.text = "Количество и срок добавим следом"

            // Блокируем поля, которые уже определены у продукта
            editName.isEnabled = false
            editBrand.isEnabled = false
            editCategory.isEnabled = false
            editUnit.isEnabled = false
            editBarcode.isEnabled = false

            editName.alpha = 0.5f
            editBrand.alpha = 0.5f
            editCategory.alpha = 0.5f
            editUnit.alpha = 0.5f
            editBarcode.alpha = 0.5f

            // Загружаем данные продукта из БД и заполняем поля
            lifecycleScope.launch {
                val productWithDetails = database.appDao().getProductWithDetailsById(existingProductId)
                if (productWithDetails != null) {
                    val product = productWithDetails.product

                    editName.setText(product.name)
                    editBrand.setText(product.brand ?: "")
                    editBarcode.setText(product.barcode ?: "")
                    editCategory.setText(productWithDetails.category.name)
                    editUnit.setText(productWithDetails.unit.name)

                    // Подтягиваем срок хранения продукта, если он задан
                    if (product.shelfLifeDays != null) {
                        selectedShelfLifeDays = product.shelfLifeDays
                    }
                }
            }
        }

        // Подставляем название и бренд, если их вернул сканер
        if (!scannedName.isNullOrEmpty()) editName.setText(scannedName)
        if (!scannedBrand.isNullOrEmpty()) editBrand.setText(scannedBrand)

        // 6. ЛОГИКА ДЛЯ КАЛЕНДАРЕЙ

        // Применяем маску к обоим полям
        editManufactureDate.applyDateMask()
        editExpiryDate.applyDateMask()

        // Убираем inputType="date", чтобы избежать конфликтов с маской
        editManufactureDate.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        editExpiryDate.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        // 6.1. Дата изготовления — календарь по иконке
        val layoutManufacture = findViewById<TextInputLayout>(R.id.layoutManufactureDate)
        val layoutExpiry = findViewById<TextInputLayout>(R.id.layoutExpiryDate)

        // Клик по иконке "Дата изготовления"
        layoutManufacture?.setEndIconOnClickListener {
            showDatePicker(editManufactureDate)
        }

        // 6.2. Годен до — выбор на отдельном экране
        layoutExpiry?.setEndIconOnClickListener {
            launchExpiryDatePicker(editManufactureDate, editExpiryDate)
        }

        // 6.3. АВТОПОДСЧЁТ: как только введена полная дата изготовления, вычисляем срок годности
        editManufactureDate.doAfterTextChanged { text ->
            val dateStr = text.toString().trim()
            // Ждём полную дату (ДД.ММ.ГГГГ)
            if (dateStr.length == 10 && selectedShelfLifeDays != null && selectedShelfLifeDays!! > 0) {
                try {
                    val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    val mfgDate = format.parse(dateStr)
                    if (mfgDate != null) {
                        val cal = Calendar.getInstance().apply { time = mfgDate }
                        cal.add(Calendar.DAY_OF_YEAR, selectedShelfLifeDays!!)
                        val expiryFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                        editExpiryDate.setText(expiryFormat.format(cal.time))
                    }
                } catch (_: Exception) {
                    // Игнорируем, пока дата не введена до конца
                }
            }
        }

        // 7. Кнопки
        findViewById<ImageView>(R.id.btnClose).setOnClickListener { finish() }

        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            saveProduct(
                editName,
                editBrand,
                editQuantity,
                editExpiryDate,
                editManufactureDate,
                editBarcode,
                editStorageLocation,
                editNote,
                editCategory,
                editUnit,
            )
        }
    }

    // Запуск экрана ExpiryDateActivity для выбора срока годности
    private fun launchExpiryDatePicker(
        editManufactureDate: TextInputEditText,
        editExpiryDate: TextInputEditText,
    ) {
        val intent = Intent(this, ExpiryDateActivity::class.java)
        // Если дата изготовления уже заполнена — передаём её на экран выбора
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
        editUnit: MaterialAutoCompleteTextView,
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

        // Валидация обязательных полей
        if (name.isEmpty() || quantityStr.isEmpty() || dateStr.isEmpty() || categoryText.isEmpty() || unitText.isEmpty()) {
            Toast.makeText(this, "Заполните обязательные поля (включая категорию и единицу)", Toast.LENGTH_SHORT).show()
            return
        }

        val quantity = quantityStr.toDoubleOrNull()
        if (quantity == null) {
            Toast.makeText(this, "Неверный формат количества", Toast.LENGTH_SHORT).show()
            return
        }

        // Парсим дату срока годности
        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val expiryDateMillis =
            try {
                dateFormat.parse(dateStr)?.time ?: throw Exception()
            } catch (_: Exception) {
                Toast.makeText(this, "Введите дату в формате ДД.ММ.ГГГГ", Toast.LENGTH_SHORT).show()
                return
            }

        // Парсим дату изготовления (если она есть)
        val manufactureDateStr = editManufactureDate.text.toString().trim()
        var manufactureDateMillis: Long? = null
        if (manufactureDateStr.isNotEmpty()) {
            try {
                manufactureDateMillis = dateFormat.parse(manufactureDateStr)?.time
            } catch (_: Exception) {
                Toast.makeText(this, "Неверный формат даты изготовления", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Сохраняем в БД в фоне
        lifecycleScope.launch {
            // Проверяем, не пришли ли мы из сканера существующего продукта
            if (existingProductId != -1L) {
                // ВЕТКА 1: добавляем только новую партию к существующему продукту
                val newBatch =
                    Batch(
                        productId = existingProductId,
                        quantity = quantity,
                        manufactureDate = null,
                        expiryDate = expiryDateMillis,
                        storageLocationId = 1,
                        note = noteStr.ifEmpty { null },
                    )
                database.appDao().insertBatch(newBatch)
                Toast.makeText(this@AddProductActivity, "Партия добавлена!", Toast.LENGTH_SHORT).show()
            } else {
                // ВЕТКА 2: создаем новый продукт и первую партию

                // 1. Ищем или создаем категорию
                var category = categoriesList.find { it.name.equals(categoryText, ignoreCase = true) }
                if (category == null) {
                    val newCategory = Category(name = categoryText)
                    val newId = database.appDao().insertCategoryAndGetId(newCategory)
                    category = Category(id = newId, name = categoryText)
                }

                // 2. Ищем или создаем единицу измерения
                var unit = unitsList.find { it.name.equals(unitText, ignoreCase = true) }
                if (unit == null) {
                    val newUnit = Unit(name = unitText)
                    val newId = database.appDao().insertUnitAndGetId(newUnit)
                    unit = Unit(id = newId, name = unitText)
                }

                // 3. Ищем или создаем место хранения (необязательно)
                var location = storageLocationsList.find { it.name.equals(storageText, ignoreCase = true) }
                if (location == null && storageText.isNotEmpty()) {
                    val newLoc = StorageLocation(name = storageText)
                    val newId = database.appDao().insertStorageLocationAndGetId(newLoc)
                    location = StorageLocation(id = newId, name = storageText)
                }

                // 4. Создаем продукт
                val newProduct =
                    Product(
                        barcode = if (barcodeStr.isNotEmpty()) barcodeStr else intent.getStringExtra("barcode"),
                        name = name,
                        brand = brand.ifEmpty { null },
                        categoryId = category.id,
                        unitId = unit.id,
                        photoUrl = null,
                        shelfLifeDays = selectedShelfLifeDays,
                    )

                // 5. Создаем первую партию
                val newBatch =
                    Batch(
                        productId = 0,
                        quantity = quantity,
                        manufactureDate = manufactureDateMillis,
                        expiryDate = expiryDateMillis,
                        storageLocationId = location?.id ?: 1,
                        note = noteStr.ifEmpty { null },
                    )

                // 6. Сохраняем всё вместе
                repository.addProductWithFirstBatch(newProduct, newBatch)
                Toast.makeText(this@AddProductActivity, "Продукт добавлен!", Toast.LENGTH_SHORT).show()
            }

            finish()
        }
    }

    // Показ стандартного DatePickerDialog (используется для даты изготовления)
    private fun showDatePicker(editText: TextInputEditText) {
        val calendar = Calendar.getInstance()

        // Если в поле уже есть дата — открываем календарь на этой дате
        val currentText = editText.text.toString()
        if (currentText.isNotEmpty()) {
            try {
                val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                val date = format.parse(currentText)
                if (date != null) {
                    calendar.time = date
                }
            } catch (_: Exception) {
                // Игнорируем ошибки парсинга
            }
        }

        val datePicker =
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    val selectedDate = Calendar.getInstance()
                    selectedDate.set(year, month, dayOfMonth)
                    val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    editText.setText(format.format(selectedDate.time))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH),
            )

        datePicker.show()
    }
}
