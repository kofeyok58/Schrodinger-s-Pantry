package com.example.schrdingerspantry.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import java.util.Calendar

class CalendarAdapter(
    // Теперь список может содержать null (для пустых ячеек)
    private var days: List<Calendar?>,
    private val onDayClick: (Calendar) -> Unit,
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {
    var selectedDate: Calendar? = null
    var manufactureDate: Calendar? = null

    class DayViewHolder(
        view: View,
    ) : RecyclerView.ViewHolder(view) {
        val textDay: TextView = view.findViewById(R.id.textDay)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): DayViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_calendar_day, parent, false)
        return DayViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: DayViewHolder,
        position: Int,
    ) {
        val date = days[position]

        if (date == null) {
            // ПУСТАЯ ЯЧЕЙКА: очищаем текст, убираем клики и фон
            holder.textDay.text = ""
            holder.textDay.isEnabled = false
            holder.textDay.background = null
            holder.itemView.setOnClickListener(null)
        } else {
            holder.textDay.isEnabled = true
            holder.textDay.text = date.get(Calendar.DAY_OF_MONTH).toString()

            // Проверка на сегодня
            val today = Calendar.getInstance()
            val isToday =
                date.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    date.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)

            // Проверка на выбранную дату
            val isSelected =
                selectedDate != null &&
                    date.get(Calendar.YEAR) == selectedDate!!.get(Calendar.YEAR) &&
                    date.get(Calendar.DAY_OF_YEAR) == selectedDate!!.get(Calendar.DAY_OF_YEAR)

            // Проверка на дату изготовления
            val isManufacture =
                manufactureDate != null &&
                    date.get(Calendar.YEAR) == manufactureDate!!.get(Calendar.YEAR) &&
                    date.get(Calendar.DAY_OF_YEAR) == manufactureDate!!.get(Calendar.DAY_OF_YEAR)

            // Красим
            when {
                isSelected -> {
                    holder.textDay.setBackgroundResource(R.drawable.bg_calendar_selected)
                    holder.textDay.setTextColor(Color.WHITE)
                }

                isManufacture -> {
                    holder.textDay.setBackgroundResource(R.drawable.bg_calendar_dot)
                    holder.textDay.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.accent_purple))
                }

                isToday -> {
                    holder.textDay.setBackgroundResource(R.drawable.bg_calendar_today) // (Создай прозрачный круг с обводкой)
                    holder.textDay.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.accent_purple))
                }

                else -> {
                    holder.textDay.background = null
                    holder.textDay.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.ink_primary))
                }
            }

            holder.itemView.setOnClickListener {
                onDayClick(date)
            }
        }
    }

    override fun getItemCount() = days.size

    // В классе CalendarAdapter
    fun updateData(
        newDays: List<Calendar?>,
        newSelected: Calendar?,
        newManufacture: Calendar?,
    ) {
        this.days = newDays
        this.selectedDate = newSelected
        this.manufactureDate = newManufacture
        notifyDataSetChanged()
    }
}
