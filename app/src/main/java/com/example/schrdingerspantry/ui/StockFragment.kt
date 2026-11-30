package com.example.schrdingerspantry.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.AppDatabase
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import kotlinx.coroutines.launch

class StockFragment : Fragment() {

    private val database by lazy { AppDatabase.getDatabase(requireContext()) }
    private val repository by lazy { ProductRepository(database.appDao()) }
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory(repository) }
    private lateinit var adapter: ProductAdapter
    private var currentFilter = "ALL"

    private lateinit var chipAll: TextView
    private lateinit var chipSoon: TextView
    private lateinit var chipByDate: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_stock, container, false) // Нужен новый XML!
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        chipAll = view.findViewById(R.id.chipAll)
        chipSoon = view.findViewById(R.id.chipSoon)
        chipByDate = view.findViewById(R.id.chipByDate)

        val recycler: RecyclerView = view.findViewById(R.id.recyclerProducts)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        adapter = ProductAdapter(emptyList()) { productDetails ->
            val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
            intent.putExtra("product_id", productDetails.product.id)
            startActivity(intent)
        }
        recycler.adapter = adapter

        // Кнопка добавить
        view.findViewById<ExtendedFloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(requireContext(), AddChoiceActivity::class.java))
        }

        // Фильтры
        chipAll.setOnClickListener { currentFilter = "ALL"; updateChipStyles(chipAll); refreshList() }
        chipSoon.setOnClickListener { currentFilter = "SOON"; updateChipStyles(chipSoon); refreshList() }
        chipByDate.setOnClickListener { currentFilter = "BY_DATE"; updateChipStyles(chipByDate); refreshList() }

        refreshList()
    }

    private fun refreshList() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.products.collect { list -> applyFilterAndSubmit(list) }
        }
    }

    private fun applyFilterAndSubmit(fullList: List<ProductWithDetails>) {
        val filteredList = when (currentFilter) {
            "SOON" -> {
                fullList.filter { product ->
                    product.batches.any { batchWithLoc ->
                        val daysLeft = (batchWithLoc.batch.expiryDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24) - 1
                        daysLeft in 0..7
                    }
                }
            }
            "BY_DATE" -> {
                fullList.sortedBy { product ->
                    product.batches.minOfOrNull { it.batch.expiryDate } ?: Long.MAX_VALUE
                }
            }
            else -> fullList // "ALL"
        }

        adapter.submitList(filteredList)
        updateSummary(fullList) // Сводка по полному списку
    }

    private fun updateChipStyles(activeChip: TextView) {
        // Сбрасываем все
        listOf(chipAll, chipSoon, chipByDate).forEach {
            it.setBackgroundResource(R.drawable.bg_chip_inactive)
            it.setTextColor(requireContext().getColor(R.color.ink_primary)) // <-- ИСПРАВЛЕНО
            it.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
        // Красим активный
        activeChip.setBackgroundResource(R.drawable.bg_chip_active)
        activeChip.setTextColor(requireContext().getColor(android.R.color.white)) // <-- ИСПРАВЛЕНО
        activeChip.setTypeface(null, android.graphics.Typeface.BOLD)
    }

    private fun updateSummary(products: List<ProductWithDetails>) {
        val summary: TextView = view?.findViewById(R.id.textSummary) ?: return

        val totalBatches = products.sumOf { it.batches.size }
        var expiredCount = 0
        var soonCount = 0
        val now = System.currentTimeMillis()
        val day = 24L * 60 * 60 * 1000

        products.forEach { product ->
            product.batches.forEach { batchWithLoc ->
                val daysLeft = (batchWithLoc.batch.expiryDate - now) / day
                if (daysLeft < 0) expiredCount++
                else if (daysLeft <= 7) soonCount++
            }
        }

        summary.text = "${products.size} продуктов · $totalBatches партий\n" +
                "$expiredCount просрочено · $soonCount истекают ≤ 7 дней"

        chipAll.text = "Все · ${products.size}"
        chipSoon.text = "Скоро · $soonCount"
    }
}