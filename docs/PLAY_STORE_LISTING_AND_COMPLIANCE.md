# LocalTally — Google Play Store Listing & Policy Compliance Kit

## 1. Store Listing Copy

- **App Name:** LocalTally — Offline Spend & Alert Tracker
- **Short Description (78 chars):**
  `100% offline notification spend tracker, promo mute & local encrypted backups.`
- **Category:** Finance (or Tools)
- **Full Description:**
  LocalTally is a minimal, 100% offline personal spend tracker and notification organizer built for people who want automatic expense tracking without cloud accounts, ads, loan upsells, or subscriptions.

  **Key Features**
  - **Automatic Spend Logging:** Reads incoming payment and banking app notifications locally on-device to track daily and monthly spend pace—no manual typing required.
  - **Any Currency:** Choose from 40 currencies. Amounts in $, €, £, ¥, ₹ and more are recognised automatically.
  - **Zero Double-Counting:** Automatically merges duplicate bank and payment-app alerts into a single `2×` verified entry and excludes self-transfers and credit card bill payments.
  - **100% Verifiably Offline:** LocalTally has NO internet permission and NO SMS permissions. Your financial history never leaves your phone.
  - **Searchable Alert History & Promo Mute:** Instant full-text search across past non-sensitive notifications plus one-tap mute rules to auto-dismiss promotional spam.
  - **Password-Encrypted Local Backups:** Export and restore portable `.localtally` backups encrypted on-device with AES-256-GCM, or export clean CSVs anytime.
  - **Clean Manual Mode:** Prefer not to grant notification access? Full manual expense tracking works out of the box.

  *Note on Android 15+ OTP Protection:* On Android 15 and newer, the operating system restricts third-party notification listeners from reading OTP notifications for your security. Payment and transaction notifications continue to work normally for spend tracking.

## 2. Google Play Data Safety Form Answers

Reference: [Google Play Data Safety Guide](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) (data processed strictly on-device and never transmitted off-device is out of scope for "data collection").

| Play Console Question | Exact Answer | Rationale |
| :--- | :--- | :--- |
| Does your app collect or share any of the required user data types? | **No** | `AndroidManifest.xml` omits `INTERNET`; zero analytics/crash SDKs; all Room DB & AES-256-GCM backup operations stay strictly on-device. |
| Privacy Policy URL | `https://<your-github-username>.github.io/LocalTally/privacy-policy.html` | Host `docs/privacy-policy.html` via GitHub Pages or Cloudflare Pages (public, active, non-geofenced HTML — never a PDF). |

## 3. Permissions & Policy Audit Checklist (Pre-Submission)

- [x] **No `READ_SMS` / `RECEIVE_SMS`:** Completely absent from manifest and merged dependencies. Never market the app as an SMS reader workaround.
- [x] **No `INTERNET`:** Verifiable zero-exfiltration architecture.
- [x] **No `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`:** Uses only the Play-permitted `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` list link in Settings.
- [x] **In-App Prominent Disclosure:** `ProminentDisclosureDialog` displays before launching `ACTION_NOTIFICATION_LISTENER_SETTINGS`, explains what data is read, why, and that it runs in the background, and provides explicit `Agree & Open Settings` and `Not Now` buttons (with full manual fallback).
- [x] **Target API 36 (Android 16):** Meets Google Play's August 31, 2026 API 36 mandate with `enableEdgeToEdge()` and predictive back enabled.
- [x] **Reviewer Instructions (App Access):** Note in Play Console *App Access* that no login is required, manual expense entry works immediately without permissions, and Notification Access can be tested by tapping **Enable Auto-Capture -> Agree & Open Settings**.
