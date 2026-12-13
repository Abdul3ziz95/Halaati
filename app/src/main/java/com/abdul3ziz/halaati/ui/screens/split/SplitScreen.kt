
package com.abdul3ziz.halaati.ui.screens.split

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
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
import com.abdul3ziz.halaati.data.ClipResult
import com.abdul3ziz.halaati.data.Msg
import com.abdul3ziz.halaati.data.SplitPhase
import com.abdul3ziz.halaati.data.VideoQuality
import com.abdul3ziz.halaati.ui.ChoiceChips
import com.abdul3ziz.halaati.ui.ConfirmDialog
import com.abdul3ziz.halaati.ui.ErrorCard
import com.abdul3ziz.halaati.ui.LocalContainer
import com.abdul3ziz.halaati.ui.Routes
import com.abdul3ziz.halaati.ui.ShareTargetDialog
import com.abdul3ziz.halaati.ui.Thumb
import com.abdul3ziz.halaati.ui.VideoPlayer
import com.abdul3ziz.halaati.ui.qualityLabel
import com.abdul3ziz.halaati.util.FormatUtils
import com.abdul3ziz.halaati.video.SegmentPlanner
import java.io.File

@Composable
fun SplitScreen(snackbar: SnackbarHostState, navigate: (String) -> Unit) {
    val container = LocalContainer.current
    val vm: SplitViewModel = viewModel(factory = viewModelFactory { initializer { SplitViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()
    val picked by vm.picked.collectAsStateWithLifecycle()
    val seconds by vm.seconds.collectAsStateWithLifecycle()
    val quality by vm.quality.collectAsStateWithLifecycle()
    val loadingPick by vm.loadingPick.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var shareFiles by remember { mutableStateOf<List<File>?>(null) }
    var deleteTarget by remember { mutableStateOf<ClipResult?>(null) }
    var showDeleteAll by remember { mutableStateOf(false) }
    var showCancel by remember { mutableStateOf(false) }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { vm.onVideoPicked(it) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.start() }
    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.start() else vm.notify(Msg(R.string.err_write_permission))
    }

    LaunchedEffect(vm) {
        vm.message.collect { m ->
            if (m != null) {
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
                vm.consumeMessage()
            }
        }
    }

    fun pickVideo() = pickLauncher.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
    )

    fun startNow() {
        when {
            Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED -> notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED -> writeLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            else -> vm.start()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (state.phase) {
            SplitPhase.IDLE -> {
                val video = picked
                if (video == null) {
                    ElevatedCard(onClick = { pickVideo() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Column(
                            Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(painterResource(R.drawable.ic_videocam), null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(stringResource(R.string.pick_video), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.pick_video_hint), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (loadingPick) {
                                Spacer(Modifier.height(12.dp))
                                CircularProgressIndicator()
                            }
                        }
                    }
                } else {
                    VideoPlayer(video.uri, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)))
                    OutlinedButton(onClick = { pickVideo() }) {
                        Icon(painterResource(R.drawable.ic_refresh), null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.change_video))
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            InfoRow(stringResource(R.string.info_duration), FormatUtils.formatDuration(video.durationMs))
                            InfoRow(stringResource(R.string.info_size), FormatUtils.formatSize(video.sizeBytes))
                            InfoRow(
                                stringResource(R.string.info_resolution),
                                "${video.width}x${video.height}" + if (video.rotation != 0) " - ${video.rotation} deg" else "",
                            )
                        }
                    }
                }
                Text(stringResource(R.string.duration_label), style = MaterialTheme.typography.titleSmall)
                ChoiceChips(listOf(15, 30, 45, 60, 90), seconds, { stringResource(R.string.seconds_format, it) }, vm::setSeconds)
                Text(stringResource(R.string.quality_label), style = MaterialTheme.typography.titleSmall)
                ChoiceChips(VideoQuality.entries, quality, { qualityLabel(it) }, vm::setQuality)
                if (quality == VideoQuality.ORIGINAL) {
                    Text(stringResource(R.string.quality_original_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (picked != null) {
                    val count = SegmentPlanner.plan(picked!!.durationMs, seconds * 1000L).size
                    Text(stringResource(R.string.parts_estimate, count), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { startNow() }, enabled = !loadingPick, modifier = Modifier.fillMaxWidth()) {
                        Icon(painterResource(R.drawable.ic_cut), null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.start_split))
                    }
                }
            }

            SplitPhase.RUNNING -> {
                Text(stringResource(R.string.splitting_title), style = MaterialTheme.typography.titleLarge)
                LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.part_progress, state.currentPart, state.totalParts),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.overall_progress, (state.progress * 100).toInt()),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedButton(onClick = { showCancel = true }) {
                    Icon(painterResource(R.drawable.ic_close), null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.cancel_split))
                }
                Text(stringResource(R.string.background_note), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            else -> {
                if (state.phase == SplitPhase.FAILED && state.error != null) {
                    ErrorCard(state.error!!, onRetry = { vm.retry() })
                }
                val results = state.results.sortedBy { it.part.number }
                Text(
                    stringResource(if (state.phase == SplitPhase.DONE) R.string.split_done_title else R.string.split_done_count, results.size),
                    style = MaterialTheme.typography.titleLarge,
                )
                if (results.isNotEmpty()) {
                    Text(stringResource(R.string.split_saved_location), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { shareFiles = results.map { it.file } },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(painterResource(R.drawable.ic_share), null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.share_all))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (!container.share.openFolder(container.media.openFolderIntent())) {
                                    vm.notify(Msg(R.string.clips_dir_open_failed))
                                    navigate(Routes.SAVED)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.open_folder)) }
                        OutlinedButton(onClick = { vm.reset() }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.new_split))
                        }
                    }
                    TextButton(onClick = { showDeleteAll = true }) {
                        Icon(painterResource(R.drawable.ic_delete), null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.delete_all))
                    }
                    results.forEach { clip ->
                        ClipRow(
                            clip = clip,
                            onPlay = {
                                navigate(Routes.viewer(Uri.fromFile(clip.file).toString(), "clip_${clip.part.number}", "video/mp4", true, "clip"))
                            },
                            onShare = { shareFiles = listOf(clip.file) },
                            onDelete = { deleteTarget = clip },
                        )
                    }
                } else if (state.phase != SplitPhase.FAILED) {
                    Text(stringResource(R.string.saved_empty_body), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { vm.reset() }) { Text(stringResource(R.string.new_split)) }
                }
            }
        }
    }

    if (showCancel) {
        ConfirmDialog(
            title = stringResource(R.string.cancel_split_title),
            body = stringResource(R.string.cancel_split_body),
            onConfirm = { showCancel = false; vm.cancel() },
            onDismiss = { showCancel = false },
        )
    }
    if (showDeleteAll) {
        ConfirmDialog(
            title = stringResource(R.string.delete_all_title),
            body = stringResource(R.string.delete_all_body),
            onConfirm = { showDeleteAll = false; vm.deleteAll() },
            onDismiss = { showDeleteAll = false },
        )
    }
    deleteTarget?.let { clip ->
        ConfirmDialog(
            title = stringResource(R.string.delete_clip_title),
            body = stringResource(R.string.delete_clip_body),
            onConfirm = { deleteTarget = null; vm.deleteClip(clip) },
            onDismiss = { deleteTarget = null },
        )
    }
    shareFiles?.let { files ->
        ShareTargetDialog(
            multiple = files.size > 1,
            targets = container.share.availableTargets(),
            onPick = { target -> shareFiles = null; vm.share(files, target) },
            onDismiss = { shareFiles = null },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ClipRow(clip: ClipResult, onPlay: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Thumb(Uri.fromFile(clip.file), true, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(stringResource(R.string.clip_label, clip.part.number), style = MaterialTheme.typography.titleSmall)
                Text(
                    FormatUtils.formatDuration(clip.part.durationMs) + " - " + FormatUtils.formatSize(clip.sizeBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPlay) { Icon(painterResource(R.drawable.ic_play), stringResource(R.string.common_play)) }
            IconButton(onClick = onShare) { Icon(painterResource(R.drawable.ic_share), stringResource(R.string.common_share)) }
            IconButton(onClick = onDelete) { Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.common_delete)) }
        }
    }
}
