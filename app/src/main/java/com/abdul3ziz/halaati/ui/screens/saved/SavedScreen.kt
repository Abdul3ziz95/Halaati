package com.abdul3ziz.halaati.ui.screens.saved

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.SavedItem
import com.abdul3ziz.halaati.ui.ChoiceChips
import com.abdul3ziz.halaati.ui.ConfirmDialog
import com.abdul3ziz.halaati.ui.EmptyState
import com.abdul3ziz.halaati.ui.LocalContainer
import com.abdul3ziz.halaati.ui.Routes
import com.abdul3ziz.halaati.ui.ShareTargetDialog
import com.abdul3ziz.halaati.ui.Thumb
import com.abdul3ziz.halaati.util.FormatUtils

@Composable
fun SavedScreen(snackbar: SnackbarHostState, navigate: (String) -> Unit) {
    val container = LocalContainer.current
    val vm: SavedViewModel = viewModel(factory = viewModelFactory { initializer { SavedViewModel(container) } })
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var deleteTarget by remember { mutableStateOf<SavedItem?>(null) }
    var shareTarget by remember { mutableStateOf<SavedItem?>(null) }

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

    val filtered = items.filter {
        when (filter) {
            SavedFilter.ALL -> true
            SavedFilter.IMAGES -> !it.isVideo
            SavedFilter.VIDEOS -> it.isVideo
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ChoiceChips(
                options = SavedFilter.entries,
                selected = filter,
                label = { f ->
                    stringResource(
                        when (f) {
                            SavedFilter.ALL -> R.string.filter_all
                            SavedFilter.IMAGES -> R.string.filter_images
                            SavedFilter.VIDEOS -> R.string.filter_videos
                        }
                    )
                },
                onSelect = vm::setFilter,
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { vm.openFolder() }) {
                Icon(painterResource(R.drawable.ic_open), stringResource(R.string.open_folder))
            }
        }
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            filtered.isEmpty() -> Box(Modifier.weight(1f)) {
                EmptyState(
                    iconRes = R.drawable.ic_folder,
                    title = stringResource(R.string.saved_empty_title),
                    body = stringResource(R.string.saved_empty_body),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.uri.toString() }) { item ->
                    Card(
                        onClick = {
                            navigate(Routes.viewer(item.uri.toString(), item.name, item.mime, item.isVideo, "saved"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Thumb(item.uri, item.isVideo, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    FormatUtils.formatSize(item.sizeBytes) + " - " + FormatUtils.formatDate(item.dateMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { shareTarget = item }) {
                                Icon(painterResource(R.drawable.ic_share), stringResource(R.string.common_share))
                            }
                            IconButton(onClick = { deleteTarget = item }) {
                                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.common_delete))
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { item ->
        ConfirmDialog(
            title = stringResource(R.string.delete_file_title),
            body = stringResource(R.string.delete_file_body),
            onConfirm = { deleteTarget = null; vm.delete(item) },
            onDismiss = { deleteTarget = null },
        )
    }
    shareTarget?.let { item ->
        ShareTargetDialog(
            multiple = false,
            targets = container.share.availableTargets(),
            onPick = { target -> shareTarget = null; vm.share(item, target) },
            onDismiss = { shareTarget = null },
        )
    }
}
