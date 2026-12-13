package com.abdul3ziz.halaati

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abdul3ziz.halaati.data.AppSettings
import com.abdul3ziz.halaati.ui.HalaatiRoot
import com.abdul3ziz.halaati.ui.theme.HalaatiTheme

/**
 * AppCompat activity so the in-app language switch (Arabic default / English) works on
 * API 26+ without touching system settings. Compose draws the whole UI.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // First launch ever: force Arabic regardless of the phone locale (app requirement).
        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"))
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HalaatiApp).container
        setContent {
            val settings = container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            HalaatiTheme(settings.value.theme) {
                HalaatiRoot(container)
            }
        }
    }
}
