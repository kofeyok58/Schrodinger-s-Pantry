package com.example.schrdingerspantry.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.schrdingerspantry.R
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.AppDatabase
import kotlinx.coroutines.launch

class RemindersFragment : Fragment() {
    private val database by lazy { AppDatabase.getDatabase(requireContext()) }
    private val repository by lazy { ProductRepository(database.appDao()) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? = inflater.inflate(R.layout.fragment_reminders, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerReminders)
        recycler.layoutManager = LinearLayoutManager(requireContext())

        val adapter =
            ProductAdapter(emptyList()) { product ->
                val intent = Intent(requireContext(), ProductDetailsActivity::class.java)
                intent.putExtra("product_id", product.product.id)
                startActivity(intent)
            }
        recycler.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            repository.allProducts.collect { allProducts ->
                val soonProducts =
                    allProducts.filter { product ->
                        product.batches.any { batch ->
                            val daysLeft = (batch.batch.expiryDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24) - 1
                            daysLeft <= 7
                        }
                    }
                adapter.submitList(soonProducts)
            }
        }
    }
}
