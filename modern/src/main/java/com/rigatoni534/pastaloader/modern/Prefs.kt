package com.rigatoni534.pastaloader.modern

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode { System, Light, Dark }

/** Colors Pastaboard offers; the first is its default. */
val SeedColors = listOf(
    0xFF6750A4.toInt(), 0xFF4A6CF7.toInt(), 0xFF00897B.toInt(), 0xFF4CAF50.toInt(), 0xFFF9A825.toInt(),
    0xFFFF7043.toInt(), 0xFFE53935.toInt(), 0xFFEC407A.toInt(), 0xFF8D6E63.toInt(), 0xFF607D8B.toInt(),
)

/** Look-and-feel settings, saved in SharedPreferences. Compose reads the fields and redraws on change. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("look", Context.MODE_PRIVATE)

    var mode by mutableStateOf(ThemeMode.entries[sp.getInt("mode", 0).coerceIn(0, 2)])
        private set
    var dynamic by mutableStateOf(sp.getBoolean("dynamic", true))
        private set
    var seed by mutableStateOf(sp.getInt("seed", 0).coerceIn(0, SeedColors.lastIndex))
        private set
    var amoled by mutableStateOf(sp.getBoolean("amoled", false))
        private set

    fun changeMode(v: ThemeMode) { mode = v; sp.edit().putInt("mode", v.ordinal).apply() }
    fun changeDynamic(v: Boolean) { dynamic = v; sp.edit().putBoolean("dynamic", v).apply() }
    fun changeSeed(v: Int) { seed = v; sp.edit().putInt("seed", v).apply() }
    fun changeAmoled(v: Boolean) { amoled = v; sp.edit().putBoolean("amoled", v).apply() }
}
