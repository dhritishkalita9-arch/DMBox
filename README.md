<p align="center">
  <img src="assets/icon.png" width="96" alt="DMBox app icon" />
</p>

<h1 align="center">DMBox</h1>

<p align="center">
  <strong>Real DMs only. Zero reel spam.</strong>
</p>

<p align="center">
  DMBox is a 100% offline Android notification firewall for Instagram that alerts you only for real direct messages—texts, photos, videos, voice notes, mentions, calls, and VIPs—while silently quarantining reels and dropping social noise.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.0.0-6644F8?style=flat-square" alt="Version 1.0.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B-B9F638?style=flat-square&labelColor=0E1117" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7A5CFF?style=flat-square" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-FF4A73?style=flat-square" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/privacy-100%25%20offline-0E1117?style=flat-square" alt="100% Offline" />
  <img src="https://img.shields.io/badge/license-MIT-FFC130?style=flat-square&labelColor=0E1117" alt="MIT License" />
</p>

## Screenshots

Real captures from a **moto g54 5G** (Android 15, 120 Hz) using DMBox's built-in local simulator data:

<p align="center">
  <img src="assets/screenshots/dashboard.png" width="205" alt="DMBox Home dashboard with Quiet Mode switch, health pills, and noise bar" />
  <img src="assets/screenshots/rules.png" width="205" alt="DMBox Rules screen with presets, VIPs, Keep Loud toggles, and Mute rules" />
  <img src="assets/screenshots/quarantine.png" width="205" alt="DMBox Inbox showing a silently quarantined reel grouped by sender" />
  <img src="assets/screenshots/onboarding.png" width="205" alt="DMBox Setup Wizard step 3 showing Instagram Silent channel guidance" />
</p>

*(Note: `dashboard.png` was captured just before removing the optional updater's `INTERNET` permission; current `v1.0.0` builds display `100% offline • no internet`.)*

## How It Works

DMBox intercepts notifications from `com.instagram.android` locally via Android's `NotificationListenerService`, evaluates each message line inside `MessagingStyle` bursts in strict priority order, cancels the noisy Instagram notification, and relays real DMs on its own high-priority channel (`dmonly_priority_dms`) with sender avatars, thread deep-links, and inline Quick Reply intact.

| Tier | Examples | Action |
| --- | --- | --- |
| **VIP Bypass** | Any sender (or group title) matching your starred VIP list | **Always Allow** — alerts even if they send reels |
| **Allow (Alert)** | Direct text messages (default fallback), photos/videos/attachments, voice notes, mentions/tags, incoming/missed calls, urgent keywords or regex (`urgent`, `call`, `exam`, `help`) | **Cancel IG alert & re-post** on `IMPORTANCE_HIGH` channel with sound, heads-up banner, avatar, and Quick Reply |
| **Quarantine (Inbox)** | Shared reels, forwarded posts/links/stories, message reactions (`liked a message`, `reacted`, `laughed at`), custom mute keywords or regex | **Cancel silently & save** to local SQLite Inbox (auto-pruned after 7 days) |
| **Drop (Ignore)** | Post likes, new followers, suggested accounts, `is live now`, `posted for the first time`, broadcast channel alerts | **Cancel & discard** immediately |

> Toggling off an Allow category (e.g., Photos & Videos or Calls) routes those items to **Quarantine** rather than falling through to the default Allow rule.

### Privacy & Permissions

DMBox declares **zero `INTERNET`, zero `ACCESS_NETWORK_STATE`, and zero `REQUEST_INSTALL_PACKAGES` permissions** — verified directly in `AndroidManifest.xml` and `aapt2 dump permissions` on the release APK. It literally cannot send your notifications, OTPs, or messages anywhere.

| Permission | Why it is declared |
| --- | --- |
| `POST_NOTIFICATIONS` | Re-posts filtered real DMs on Android 13+ |
| `VIBRATE` | Short `9–22 ms` direct-motor haptic fallback (`USAGE_HARDWARE_FEEDBACK`) when Android's global Touch Feedback setting is OFF; controlled by the in-app **Haptics** toggle |

Checking for new releases in **Rules → Updates** simply opens `https://github.com/dhritishkalita9-arch/DMBox/releases/latest` in your browser.

## Features

- **Line-by-line `MessagingStyle` burst parsing** — If a friend sends a reel and immediately texts *"bro check this"*, the reel is quarantined while the text still alerts.
- **Duplicate suppression** — In-memory 256-entry LRU cache keyed by a 128-bit dual FNV-1a hash over `(sender, message, 10s bucket)` prevents double buzzes without SHA-256 allocations.
- **Quick Reply & avatar preservation** — Copies `Notification.Action` entries with `RemoteInput`, `contentIntent`, and bounded sender avatars directly from the original notification extras (no image-loading SDK).
- **One-tap rule presets** — Switch between **Balanced**, **Focus**, and **Reels only**, plus editable VIP contacts and keyword/regex lists (malformed regexes safely fall back to literal matching).
- **Quarantine Inbox** — Grouped by sender, filter pills (**All / Reels / Posts / Reacts**), 1:1 GPU-layer swipe-to-dismiss with momentum projection and a 4-second **Undo** bar, plus auto-prune after 7 days.
- **Live Instagram loudness detection** — Reads `NotificationListenerService.RankingMap` channel importance so the Home screen flags **`IG loud!`** if Instagram's DM channel is still ringing.
- **Built-in local simulator** — **Reel**, **DM**, and **Burst** buttons let you test the live filter pipeline without a second phone.
- **Tactile Neo-Brutalist UI & Space Mono** — Ceramic White & OLED Dark themes, bundled offline **Space Mono** font (SIL OFL 1.1), spring switches, rolling tabular counters, reduced-motion support, and transparent `0 ms` launch theme (no splash icon delay).
- **Low battery & tiny footprint** — Event-driven listener (zero polling, fast-rejects non-Instagram apps before touching extras), batched single-transaction SQLite burst writes, hourly prune throttling, zero infinite UI animations, and R8 Full Mode shrinking (**`1.39 MB`** signed release APK; measured `372 ms` steady-state cold start on moto g54 5G).

## Download / Install

Grab the signed, **zero-internet** R8-shrunk APK directly from [Releases](https://github.com/dhritishkalita9-arch/DMBox/releases/tag/v1.0.0):

- **[DMBox-v1.0.0-release.apk](https://github.com/dhritishkalita9-arch/DMBox/releases/download/v1.0.0/DMBox-v1.0.0-release.apk)** (`1.39 MB` / `1,455,116` bytes, Android 8.0+ / API 26–35, package `com.dmonly.app`)
- **APK SHA-256:** `8d26b63bc356b62d7220fe6b864629288f7e092966049117e403e6c075cb129f`
- **Signing Cert SHA-256:** `4369f67499086064129c7372606296e8c4b0f2907cd29e7c6055426f74e7e40f`

### Google Play Protect Warning & Install Help

Because DMBox uses Android's `NotificationListenerService` (which Google Play Protect classifies as sensitive data access) and is distributed outside the Play Store, **browser / Downloads sideloads** may show *"App blocked to protect your device"* — especially in regions with **Enhanced Fraud Protection** (such as India). DMBox declares **zero `INTERNET` permission** and cannot send data off your phone.

- **Option 1 — Install via USB / ADB (cleanest, no warning):**
  ```bash
  adb install DMBox-v1.0.0-release.apk
  ```
- **Option 2 — Direct install on phone:**
  - Outside Enhanced Fraud Protection regions, tap **More details → Install anyway**.
  - In India / pilot regions where no "Install anyway" button is shown, verify the APK's SHA-256 matches above, temporarily pause **Play Store → Profile → Play Protect → Settings → Scan apps with Play Protect**, install the APK, and **turn Play Protect right back ON**.

## First-Time Setup (Fixing the "Phantom Buzz")

Instagram plays its sound a split second before DMBox can cancel its notification. DMBox includes a guided one-step-at-a-time setup wizard covering:

1. **Notification Access** — Switch **DMbox Firewall** ON so Android delivers Instagram alerts to DMBox.
2. **Battery Usage** — Set DMBox to **Unrestricted** so Android does not kill the listener in the background.
3. **Mute Instagram Direct** — Open **Instagram → Notifications → Direct / Messages** and set it to **Silent**. **Keep the toggle ON** (turning it off prevents Instagram from posting messages for DMBox to filter).
4. **Allow DMBox Alerts** *(Android 13+)* — Grant notification permission so relayed real DMs appear with sound and Quick Reply.

## Build From Source

**Requirements:** JDK 17 or 21 (JDK 21 recommended), Android SDK 35 (`platforms;android-35` and `build-tools;35.0.0`), and Android Studio Ladybug+ (or CLI Gradle wrapper).

```bash
git clone https://github.com/dhritishkalita9-arch/DMBox.git
cd DMBox

# Run JVM unit tests (28 tests)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build R8-shrunk local release APK (debug-signed for quick USB testing)
./gradlew assembleLocalRelease

# Build unsigned production R8 release APK
./gradlew assembleRelease
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

## Tech Stack & Architecture

- **Language & UI:** Kotlin `2.0.21`, Jetpack Compose (`compose-bom:2024.12.01` — `runtime`, `ui`, `foundation`, `animation`; no Material3 or `material-icons-extended`), bundled **Space Mono** TTFs, custom Compose `ImageVector`s.
- **Android APIs:** `NotificationListenerService`, `NotificationCompat.MessagingStyle`, `RemoteInput`, `SQLiteOpenHelper` + Kotlin `StateFlow`, `SharedPreferences`, `VibratorManager` / `HapticFeedbackConstants`.
- **DI & Optimization:** Manual `AppContainer` constructor DI (lazy singletons), R8 Full Mode (`isMinifyEnabled`, `isShrinkResources`, `isCrunchPngs`, `proguard-android-optimize.txt`, `Log` stripping, `resourceConfigurations += "en"`).
- **Packages (`app/src/main/java/com/dmonly/app/`):**
  - `data/` — Models, `DmOnlyDatabaseHelper`, `QuarantineRepository`, `RulesPreferences`
  - `engine/` — `FilterEngine`, `MessageExtractor`, `NotificationDeduplicator`, `DebugNotificationSimulator`, `AppUpdater` (browser link helper)
  - `service/` — `IgNotificationListener`, `AlertDispatcher`, `SystemHealthChecker`
  - `ui/` — `theme/`, `components/` (`NeoBrutalistComponents`, `BottomDock`, `SwipeableDigestCard`, `HapticController`, `UpdateCard`), `screens/` (`DashboardScreen`, `RulesScreen`, `DigestScreen`, `OnboardingScreen`)

## Roadmap & Known Limitations

- Notification rules currently match **English** Instagram notification phrasing.
- The internal Android `applicationId` remains `com.dmonly.app` (`.debug` suffix on debug/localRelease builds) for seamless upgrade compatibility.
- Multi-language rule packs, a Quick Reply notification-shade screenshot, and Google Play / F-Droid / Play Protect appeal verification are planned.

## Contributing

Issues and pull requests are welcome. Please keep changes lightweight, preserve zero `INTERNET` permission, run `./gradlew testDebugUnitTest assembleDebug` before submitting, and avoid adding heavy dependencies or analytics/tracking SDKs.

## Credits & License

- **Typography:** [Space Mono](https://fonts.google.com/specimen/Space+Mono) (SIL Open Font License 1.1), bundled locally.
- **License:** [MIT License](LICENSE).

## Disclaimer

> *DMBox is an independent, local-only utility and is not affiliated with, endorsed by, or connected to Instagram or Meta Platforms, Inc.*
