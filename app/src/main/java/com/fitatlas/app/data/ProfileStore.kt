package com.fitatlas.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class Profile(
    val age: Int = 30,
    val maxHrOverride: Int? = null,
    val theme: ThemeMode = ThemeMode.DARK,
) {
    /** Tanaka formula (208 − 0.7 × age) unless you've measured your own max. */
    val estimatedMaxHr: Int get() = (208 - 0.7 * age).roundToInt()
    val maxHr: Int get() = maxHrOverride ?: estimatedMaxHr
    fun bpm(percent: Int): Int = (maxHr * percent / 100.0).roundToInt()
}

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(read())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private fun read() = Profile(
        age = prefs.getInt("age", 30),
        maxHrOverride = prefs.getInt("maxHr", 0).takeIf { it > 0 },
        theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.DARK.name)!!) }
            .getOrDefault(ThemeMode.DARK),
    )

    fun update(profile: Profile) {
        prefs.edit()
            .putInt("age", profile.age)
            .putInt("maxHr", profile.maxHrOverride ?: 0)
            .putString("theme", profile.theme.name)
            .apply()
        _profile.value = profile
    }
}
