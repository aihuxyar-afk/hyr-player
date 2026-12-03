package org.uyghurai.hyrplayer.ui.screens

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import org.uyghurai.hyrplayer.R
import org.uyghurai.hyrplayer.core.resilience.CrashResilienceHandler
import org.uyghurai.hyrplayer.data.model.AspectRatioMode
import org.uyghurai.hyrplayer.data.model.DecoderMode
import org.uyghurai.hyrplayer.player.AudioEqualizerManager
import org.uyghurai.hyrplayer.player.HyrPlaybackEngine
import org.uyghurai.hyrplayer.player.LocalCastHelper
import org.uyghurai.hyrplayer.ui.viewmodel.PlayerViewModel

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    videoUri: String,
    videoTitle: String,
    startPositionMs: Long,
    initialDecoder: DecoderMode,
    isInPipMode: Boolean,
    playerViewModel: PlayerViewModel,
    onBack: () -> Unit,
    onEnterPip: () -> Unit
) {
    val context = LocalContext.current
    val uiState by playerViewModel.state.collectAsState()
    var controlsVisible by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var rawSubtitleText by remember { mutableStateOf<String?>(null) }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }
    var showSubDialog by remember { mutableStateOf(false) }
    var volumeBoostSlider by remember { mutableFloatStateOf(100f) }

    val eqManager = remember { AudioEqualizerManager() }
    val exoPlayer = remember(uiState.decoderMode) {
        HyrPlaybackEngine.createPlayer(context, uiState.decoderMode)
    }

    val subtitleFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                rawSubtitleText = text
                playerViewModel.loadLocalSubtitles(text)
            }
        }
    }

    LaunchedEffect(videoUri, uiState.decoderMode) {
        playerViewModel.setTitle(videoTitle)
        playerViewModel.setDecoderMode(initialDecoder)
        exoPlayer.setMediaItem(HyrPlaybackEngine.buildMediaItem(Uri.parse(videoUri)))
        exoPlayer.prepare()
        if (startPositionMs > 0L) exoPlayer.seekTo(startPositionMs)
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playerViewModel.setPlaying(isPlaying)
                if (isPlaying) eqManager.attachToSession(exoPlayer.audioSessionId)
            }

            override fun onPlayerError(error: PlaybackException) {
                playerViewModel.setError(CrashResilienceHandler.mapPlaybackError(error))
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            playerViewModel.saveWatchProgress(videoUri, videoTitle, exoPlayer.currentPosition, exoPlayer.duration)
            eqManager.release()
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            playerViewModel.updatePlaybackPosition(currentPosMs)

            val abStart = uiState.abRepeatStartMs
            val abEnd = uiState.abRepeatEndMs
            if (abStart != null && abEnd != null && currentPosMs >= abEnd) {
                exoPlayer.seekTo(abStart)
            }
            delay(300)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                when (keyEvent.key) {
                    Key.Spacebar -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        true
                    }
                    Key.DirectionRight -> { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L); true }
                    Key.DirectionLeft -> { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)); true }
                    Key.M -> {
                        playerViewModel.toggleMute()
                        exoPlayer.volume = if (uiState.isMuted) 1f else 0f
                        true
                    }
                    Key.Escape -> { onBack(); true }
                    else -> false
                }
            }
            .pointerInput(uiState.isLocked) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (!uiState.isLocked) {
                            if (offset.x < size.width / 2f) {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                gestureHudText = "-10s"
                            } else {
                                exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                                gestureHudText = "+10s"
                            }
                        }
                    }
                )
            }
            .pointerInput(uiState.isLocked) {
                detectDragGestures(
                    onDragEnd = { gestureHudText = null },
                    onDrag = { change, dragAmount ->
                        if (uiState.isLocked) return@detectDragGestures
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) {
                            val deltaMs = (dragAmount.x * 150L).toLong()
                            val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(1L))
                            exoPlayer.seekTo(target)
                            gestureHudText = formatDuration(target)
                        } else if (change.position.x < width / 2f) {
                            val activity = context as? Activity
                            val lp = activity?.window?.attributes
                            if (lp != null) {
                                val current = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                val updated = (current - dragAmount.y / 600f).coerceIn(0.05f, 1.0f)
                                lp.screenBrightness = updated
                                activity.window.attributes = lp
                                gestureHudText = "${(updated * 100).toInt()}%"
                            }
                        } else {
                            val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                            val maxVol = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = audioMgr.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val step = if (dragAmount.y < 0) 1 else -1
                            val nextVol = (curVol + step).coerceIn(0, maxVol)
                            audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                            gestureHudText = "${(nextVol * 100 / maxVol)}%"
                        }
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = when (uiState.aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                    AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                    AspectRatioMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Night mode dimmer overlay
        if (uiState.nightModeOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
            )
        }

        // Local RTL-safe Subtitle Overlay
        uiState.activeSubtitleText?.let { sub ->
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (controlsVisible) 108.dp else 28.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = sub,
                    color = Color.White,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Gesture HUD
        gestureHudText?.let { hud ->
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(hud, color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
            }
        }

        // Resilient Uyghur/Arabic/English Error Overlay
        uiState.errorMessageRes?.let { errRes ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(errRes), color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center)
                    TextButton(onClick = { playerViewModel.setError(null) }) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }

        // Top & Bottom Player Controls (hidden in PiP)
        if (!isInPipMode && controlsVisible) {
            if (uiState.isLocked) {
                IconButton(
                    onClick = { playerViewModel.toggleLock() },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.6f), MaterialTheme.shapes.small)
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = stringResource(R.string.player_unlock_screen), tint = Color.White)
                }
            } else {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Text(
                        text = uiState.title,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showSubDialog = true }) {
                        Icon(Icons.Default.Subtitles, contentDescription = stringResource(R.string.player_subtitles), tint = Color.White)
                    }
                    IconButton(onClick = { showEqDialog = true }) {
                        Icon(Icons.Default.Equalizer, contentDescription = stringResource(R.string.player_equalizer), tint = Color.White)
                    }
                    IconButton(onClick = { LocalCastHelper.launchSystemWirelessDisplay(context) }) {
                        Icon(Icons.Default.Cast, contentDescription = stringResource(R.string.player_cast_local), tint = Color.White)
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = stringResource(R.string.player_pip), tint = Color.White)
                    }
                }

                // Bottom Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(currentPosMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = if (durationMs > 0) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { ratio -> exoPlayer.seekTo((ratio * durationMs).toLong()) },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(formatDuration(durationMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(onClick = { playerViewModel.toggleLock() }) {
                            Icon(Icons.Default.Lock, contentDescription = stringResource(R.string.player_lock_screen), tint = Color.White)
                        }
                        IconButton(onClick = {
                            playerViewModel.toggleMute()
                            exoPlayer.volume = if (uiState.isMuted) 1f else 0f
                        }) {
                            Icon(
                                if (uiState.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.player_mute),
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }) {
                            Icon(
                                if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = { showSpeedDialog = true }) {
                            Icon(Icons.Default.Speed, contentDescription = stringResource(R.string.player_speed), tint = Color.White)
                        }
                        IconButton(onClick = { playerViewModel.toggleNightMode() }) {
                            Icon(Icons.Default.Nightlight, contentDescription = stringResource(R.string.player_night_mode), tint = Color.White)
                        }
                        IconButton(onClick = { showSleepDialog = true }) {
                            Icon(Icons.Default.Bedtime, contentDescription = stringResource(R.string.player_sleep_timer), tint = Color.White)
                        }
                        IconButton(onClick = { playerViewModel.setAbRepeatPoint(currentPosMs) }) {
                            Icon(Icons.Default.Repeat, contentDescription = stringResource(R.string.player_ab_repeat), tint = Color.White)
                        }
                        IconButton(onClick = { playerViewModel.cycleAspectRatio() }) {
                            Icon(Icons.Default.AspectRatio, contentDescription = stringResource(R.string.player_aspect_ratio), tint = Color.White)
                        }
                        IconButton(onClick = onEnterPip) {
                            Icon(Icons.Default.Headphones, contentDescription = stringResource(R.string.player_background_play), tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(stringResource(R.string.player_speed)) },
            text = {
                Column {
                    speeds.forEach { sp ->
                        TextButton(onClick = {
                            playerViewModel.setSpeed(sp)
                            HyrPlaybackEngine.applySpeed(exoPlayer, sp)
                            showSpeedDialog = false
                        }) { Text("${sp}x") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    if (showSleepDialog) {
        val mins = listOf(0, 15, 30, 45, 60, 90)
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text(stringResource(R.string.player_sleep_timer)) },
            text = {
                Column {
                    mins.forEach { m ->
                        TextButton(onClick = {
                            playerViewModel.startSleepTimer(m) { exoPlayer.pause() }
                            showSleepDialog = false
                        }) {
                            Text(if (m == 0) stringResource(R.string.sleep_off) else stringResource(R.string.sleep_minutes, m))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    if (showEqDialog) {
        AlertDialog(
            onDismissRequest = { showEqDialog = false },
            title = { Text(stringResource(R.string.player_equalizer)) },
            text = {
                Column {
                    Text("${stringResource(R.string.player_volume_boost)}: ${volumeBoostSlider.toInt()}%")
                    Slider(
                        value = volumeBoostSlider,
                        onValueChange = {
                            volumeBoostSlider = it
                            playerViewModel.setVolumeBoost(it.toInt())
                            eqManager.setVolumeBoostPercent(it.toInt())
                        },
                        valueRange = 100f..200f
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showEqDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    if (showSubDialog) {
        AlertDialog(
            onDismissRequest = { showSubDialog = false },
            title = { Text(stringResource(R.string.player_subtitles)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { subtitleFilePicker.launch(arrayOf("*/*")) }) {
                        Text(stringResource(R.string.player_load_local_subtitle))
                    }
                    Text("${stringResource(R.string.player_subtitle_delay)}: ${uiState.subtitleOffsetMs} ms")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { playerViewModel.shiftSubtitleOffset(-250L, rawSubtitleText) }) { Text("-250ms") }
                        TextButton(onClick = { playerViewModel.shiftSubtitleOffset(+250L, rawSubtitleText) }) { Text("+250ms") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSubDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }
}
