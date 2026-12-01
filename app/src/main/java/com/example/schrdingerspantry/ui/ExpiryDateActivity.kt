package com.example.schrdingerspantry.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ExpiryDateActivity : AppCompatActivity() {
    private var selectedDate: Calendar = Calendar.getInstance()
    private var manufactureDate: Calendar? = null
    private var currentMonth: Calendar = Calendar.getInstance()
    private lateinit var calendarAdapter: CalendarAdapter

    private lateinit var textCalculatedDate: TextView
    private lateinit var textDaysRemaining: TextView
    private lateinit var textCurrentMonth: TextView
    private lateinit var editDaysInput: TextInputEditText
    private lateinit var spinnerUnit: Spinner
    private lateinit var btnConfirmDate: MaterialButton

    private lateinit var radioGroup: RadioGroup
    private lateinit var radioExpiryDate: RadioButton
    private lateinit var radioShelfLife: RadioButton
    private lateinit var layoutExpiryDate: LinearLayout
    private lateinit var layoutShelfLife: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_expiry_date)

        val mfg = intent.getLongExtra("manufacture_date", -1L)
        if (mfg != -1L) {
            manufactureDate = Calendar.getInstance().apply { timeInMillis = mfg }
        }

        // Находим элементы
        textCalculatedDate = findViewById(R.id.textCalculatedDate)
        textDaysRemaining = findViewById(R.id.textDaysRemaining)
        textCurrentMonth = findViewById(R.id.textCurrentMonth)
        editDaysInput = findViewById(R.id.editDaysInput)
        spinnerUnit = findViewById(R.id.spinnerUnit)
        btnConfirmDate = findViewById(R.id.btnConfirmDate)

        radioGroup = findViewById(R.id.radioGroup)
        radioExpiryDate = findViewById(R.id.radioExpiryDate)
        radioShelfLife = findViewById(R.id.radioShelfLife)
        layoutExpiryDate = findViewById(R.id.layoutExpiryDate)
        layoutShelfLife = findViewById(R.id.layoutShelfLife)

        // Настраиваем календарь (Адаптер создаем ОДИН раз)
        val recycler = findViewById<RecyclerView>(R.id.recyclerCalendar)
        recycler.layoutManager = GridLayoutManager(this, 7)

        // Инициализация адаптера с пустым списком
        calendarAdapter =
            CalendarAdapter(emptyList()) { date ->
                selectedDate = date
                radioExpiryDate.isChecked = true // При клике на календарь переключаем на "Годен до"
                updateUI()
            }
        recycler.adapter = calendarAdapter

        // Обработка переключения RadioButton
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioExpiryDate) {
                layoutExpiryDate.visibility = View.VISIBLE
                layoutShelfLife.visibility = View.GONE
            } else {
                layoutExpiryDate.visibility = View.GONE
                layoutShelfLife.visibility = View.VISIBLE
            }
            updateUI()
        }

        // Слушатели
        findViewById<ImageView>(R.id.btnCloseDate).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btnPrevMonth).setOnClickListener { changeMonth(-1) }
        findViewById<ImageView>(R.id.btnNextMonth).setOnClickListener { changeMonth(1) }

        // Ввод срока (сутки/месяцы)
        editDaysInput.setOnEditorActionListener { _, _, _ ->
            calculateFromDays()
            false
        }
        // Добавим слушатель на изменение текста, чтобы пересчитывать на лету
        editDaysInput.doAfterTextChanged { calculateFromDays() }

        // Слушатель на смену единицы измерения в спиннере
        spinnerUnit.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long,
                ) {
                    calculateFromDays()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

        // Кнопка "Выбрать"
        btnConfirmDate.setOnClickListener {
            val resultIntent = Intent()
            resultIntent.putExtra("expiry_date", selectedDate.timeInMillis)

            // Передаем срок хранения, только если он реально введен
            if (radioShelfLife.isChecked) {
                val daysStr = editDaysInput.text.toString().trim()
                val amount = daysStr.toIntOrNull() ?: 0
                val isMonths = spinnerUnit.selectedItemPosition == 1
                val totalDays = if (isMonths) amount * 30 else amount
                if (totalDays > 0) {
                    resultIntent.putExtra("shelf_life_days", totalDays)
                }
            }
            setResult(RESULT_OK, resultIntent)
            finish()
        }

        // Первичная инициализация
        if (manufactureDate != null) {
            // Если дата изготовления передана, можно сразу предложить расчет по суткам
            radioShelfLife.isChecked = true
            layoutShelfLife.visibility = View.VISIBLE
            layoutExpiryDate.visibility = View.GONE
        } else {
            radioExpiryDate.isChecked = true
        }

        updateUI()
    }

    private fun calculateFromDays() {
        val daysStr = editDaysInput.text.toString().trim()
        if (daysStr.isEmpty()) return

        val amount = daysStr.toIntOrNull() ?: return

        // Важно: если дата изготовления не передана, берем сегодня
        val baseDate = manufactureDate?.clone() as? Calendar ?: Calendar.getInstance()

        // Проверяем единицу измерения (0 - сутки, 1 - месяцы, если у тебя так в массиве)
        val isMonths = spinnerUnit.selectedItemPosition == 1

        if (isMonths) {
            baseDate.add(Calendar.MONTH, amount)
        } else {
            baseDate.add(Calendar.DAY_OF_YEAR, amount)
        }

        selectedDate = baseDate
        currentMonth = baseDate.clone() as Calendar
        updateUI()
    }

    private fun changeMonth(offset: Int) {
        currentMonth.add(Calendar.MONTH, offset)
        updateUI()
    }

    private fun updateUI() {
        // Обновляем плашку
        val format = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))
        textCalculatedDate.text = format.format(selectedDate.time)

        val today = Calendar.getInstance()
        // Считаем разницу в днях корректно
        val diffMillis = selectedDate.timeInMillis - today.timeInMillis
        val diffDays = diffMillis / (1000 * 60 * 60 * 24)

        val yearStr = SimpleDateFormat("yyyy", Locale("ru")).format(selectedDate.time)
        // Красиво склоняем дни (можно вынести в утилиту)
        val daysText =
            when {
                diffDays < 0 -> "просрочено"
                diffDays == 0L -> "сегодня"
                diffDays == 1L -> "через 1 день"
                diffDays in 2..4 -> "через $diffDays дня"
                else -> "через $diffDays дней"
            }
        textDaysRemaining.text = "$yearStr год · $daysText"

        // Заголовок месяца
        val monthFormat = SimpleDateFormat("LLLL yyyy", Locale("ru"))
        textCurrentMonth.text = monthFormat.format(currentMonth.time).replaceFirstChar { it.uppercase() }

        // Генерация дней
        val days = generateDaysForMonth(currentMonth)

        // Обновляем данные в существующем адаптере
        calendarAdapter.updateData(days, selectedDate, manufactureDate)

        // Кнопка
        val btnFormat = SimpleDateFormat("d MMMM", Locale("ru"))
        btnConfirmDate.text = "Выбрать · ${btnFormat.format(selectedDate.time)}"

        // В updateUI()
        val recycler = findViewById<RecyclerView>(R.id.recyclerCalendar)
        if (radioShelfLife.isChecked) {
            recycler.visibility = View.GONE // Или View.INVISIBLE, чтобы не прыгало
        } else {
            recycler.visibility = View.VISIBLE
        }
    }

    private fun generateDaysForMonth(month: Calendar): List<Calendar?> {
        val days = mutableListOf<Calendar?>()
        val calendar = month.clone() as Calendar
        calendar.set(Calendar.DAY_OF_MONTH, 1)

        var dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 2
        if (dayOfWeek < 0) dayOfWeek = 6

        for (i in 0 until dayOfWeek) {
            days.add(null)
        }

        val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (i in 1..maxDay) {
            val day = calendar.clone() as Calendar
            day.set(Calendar.DAY_OF_MONTH, i)
            days.add(day)
        }
        return days
    }
}
