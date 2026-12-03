package org.uyghurai.hyrplayer.tests.e2e

/**
 * End-to-End UI Flow Specification (run via `./gradlew connectedAndroidTest`):
 * 1. Launch HYR Player -> Verify Uyghur RTL default UI & Splash Kutadgu Bilig quote.
 * 2. Switch language ug -> ar -> en -> ug -> Verify RTL/LTR direction switches immediately.
 * 3. Scan videos -> Open Player -> Test Speed, Night Mode, Subtitle load, Lock, PiP.
 * 4. Setup Vault PIN -> Move video to Private Vault -> Verify AES-256-GCM encrypted file on disk.
 * 5. Export JSON backup -> Clear history -> Import JSON -> Verify state restored 100%.
 */
object HyrPlayerE2ESpec {
    const val SCENARIO_COUNT = 5
}
