# تېست ئىستراتېگىيەسى ۋە پىلانى (Test Plan) — HYR Player v1.0.0

UyghurAI قۇرۇلۇش نىزامنامىسىنىڭ 6-بۆلەك 1-باسقۇچى بويىچە 11 خىل تېست تۈرى تولۇق ئانالىز قىلىندى:

| # | تېست تۈرى | ھالىتى | سەۋەبى ۋە ئىجرا ئۇسۇلى |
|---|---|---|---|
| 1 | يۇنىت تېست (Unit Testing) | **زۆرۈر (Required)** | PIN خاشلاش، Path Traversal مۇداپىئەسى، SRT/VTT ئىزاھات ئانالىزى، JSON زاپاسلاش، خاتىرە سۈزۈشنى JUnit + Python بىلەن دەلىللەش. |
| 2 | ئىنتېگراتسىيە تېستى (Integration Testing) | **زۆرۈر (Required)** | Export/Import + Vault بىخەتەرلىك چىگراسى ۋە Room/DataStore ماسلىشىشىنى تەكشۈرۈش. |
| 3 | ئىشلىتىشچانلىق تېستى (Usability & Keyboard) | **زۆرۈر (Required)** | ئىشارەت باشقۇرۇش، كۇنۇپكا تاختىسى (`Space`, `Left/Right`, `M`, `Esc`) ۋە رەڭ سېلىشتۇرمىسى (WCAG AA) نى تەكشۈرۈش. |
| 4 | بىخەتەرلىك تېستى (Security & SBOM Audit) | **زۆرۈر (Required)** | قىزىل سىزىق تەكشۈرۈشى: `INTERNET` ئىجازىتى نۆل، خىتاي SDK/API/AI نۆل، يوشۇرۇن تور چاقىرىقى نۆل، SBOM دەلىللەش (`tests/security/static_security_audit.py`). |
| 5 | ئۈنۈمدارلىق تېستى (Performance Testing) | **زۆرۈر (Required)** | 4K قاتتىق دېتال دېكودلاش، 256KB پارچىلىق AES مەخپىيلەشتۈرۈش بۇففېرى، RAM/CPU ۋە قوزغىلىش ۋاقتىنى Android Profiler دا تەكشۈرۈش. |
| 6 | قوبۇل قىلىش تېستى (UAT) | **زۆرۈر (Required)** | PRD دىكى FR-01 دىن FR-12 گىچە بارلىق ئىقتىدارلارنىڭ ۋە HYR Player ماركا نامىنىڭ تولۇقلۇقىنى تەكشۈرۈش. |
| 7 | سىستېما تېستى (System Testing) | **زۆرۈر (Required)** | Android 8–15 ئارىلىقىدا `MediaStore`، `MediaSessionService` ۋە PiP نىڭ پۈتۈن سىستېما بىلەن ئىشلىشى. |
| 8 | چېكىنىش تېستى (Regression Testing) | **زۆرۈر (Required)** | GitHub Actions CI دا ھەر بىر يېڭىلاشتا بىخەتەرلىك + يەرلىكلەشتۈرۈش + JUnit تېستلىرىنىڭ ئاپتوماتىك ئىجرا بولۇشى. |
| 9 | باشتىن-ئاخىر تېست (E2E Testing) | **زۆرۈر (Required)** | قوزغىلىش -> تىل ئالماشتۇرۇش -> ۋىدېئو قويۇش -> مەخپىي قىسقۇچ -> JSON زاپاسلاش تولۇق جەريانى (`HyrPlayerE2ETest.kt`). |
| 10 | ئىشەنچلىكلىك تېستى (Reliability Testing) | **زۆرۈر (Required)** | %100 تورسىز (ئايروپىلان ھالىتى)، بۇزۇق ھۆججەتتە ئۆچۈپ قالماسلىق ۋە Export/Import پۈتۈنلۈكىنى تەكشۈرۈش. |
| 11 | يەرلىكلەشتۈرۈش تېستى (Localization Testing) | **زۆرۈر (Required)** | ئۇيغۇرچە (ئاساسىي RTL)، ئەرەبچە (RTL) ۋە ئىنگلىزچە (LTR) نىڭ بارلىق XML ئاچقۇچلىرىنىڭ %100 تەڭداشلىقى (`tests/localization/verify_localization.py`). |
