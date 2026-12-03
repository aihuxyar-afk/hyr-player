# تېست كېيسلىرى (Test Cases) — HYR Player v1.0.0

| ID | تۈرى | تېست مەقسىتى | ئالدىنقى شەرت | باسقۇچلار | كۈتۈلگەن نەتىجە |
|---|---|---|---|---|---|
| TC-SEC-01 | Security | `INTERNET` ئىجازىتى يوقلۇقىنى دەلىللەش | `AndroidManifest.xml` مەۋجۇت | `static_security_audit.py` ئىجرا قىلىش | `android.permission.INTERNET` نۆل قېتىم تېپىلىدۇ (PASS). |
| TC-SEC-02 | Security | خىتاي SDK/API/CDN/AI مودېللىرىنىڭ نۆللىكى | بارلىق كود ۋە Gradle ھۆججەتلىرى | پۈتۈن ئامبارنى چەكلەنگەن تور/شىركەت ئىسىملىرىگە سىكانېرلاش | 0 خىلاپلىق، 0 خىتاي كۇتۇپخانىسى (PASS). |
| TC-SEC-03 | Security | يوشۇرۇن تور چاقىرىقى ۋە خەتەرلىك كود يوقلۇقى | بارلىق `.kt`/`.xml` ھۆججەتلىرى | `HttpURLConnection`, `OkHttp`, `eval`, `.env`, hardcoded secret سىكانېرلاش | 0 تېپىلما (PASS). |
| TC-SEC-04 | Security | `SBOM.json` پاكىزلىق ئىسپاتى | `SBOM.json` مەۋجۇت | بارلىق كۇتۇپخانىلارنىڭ نەشرى ۋە ئىجازەتنامىسىنى تەكشۈرۈش | بارلىق كۇتۇپخانىلار AOSP/JetBrains Apache-2.0، تېلېمېترىيە نۆل (PASS). |
| TC-LOC-01 | Localization | ئۇيغۇرچە سۈكۈتتىكى تىل بولۇشى | `res/values/strings.xml` مەۋجۇت | `verify_localization.py` ئىجرا قىلىش | `values/strings.xml` دا ئۇيغۇر يېزىقى ۋە `DEFAULT_LANGUAGE = "ug"` (PASS). |
| TC-LOC-02 | Localization | `ug`, `ar`, `en` ئاچقۇچلىرىنىڭ %100 ماسلىقى | 4 دانە `strings.xml` | بارلىق `<string name="...">` ئاچقۇچلىرىنى سېلىشتۇرۇش | 0 كەم ئاچقۇچ، 0 ئارتۇق ئاچقۇچ، 0 XML خاتالىقى (PASS). |
| TC-LOC-03 | Localization | «XPlayer» نامىنىڭ كود ۋە UI دا قالمىغانلىقى | پۈتۈن ئەپ مەنبەسى | بارلىق UI/String/Manifest ھۆججەتلىرىدە تەكشۈرۈش | پەقەت `HYR Player` ئىشلىتىلگەن (PASS). |
| TC-UNI-01 | Unit | Path Traversal مۇداپىئەسى | `PathValidator.kt` | `../../etc/passwd` كىرگۈزۈپ سىناش | بىخەتەر تازىلىنىدۇ، سىرتقى يول رەت قىلىنىدۇ (PASS). |
| TC-UNI-02 | Unit | Vault PIN PBKDF2 خاشلاش ۋە قۇلۇپلاش | `PinHashManager.kt` | توغرا/خاتا PIN ۋە 5 قېتىم خاتا كىرگۈزۈشنى سىناش | توغرا PIN ئۆتىدۇ، 5-خاتادا 30s قۇلۇپلىنىدۇ (PASS). |
| TC-UNI-03 | Unit | ئۇيغۇرچە SRT ئىزاھات ۋە ۋاقىت پەرقى | `SubtitleParser.kt` | ئۇيغۇرچە `.srt` +500ms offset بىلەن سىناش | ۋاقىت توغرا سۈرۈلىدۇ، `‫` RTL بەلگىسى قوشۇلىدۇ (PASS). |
| TC-UNI-04 | Unit | يەرلىك خاتىرە سۈزۈش (Redaction) | `LocalLogger.kt` | ھۆججەت يولى ۋە PIN بار تېكىست يېزىش | `[REDACTED_PATH]` ۋە `pin=[REDACTED]` قا ئايلىنىدۇ (PASS). |
| TC-INT-01 | Integration | JSON زاپاسلاش/ئەسلىگە كەلتۈرۈش | `ExportImportManager.kt` | Export -> Deserialize -> مەخپىي PIN يوقلۇقىنى تەكشۈرۈش | سانلىق مەلۇمات تولۇق ساقلىنىدۇ، PIN چىقىرىلمايدۇ (PASS). |
| TC-E2E-01 | E2E | تولۇق ئىشلەتكۈچى جەريانى | Android ئۈسكۈنە / Emulator | قوزغىلىش -> قويۇش -> مەخپىي قىسقۇچ -> زاپاسلاش | ئۆچۈپ قالماي بارلىق باسقۇچلار ئوڭۇشلۇق ئۆتىدۇ (Device Ready). |
