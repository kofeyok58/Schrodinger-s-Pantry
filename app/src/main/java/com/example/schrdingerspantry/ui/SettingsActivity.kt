package com.example.schrdingerspantry.ui

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.schrdingerspantry.R
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)

        val switch5Days = findViewById<MaterialSwitch>(R.id.switch5Days)
        val switch3Days = findViewById<MaterialSwitch>(R.id.switch3Days)
        val switch1Day = findViewById<MaterialSwitch>(R.id.switch1Day)

        // Загружаем сохраненные настройки (по умолчанию — true)
        switch5Days.isChecked = prefs.getBoolean("notify_5", true)
        switch3Days.isChecked = prefs.getBoolean("notify_3", true)
        switch1Day.isChecked = prefs.getBoolean("notify_1", true)

        // Слушатели изменений (сохраняют настройки при переключении)
        switch5Days.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notify_5", isChecked).apply()
        }
        switch3Days.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notify_3", isChecked).apply()
        }
        switch1Day.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notify_1", isChecked).apply()
        }

        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnTestNotification).setOnClickListener {
            // Запускаем Worker один раз прямо сейчас
            val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.schrdingerspantry.util.ExpiryCheckWorker>().build()
            androidx.work.WorkManager.getInstance(this).enqueue(workRequest)
            android.widget.Toast.makeText(this, "Проверка запущена...", android.widget.Toast.LENGTH_SHORT).show()
        }
    }


}