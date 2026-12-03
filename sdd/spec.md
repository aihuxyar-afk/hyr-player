# تېخنىكىلىق لايىھە ھۆججىتى (Technical Specification) — HYR Player v1.0.0

## 1. سىستېما قۇرۇلمىسى (Architecture)

HYR Player پاكىز **MVVM + Clean Modular Architecture** قۇرۇلمىسىدا قۇرۇلدى:

```
┌──────────────────────────────────────────────────────────┐
│                 UI Layer (Jetpack Compose)               │
│  Splash | Library | Folders | Playlists | Vault | Player │
│  Settings | UyghurAI Theme (Light/Dark) | RTL/LTR Engine │
└───────────────────────────┬──────────────────────────────┘
                            │ StateFlow / Events
┌───────────────────────────▼──────────────────────────────┐
│              ViewModel & Application Layer               │
│     LibraryViewModel | PlayerViewModel | VaultViewModel  │
└──────────────┬───────────────────────────┬───────────────┘
               │                           │
┌──────────────▼─────────────┐ ┌───────────▼───────────────┐
│     Playback Engine        │ │   Data & Security Core    │
│  Media3 ExoPlayer (HW/SW)  │ │ Room DB (Playlists/Hist.) │
│  MediaSessionService (BG)  │ │ DataStore Preferences     │
│  AudioEqualizerManager     │ │ PrivateVaultCrypto (AES)  │
│  SubtitleParser (SRT/VTT)  │ │ PinHashManager (PBKDF2)   │
│  LocalCastHelper (Miracast)│ │ ExportImportManager (JSON)│
│                            │ │ LocalLogger (Redacted)    │
└────────────────────────────┘ └───────────────────────────┘
```

## 2. تېخنىكا تاللىشى

- **تىل:** Kotlin 2.0.21
- **كۆرۈنمە يۈز:** Jetpack Compose + Material 3 (UyghurAI Unified Design System)
- **ۋىدېئو ماتورى:** AndroidX Media3 (`media3-exoplayer` + `media3-session` + `media3-ui`)
- **يەرلىك ساقلاش:** AndroidX Room (SQLite) + Jetpack DataStore Preferences
- **مەخپىيلەشتۈرۈش:** Java/Android Cryptography Architecture (`AES/GCM/NoPadding`, 256-bit key in Android Keystore, 12-byte random IV, 128-bit auth tag) + `PBKDF2WithHmacSHA256` (120,000 iterations) for Vault PIN.

## 3. يەرلىك ساقلاش لايىھىسى (Local Storage Schema)

1. **Room ساندىنى (`hyr_player.db`):**
   - `watch_history` (`mediaUri`, `title`, `lastPositionMs`, `durationMs`, `updatedAt`)
   - `playlists` (`id`, `name`, `createdAt`)
   - `playlist_items` (`playlistId`, `mediaUri`, `sortOrder`)
   - `vault_entries` (`id`, `originalFileName`, `encryptedFileName`, `durationMs`, `sizeBytes`, `addedAt`)
2. **DataStore تەڭشەكلىرى:**
   - `language_code` (سۈكۈتتىكى قىممەت: `"ug"`)
   - `theme_mode` (`SYSTEM`, `LIGHT`, `DARK`)
   - `decoder_mode` (`HW`, `HW_PLUS`, `SW`)
   - `default_speed`, `subtitle_font_size`, `subtitle_color`, `auto_play_next`, `night_mode_enabled`
3. **يەرلىك خاتىرە (`filesDir/logs/hyr_player.jsonl`):**
   - ھەر بىر خاتىرە قۇرى JSON فورماتىدا بولۇپ، چوڭلۇقى 2 MB دىن ئاشقاندا ئاپتوماتىك ئالمىشىدۇ. شەخسىي ھۆججەت يوللىرى، PIN قىممەتلىرى ۋە ئىسىملار چوقۇم سۈزۈۋېتىلىدۇ.

## 4. بىخەتەرلىك مودېلى (Threat Model)

| تەھدىت تۈرى | قوغداش تەدبىرى |
|---|---|
| ئۇچۇر ئوغرىلاش / تېلېمېترىيە | `AndroidManifest.xml` دا `INTERNET` ئىجازىتى پۈتۈنلەي چىقىرىۋېتىلدى. OS سەۋىيەسىدە تور چەكلىنىدۇ. |
| مەخپىي ۋىدېئولارنى باشقا ئەپلەرنىڭ كۆرۈۋېلىشى | ۋىدېئولار `AES-256-GCM` بىلەن مەخپىيلەشتۈرۈلۈپ، ئەپنىڭ شەخسىي مۇندەرىجىسىدە (`.nomedia` بىلەن) ساقلىنىدۇ؛ قويغاندا پەقەت ۋاقىتلىق ئىچكى ئېقىم/بۇففېردىن ئوقۇلىدۇ ۋە قويۇش ئاخىرلاشقاندا دەرھال تازىلىنىدۇ. |
| PIN نى بۇزۇپ كىرىش | 16 بايتلىق تاسادىپىي تۇز (Salt) + 120,000 قېتىملىق PBKDF2-HMAC-SHA256 + 5 قېتىم خاتا كىرگۈزگەندە ۋاقىتلىق قۇلۇپلاش (Backoff). |
| يول بۇزۇش (Path Traversal) | `PathValidator` بارلىق چىقىرىش/ئىزاھات/مەخپىي قىسقۇچ ھۆججەت ناملىرىدىن `..`, `/`, `\`, null بايتلارنى چەكلەپ، `canonicalPath` نىڭ رۇخسەت قىلىنغان مۇندەرىجە ئىچىدە ئىكەنلىكىنى تەكشۈرىدۇ. |
| SQL Injection | Room نىڭ پارامېتىرلاشتۇرۇلغان تەييار سۇئاللىرى (Parameterized Queries) ئىشلىتىلىدۇ؛ خام تېكىست قوشۇش قەتئىي مەنئى. |
| تەمىنلەش زەنجىرى (Supply Chain) | پەقەت AOSP / AndroidX ۋە JetBrains نىڭ مۇقىم نەشرلىك كۇتۇپخانىلىرى (`libs.versions.toml` + `SBOM.json`). |

## 5. خاتالىق بىر تەرەپ قىلىش (Resilience)

- `CrashResilienceHandler` بارلىق تۇتۇلمىغان خاتالىقلارنى تۇتۇپ، يەرلىك `logs/` غا سۈزۈلگەن خاتىرە يازىدۇ.
- بارلىق Media3 قويۇش خاتالىقلىرى (كودېك تېپىلمىدى، ھۆججەت بۇزۇلغان، ئىجازەت يوق) ئىشلەتكۈچىگە ساپ ئۇيغۇرچە/ئەرەبچە/ئىنگلىزچە ھەل قىلىش تەۋسىيەسى بىلەن كۆرسىتىلىدۇ (مەسىلەن: «يۇمشاق دېتال دېكودلاش (SW) قا ئالماشتۇرۇپ سىناڭ»).
