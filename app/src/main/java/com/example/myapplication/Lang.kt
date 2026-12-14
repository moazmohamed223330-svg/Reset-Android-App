package com.example.myapplication

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

// App language: saved in the same prefs file as the theme, applied without restarting the app.
object Lang {

    const val EN = "en"
    const val AR = "ar"

    // Read inside composition, so changing it recomposes every screen immediately.
    var code by mutableStateOf(EN)
        private set

    fun init(context: Context) {
        code = context.getSharedPreferences("reset_prefs", Context.MODE_PRIVATE)
            .getString("lang", EN) ?: EN
    }

    fun set(context: Context, value: String) {
        code = value
        context.getSharedPreferences("reset_prefs", Context.MODE_PRIVATE)
            .edit().putString("lang", value).apply()
    }

    val isArabic: Boolean get() = code == AR

    fun direction(): LayoutDirection =
        if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    // A context whose resources answer in the chosen language.
    fun localized(context: Context): Context {
        val locale = Locale(code)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    // For places outside composition: notifications, receivers, services, toasts.
    fun str(context: Context, id: Int, vararg args: Any): String {
        val localized = localized(context)
        return if (args.isEmpty()) localized.getString(id) else localized.getString(id, *args)
    }
}
