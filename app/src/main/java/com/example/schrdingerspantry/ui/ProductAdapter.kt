package com.example.schrdingerspantry.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import java.text.SimpleDateFormat
import java.util.*

class ProductAdapter(
    private var items: List<ProductWithDetails> = emptyList(),
    private val onClick: (ProductWithDetails) -> Unit = {}
) : RecyclerView.Adapter<ProductAdapter.VH>() {

    // Метод для обновления списка
    fun submitList(newItems: List<ProductWithDetails>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val textName: TextView = itemView.findViewById(R.id.textName)
        private val textBatch: TextView = itemView.findViewById(R.id.textBatch)
        private val textExpiry: TextView = itemView.findViewById(R.id.textExpiry)
        private val textQuantity: TextView = itemView.findViewById(R.id.textQuantity)

        fun bind(item: ProductWithDetails) {
            val ctx = itemView.context
            val product = item.product

            // 1. Название
            textName.text = product.name

            // 2. Считаем общее количество по всем партиям
            val totalQuantity = item.batches.sumOf { it.batch.quantity }
            textQuantity.text = "$totalQuantity ${item.unit.name}"

            // 3. Выводим категорию и количество партий
            textBatch.text = "${item.batches.size} партии · ${item.category.name}"

            // 4. Находим ближайший срок годности среди всех партий
            val closestExpiry = item.batches.minOfOrNull { it.batch.expiryDate } ?: 0L

            val fmt = SimpleDateFormat("dd.MM", Locale.getDefault())
            val dateStr = fmt.format(Date(closestExpiry))

            // 5. Определяем статус (свежий / скоро / просрочен)
            val currentTime = System.currentTimeMillis()
            val diff = closestExpiry - currentTime
            val daysLeft = (diff / (1000 * 60 * 60 * 24)).toInt()

            val expiryText: String
            val expiryColor: Int

            when {
                daysLeft < 0 -> {
                    expiryText = "Просрочено с $dateStr"
                    expiryColor = ctx.getColor(R.color.status_expired)
                }
                daysLeft <= 3 -> {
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