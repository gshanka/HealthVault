package com.gshanka.healthvault.reminder

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.net.Uri
import java.util.Locale

object BatteryOptimizationPrompt {
    private val aggressiveManufacturers = listOf("xiaomi", "redmi", "samsung", "oneplus")

    fun isPromptNeeded(context: Context): Boolean {
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)
        if (aggressiveManufacturers.none { manufacturer.contains(it) }) return false
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return false
        return !powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun createSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        )
}
