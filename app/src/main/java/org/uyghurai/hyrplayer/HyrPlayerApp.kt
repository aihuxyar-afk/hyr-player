package org.uyghurai.hyrplayer

import android.app.Application
import org.uyghurai.hyrplayer.core.logging.LocalLogger
import org.uyghurai.hyrplayer.core.resilience.CrashResilienceHandler
import org.uyghurai.hyrplayer.core.security.PrivateVaultCrypto
import org.uyghurai.hyrplayer.data.db.HyrDatabase
import org.uyghurai.hyrplayer.data.prefs.UserPreferencesRepository
import org.uyghurai.hyrplayer.data.repository.MediaScannerRepository
import java.io.File

class HyrPlayerApp : Application() {

    lateinit var logger: LocalLogger
        private set
    lateinit var database: HyrDatabase
        private set
    lateinit var preferences: UserPreferencesRepository
        private set
    lateinit var mediaScanner: MediaScannerRepository
        private set
    lateinit var vaultCrypto: PrivateVaultCrypto
        private set

    override fun onCreate() {
        super.onCreate()
        logger = LocalLogger(File(filesDir, "logs"))
        Thread.setDefaultUncaughtExceptionHandler(
            CrashResilienceHandler(logger, Thread.getDefaultUncaughtExceptionHandler())
        )
        database = HyrDatabase.getInstance(this)
        preferences = UserPreferencesRepository(this)
        mediaScanner = MediaScannerRepository(this, logger)
        vaultCrypto = PrivateVaultCrypto()
        logger.info("HyrPlayerApp", "HYR Player v1.0.0 initialized offline")
    }
}
