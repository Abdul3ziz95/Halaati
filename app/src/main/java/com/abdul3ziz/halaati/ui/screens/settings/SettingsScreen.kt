package com.abdul3ziz.halaati.ui.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.abdul3ziz.halaati.BuildConfig
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.ThemeMode
import com.abdul3ziz.halaati.data.VideoQuality
import com.abdul3ziz.halaati.data.WhatsAppApp
import com.abdul3ziz.halaati.ui.ChoiceChips
import com.abdul3ziz.halaati.ui.LanguageDialog
import com.abdul3ziz.halaati.ui.LocalContainer
import com.abdul3ziz.halaati.ui.Routes
import com.abdul3ziz.halaati.ui.qualityLabel
import com.abdul3ziz.halaati.ui.themeLabel

@Composable
fun SettingsScreen(snackbar: SnackbarHostState, navigate: (String) -> Unit) {
    val container = LocalContainer.current
    val vm: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(container) } })
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showLanguage by remember { mutableStateOf(false) }
    var pickingApp by remember { mutableStateOf<WhatsAppApp?>(null) }

    val saveTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.pickSaveTree(uri)
    }
    val statusTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val app = pickingApp
        if (uri != null && app != null) vm.pickStatusTree(app, uri)
    }

    LaunchedEffect(vm) {
        vm.message.collect { m ->
            if (m != null) {
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
                vm.consumeMessage()
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Section(stringResource(R.string.settings_language))
        val currentLang = AppCompatDelegate.getApplicationLocales().toLanguageTags().ifEmpty { "ar" }
        OutlinedButton(onClick = { showLanguage = true }) {
            Icon(painterResource(R.drawable.ic_translate), null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (currentLang.startsWith("en")) R.string.lang_english else R.string.lang_arabic))
        }

        Section(stringResource(R.string.settings_theme))
        ChoiceChips(ThemeMode.entries, settings.theme, { themeLabel(it) }, vm::setTheme)

        Section(stringResource(R.string.settings_default_duration))
        ChoiceChips(listOf(15, 30, 45, 60, 90), settings.clipSeconds,
            { stringResource(R.string.seconds_format, it) }, vm::setSeconds)

        Section(stringResource(R.string.settings_default_quality))
        ChoiceChips(VideoQuality.entries, settings.quality, { qualityLabel(it) }, vm::setQuality)

        HorizontalDivider()
        Section(stringResource(R.string.settings_save_folder))
        Text(
            settings.saveTree?.let { Uri.decode(it).substringAfterLast(':') }
                ?: stringResource(R.string.save_folder_default),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { saveTreeLauncher.launch(null) }) { Text(stringResource(R.string.choose_folder)) }
            if (settings.saveTree != null) {
                TextButton(onClick = { vm.resetSaveTree() }) { Text(stringResource(R.string.reset_default)) }
            }
        }

        HorizontalDivider()
        Section(stringResource(R.string.settings_status_folders))
        WhatsAppApp.entries.forEach { app ->
            val set = if (app == WhatsAppApp.PERSONAL) settings.statusTreeWa != null else settings.statusTreeWab != null
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (app == WhatsAppApp.PERSONAL) R.string.share_via_whatsapp else R.string.share_via_business),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        stringResource(if (set) R.string.badge_saved else R.string.common_not_set),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = {
                    pickingApp = app
                    statusTreeLauncher.launch(container.statuses.pickerStart(app))
                }) { Text(stringResource(R.string.choose_folder)) }
                if (set) {
                    TextButton(onClick = { vm.removeStatusTree(app) }) { Text(stringResource(R.string.common_remove)) }
                }
            }
        }

        HorizontalDivider()
        Section(stringResource(R.string.settings_about))
        Text(
            stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedButton(onClick = { navigate(Routes.ABOUT) }) {
            Icon(painterResource(R.drawable.ic_info), null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.settings_about))
        }
    }

    if (showLanguage) {
        LanguageDialog(onDismiss = { showLanguage = false }, onSelect = { tag ->
            showLanguage = false
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        })
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}
