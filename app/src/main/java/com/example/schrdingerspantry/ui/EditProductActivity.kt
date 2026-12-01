package com.example.schrdingerspantry.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.data.local.entity.Category
import com.example.schrdingerspantry.data.local.entity.StorageLocation
import com.example.schrdingerspantry.data.local.entity.Unit
import com.example.schrdingerspantry.util.applyDateMask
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
                    findViewById<TextInputEditText>(R.id.editExpiryDate).setText(dateStr)

                    // Ловим срок хранения, если он был указан
                    selectedShelfLifeDays = result.data?.getIntExtra("shelf_life_days", 0)
                    if (selectedShelfLifeDays == 0) selectedShelfLifeDays = null
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_product)

        // 1. Читаем ID продукта и партии из интента
        productId = intent.getLongExtra("product_id", -1)
        batchId = intent.getLongExtra("batch_id", -1)

        // Без этих ID экран не имеет смысла — закрываемся
        if (productId == -1L || batchId == -1L) {
            finish()
            return
        }

        // 2. Находим поля ввода
        val editName = findViewById<TextInputEditText>(R.id.editEditName)
        val editBrand = findViewById<TextInputEditText>(R.id.editEditBrand)
        val editCategory = findViewById<MaterialAutoCompleteTextView>(R.id.editEditCategory)
        val editBarcode = findViewById<TextInputEditText>(R.id.editBarcode)
        val editQuantity = findViewById<TextInputEditText>(R.id.editEditQuantity)
        val editUnit = findViewById<MaterialAutoCompleteTextView>(R.id.editEditUnit)
        val editManufactureDate = findViewById<TextInputEditText>(R.id.editManufactureDate)
        val editExpiryDate = findViewById<TextInputEditText>(R.id.editExpiryDate)
        val editStorageLocation = findViewById<MaterialAutoCompleteTextView>(R.id.editEditStorageLocation)
        val editNote = findViewById<TextInputEditText>(R.id.editEditNote)

        // Кнопка закрытия экрана
        findViewById<ImageView>(R.id.btnCloseEdit).setOnClickListener { finish() }

        // 3. Загружаем справочники для автокомплита
        lifecycleScope.launch {
            database.appDao().getCategories().collect { cats ->
                categoriesList = cats
                editCategory
                    .setAdapter(ArrayAdapter(this@EditProductActivity, android.R.layout.simple_dropdown_item_1line, cats.map { it.name }))
            }
        }
        lifecycleScope.launch {
            database.appDao().getUnits().collect { units ->
                unitsList = units
                editUnit
                    .setAdapter(ArrayAdapter(this@EditProductActivity, android.R.layout.simple_dropdown_item_1line, units.map { it.name }))
            }
        }
        lifecycleScope.launch {
            database.appDao().getStorageLocations().collect { locs ->
                editStorageLocation
                    .setAdapter(ArrayAdapter(this@EditProductActivity, android.R.layout.simple_dropdown_item_1line, locs.map { it.name }))
            }
        }

        // 4. Загружаем данные продукта и партии и заполняем поля
        lifecycleScope.launch {
            val item = database.appDao().getProductWithDetailsById(productId)
            if (item != null) {
                val batch = item.batches.find { it.batch.id == batchId }?.batch
                if (batch != null) {
                    // Заполняем ОБЩИЕ поля продукта
                    editName.setText(item.product.name)
                    editBrand.setText(item.product.brand ?: "")
                    editCategory.setText(item.category.name)
                    editBarcode.setText(item.product.barcode)
                    selectedShelfLifeDays = item.product.shelfLifeDays

                    // Заполняем поля ПАРТИИ
                    editQuantity.setText(if (batch.quantity % 1.0 == 0.0) batch.quantity.toInt().toString() else batch.quantity.toString())
                    editUnit.setText(item.unit.name)
                    editNote.setText(batch.note ?: "")

                    val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                    editExpiryDate.setText(format.format(Date(batch.expiryDate)))
                    if (batch.manufactureDate != null) {
                        editManufactureDate.setText(format.format(Date(batch.manufactureDate)))
                    }

                    // Подставляем название места хранения по его ID
                    if (batch.storageLocationId != null) {
                        val location = database.appDao().getStorageLocationById(batch.storageLocationId)
                        editStorageLocation.setText(location?.name ?: "")
                    }
                }
            }
        }

        // 5. НАСТРОЙКА ДАТ: маска ввода и иконки-календари

        // 5.1. Применяем маску и ставим числовой тип ввода
        // (убираем inputType="date", чтобы избежать конфликтов с нашей маской)
        editManufactureDate.applyDateMask()
        editExpiryDate.applyDateMask()
        editManufactureDate.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        editExpiryDate.inputType = android.text.InputType.TYPE_CLASS_NUMBER

        // 5.2. Клик по иконкам открывает выбор даты
        val layoutManufacture = findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layoutEditManufactureDate)
        val layoutExpiry = findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.layoutEditExpiryDate)

        // Иконка "Дата изготовления" — стандартный календарь
        layoutManufacture?.setEndIconOnClickListener {
            showDatePicker(editManufactureDate)
        }

        // Иконка "Годен до" — выбор на отдельном экране
        layoutExpiry?.setEndIconOnClickListener {
            launchExpiryDatePicker(editManufactureDate, editExpiryDate)
        }

        // 5.3. АВТОПОДСЧЁТ: как только введена полная дата изготовления, вычисляем срок годности
        editManufactureDate.doAfterTextChanged { text ->
            val dateStr = text.toString().trim()
            // Ждём полную дату (ДД.ММ.ГГГГ) и известный срок хранения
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

        // 6. Кнопка "Сохранить"
        findViewById<MaterialButton>(R.id.btnSaveChanges).setOnClickListener {
            saveChanges(
                editName,
                editBrand,
                editCategory,
                editBarcode,
                editQuantity,
                editUnit,
                editManufactureDate,
                editExpiryDate,
                editStorageLocation,
                editNote,
            )
        }
    }

    // Запуск экрана ExpiryDateActivity для выбора срока годности
    private fun launchExpiryDatePicker(
        editManufactureDate: TextInputEditText,
        editExpiryDate: TextInputEditText,
    ) {
        val intent = Intent(this, ExpiryDateActivity::class.java)

        // Если дата изготовления введена полностью — передаём её на экран выбора
        val mfgDateStr = editManufactureDate.text.toString().trim()
        if (mfgDateStr.length == 10) {
            val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val mfgDate = format.parse(mfgDateStr)?.time
            if (mfgDate != null) {
                intent.putExtra("manufacture_date", mfgDate)
            }
        }

        // Передаём сохранённый срок хранения, чтобы календарь открылся с нужным предзаполнением
        if (selectedShelfLifeDays != null && selectedShelfLifeDays!! > 0) {
            intent.putExtra("prefill_shelf_life_value", selectedShelfLifeDays)
            intent.putExtra("prefill_shelf_life_unit", "days")
        }

        expiryDateLauncher.launch(intent)
    }

    private fun saveChanges(
        editName: TextInputEditText,
        editBrand: TextInputEditText,
        editCategory: MaterialAutoCompleteTextView,
        editBarcode: TextInputEditText,
        editQuantity: TextInputEditText,
        editUnit: MaterialAutoCompleteTextView,
        editManufactureDate: TextInputEditText,
        editExpiryDate: TextInputEditText,
        editStorageLocation: MaterialAutoCompleteTextView,
        editNote: TextInputEditText,
    ) {
        // Считываем значения полей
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

        // Валидация обязательных полей
        if (name.isEmpty() || qtyStr.isEmpty() || dateStr.isEmpty() || unitText.isEmpty()) {
            Toast.makeText(this, "Заполните обязательные поля", Toast.LENGTH_SHORT).show()
            return
        }

        // Парсим количество и даты
        val quantity = qtyStr.toDoubleOrNull() ?: return
        val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val expiryMillis = format.parse(dateStr)?.time ?: return
        val mfgMillis = if (mDateStr.isNotEmpty()) format.parse(mDateStr)?.time else null

        lifecycleScope.launch {
            // 1. Ищем или создаем категорию
            var category = categoriesList.find { it.name.equals(categoryText, true) }
            if (category == null) {
                val newId = database.appDao().insertCategoryAndGetId(Category(name = categoryText))
                category = Category(id = newId, name = categoryText)
            }

            // 2. Ищем или создаем единицу измерения
            var unit = unitsList.find { it.name.equals(unitText, ignoreCase = true) }
            if (unit == null) {
                val newId = database.appDao().insertUnitAndGetId(Unit(name = unitText))
                unit = Unit(id = newId, name = unitText)
            }

            // 3. Обновляем продукт (общие данные)
            val currentProduct = database.appDao().getProductWithDetailsById(productId)!!
            val updatedProduct =
                currentProduct.product.copy(
                    name = name,
                    brand = brand.ifEmpty { null },
                    categoryId = category.id,
                    barcode = barcode,
                    unitId = unit.id,
                    shelfLifeDays = selectedShelfLifeDays,
                )
            database.appDao().updateProduct(updatedProduct)

            // 4. Ищем или создаем место хранения
            var locId: Long? = 1L // По умолчанию — "Холодильник" (ID 1)
            if (locText.isNotEmpty()) {
                // Ищем место в базе, если нет — создаем новое
                var location = database.appDao().getAllStorageLocationsSync().find { it.name.equals(locText, true) }
                if (location == null) {
                    val newLoc = StorageLocation(name = locText)
                    val newLocId = database.appDao().insertStorageLocationAndGetId(newLoc)
                    location = StorageLocation(id = newLocId, name = locText)
                }
                locId = location.id
            }

            // 5. Обновляем партию
            val currentBatch = database.appDao().getBatchById(batchId)!!
            val updatedBatch =
                currentBatch.copy(
                    quantity = quantity,
                    manufactureDate = mfgMillis,
                    expiryDate = expiryMillis,
                    storageLocationId = locId,
                    note = noteStr.ifEmpty { null },
                )
            database.appDao().updateBatch(updatedBatch)

            // 6. Сообщаем об успехе и закрываем экран
            Toast.makeText(this@EditProductActivity, "Изменения сохранены", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        }
    }

    // Показ стандартного DatePickerDialog (используется для даты изготовления)
    private fun showDatePicker(editText: TextInputEditText) {
        val calendar = Calendar.getInstance()

        // Если в поле уже есть дата — открываем календарь на этой дате
        val currentText = editText.text.toString().trim()
        if (currentText.length == 10) {
            try {
                val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                val date = format.parse(currentText)
                if (date != null) calendar.time = date
            } catch (_: Exception) {
                // Игнорируем ошибки парсинга
            }
        }

        val datePicker =
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    val cal = Calendar.getInstance()
                    cal.set(y, m, d)
                    editText.setText(
                        SimpleDateFormat(
                            "dd.MM.yyyy",
                            Locale.getDefault(),
                        ).format(cal.time),
                    )
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH),
            )

        datePicker.show()
    }
}
