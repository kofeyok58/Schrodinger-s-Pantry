package com.example.schrdingerspantry.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.schrdingerspantry.R
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View? = inflater.inflate(R.layout.fragment_settings, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)

        val switch5Days = view.findViewById<MaterialSwitch>(R.id.switch5Days)
        val switch3Days = view.findViewById<MaterialSwitch>(R.id.switch3Days)
        val switch1Day = view.findViewById<MaterialSwitch>(R.id.switch1Day)

        switch5Days.isChecked = prefs.getBoolean("notify_5", true)
        switch3Days.isChecked = prefs.getBoolean("notify_3", true)
        switch1Day.isChecked = prefs.getBoolean("notify_1", true)

        switch5Days.setOnCheckedChangeListener { _, isChecked -> prefs.edit().putBoolean("notify_5", isChecked).apply() }
        switch3Days.setOnCheckedChangeListener { _, isChecked -> prefs.edit().putBoolean("notify_3", isChecked).apply() }
        switch1Day.setOnCheckedChangeListener { _, isChecked -> prefs.edit().putBoolean("notify_1", isChecked).apply() }
    }
}
