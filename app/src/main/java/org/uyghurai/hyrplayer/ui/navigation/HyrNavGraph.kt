package org.uyghurai.hyrplayer.ui.navigation

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.uyghurai.hyrplayer.HyrPlayerApp
import org.uyghurai.hyrplayer.R
import org.uyghurai.hyrplayer.data.prefs.UserSettings
import org.uyghurai.hyrplayer.ui.screens.FoldersScreen
import org.uyghurai.hyrplayer.ui.screens.LibraryScreen
import org.uyghurai.hyrplayer.ui.screens.PlayerScreen
import org.uyghurai.hyrplayer.ui.screens.PlaylistsScreen
import org.uyghurai.hyrplayer.ui.screens.PrivateVaultScreen
import org.uyghurai.hyrplayer.ui.screens.SettingsScreen
import org.uyghurai.hyrplayer.ui.screens.SplashScreen
import org.uyghurai.hyrplayer.ui.viewmodel.LibraryViewModel
import org.uyghurai.hyrplayer.ui.viewmodel.PlayerViewModel
import org.uyghurai.hyrplayer.ui.viewmodel.VaultViewModel

private enum class MainTab { VIDEOS, FOLDERS, PLAYLISTS, VAULT, SETTINGS }

private data class ActivePlayback(val uri: String, val title: String, val startMs: Long = 0L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HyrNavGraph(
    app: HyrPlayerApp,
    settings: UserSettings,
    externalVideoUri: String?,
    isInPipMode: Boolean,
    onEnterPip: () -> Unit,
    onConsumeExternalUri: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val libraryVm = remember { LibraryViewModel(app) }
    val vaultVm = remember { VaultViewModel(app) }
    val playerVm = remember { PlayerViewModel(app) }

    var showSplash by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf(MainTab.VIDEOS) }
    var activePlayback by remember { mutableStateOf<ActivePlayback?>(null) }

    val libraryState by libraryVm.uiState.collectAsState()
    val vaultState by vaultVm.uiState.collectAsState()

    LaunchedEffect(externalVideoUri) {
        if (externalVideoUri != null) {
            showSplash = false
            activePlayback = ActivePlayback(externalVideoUri, "HYR Video")
            onConsumeExternalUri()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = libraryVm.exportBackupJson()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }.isSuccess
                Toast.makeText(
                    context,
                    context.getString(if (ok) R.string.success_export else R.string.error_export_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                val ok = raw != null && libraryVm.importBackupJson(raw)
                Toast.makeText(
                    context,
                    context.getString(if (ok) R.string.success_import else R.string.error_export_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
        return
    }

    activePlayback?.let { current ->
        PlayerScreen(
            videoUri = current.uri,
            videoTitle = current.title,
            startPositionMs = current.startMs,
            initialDecoder = settings.decoderMode,
            isInPipMode = isInPipMode,
            playerViewModel = playerVm,
            onBack = { activePlayback = null; vaultVm.clearTempPlaybackFiles() },
            onEnterPip = onEnterPip
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == MainTab.VIDEOS,
                    onClick = { libraryVm.selectFolder(null); activeTab = MainTab.VIDEOS },
                    icon = { Icon(Icons.Default.VideoLibrary, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_videos)) }
                )
                NavigationBarItem(
                    selected = activeTab == MainTab.FOLDERS,
                    onClick = { activeTab = MainTab.FOLDERS },
                    icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_folders)) }
                )
                NavigationBarItem(
                    selected = activeTab == MainTab.PLAYLISTS,
                    onClick = { activeTab = MainTab.PLAYLISTS },
                    icon = { Icon(Icons.Default.PlaylistPlay, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_playlists)) }
                )
                NavigationBarItem(
                    selected = activeTab == MainTab.VAULT,
                    onClick = { activeTab = MainTab.VAULT },
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_vault)) }
                )
                NavigationBarItem(
                    selected = activeTab == MainTab.SETTINGS,
                    onClick = { activeTab = MainTab.SETTINGS },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_settings)) }
                )
            }
        }
    ) { padding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding)) {
            when (activeTab) {
                MainTab.VIDEOS -> LibraryScreen(
                    uiState = libraryState,
                    onSearchChange = libraryVm::updateSearch,
                    onSortChange = libraryVm::updateSort,
                    onScan = libraryVm::scanLibrary,
                    onPlayVideo = { v -> activePlayback = ActivePlayback(v.uri, v.title, v.lastPositionMs) },
                    onRenameVideo = { v, name -> libraryVm.renameVideo(v.uri, name) },
                    onDeleteVideo = { v -> libraryVm.deleteVideo(v.uri) },
                    onShareVideo = { v -> context.startActivity(app.mediaScanner.buildShareIntent(v)) },
                    onMoveToVault = { v -> vaultVm.moveVideoToVault(v) { libraryVm.scanLibrary() } },
                    onAddToPlaylist = { pid, v -> libraryVm.addVideoToPlaylist(pid, v.uri) }
                )
                MainTab.FOLDERS -> FoldersScreen(
                    folders = libraryState.folders,
                    onOpenFolder = { folder -> libraryVm.selectFolder(folder); activeTab = MainTab.VIDEOS }
                )
                MainTab.PLAYLISTS -> PlaylistsScreen(
                    playlists = libraryState.playlists,
                    onCreatePlaylist = libraryVm::createPlaylist,
                    onDeletePlaylist = libraryVm::deletePlaylist
                )
                MainTab.VAULT -> PrivateVaultScreen(
                    uiState = vaultState,
                    onSetupPin = { vaultVm.setupPin(it) },
                    onVerifyPin = { vaultVm.unlockWithPin(it) },
                    onLock = { vaultVm.lockVault() },
                    onPlayEntry = { entry ->
                        scope.launch {
                            vaultVm.decryptForPlayback(entry)?.let { file ->
                                activePlayback = ActivePlayback(Uri.fromFile(file).toString(), entry.originalFileName)
                            }
                        }
                    },
                    onDeleteEntry = { vaultVm.deleteEntry(it) },
                    onSecureWipeAll = { vaultVm.secureWipeAll() }
                )
                MainTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    recentLogs = app.logger.readRecentLogs(),
                    onLanguageSelected = { lang -> scope.launch { app.preferences.setLanguage(lang) } },
                    onThemeSelected = { mode -> scope.launch { app.preferences.setThemeMode(mode) } },
                    onDecoderSelected = { dec -> scope.launch { app.preferences.setDecoderMode(dec) } },
                    onExportJson = { exportLauncher.launch("hyr_player_backup.json") },
                    onImportJson = { importLauncher.launch(arrayOf("application/json")) }
                )
            }
        }
    }
}
