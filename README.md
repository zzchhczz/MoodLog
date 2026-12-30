<div align="center">

**English** · [Русский](README.ru.md)

</div>

<div align="center">
  <img src="assets/hero-en.svg" width="100%" alt="MoodLog — a mood diary for Android in Liquid Glass style">
</div>

<p align="center">
  <a href="https://github.com/baouleerqewrtyew123-cloud/MoodLog/releases/latest"><img src="https://img.shields.io/badge/DOWNLOAD-APK%201.0.0-171013?style=for-the-badge&logo=android&logoColor=ff4d6d" alt="Download APK 1.0.0"></a>
  <a href="https://github.com/baouleerqewrtyew123-cloud/MoodLog/actions/workflows/build.yml"><img src="https://github.com/baouleerqewrtyew123-cloud/MoodLog/actions/workflows/build.yml/badge.svg" alt="Build APK"></a>
  <br>
  <img src="https://img.shields.io/badge/KOTLIN-2.0.21-171013?style=for-the-badge&logo=kotlin&logoColor=f5e6e9" alt="Kotlin 2.0.21">
  <img src="https://img.shields.io/badge/COMPOSE-171013?style=for-the-badge&logo=jetpackcompose&logoColor=f5e6e9" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/ANDROID-8.0%2B-171013?style=for-the-badge&logo=android&logoColor=f5e6e9" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/VERSION-1.0.0-171013?style=for-the-badge&logo=git&logoColor=f5e6e9" alt="Version 1.0.0">
  <img src="https://img.shields.io/badge/LICENSE-GPL--3.0--or--later-171013?style=for-the-badge&logo=opensourceinitiative&logoColor=f5e6e9" alt="License GPL-3.0-or-later">
</p>

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

**MoodLog** is a personal mood diary for Android: log your mood in a couple of taps, add notes, photos, voice notes and activities, and the app shows you a calendar, statistics, goals, reports and achievements.

- Two UI languages: English and Russian
- No accounts, no ads, no Premium and no payments — **every feature is free**
- Data stays on the device; sync goes through *your own* FTP/FTPS/SFTP server
- Glossy design with the Liquid Glass theme by default, dark theme, custom themes, fonts and backgrounds
- Fully offline by default: the internet is only needed for sync

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 📥 Download and install

### Ready APK
Download `MoodLog-1.0.0.apk` from the [**Releases**](https://github.com/baouleerqewrtyew123-cloud/MoodLog/releases/latest) page, allow installation from unknown sources and install it.

> This is a regular user build. Gradle traditionally calls such a build `debug` and signs it with the debug key — hence the original file name `app-debug.apk`; it does not affect how the app works.

### Build from source
You need **JDK 17** and the **Android SDK (platform 35)**; the Gradle wrapper is already in the project.

```bash
# Linux / macOS
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk

# Windows
gradlew.bat assembleDebug
```

Or just run the ready-made script — it finds JDK/SDK itself, creates `local.properties` if needed, builds the APK and copies it into `dist/`:

```bash
./build.sh          # debug APK in dist/
./build.sh release  # release APK in dist/
./build.sh test     # unit tests first, then the APK
```
```bat
build.bat           :: Windows: debug APK in dist\
build.bat release   :: Windows: release APK in dist\
build.bat test      :: Windows: tests first, then the APK
```

In Android Studio: **File → Open** → the project folder → wait for Gradle Sync → **Build → Build APK(s)** (debug) or **Generate Signed Bundle/APK** (release).

### Signing a release
```bash
keytool -genkeypair -v -keystore moodlog-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias moodlog
cp keystore.properties.example keystore.properties   # fill in the passwords
```

`keystore.properties` and `*.jks` are already in `.gitignore`. Without this file a release build is signed with the debug key (for testing). **Keep the `.jks` and the passwords** — without them you won't be able to ship updates.

Unit tests: `./gradlew testDebugUnitTest`.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ✨ Features

### Logging a day
- **Mood** — a configurable palette of 3 to 7 levels: name, colour, emoji, order; 5 ready colour palettes and 3 face styles (FILLED / OUTLINE / BIG_EYES), plus an emoji style toggle.
- **One entry per day**: mood, time, note, photos, a voice note, activities by category (emotions, sleep, health, hobbies, food) — 13 starter activities, custom activities with icons and favourites.
- **Note templates** — 9 starter ones plus your own, a full-screen note editor.
- **Trackers and parts of the day**: sleep, water, steps, weight, energy, anxiety, breathing; morning / day / evening; **gratitude**; quick notes (long-press "+").
- **Reminders** on AlarmManager: multiple reminders, days of the week, "smart" reminders, quiet hours, sound/silence, exact alarms on Android 12+.

### Calendar, entries and statistics
- **Calendar** — a Mon–Sun grid, dimmed neighbouring months, "today" with a frame, month picker, a **Mood Meter** (a speedometer with mood arcs), filters by emoji / day mood / average / photos / level / activity / tracker, a **"Pick an item"** screen with search and sorting.
- **Entries** — a feed by day, search, filters (period, moods, activities, photos, voice), quick mood logging, soft delete with confirmation, filling with test data to get acquainted fast.
- **Statistics** — a year in pixels, a mood line chart, monthly bars, a distribution donut (all on Canvas with animation), rule-based "smart insights" without AI, plus separate analytics: weekly report, heatmap, month comparison, correlations.

### Goals, reports and motivation
- **Goals** with pictures and daily checkmarks, **important days** with notifications (WorkManager once a day), a **gallery** of all photos, **achievements** with confetti, **breathing exercises**, **reports** (an image to share).
- **Widgets** (Glance): quick mood logging and a mini calendar.

### Sync — your own server, end-to-end encryption
- Protocols: **FTP**, **FTPS** (explicit, with certificate verification), **SFTP** (SSHJ, TOFU server key pinning). The server is just a folder you point to; nothing is hardcoded.
- **Encryption is on by default**: key = PBKDF2-HMAC-SHA256 (210,000 iterations) → AES-256-GCM, file format `MLE1 | iv | ciphertext+tag`. Passwords and the passphrase live only in `EncryptedSharedPreferences`.
- **Deterministic merge** by `uuid` + the `updatedAt` rule ("newer wins"), soft deletes; the "one entry per day" conflict is resolved by automatic merging (the second phone's text is appended to the note, photos are merged).
- Auto-sync via WorkManager: after saving/deleting an entry (15 s debounce), on launch, periodically every 6/12/24 h, with a "Wi-Fi only" option. Manual "Sync now" and "Test connection", a progress indicator in the header.
- Server layout: `manifest.json`, `data/{moods,activities,entries,links,reminders,templates,goals,important_days,metrics,quick_notes}.json`, `media/<sha256>.<ext>`, `sync.lock`.

### Appearance and personalization
- **Themes**: 10 Liquid Glass themes + "Classic" with 8 dark and 6 light variants + custom themes (create/delete). The `classic` theme supports DARK / LIGHT / SYSTEM / AMOLED modes and Material You.
- **Fonts**: 6 built-in (Nunito, Montserrat, Lora, Roboto Mono, Comfortaa, Caveat — all with Cyrillic, OFL) + loading your own TTF/OTF.
- **Bottom dock**: style (transparent / glass / solid), opacity, "capsule", height, labels, "pill" colour, look of the "+" button — with live preview.
- **App background** — your own photo with dimming and blur (Android 12+).
- **Security**: PIN code (SHA-256 + salt), biometrics, lock on minimise, hiding previews in recents, blocking screenshots.

### Data
- **Backup** — ZIP (`data.json` + `photos/` + `audio/`), restore by merge ("newer wins").
- **Export** — CSV (with BOM) and PDF (`PdfDocument`).
- **Language** — switchable right in the app (AppCompat per-app locales; on Android 13+ — the system per-app language setting).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🔒 Privacy

- No accounts, no developer servers, no analytics and no ads. The app sends no data anywhere until you set up sync to **your own** server.
- Synced files are encrypted on the device (AES-256-GCM); FTP/FTPS/SFTP passwords and the passphrase live in `EncryptedSharedPreferences` (`moodlog_sync_secure`).
- A backup includes tables and media; settings (theme, PIN, fonts, background) are not part of it or of sync.
- Permissions: `INTERNET`, `ACCESS_NETWORK_STATE` (sync), `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM` (reminders), `RECORD_AUDIO` (voice notes), `USE_BIOMETRIC`, `VIBRATE`.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ⚙️ Tech stack

Kotlin 2.0.21 · Jetpack Compose (BOM 2024.10.01, Material 3) · Navigation Compose 2.8.5 · Hilt 2.52 · Room 2.6.1 (KSP) · DataStore 1.1.1 · WorkManager 2.9.1 · Glance AppWidget 1.1.1 · Coil 2.7.0 · Biometric 1.1.0 · Security Crypto · Commons Net 3.11.1 (FTP/FTPS) · SSHJ 0.39.0 + BouncyCastle (SFTP) · AppCompat 1.7.0 · AGP 8.7.3 · Gradle 8.9 · JDK 17.

`minSdk 26`, `compileSdk/targetSdk 35`, `versionName 1.0.0` (`versionCode 2`).

### Project structure

```
app/src/main/java/com/moodlog/app/
├── MainActivity.kt, MoodLogApp.kt      entry, theme, edge-to-edge, PIN lock
├── di/AppModule.kt                     Hilt: Room database and DAOs
├── data/
│   ├── db/                             Room v3: Entities, DAOs, Converters, migrations 1→2→3
│   ├── prefs/SettingsRepository.kt     DataStore: all settings, PIN, onboarding
│   ├── repo/                           Mood/Activity/Entry, Diary, Manage (moods, activities,
│   │                                   templates, reminders), Extras (goals, metrics, notes)
│   ├── backup/                         BackupManager (zip), ExportManager (CSV/PDF)
│   ├── DeviceIdProvider.kt, MediaStorage.kt, FontStorage.kt, BackgroundStorage.kt
├── domain/                             models, palettes, activity sets, DiaryModels + StatsCalc, Extras
├── notifications/                      AlarmManager reminders, ImportantDayWorker, notification channel
├── security/LockState.kt               PIN/biometric lock
├── sync/                               SyncModels/Json/Merge/Crypto/Store/Engine/Scheduler, RemoteFs
│                                       (FTP/FTPS/SFTP), EncryptedSharedPreferences config
├── ui/
│   ├── onboarding/                     4 onboarding pages
│   ├── mood/, activities/              mood picker, activities, photo/audio, templates
│   ├── entries/, calendar/, stats/     entry feed, calendar + speedometer, statistics
│   ├── extras/                         goals, reports, important days, gallery, achievements,
│   │                                   breathing, analytics, quick notes, trackers
│   ├── more/, manage/, settings/       "More", mood/activity/template editors,
│   │                                   reminders, themes, fonts, dock, background, PIN, data, sync
│   ├── lock/                           PIN screen and keypad
│   ├── components/, theme/             Glossy* components, Liquid Glass, charts, themes, fonts
│   └── navigation/                     Routes + NavHost
├── util/                               AppLocale, Formatters
└── widget/Widgets.kt                   Glance widgets
app/src/test/java/.../sync/             SyncCryptoTest, SyncJsonTest, SyncMergeTest (26 tests)
```

### Database (Room v3, `moodlog.db`)

Every table has `id`, `uuid` (UNIQUE), `updatedAt` (UTC millis), `deleted` (soft delete), `deviceId` — this is what makes sync possible.

| Table | Purpose |
|---|---|
| `mood_levels` | moods: `level` (scale 1..5), name, colour, `position`, `emoji` |
| `entries` | one entry per day (`epochDay` UNIQUE): time, mood, note, photos, audio |
| `activities`, `entry_activities` | activities and links to entries (CASCADE) |
| `reminders` | reminders: time, `daysMask`, on/off |
| `note_templates` | note templates |
| `goals`, `important_days`, `day_metrics`, `quick_notes` | goals, important days, trackers/parts of day/gratitude, quick notes |

Migrations are explicit only (`MIGRATION_1_2`, `MIGRATION_2_3`), no `fallbackToDestructiveMigration`; schemas are exported to `app/schemas` (they appear on the first build — worth committing).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🌑 Known limitations

- The APK attached to Releases is built from this code and is ready to install on a regular phone. Publishing to stores requires your own release signature (see "Signing a release").
- **Widgets** update on their own actions and when added — not when an entry is edited inside the app.
- **Sync**: there is no version picker on a day conflict (automatic merge into the note); photos/audio of deleted entries and old media on the server are never cleaned up; FTPS with a self-signed certificate is not supported; SFTP is password-only (no keys); changing the passphrase on an already encrypted server is not implemented (you have to clear the folder and sync again); DataStore settings (theme, PIN, fonts, background) are not synced. SSHJ has not been tested on real devices.
- **Other**: background blur only on Android 12+; no reordering of dock tabs or editing a custom theme (only delete/create); the "Terms of use" / "Privacy policy" in onboarding are placeholder dialogs; important-day notifications fire once a day around 09:00; `isMinifyEnabled = false`; sync tests are not extended to the part 7 tables.
- A forgotten PIN can only be reset by clearing the app data.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ⚖️ License

Released under **GPL-3.0-or-later** — see [`LICENSE`](LICENSE).

Bundled fonts (Nunito, Montserrat, Lora, Roboto Mono, Comfortaa, Caveat) are under the **SIL Open Font License 1.1** — see [`FONTS-LICENSE-OFL.txt`](FONTS-LICENSE-OFL.txt).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>
<p align="center">
  <sub>🖤 <b>MoodLog</b> · GPL-3.0-or-later · made with ♥ and Liquid Glass</sub>
</p>
