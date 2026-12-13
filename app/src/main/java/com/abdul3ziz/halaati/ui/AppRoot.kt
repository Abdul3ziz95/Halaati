@file:OptIn(ExperimentalMaterial3Api::class)

package com.abdul3ziz.halaati.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.abdul3ziz.halaati.BuildConfig
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.core.AppContainer
import com.abdul3ziz.halaati.share.ShareHelper
import com.abdul3ziz.halaati.ui.screens.AboutScreen
import com.abdul3ziz.halaati.ui.screens.HomeScreen
import com.abdul3ziz.halaati.ui.screens.ViewerScreen
import com.abdul3ziz.halaati.ui.screens.saved.SavedScreen
import com.abdul3ziz.halaati.ui.screens.settings.SettingsScreen
import com.abdul3ziz.halaati.ui.screens.split.SplitScreen
import com.abdul3ziz.halaati.ui.screens.status.StatusScreen
import com.abdul3ziz.halaati.ui.theme.BrandBlue
import com.abdul3ziz.halaati.ui.theme.BrandGreen
import com.abdul3ziz.halaati.ui.theme.BrandTeal
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val SPLIT = "split"
    const val STATUS_IMAGES = "status_images"
    const val STATUS_VIDEOS = "status_videos"
    const val SAVED = "saved"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun viewer(uri: String, name: String, mime: String, video: Boolean, source: String): String =
        "viewer?uri=" + Uri.encode(uri) + "&name=" + Uri.encode(name) + "&mime=" + Uri.encode(mime) +
            "&video=" + (if (video) "1" else "0") + "&source=" + source
}

private data class DrawerEntry(val route: String, val icon: Int, val label: Int)

@Composable
fun HalaatiRoot(container: AppContainer) {
    CompositionLocalProvider(LocalContainer provides container) {
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val backStack = remember { mutableStateListOf(Routes.HOME) }
        val route = backStack.last()
        val snackbar = remember { SnackbarHostState() }
        val context = LocalContext.current
        var showLanguage by remember { mutableStateOf(false) }

        fun navigate(r: String) {
            if (backStack.last() != r) backStack.add(r)
        }

        fun navigateFresh(r: String) {
            backStack.clear()
            backStack.add(Routes.HOME)
            if (r != Routes.HOME) backStack.add(r)
        }

        fun pop() {
            if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        }

        fun notify(res: Int) {
            val msg = context.getString(res)
            scope.launch { snackbar.showSnackbar(msg) }
        }

        BackHandler(enabled = backStack.size > 1 || drawerState.isOpen) {
            if (drawerState.isOpen) scope.launch { drawerState.close() } else pop()
        }

        val entries = listOf(
            DrawerEntry(Routes.HOME, R.drawable.ic_home, R.string.nav_home),
            DrawerEntry(Routes.SPLIT, R.drawable.ic_cut, R.string.nav_split),
            DrawerEntry(Routes.STATUS_IMAGES, R.drawable.ic_image, R.string.nav_status_images),
            DrawerEntry(Routes.STATUS_VIDEOS, R.drawable.ic_videocam, R.string.nav_status_videos),
            DrawerEntry(Routes.SAVED, R.drawable.ic_folder, R.string.nav_saved),
            DrawerEntry(Routes.SETTINGS, R.drawable.ic_settings, R.string.nav_settings),
        )

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Box(
                        Modifier.fillMaxWidth().padding(16.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(BrandGreen, BrandTeal, BrandBlue)))
                            .padding(20.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(R.drawable.ic_logo), null,
                                tint = Color.White, modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                )
                                Text(
                                    stringResource(R.string.drawer_tagline),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                    Column(Modifier.padding(vertical = 4.dp)) {
                        entries.forEach { e ->
                            NavigationDrawerItem(
                                icon = { Icon(painterResource(e.icon), null) },
                                label = { Text(stringResource(e.label)) },
                                selected = route == e.route,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    navigateFresh(e.route)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                        HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                        NavigationDrawerItem(
                            icon = { Icon(painterResource(R.drawable.ic_chat), null) },
                            label = { Text(stringResource(R.string.nav_support)) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                if (!container.share.openUrl(ShareHelper.SUPPORT_URL)) notify(R.string.err_open_failed)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        NavigationDrawerItem(
                            icon = { Icon(painterResource(R.drawable.ic_share), null) },
                            label = { Text(stringResource(R.string.nav_share_app)) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                if (!container.share.shareAppPage()) notify(R.string.err_share_failed)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        NavigationDrawerItem(
                            icon = { Icon(painterResource(R.drawable.ic_translate), null) },
                            label = { Text(stringResource(R.string.nav_language)) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showLanguage = true
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        NavigationDrawerItem(
                            icon = { Icon(painterResource(R.drawable.ic_info), null) },
                            label = { Text(stringResource(R.string.nav_about)) },
                            selected = route == Routes.ABOUT,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateFresh(Routes.ABOUT)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
            },
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(
                        title = { Text(screenTitle(route)) },
                        navigationIcon = {
                            IconButton(onClick = {
                                if (backStack.size > 1) pop() else scope.launch { drawerState.open() }
                            }) {
                                Icon(
                                    painterResource(if (backStack.size > 1) R.drawable.ic_back else R.drawable.ic_menu),
                                    contentDescription = stringResource(if (backStack.size > 1) R.string.common_back else R.string.common_menu),
                                )
                            }
                        },
                    )
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when {
                        route == Routes.HOME -> HomeScreen(::navigate)
                        route == Routes.SPLIT -> SplitScreen(snackbar, ::navigate)
                        route == Routes.STATUS_IMAGES -> StatusScreen(false, snackbar, ::navigate)
                        route == Routes.STATUS_VIDEOS -> StatusScreen(true, snackbar, ::navigate)
                        route == Routes.SAVED -> SavedScreen(snackbar, ::navigate)
                        route == Routes.SETTINGS -> SettingsScreen(snackbar, ::navigate)
                        route == Routes.ABOUT -> AboutScreen(snackbar)
                        route.startsWith("viewer?") -> ViewerScreen(route, snackbar)
                    }
                }
            }
        }

        if (showLanguage) {
            LanguageDialog(onDismiss = { showLanguage = false }, onSelect = { tag ->
                showLanguage = false
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            })
        }
    }
}

@Composable
private fun screenTitle(route: String): String = when {
    route == Routes.HOME -> stringResource(R.string.app_name)
    route == Routes.SPLIT -> stringResource(R.string.nav_split)
    route == Routes.STATUS_IMAGES -> stringResource(R.string.nav_status_images)
    route == Routes.STATUS_VIDEOS -> stringResource(R.string.nav_status_videos)
    route == Routes.SAVED -> stringResource(R.string.nav_saved)
    route == Routes.SETTINGS -> stringResource(R.string.nav_settings)
    route == Routes.ABOUT -> stringResource(R.string.nav_about)
    route.startsWith("viewer?") -> Uri.decode(Uri.parse("halaati://$route").getQueryParameter("name").orEmpty())
        .ifBlank { stringResource(R.string.common_open) }
    else -> stringResource(R.string.app_name)
}
