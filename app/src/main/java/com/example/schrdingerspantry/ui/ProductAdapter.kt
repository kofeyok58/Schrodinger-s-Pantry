package com.example.schrdingerspantry.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.Product
import java.text.SimpleDateFormat
import java.util.*

class ProductAdapter(
    private var items: List<Product> = emptyList(),
    private val onClick: (Product) -> Unit = {}
) : RecyclerView.Adapter<ProductAdapter.VH>() {

    fun submitList(newItems: List<Product>) {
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
        private val imgCategory: ImageView = itemView.findViewById(R.id.imgCategory)

        fun bind(product: Product) {
            val ctx = itemView.context

            textName.text = product.name
            textBatch.text = "${product.batchCount} партии · ${product.category}"
            textQuantity.text = product.quantityText

            // Форматируем дату срока
            val fmt = SimpleDateFormat("dd.MM", Locale.getDefault())
            val dateStr = fmt.format(Date(product.expiryDate))

            // Определяем статус и цвет
            val expiryText: String
            val expiryColor: Int
            when {
                product.isExpired -> {
                    expiryText = "Просрочено с $dateStr"
                    expiryColor = ctx.getColor(R.color.status_expired)
                }
                product.daysLeft <= 1 -> {
                    expiryText = "До $dateStr · остался ${product.daysLeft} день"
                    expiryColor = ctx.getColor(R.color.status_expired)
                }
                product.daysLeft <= 5 -> {
                    expiryText = "До $dateStr · осталось ${product.daysLeft} дней"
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
            itemView.setOnClickListener { onClick(product) }
        }
    }
}