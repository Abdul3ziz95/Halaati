package com.abdul3ziz.halaati.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.ui.ConfirmDialog
import com.abdul3ziz.halaati.ui.EmptyState
import com.abdul3ziz.halaati.ui.LocalContainer
import com.abdul3ziz.halaati.ui.ShareTargetDialog
import com.abdul3ziz.halaati.ui.Thumb
import com.abdul3ziz.halaati.ui.VideoPlayer

@Composable
fun ViewerScreen(route: String, snackbar: SnackbarHostState) {
    val container = LocalContainer.current
    val parsed = Uri.parse("halaati://$route")
    val uriString = parsed.getQueryParameter("uri").orEmpty()
    val name = parsed.getQueryParameter("name").orEmpty()
    val mime = parsed.getQueryParameter("mime").orEmpty().ifBlank { "video/mp4" }
    val isVideo = parsed.getQueryParameter("video") == "1"
    val source = parsed.getQueryParameter("source").orEmpty()

    val vm: ViewerViewModel = viewModel(
        key = route,
        factory = viewModelFactory { initializer { ViewerViewModel(container, uriString, name, mime, isVideo, source) } },
    )
    val saved by vm.saved.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val deleted by vm.deleted.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showShare by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    val consentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.deleteSaved()
    }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.save() else vm.notify(Msg(R.string.err_write_permission))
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

    fun saveNow() {
        if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            writeLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else vm.save()
    }

    if (deleted) {
        EmptyState(R.drawable.ic_delete, stringResource(R.string.file_deleted), "")
        return
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().background(if (isVideo) Color.Black else MaterialTheme.colorScheme.surface)) {
            if (isVideo) {
                VideoPlayer(vm.uri, Modifier.fillMaxSize())
            } else {
                ZoomImage(vm.uri)
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (source == "status") {
                if (saved == null) {
                    Button(onClick = { saveNow() }, enabled = !busy) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(painterResource(R.drawable.ic_save), null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.common_save))
                    }
                } else {
                    OutlinedButton(onClick = { showDelete = true }) {
                        Icon(painterResource(R.drawable.ic_delete), null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.delete_saved_copy))
                    }
                }
            }
            Button(onClick = { showShare = true }) {
                Icon(painterResource(R.drawable.ic_share), null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.common_share))
            }
            if (source == "saved") {
                OutlinedButton(onClick = { showDelete = true }) {
                    Icon(painterResource(R.drawable.ic_delete), null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.common_delete))
                }
                TextButton(onClick = { vm.openExternal() }) {
                    Icon(painterResource(R.drawable.ic_open), null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.file_open_location))
                }
            }
        }
    }

    if (showShare) {
        ShareTargetDialog(
            multiple = false,
            targets = container.share.availableTargets(),
            onPick = { target -> showShare = false; vm.share(target) },
            onDismiss = { showShare = false },
        )
    }
    if (showDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_file_title),
            body = stringResource(R.string.delete_file_body),
            onConfirm = { showDelete = false; vm.deleteSaved() },
            onDismiss = { showDelete = false },
        )
    }
}

/** Pinch-to-zoom + pan full-screen image. */
@Composable
private fun ZoomImage(uri: Uri) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 6f)
        offset = if (scale > 1f) offset + panChange else Offset.Zero
    }
    Box(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        Thumb(
            uri = uri,
            isVideo = false,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
                .transformable(state),
            maxPx = 2048,
            contentScale = ContentScale.Fit,
        )
    }
}
