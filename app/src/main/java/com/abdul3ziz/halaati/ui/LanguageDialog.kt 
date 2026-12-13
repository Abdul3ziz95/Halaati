package com.abdul3ziz.halaati.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.abdul3ziz.halaati.R

/** In-app language switch; persists via AppCompat autoStoreLocales and recreates the activity. */
@Composable
fun LanguageDialog(onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().ifEmpty { "ar" }
    var selected by remember { mutableStateOf(if (current.startsWith("en")) "en" else "ar") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language_dialog_title)) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected == "ar", onClick = { selected = "ar" })
                    Text(stringResource(R.string.lang_arabic))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = selected == "en", onClick = { selected = "en" })
                    Text(stringResource(R.string.lang_english))
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSelect(selected) }) { Text(stringResource(R.string.common_ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}
