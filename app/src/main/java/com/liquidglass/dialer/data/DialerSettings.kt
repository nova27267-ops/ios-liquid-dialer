package com.liquidglass.dialer.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { AUTO, DAY, NIGHT }
enum class GlassStyle { CLEAR, TINTED }

data class DialerSettingsState(
    val themeMode: ThemeMode = ThemeMode.NIGHT,
    val glassStyle: GlassStyle = GlassStyle.CLEAR,
    val glassIntensity: Float = 0.55f,
    val topBarProgressiveBlur: Boolean = true,
    val reduceTransparency: Boolean = false,
    val separateSearchItem: Boolean = true,
    val alwaysExpandNavBar: Boolean = false,
    val unifiedLayout: Boolean = true,
    val slideToAnswer: Boolean = true,
    val keypadTones: Boolean = true,
    val hapticFeedback: Boolean = true,
    val flashOnCall: Boolean = false,
    val announceCaller: Boolean = false,
    val favoriteNumbers: Set<String> = emptySet()
)

object DialerPrefs {
    private const val PREFS_NAME = "ios27_glasmio_dialer_prefs"
    private val _state = MutableStateFlow(DialerSettingsState())
    val state: StateFlow<DialerSettingsState> = _state.asStateFlow()

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val mode = runCatching {
            ThemeMode.valueOf(sp.getString("themeMode", ThemeMode.NIGHT.name) ?: ThemeMode.NIGHT.name)
        }.getOrDefault(ThemeMode.NIGHT)
        val glass = runCatching {
            GlassStyle.valueOf(sp.getString("glassStyle", GlassStyle.CLEAR.name) ?: GlassStyle.CLEAR.name)
        }.getOrDefault(GlassStyle.CLEAR)
        val favs = sp.getStringSet("favoriteNumbers", emptySet())?.toSet() ?: emptySet()

        _state.value = DialerSettingsState(
            themeMode = mode,
            glassStyle = glass,
            glassIntensity = sp.getFloat("glassIntensity", 0.55f).coerceIn(0f, 1f),
            topBarProgressiveBlur = sp.getBoolean("topBarProgressiveBlur", true),
            reduceTransparency = sp.getBoolean("reduceTransparency", false),
            separateSearchItem = sp.getBoolean("separateSearchItem", true),
            alwaysExpandNavBar = sp.getBoolean("alwaysExpandNavBar", false),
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
            .putFloat("glassIntensity", next.glassIntensity)
            .putBoolean("topBarProgressiveBlur", next.topBarProgressiveBlur)
            .putBoolean("reduceTransparency", next.reduceTransparency)
            .putBoolean("separateSearchItem", next.separateSearchItem)
            .putBoolean("alwaysExpandNavBar", next.alwaysExpandNavBar)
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
