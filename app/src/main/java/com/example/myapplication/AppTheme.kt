package com.example.myapplication

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

object ThemeSettings {
    var dark by mutableStateOf(false)

    fun init(context: Context) {
        dark = context.getSharedPreferences("reset_prefs", Context.MODE_PRIVATE)
            .getBoolean("dark", false)
    }

    fun set(context: Context, value: Boolean) {
        dark = value
        context.getSharedPreferences("reset_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("dark", value).apply()
    }
}

private val ThemeOrange = Color(0xFFD9480F)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val scheme = if (ThemeSettings.dark) {
        darkColorScheme(
            primary = ThemeOrange,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            primary = ThemeOrange,
            background = Color.White,
            surface = Color.White,
            onBackground = Color.Black,
            onSurface = Color.Black
        )
    }
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            content()
        }
    }
}
object AppColors {
    val bar: Color get() = if (ThemeSettings.dark) Color(0xFF1E1E1E) else Color.White
    val card: Color get() = if (ThemeSettings.dark) Color(0xFF1E1E1E) else Color.White
    val calBg: Color get() = if (ThemeSettings.dark) Color(0xFF121212) else Color(0xFFFFF8F3)
    val orangeTint: Color get() = if (ThemeSettings.dark) Color(0xFF3A2218) else Color(0xFFFDEBDD)
    val redTint: Color get() = if (ThemeSettings.dark) Color(0xFF3A1E1E) else Color(0xFFFDECEC)
    val greenTint: Color get() = if (ThemeSettings.dark) Color(0xFF1E3A28) else Color(0xFFE6F6EC)
    val yellowTint: Color get() = if (ThemeSettings.dark) Color(0xFF3A3318) else Color(0xFFFFF8DB)
}