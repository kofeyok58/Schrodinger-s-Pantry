package com.example.schrdingerspantry.util

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText

fun EditText.applyDateMask() {
    this.addTextChangedListener(
        object : TextWatcher {
            private var isUpdating = false

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int,
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int,
            ) {}

            override fun afterTextChanged(s: Editable?) {
                if (isUpdating) return
                isUpdating = true

                // Оставляем только цифры
                val digits = s.toString().replace("[^\\d]".toRegex(), "").take(8)
                val sb = StringBuilder()
                for (i in digits.indices) {
                    if (i == 2 || i == 4) sb.append(".")
                    sb.append(digits[i])
                }

                // Устанавливаем текст и ставим курсор в конец
                this@applyDateMask.setText(sb.toString())
                this@applyDateMask.setSelection(sb.length)

                isUpdating = false
            }
        },
    )
}
