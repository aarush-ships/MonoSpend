<p align="center"><img src="docs/logo.svg" width="112" height="112" alt="MonoSpend logo"></p>

<h1 align="center">MonoSpend</h1>

<p align="center"><strong>Track spending from your payment notifications, fully offline. Plus a RAM-only OTP vault and searchable notification history.</strong></p>

<p align="center">
  <a href="https://github.com/aarush-ships/MonoSpend/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/aarush-ships/MonoSpend?color=1D4ED8&style=flat-square&label=release"></a>
  <a href="https://github.com/aarush-ships/MonoSpend/actions/workflows/android-build.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/aarush-ships/MonoSpend/android-build.yml?branch=main&color=1D4ED8&style=flat-square&label=build"></a>
  <img alt="Android" src="https://img.shields.io/badge/android-8.0%2B-1D4ED8?style=flat-square">
  <img alt="Kotlin" src="https://img.shields.io/badge/kotlin-Jetpack%20Compose-1D4ED8?style=flat-square">
  <a href="#what-it-does"><img alt="No internet permission" src="https://img.shields.io/badge/internet%20permission-none-1D4ED8?style=flat-square"></a>
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-1D4ED8?style=flat-square"></a>
  <a href="#what-it-does"><img alt="No SMS permission" src="https://img.shields.io/badge/SMS%20permission-none-1D4ED8?style=flat-square"></a>
</p>

<p align="center"><a href="https://github.com/aarush-ships/MonoSpend/releases/latest/download/MonoSpend.apk"><strong>⬇ Download the latest APK</strong></a> · <a href="https://github.com/aarush-ships/MonoSpend/releases">All releases</a></p>

<p align="center"><a href="#interface">Screenshots</a> · <a href="#what-it-does">Features</a> · <a href="#architecture">Architecture</a> · <a href="#building-and-testing">Build</a></p>

---

A 100% offline Android spend tracker, RAM-only OTP vault, and searchable notification archive built in Kotlin, Jetpack Compose, and Room.

MonoSpend has **no `INTERNET` permission** and **no `READ_SMS` permission**. Every notification is parsed locally on your phone, duplicate bank and UPI alerts merge automatically, and encrypted backups stay strictly on your device.

## Interface

| Pulse (Light) | Ledger (OLED Dark) | Vault (Light) | Alerts (OLED Dark) |
| :---: | :---: | :---: | :---: |
| ![Pulse screen in light mode](docs/screenshots/01-pulse-light.png) | ![Ledger screen in OLED dark mode](docs/screenshots/02-ledger-dark.png) | ![Vault screen in light mode](docs/screenshots/03-vault-light.png) | ![Alerts screen in OLED dark mode](docs/screenshots/04-alerts-dark.png) |

## What it does

- **Zero-manual-entry spend tracking:** Listens locally to payment and banking notifications (Google Pay, PhonePe, Paytm, CRED, BHIM, Amazon Pay, HDFC, ICICI, SBI, Axis, Kotak, IDFC FIRST, Federal, and international cards) to track daily burn pace and monthly spend.
- **Deterministic anti-hijack parser:** Uses a TRAI DLT header gate (`-S` and `-T` transactional vs `-P` promotional hard-reject), `ClauseSemanticScoper` to strip `Avl Bal`, `Limit`, and `Cashback` clauses before reading the debit amount, and integer minor units (`Long` paise) so floating-point drift never happens.
- **Triple-signal deduplication:** Merges duplicate UPI push notifications and bank alerts via 12-digit UTR or exact-paise ±10-minute matching (shown with a `2×` badge), and automatically links opposing debit/credit pairs as excluded self-transfers.
- **RAM-only OTP vault:** Holds incoming OTPs strictly in volatile memory with a live radial countdown, copies via `ClipDescription.EXTRA_IS_SENSITIVE = true`, and scrubs the clipboard on expiry. OTPs are never written to SQLite or backups.
- **FTS4 notification history and promo mute:** Indexes non-sensitive notifications in Room FTS4 for instant full-text search and auto-dismisses muted promotional alerts via `cancelNotification()`.
- **Encrypted local backups:** Exports and restores portable `.monospend` archives encrypted on-device with PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM via Android's Storage Access Framework, plus plain CSV export.

## Android 15+ OTP transparency

Starting in Android 15 (API 35), the operating system redacts OTP notifications for third-party `NotificationListenerService` apps (`RECEIVE_SENSITIVE_NOTIFICATIONS` is restricted to system and companion roles). MonoSpend detects OS redaction at runtime, surfaces an explicit status card in **Vault**, and relies on unredacted UPI and bank debit notifications so spend tracking continues working normally on Android 15 and 16.

For personal power-user devices only, OTP visibility can be granted over ADB:

```bash
adb shell cmd appops set --user 0 com.aarush.monospend RECEIVE_SENSITIVE_NOTIFICATIONS allow
```

## Architecture

```text
app/src/main/java/com/aarush/monospend/
├── parser/
│   ├── ParseModels.kt                  # Mutually exclusive kinds, payment modes, confidence bands
│   ├── TraiHeaderGate.kt               # TRAI DLT (-S/-T vs -P) & trusted payment package gate
│   ├── ClauseSemanticScoper.kt         # Strips Avl Bal / Limit / Cashback; integer paise math
│   ├── MerchantNormalizer.kt           # VPA cleanup, built-in & user-learned category rules
│   └── NotificationParserEngine.kt     # Ordered deterministic funnel (OS redaction -> OTP -> Txn)
├── data/
│   ├── Entities.kt & Daos.kt           # Room entities + AlertLogFts (SQLite FTS4)
│   ├── DeduplicationEngine.kt          # UTR + ±10m exact-paise merge + self-transfer detection
│   ├── EncryptedBackupCodec.kt         # PBKDF2-HMAC-SHA256 + AES-256-GCM local JSON backup
│   ├── SpendRepository.kt              # Offline store, RAM-only OtpVaultStore, CSV & backup I/O
│   └── SettingsStore.kt                # 3-way appearance, budget target, disclosure consent
├── listener/
│   ├── SpendNotificationListenerService.kt  # Non-blocking Dispatchers.IO listener & promo cancel
│   ├── OtpClipboardHelper.kt           # EXTRA_IS_SENSITIVE masked copy & expiry scrub
│   ├── ListenerWatchdogWorker.kt       # 15-min WorkManager rebind watchdog & log retention
│   └── BootReceiver.kt                 # Re-schedules watchdog after device reboot
├── widget/
│   └── SpendSummaryWidgetProvider.kt   # Home-screen burn widget (exempts from Restricted bucket)
└── ui/
    ├── theme/Theme.kt                  # Apple HIG 3-way monochrome palette & tnum typography
    ├── components/CommonComponents.kt  # Inset grouped cards, sparkline, OTP ring, 2× badge
    └── screens/                        # Pulse, Ledger, Vault, Alerts, Disclosure & Settings
```

## Privacy and Play Store compliance

- **Zero network surface:** `android.permission.INTERNET` is absent from `AndroidManifest.xml`, and `android:allowBackup="false"` blocks automatic cloud sync.
- **No SMS permissions:** `READ_SMS` and `RECEIVE_SMS` are never declared; full manual expense entry works without granting notification access.
- **Prominent Disclosure:** An in-app disclosure modal with explicit Agree and Not Now actions appears before opening Android Notification Access settings.
- **Compliance docs:** Hostable [`docs/privacy-policy.html`](docs/privacy-policy.html) and Play Console submission guide in [`docs/PLAY_STORE_LISTING_AND_COMPLIANCE.md`](docs/PLAY_STORE_LISTING_AND_COMPLIANCE.md).

## Building and testing

Requirements: Android Studio (JDK 17), Android SDK 36 (`minSdk 26`, `targetSdk 36`).

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

Pushing to `main` automatically runs unit tests (`NotificationParserEngineTest`, `EncryptedBackupCodecTest`), builds the APK, and publishes it as `MonoSpend.apk` under [**Releases**](https://github.com/aarush-ships/MonoSpend/releases/latest) via [`.github/workflows/android-build.yml`](.github/workflows/android-build.yml).

## License

Released under the [MIT License](LICENSE).

---

Built by **Aarush Gupta** (`com.aarush.monospend`).

<!-- more-from-aarush-ships -->

---

<p align="center">
  Built by <a href="https://github.com/aarush-ships"><strong>Aarush Gupta</strong></a> · <a href="https://github.com/aarush-ships?tab=repositories">See all projects</a>
</p>

<p align="center"><sub><strong>Developer tools:</strong> <a href="https://github.com/aarush-ships/mcpfort">MCP Fort</a> · <a href="https://github.com/aarush-ships/branchaudit">BranchAudit</a> · <a href="https://github.com/aarush-ships/jlc-lint">jlc-lint</a><br><strong>Android apps:</strong> <a href="https://github.com/aarush-ships/monoalarm">MonoAlarm</a> · <a href="https://github.com/aarush-ships/monofocus">MonoFocus</a> · <a href="https://github.com/aarush-ships/shrinkjet">ShrinkJet</a> · <a href="https://github.com/aarush-ships/SplitSheet">SplitSheet</a><br><strong>Self-hosted:</strong> <a href="https://github.com/aarush-ships/partigo">PartiGo</a></sub></p>
