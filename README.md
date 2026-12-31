<div align="center">

**English** · [Русский](README.ru.md)

</div>

<div align="center">
  <img src="assets/hero-en.svg" width="100%" alt="MoodLog — a private mood diary with Minimalism, Liquid Glass and Frosted Glass styles">
</div>

<p align="center">
  <a href="https://github.com/zzchhczz/MoodLog/releases/latest"><img src="https://img.shields.io/badge/DOWNLOAD-APK%202.0.0-171013?style=for-the-badge&logo=android&logoColor=ff4d6d" alt="Download APK 2.0.0"></a>
  <a href="https://github.com/zzchhczz/MoodLog/actions/workflows/build.yml"><img src="https://github.com/zzchhczz/MoodLog/actions/workflows/build.yml/badge.svg" alt="Build APK"></a>
  <br>
  <img src="https://img.shields.io/badge/KOTLIN-2.0.21-171013?style=for-the-badge&logo=kotlin&logoColor=f5e6e9" alt="Kotlin 2.0.21">
  <img src="https://img.shields.io/badge/COMPOSE-171013?style=for-the-badge&logo=jetpackcompose&logoColor=f5e6e9" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/ANDROID-8.0%2B-171013?style=for-the-badge&logo=android&logoColor=f5e6e9" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/VERSION-2.0.0-171013?style=for-the-badge&logo=git&logoColor=f5e6e9" alt="Version 2.0.0">
  <img src="https://img.shields.io/badge/LICENSE-GPL--3.0--or--later-171013?style=for-the-badge&logo=opensourceinitiative&logoColor=f5e6e9" alt="License GPL-3.0-or-later">
</p>

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

**MoodLog** is a private mood diary for Android built with **Kotlin + Jetpack Compose**. Version **2.0.0** is a full visual redesign in the GlassAlarm language: a welcome screen lets you pick **Minimalism**, **Liquid Glass** or **Frosted Glass**, and the five mood-rating faces are reproduced **1:1** from the reference screenshot (teal laughing face with tongue, lime smile, blue neutral, orange worried frown, red scrunched >< face).

- Three appearance styles, 10 accent palettes, adjustable glass depth, light/dark/AMOLED colour modes and Material You for Minimalism
- Maximum customization: mood colours, face style, 7 built-in fonts + custom TTF/OTF import, background photo with dim/blur, floating dock, text scale
- Diary with notes, photos, voice notes, 13 starter activities, templates, sleep/water/steps/weight/energy/anxiety trackers, gratitude and quick notes
- Calendar, year-in-pixels, mood charts, analytics, goals, important days, achievements, breathing exercises and reports
- Two home-screen widgets: quick mood logging and a mini calendar
- No accounts, no ads, no analytics, no cloud; optional end-to-end encrypted sync through **your own** FTP/FTPS/SFTP server
- Russian and English, switchable on the welcome screen
- **Built and released only by GitHub Actions** — no local Gradle build is required

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 📥 Download

Ready APK: [**Releases → `MoodLog-2.0.0.apk`**](https://github.com/zzchhczz/MoodLog/releases/latest) (version 2.0.0, versionCode 3, ~21 MB, Android 8.0+). Allow installation from unknown sources and open the file.

The release asset list contains only build artifacts: the release APK, the debug APK and `SHA256SUMS.txt`.

### How the build works

The only supported build pipeline is [`.github/workflows/build.yml`](.github/workflows/build.yml):

1. Push to `main` (or run the workflow manually) — GitHub Actions installs JDK 17 + Android SDK, runs JVM unit tests and builds both debug and release APKs, then uploads them as the `MoodLog-apk` artifact.
2. Push a tag such as `v2.0.0` — the same workflow publishes a GitHub Release with the APKs and checksums. The release build is signed with the debug key unless a release keystore is added later as a repository secret.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ✨ What's new in 2.0.0

- **Welcome screen with live theme choice** — Minimalism, Liquid Glass and Frosted Glass tiles, language switch, feature highlights and the reference mood faces.
- **GlassAlarm design system** — translucent gradient cards with a hairline specular rim, animated colour orbs, glowing glass dock, pill buttons and thin airy typography.
- **Mood faces 1:1** — the five rating faces are drawn as vector Canvas paths with the exact reference colours, proportions, black eyes/brows and dark-maroon mouths. The default palette is teal / lime / blue / orange / red.
- **Appearance screen** — style tiles, glass depth, 10 accent palettes, mood colour palettes, face style, background, font, dock and colour-mode shortcuts.
- **More customization everywhere** — custom background photo, font scale, floating dock options, PIN/biometrics, local backup and encrypted sync remain available.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ✨ Features

### Mood diary
- **Mood levels** — 3 to 7 editable levels with name, colour, emoji and order; five ready palettes; three face styles (FILLED / OUTLINE / BIG_EYES); default FILLED matches the reference 1:1.
- **One entry per day** — mood, time, note, photos, voice note, activities (emotions, sleep, health, hobbies, food), templates, full-screen note editor.
- **Trackers and parts of day** — sleep, water, steps, weight, energy, anxiety, breathing, morning/day/evening, gratitude, quick notes (long-press `+`).
- **Reminders** — multiple AlarmManager reminders, weekdays, smart reminders, quiet hours, sound/silence, exact alarms on Android 12+.

### Calendar, entries and statistics
- **Calendar** — Monday–Sunday grid, muted adjacent months, today outline, month picker, mood-counter gauge, filters by emoji / day mood / average / photo / level / activity / tracker, picker screen with search and sorting.
- **Entries** — daily feed, search, filters (period, moods, activities, photos, voice), quick mood check-in, soft delete with confirmation, debug test-data fill.
- **Statistics** — year in pixels, mood line chart, monthly bars, distribution donut, smart arithmetic insights, weekly report, heatmap, month comparison and correlations.

### Goals, reports and motivation
- **Goals** with artwork and daily marks, **important days** with WorkManager notifications, **photo gallery**, **achievements** with confetti, **breathing exercises**, and shareable **report images**.
- **Widgets** (Glance): quick mood check-in and mini calendar.

### Sync — your server, end-to-end encryption
- **Protocols:** FTP, FTPS (explicit, certificate check) and SFTP (SSHJ, TOFU host-key memory). The server is any folder you specify; nothing is hardcoded.
- **Encryption on by default:** PBKDF2-HMAC-SHA256 (210,000 iterations) → AES-256-GCM, file format `MLE1 | iv | ciphertext+tag`. Passwords and passphrase live only in `EncryptedSharedPreferences`.
- **Deterministic merge** by `uuid` + `updatedAt` (newer wins), soft deletes, automatic merge of the same-day conflict (second phone's text appended, photos merged).
- **WorkManager auto-sync** after save/delete (15 s debounce), on launch, every 6/12/24 h, optional Wi-Fi-only. Manual “Sync now” and “Test connection”, progress indicator in the header.

### Appearance and privacy
- **Three styles:** Minimalism, Liquid Glass, Frosted Glass; **10 accent palettes:** Glass Dark, Crimson Glass, Blue Glass, Violet Glass, Emerald Glass, Orange Glass, Solar Glass, Teal Glass, Rose Glass, Minimal.
- **Fonts:** 7 built-in (Roboto, Nunito, Montserrat, Lora, Roboto Mono, Comfortaa, Caveat — Cyrillic + Latin, OFL) plus custom TTF/OTF import.
- **Dock:** transparent / glass / solid, opacity, floating capsule, height, labels, pill colour, `+` button mode — with live preview.
- **Background:** your own photo with dim and blur (Android 12+).
- **Security:** PIN (SHA-256 + salt), biometrics, lock on background, hide in recents, block screenshots.
- **Backup and export:** ZIP (`data.json` + `photos/` + `audio/`), CSV with BOM and PDF.
- **No accounts, ads, trackers or cloud.**

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ✅ Tests and CI

**Built and tested in GitHub Actions, not compiled locally.** The workflow runs JVM unit tests for sync crypto, JSON and merge logic, then builds debug and release APKs. The redesigned UI was verified against the GlassAlarm source styling and the supplied mood-picker reference screenshot; install the CI-built APK on a real Android device for final on-hardware verification.

`app/src/test/...` contains 3 JVM test classes covering sync encryption, sync JSON and deterministic merge.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🔒 Privacy and limitations

- No ads, analytics or trackers; all data stays on the device unless you configure sync.
- Sync limitations: the same-day conflict is auto-merged into the note; photos/audio of deleted entries and old media on the server are not cleaned; FTPS with a self-signed certificate is not supported; SFTP is password-only (no keys); changing the passphrase on an already-encrypted server is not implemented; DataStore settings (theme, PIN, fonts, background) are not synced.

## License

Released under **GPL-3.0-or-later** — see [LICENSE](LICENSE). You may use, study, modify and distribute MoodLog; any modified version you distribute must stay free under the same terms.
