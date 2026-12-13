package com.abdul3ziz.halaati.ui.screens.status

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.StatusItem
import com.abdul3ziz.halaati.data.WhatsAppApp
import com.abdul3ziz.halaati.ui.ChoiceChips
import com.abdul3ziz.halaati.ui.EmptyState
import com.abdul3ziz.halaati.ui.LocalContainer
import com.abdul3ziz.halaati.ui.Routes
import com.abdul3ziz.halaati.ui.Thumb
import com.abdul3ziz.halaati.util.FormatUtils

@Composable
fun StatusScreen(videos: Boolean, snackbar: SnackbarHostState, navigate: (String) -> Unit) {
    val container = LocalContainer.current
    val vm: StatusViewModel = viewModel(
        key = "status_$videos",
        factory = viewModelFactory { initializer { StatusViewModel(container, videos) } },
    )
    val items by vm.items.collectAsStateWithLifecycle()
    val configured by vm.configured.collectAsStateWithLifecycle()
    val savedNames by vm.savedNames.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pickingApp by remember { mutableStateOf<WhatsAppApp?>(null) }
    var showHelp by remember { mutableStateOf(false) }
    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val app = pickingApp
        if (uri != null && app != null) vm.onTreePicked(app, uri)
    }
    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.retryDeleteAfterConsent()
    }

    LaunchedEffect(vm) {
        vm.message.collect { m ->
            if (m != null) {
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
                vm.consumeMessage()
            }
        }
    }
    LaunchedEffect(vm) {
        vm.consent.collect { sender ->
            if (sender != null) {
                consentLauncher.launch(IntentSenderRequest.Builder(sender).build())
                vm.consumeConsent()
            }
        }
    }

    if (configured.isEmpty() && !loading) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(painterResource(R.drawable.ic_folder), null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.status_setup_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.status_setup_body), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Button(onClick = {
                pickingApp = WhatsAppApp.PERSONAL
                treeLauncher.launch(container.statuses.pickerStart(WhatsAppApp.PERSONAL))
            }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.status_pick_wa))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                pickingApp = WhatsAppApp.BUSINESS
                treeLauncher.launch(container.statuses.pickerStart(WhatsAppApp.BUSINESS))
            }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.status_pick_wab))
            }
            TextButton(onClick = { showHelp = true }) { Text(stringResource(R.string.status_help_title)) }
        }
    } else {
        val filtered = items.filter { filter == null || it.app == filter }
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${filtered.size}", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.refresh() }) {
                    Icon(painterResource(R.drawable.ic_refresh), null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.common_refresh))
                }
            }
            if (configured.size > 1) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    ChoiceChips(
                        options = listOf(null) + configured,
                        selected = filter,
                        label = { app ->
                            stringResource(
                                when (app) {
                                    null -> R.string.filter_all
                                    WhatsAppApp.PERSONAL -> R.string.filter_wa
                                    WhatsAppApp.BUSINESS -> R.string.filter_wab
                                }
                            )
                        },
                        onSelect = vm::setFilter,
                    )
                }
            }
            when {
                loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                filtered.isEmpty() -> Box(Modifier.weight(1f)) {
                    EmptyState(
                        iconRes = if (videos) R.drawable.ic_videocam else R.drawable.ic_image,
                        title = stringResource(R.string.status_empty_title),
                        body = stringResource(R.string.status_empty_body),
                        actionLabel = stringResource(R.string.open_whatsapp),
                        onAction = { vm.openWhatsApp() },
                    )
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(if (videos) 2 else 3),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.uri.toString() }) { item ->
                        StatusCard(
                            item = item,
                            saved = item.name in savedNames,
                            showApp = configured.size > 1,
                            onClick = {
                                navigate(Routes.viewer(item.uri.toString(), item.name, item.mime, item.isVideo, "status"))
                            },
                        )
                    }
                }
            }
        }
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text(stringResource(R.string.status_help_title)) },
            text = {
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.status_help_steps), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text(stringResource(R.string.common_close)) } },
        )
    }
}

@Composable
private fun StatusCard(item: StatusItem, saved: Boolean, showApp: Boolean, onClick: () -> Unit) {
    val container = LocalContainer.current
    ElevatedCard(onClick = onClick, shape = RoundedCornerShape(16.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Thumb(item.uri, item.isVideo, Modifier.fillMaxSize())
            if (item.isVideo) {
                Box(
                    Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.35f), CircleShape).padding(8.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_play), null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                val duration by produceState<Long?>(null, item.uri) {
                    value = container.thumbnails.durationMs(item.uri)
                }
                duration?.let { d ->
                    Text(
                        FormatUtils.formatDuration(d),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            if (saved) {
                Row(
                    Modifier.align(Alignment.TopEnd).padding(6.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_check), null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.badge_saved), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            if (showApp) {
                Text(
                    stringResource(if (item.app == WhatsAppApp.PERSONAL) R.string.filter_wa else R.string.filter_wab),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}
