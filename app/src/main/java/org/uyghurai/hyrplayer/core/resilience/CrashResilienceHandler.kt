package org.uyghurai.hyrplayer.core.resilience

import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException
import org.uyghurai.hyrplayer.R
import org.uyghurai.hyrplayer.core.logging.LocalLogger

class CrashResilienceHandler(
    private val logger: LocalLogger,
    private val defaultHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        logger.error("UncaughtCrash", "Thread=${thread.name}", throwable)
        defaultHandler?.uncaughtException(thread, throwable)
    }

    companion object {
        @StringRes
        fun mapPlaybackError(error: PlaybackException): Int = when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> R.string.error_codec_unsupported

            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> R.string.error_file_not_found
            PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> R.string.error_permission_denied
            else -> R.string.error_generic_playback
        }
    }
}
