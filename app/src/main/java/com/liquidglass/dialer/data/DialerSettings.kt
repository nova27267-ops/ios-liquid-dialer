package com.liquidglass.dialer.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { AUTO, DAY, NIGHT }
enum class GlassStyle { CLEAR, TINTED }

data class DialerSettingsState(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val glassStyle: GlassStyle = GlassStyle.CLEAR,
    val unifiedLayout: Boolean = true,
    val slideToAnswer: Boolean = true,
    val keypadTones: Boolean = true,
    val hapticFeedback: Boolean = true,
    val flashOnCall: Boolean = false,
    val announceCaller: Boolean = false,
    val favoriteNumbers: Set<String> = emptySet()
)

object DialerPrefs {
    private const val PREFS_NAME = "ios26_liquid_glass_prefs"
    private val _state = MutableStateFlow(DialerSettingsState())
    val state: StateFlow<DialerSettingsState> = _state.asStateFlow()

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = runCatching {
            ThemeMode.valueOf(sp.getString("themeMode", ThemeMode.AUTO.name) ?: ThemeMode.AUTO.name)
        }.getOrDefault(ThemeMode.AUTO)
        val glass = runCatching {
            GlassStyle.valueOf(sp.getString("glassStyle", GlassStyle.CLEAR.name) ?: GlassStyle.CLEAR.name)
        }.getOrDefault(GlassStyle.CLEAR)
        val favs = sp.getStringSet("favoriteNumbers", emptySet())?.toSet() ?: emptySet()

        _state.value = DialerSettingsState(
            themeMode = mode,
            glassStyle = glass,
            unifiedLayout = sp.getBoolean("unifiedLayout", true),
            slideToAnswer = sp.getBoolean("slideToAnswer", true),
            keypadTones = sp.getBoolean("keypadTones", true),
            hapticFeedback = sp.getBoolean("hapticFeedback", true),
            flashOnCall = sp.getBoolean("flashOnCall", false),
            announceCaller = sp.getBoolean("announceCaller", false),
            favoriteNumbers = favs
        )
    }

    fun update(context: Context, transform: (DialerSettingsState) -> DialerSettingsState) {
        val next = transform(_state.value)
        _state.value = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("themeMode", next.themeMode.name)
            .putString("glassStyle", next.glassStyle.name)
            .putBoolean("unifiedLayout", next.unifiedLayout)
            .putBoolean("slideToAnswer", next.slideToAnswer)
            .putBoolean("keypadTones", next.keypadTones)
            .putBoolean("hapticFeedback", next.hapticFeedback)
            .putBoolean("flashOnCall", next.flashOnCall)
            .putBoolean("announceCaller", next.announceCaller)
            .putStringSet("favoriteNumbers", next.favoriteNumbers)
            .apply()
    }

    fun toggleFavorite(context: Context, rawNumber: String) {
        val clean = rawNumber.replace(Regex("[^0-9+]"), "")
        if (clean.isEmpty()) return
        update(context) { cur ->
            val updated = if (clean in cur.favoriteNumbers) cur.favoriteNumbers - clean else cur.favoriteNumbers + clean
            cur.copy(favoriteNumbers = updated)
        }
    }
}
