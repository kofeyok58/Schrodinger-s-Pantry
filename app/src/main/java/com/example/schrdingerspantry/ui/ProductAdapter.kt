package com.example.schrdingerspantry.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ProductAdapter(
    private var items: List<ProductWithDetails> = emptyList(),
    private val onClick: (ProductWithDetails) -> Unit = {},
) : RecyclerView.Adapter<ProductAdapter.VH>() {
    // Метод для обновления списка
    @SuppressLint("NotifyDataSetChanged")
    fun submitList(newItems: List<ProductWithDetails>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): VH {
        val view =
            LayoutInflater
                .from(parent.context)
                .inflate(R.layout.item_product, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(
        holder: VH,
        position: Int,
    ) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class VH(
        itemView: View,
    ) : RecyclerView.ViewHolder(itemView) {
        private val textName: TextView = itemView.findViewById(R.id.textName)
        private val textBatch: TextView = itemView.findViewById(R.id.textBatch)
        private val textExpiry: TextView = itemView.findViewById(R.id.textExpiry)
        private val textQuantity: TextView = itemView.findViewById(R.id.textQuantity)

        @SuppressLint("SetTextI18n")
        fun bind(item: ProductWithDetails) {
            val ctx = itemView.context
            val product = item.product

            // 1. Название
            textName.text = product.name

            // 2. Считаем общее количество
            val totalQuantity = item.batches.sumOf { it.batch.quantity }
            // Убираем .0, если число целое
            val cleanQuantity =
                if (totalQuantity % 1.0 == 0.0) {
                    totalQuantity.toInt().toString()
                } else {
                    totalQuantity.toString()
                }
            textQuantity.text = "$cleanQuantity ${item.unit.name}"

            // 3. Выводим категорию и количество партий
            textBatch.text = "${item.batches.size} партии · ${item.category.name}"

            // 4. Находим ближайший срок годности среди всех партий
            val closestExpiry = item.batches.minOfOrNull { it.batch.expiryDate } ?: 0L

            val fmt = SimpleDateFormat("dd.MM", Locale.getDefault())
            val dateStr = fmt.format(Date(closestExpiry))

            // 5. Определяем статус (по календарным дням, а не по часам)
            val nowCal = Calendar.getInstance()
            val expiryCal = Calendar.getInstance().apply { timeInMillis = closestExpiry }

            // Обнуляем время у обеих дат (оставляем только год, месяц, день)
            nowCal.set(Calendar.HOUR_OF_DAY, 0)
            nowCal.set(Calendar.MINUTE, 0)
            nowCal.set(Calendar.SECOND, 0)
            nowCal.set(Calendar.MILLISECOND, 0)

            expiryCal.set(Calendar.HOUR_OF_DAY, 0)
            expiryCal.set(Calendar.MINUTE, 0)
            expiryCal.set(Calendar.SECOND, 0)
            expiryCal.set(Calendar.MILLISECOND, 0)

            // Считаем разницу в днях между календарными датами
            val daysLeft = ((expiryCal.timeInMillis - nowCal.timeInMillis) / (1000 * 60 * 60 * 24)).toInt() - 1

            val expiryText: String
            val expiryColor: Int

            when {
                daysLeft < 0 -> {
                    // Дата просрочки уже прошла (например, сегодня 29, а просрочка 28)
                    expiryText = "Просрочено с $dateStr"
                    expiryColor = ctx.getColor(R.color.status_expired)
                }

                daysLeft == 0 -> {
                    // Дата просрочки — сегодня. Это последний день.
                    expiryText = "До $dateStr · последний день"
                    expiryColor = ctx.getColor(R.color.status_soon)
                }

                daysLeft == 1 -> {
                    // Просрочка завтра. Сегодня остался 1 день.
                    expiryText = "До $dateStr · остался 1 день"
                    expiryColor = ctx.getColor(R.color.status_soon)
                }

                daysLeft <= 7 -> {
                    expiryText = "До $dateStr · осталось $daysLeft дн."
                    expiryColor = ctx.getColor(R.color.status_soon)
                }

                else -> {
                    expiryText = "До $dateStr · в запасе"
                    expiryColor = ctx.getColor(R.color.status_fresh)
                }
            }

            textExpiry.text = expiryText
            textExpiry.setTextColor(expiryColor)

            // Клик по карточке
            itemView.setOnClickListener { onClick(item) }
        }
    }
}
