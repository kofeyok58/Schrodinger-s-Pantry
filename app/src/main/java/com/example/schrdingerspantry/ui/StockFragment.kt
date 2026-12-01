package com.example.schrdingerspantry.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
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
    private var searchQuery = ""
    private var currentFullList: List<ProductWithDetails> = emptyList()

    private val scanLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts
                .StartActivityForResult(),
        ) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                val barcode = result.data?.getStringExtra("barcode")
                if (barcode != null) {
                    // Ищем товар в базе
                    viewLifecycleOwner.lifecycleScope.launch {
                        val localProduct = database.appDao().getProductByBarcode(barcode)
                        if (localProduct != null) {
                            val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                            intent.putExtra("product_id", localProduct.product.id)
                            startActivity(intent)
                        } else {
                            Toast.makeText(requireContext(), "Товар не найден. Добавьте его.", Toast.LENGTH_SHORT).show()
                            val intent = Intent(requireContext(), AddProductActivity::class.java)
                            intent.putExtra("barcode", barcode)
                            startActivity(intent)
                        }
                    }
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? {
        return inflater.inflate(R.layout.fragment_stock, container, false) // Нужен новый XML!
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        chipAll = view.findViewById(R.id.chipAll)
        chipSoon = view.findViewById(R.id.chipSoon)
        chipByDate = view.findViewById(R.id.chipByDate)

        // 1. Кнопка "Уведомления" (колокольчик вверху)
        view.findViewById<ImageView>(R.id.btnNotifications).setOnClickListener {
            // переключаем нижнее меню на вкладку "Напоминания"
            val bottomNav =
                requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(
                    R.id.bottomNav,
                )
            bottomNav.selectedItemId = R.id.nav_reminders
        }

        // 2. Кнопка "Сканер" (маленькая иконка в строке поиска)
        view.findViewById<ImageView>(R.id.btnScanSmall).setOnClickListener {
            val intent = Intent(requireContext(), ScannerActivity::class.java)
            scanLauncher.launch(intent)
        }

        val recycler: RecyclerView = view.findViewById(R.id.recyclerProducts)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        adapter =
            ProductAdapter(emptyList()) { productDetails ->
                val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                intent.putExtra("product_id", productDetails.product.id)
                startActivity(intent)
            }
        recycler.adapter = adapter

        val editSearch = view.findViewById<EditText>(R.id.editSearch)
        val bannerBlock = view.findViewById<View>(R.id.bannerBlock)
        val fabAdd = view.findViewById<ExtendedFloatingActionButton>(R.id.fabAdd)

        editSearch.doAfterTextChanged { text ->
            searchQuery = text.toString().trim()

            if (searchQuery.isEmpty()) {
                bannerBlock.visibility = View.VISIBLE
                fabAdd.visibility = View.VISIBLE
            } else {
                bannerBlock.visibility = View.GONE
                fabAdd.visibility = View.GONE
            }

            applyCurrentFilters()
        }

        // Кнопка добавить
        fabAdd.setOnClickListener {
            startActivity(Intent(requireContext(), AddChoiceActivity::class.java))
        }

        // Чипы
        chipAll.setOnClickListener {
            currentFilter = "ALL"
            updateChipStyles(chipAll)
            applyCurrentFilters()
        }
        chipSoon.setOnClickListener {
            currentFilter = "SOON"
            updateChipStyles(chipSoon)
            applyCurrentFilters()
        }
        chipByDate.setOnClickListener {
            currentFilter = "BY_DATE"
            updateChipStyles(chipByDate)
            applyCurrentFilters()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.products.collect { list ->
                currentFullList = list // Запоминаем полный список
                applyCurrentFilters() // Применяем текущие фильтры
            }
        }
    }

    private fun applyCurrentFilters() {
        applyFilterAndSubmit(currentFullList)
    }

    private fun applyFilterAndSubmit(fullList: List<ProductWithDetails>) {
        // 1. Сначала фильтруем по поисковому запросу
        var filteredList = fullList
        if (searchQuery.isNotEmpty()) {
            filteredList =
                filteredList.filter {
                    it.product.name.contains(searchQuery, ignoreCase = true) ||
                        it.product.brand?.contains(searchQuery, ignoreCase = true) == true
                }
        }

        // 2. Затем применяем фильтр по чипам (Все, Скоро, По сроку)
        filteredList =
            when (currentFilter) {
                "SOON" -> {
                    filteredList.filter { product ->
                        product.batches.any { batchWithLoc ->
                            val daysLeft = (batchWithLoc.batch.expiryDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
                            daysLeft in 0..7
                        }
                    }
                }

                "BY_DATE" -> {
                    filteredList.sortedBy { product ->
                        product.batches.minOfOrNull { it.batch.expiryDate } ?: Long.MAX_VALUE
                    }
                }

                else -> {
                    filteredList
                } // "ALL"
            }

        adapter.submitList(filteredList)
        updateSummary(fullList) // Сводка всегда по полному списку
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

    @SuppressLint("SetTextI18n")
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
                if (daysLeft < 0) {
                    expiredCount++
                } else if (daysLeft <= 7) {
                    soonCount++
                }
            }
        }

        summary.text = "${products.size} продуктов · $totalBatches партий\n" +
            "$expiredCount просрочено · $soonCount истекают ≤ 7 дней"

        chipAll.text = "Все · ${products.size}"
        chipSoon.text = "Скоро · $soonCount"
    }
}
