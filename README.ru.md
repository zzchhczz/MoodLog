<div align="center">

**Русский** · [English](README.md)

</div>

<div align="center">
  <img src="assets/hero-ru.svg" width="100%" alt="MoodLog — дневник настроения для Android в стиле Liquid Glass">
</div>

<p align="center">
  <a href="https://github.com/baouleerqewrtyew123-cloud/MoodLog/releases/latest"><img src="https://img.shields.io/badge/DOWNLOAD-APK%201.0.0-171013?style=for-the-badge&logo=android&logoColor=ff4d6d" alt="Скачать APK 1.0.0"></a>
  <a href="https://github.com/baouleerqewrtyew123-cloud/MoodLog/actions/workflows/build.yml"><img src="https://github.com/baouleerqewrtyew123-cloud/MoodLog/actions/workflows/build.yml/badge.svg" alt="Build APK"></a>
  <br>
  <img src="https://img.shields.io/badge/KOTLIN-2.0.21-171013?style=for-the-badge&logo=kotlin&logoColor=f5e6e9" alt="Kotlin 2.0.21">
  <img src="https://img.shields.io/badge/COMPOSE-171013?style=for-the-badge&logo=jetpackcompose&logoColor=f5e6e9" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/ANDROID-8.0%2B-171013?style=for-the-badge&logo=android&logoColor=f5e6e9" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/VERSION-1.0.0-171013?style=for-the-badge&logo=git&logoColor=f5e6e9" alt="Версия 1.0.0">
  <img src="https://img.shields.io/badge/LICENSE-GPL--3.0--or--later-171013?style=for-the-badge&logo=opensourceinitiative&logoColor=f5e6e9" alt="Лицензия GPL-3.0-or-later">
</p>

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

**MoodLog** — это личный дневник настроения для Android: отмечайте настроение за пару касаний, добавляйте заметки, фото, голосовые заметки и занятия, а приложение показывает календарь, статистику, цели, отчёты и достижения.

- Два языка интерфейса: русский и английский
- Без аккаунтов, без рекламы, без Premium и платежей — **все функции бесплатные**
- Данные хранятся только на устройстве; синхронизация — через *ваш собственный* FTP/FTPS/SFTP сервер
- Глянцевый дизайн с темой Liquid Glass по умолчанию, тёмная тема, свои темы, шрифты и фон
- Полностью офлайн по умолчанию: интернет нужен только для синхронизации

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 📥 Скачать и установить

### Готовый APK
Скачайте `MoodLog-1.0.0.apk` со страницы [**Releases**](https://github.com/baouleerqewrtyew123-cloud/MoodLog/releases/latest), разрешите установку из неизвестных источников и установите.

> Это обычная сборка для пользователей. Gradle по традиции называет такую сборку `debug` и подписывает debug-ключом — отсюда исходное имя файла `app-debug.apk`; на работу приложения это не влияет.

### Сборка из исходников
Нужны **JDK 17** и **Android SDK (platform 35)**; Gradle wrapper уже в проекте.

```bash
# Linux / macOS
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk

# Windows
gradlew.bat assembleDebug
```

Либо просто запустите готовый скрипт — он сам находит JDK/SDK, при необходимости создаёт `local.properties`, собирает APK и копирует его в `dist/`:

```bash
./build.sh          # debug APK в dist/
./build.sh release  # release APK в dist/
./build.sh test     # сначала юнит-тесты, потом APK
```
```bat
build.bat           :: Windows: debug APK в dist\
build.bat release   :: Windows: release APK в dist\
build.bat test      :: Windows: сначала тесты, потом APK
```

В Android Studio: **File → Open** → папка проекта → дождаться Gradle Sync → **Build → Build APK(s)** (debug) или **Generate Signed Bundle/APK** (release).

### Подпись release
```bash
keytool -genkeypair -v -keystore moodlog-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias moodlog
cp keystore.properties.example keystore.properties   # впишите пароли
```

`keystore.properties` и `*.jks` уже в `.gitignore`. Без этого файла release-сборка подписывается debug-ключом (для проверки). **Сохраните `.jks` и пароли** — без них не получится выпускать обновления.

Юнит-тесты: `./gradlew testDebugUnitTest`.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ✨ Возможности

### Запись дня
- **Настроение** — настраиваемая палитра от 3 до 7 уровней: название, цвет, эмодзи, порядок; 5 готовых цветовых палитр и 3 стиля «мордашек» (FILLED / OUTLINE / BIG_EYES), переключатель стиля эмодзи.
- **Одна запись в день**: настроение, время, заметка, фотографии, голосовая заметка, занятия по категориям (эмоции, сон, здоровье, хобби, еда) — 13 стартовых занятий, свои занятия с иконками и избранным.
- **Шаблоны заметок** — 9 стартовых + свои, полноэкранный редактор заметки.
- **Трекеры и части дня**: сон, вода, шаги, вес, энергия, тревожность, дыхание; утро / день / вечер; **благодарность**; быстрые заметки (долгое нажатие на «+»).
- **Напоминания** на AlarmManager: несколько напоминаний, дни недели, «умные» напоминания, тихие часы, звук/тишина, точные алармы на Android 12+.

### Календарь, записи и статистика
- **Календарь** — сетка Пн–Вс, приглушённые соседние месяцы, «сегодня» с рамкой, выбор месяца, **«Счётчик настроения»** (спидометр с дугами по настроениям), фильтры по эмодзи / настроению дня / среднему / фото / уровню / занятию / трекеру, экран **«Выбрать элемент»** с поиском и сортировкой.
- **Записи** — лента по дням, поиск, фильтры (период, настроения, занятия, фото, голос), быстрая отметка настроения, мягкое удаление с подтверждением, заполнение тестовыми данными для быстрого знакомства.
- **Статистика** — год в пикселях, линейный график настроения, столбцы по месяцам, кольцевая диаграмма распределения (всё на Canvas с анимацией), «умные выводы» без ИИ, отдельная аналитика: отчёт недели, тепловая карта, сравнение месяцев, корреляции.

### Цели, отчёты и мотивация
- **Цели** с картинками и отметками по дням, **важные дни** с уведомлением (WorkManager раз в сутки), **галерея** всех фото, **достижения** с конфетти, **дыхательные упражнения**, **отчёты** (картинка для «поделиться»).
- **Виджеты** (Glance): быстрая отметка настроения и мини-календарь.

### Синхронизация — свой сервер, сквозное шифрование
- Протоколы: **FTP**, **FTPS** (explicit, с проверкой сертификата), **SFTP** (SSHJ, TOFU-запоминание ключа сервера). Сервер — обычная папка, которую вы указываете; ничего не зашито в код.
- **Шифрование включено по умолчанию**: ключ = PBKDF2-HMAC-SHA256 (210 000 итераций) → AES-256-GCM, формат файла `MLE1 | iv | ciphertext+tag`. Пароли и фраза хранятся только в `EncryptedSharedPreferences`.
- **Детерминированное слияние** по `uuid` + правилу `updatedAt` («новее побеждает»), мягкие удаления, конфликт «одна запись в день» решается автоматическим объединением (текст второго телефона дописывается в заметку, фото объединяются).
- Автосинхронизация через WorkManager: после сохранения/удаления записи (дебаунс 15 с), при запуске, периодически 6/12/24 ч, опция «только по Wi-Fi». Ручной режим «Синхронизировать сейчас» и «Проверить соединение», индикатор прогресса в шапке.
- Схема на сервере: `manifest.json`, `data/{moods,activities,entries,links,reminders,templates,goals,important_days,metrics,quick_notes}.json`, `media/<sha256>.<ext>`, `sync.lock`.

### Внешний вид и персонализация
- **Темы**: 10 тем Liquid Glass + «Классическая» с 8 тёмными и 6 светлыми вариантами + свои темы (создание/удаление). Для темы `classic` доступны режимы DARK / LIGHT / SYSTEM / AMOLED и Material You.
- **Шрифты**: 6 встроенных (Nunito, Montserrat, Lora, Roboto Mono, Comfortaa, Caveat — все с кириллицей, OFL) + загрузка своих TTF/OTF.
- **Нижняя панель (док)**: стиль (прозрачная / стекло / сплошная), прозрачность, «капсула», высота, подписи, цвет «пилюли», вид кнопки «+» — с живым предпросмотром.
- **Фон приложения** — своё фото с затемнением и размытием (Android 12+).
- **Безопасность**: PIN-код (SHA-256 + соль), биометрия, блокировка при сворачивании, скрытие превью в недавних, запрет скриншотов.

### Данные
- **Резервная копия** — ZIP (`data.json` + `photos/` + `audio/`), восстановление слиянием «новее побеждает».
- **Экспорт** — CSV (с BOM) и PDF (`PdfDocument`).
- **Язык** — переключение прямо в приложении (AppCompat per-app locales; на Android 13+ — системная настройка языка приложения).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🔒 Приватность

- Нет аккаунтов, серверов разработчика, аналитики и рекламы. Приложение не отправляет данные никуда, пока вы сами не настроите синхронизацию на **свой** сервер.
- Синхронизируемые файлы шифруются на устройстве (AES-256-GCM); пароли FTP/FTPS/SFTP и парольная фраза лежат в `EncryptedSharedPreferences` (`moodlog_sync_secure`).
- В резервную копию входят таблицы и медиа; настройки (тема, PIN, шрифты, фон) в неё и в синхронизацию не входят.
- Разрешения: `INTERNET`, `ACCESS_NETWORK_STATE` (синхронизация), `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM` (напоминания), `RECORD_AUDIO` (голосовые заметки), `USE_BIOMETRIC`, `VIBRATE`.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ⚙️ Технологии

Kotlin 2.0.21 · Jetpack Compose (BOM 2024.10.01, Material 3) · Navigation Compose 2.8.5 · Hilt 2.52 · Room 2.6.1 (KSP) · DataStore 1.1.1 · WorkManager 2.9.1 · Glance AppWidget 1.1.1 · Coil 2.7.0 · Biometric 1.1.0 · Security Crypto · Commons Net 3.11.1 (FTP/FTPS) · SSHJ 0.39.0 + BouncyCastle (SFTP) · AppCompat 1.7.0 · AGP 8.7.3 · Gradle 8.9 · JDK 17.

`minSdk 26`, `compileSdk/targetSdk 35`, `versionName 1.0.0` (`versionCode 2`).

### Структура проекта

```
app/src/main/java/com/moodlog/app/
├── MainActivity.kt, MoodLogApp.kt      вход, тема, edge-to-edge, PIN-блокировка
├── di/AppModule.kt                     Hilt: база Room и DAO
├── data/
│   ├── db/                             Room v3: Entities, DAOs, Converters, миграции 1→2→3
│   ├── prefs/SettingsRepository.kt     DataStore: все настройки, PIN, онбординг
│   ├── repo/                           Mood/Activity/Entry, Diary, Manage (настроения, занятия,
│   │                                   шаблоны, напоминания), Extras (цели, метрики, заметки)
│   ├── backup/                         BackupManager (zip), ExportManager (CSV/PDF)
│   ├── DeviceIdProvider.kt, MediaStorage.kt, FontStorage.kt, BackgroundStorage.kt
├── domain/                             модели, палитры, наборы занятий, DiaryModels + StatsCalc, Extras
├── notifications/                      AlarmManager-напоминания, ImportantDayWorker, канал уведомлений
├── security/LockState.kt               блокировка PIN/биометрией
├── sync/                               SyncModels/Json/Merge/Crypto/Store/Engine/Scheduler, RemoteFs
│                                       (FTP/FTPS/SFTP), EncryptedSharedPreferences-конфиг
├── ui/
│   ├── onboarding/                    4 страницы онбординга
│   ├── mood/, activities/              выбор настроения, занятия, фото/аудио, шаблоны
│   ├── entries/, calendar/, stats/    лента записей, календарь + спидометр, статистика
│   ├── extras/                        цели, отчёты, важные дни, галерея, достижения,
│   │                                  дыхание, аналитика, быстрые заметки, трекеры
│   ├── more/, manage/, settings/      «Больше», редакторы настроений/занятий/шаблонов,
│   │                                  напоминания, темы, шрифты, док, фон, PIN, данные, синхронизация
│   ├── lock/                          экран PIN и клавиатура
│   ├── components/, theme/            Glossy*-компоненты, Liquid Glass, графики, темы, шрифты
│   └── navigation/                    Routes + NavHost
├── util/                              AppLocale, Formatters
└── widget/Widgets.kt                  Glance-виджеты
app/src/test/java/.../sync/            SyncCryptoTest, SyncJsonTest, SyncMergeTest (26 тестов)
```

### База данных (Room v3, `moodlog.db`)

Каждая таблица имеет `id`, `uuid` (UNIQUE), `updatedAt` (UTC millis), `deleted` (мягкое удаление), `deviceId` — это же делает возможной синхронизацию.

| Таблица | Назначение |
|---|---|
| `mood_levels` | настроения: `level` (шкала 1..5), имя, цвет, `position`, `emoji` |
| `entries` | одна запись в день (`epochDay` UNIQUE): время, настроение, заметка, фото, аудио |
| `activities`, `entry_activities` | занятия и связи с записями (CASCADE) |
| `reminders` | напоминания: время, `daysMask`, вкл/выкл |
| `note_templates` | шаблоны заметок |
| `goals`, `important_days`, `day_metrics`, `quick_notes` | цели, важные дни, трекеры/части дня/благодарность, быстрые заметки |

Миграции только явные (`MIGRATION_1_2`, `MIGRATION_2_3`), без `fallbackToDestructiveMigration`; схемы экспортируются в `app/schemas` (появятся при первой сборке — их стоит закоммитить).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## 🌑 Известные ограничения

- Приложенный в Releases APK собран из этого кода и готов к установке на обычный телефон. Для публикации в магазинах понадобится своя release-подпись (см. «Подпись release»).
- **Виджеты** обновляются своими действиями и при добавлении — не при правке записи внутри приложения.
- **Синхронизация**: нет окна выбора версии при конфликте дня (автообъединение в заметку); фото/аудио удалённых записей и старые медиа на сервере не чистятся; FTPS с самоподписанным сертификатом не поддержан; SFTP только по паролю (без ключей); смена парольной фразы на уже зашифрованном сервере не реализована (нужно очистить папку и синхронизировать заново); настройки DataStore (тема, PIN, шрифты, фон) не синхронизируются. SSHJ на реальных устройствах не проверялся.
- **Прочее**: размытие фона только на Android 12+; нет редактирования порядка вкладок дока и своей темы (только удалить/создать); «Условия использования» / «Политика конфиденциальности» в онбординге — диалог-заглушка; уведомления о важных днях — раз в сутки около 09:00; `isMinifyEnabled = false`; тесты синхронизации не расширены под таблицы части 7.
- Забытый PIN сбрасывается только очисткой данных приложения.

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>

## ⚖️ Лицензия

Код распространяется под лицензией **GPL-3.0-or-later** — см. [`LICENSE`](LICENSE).

Встроенные шрифты (Nunito, Montserrat, Lora, Roboto Mono, Comfortaa, Caveat) распространяются под **SIL Open Font License 1.1** — см. [`FONTS-LICENSE-OFL.txt`](FONTS-LICENSE-OFL.txt).

<div align="center">
  <img src="assets/divider.svg" width="100%" alt="">
</div>
<p align="center">
  <sub>🖤 <b>MoodLog</b> · GPL-3.0-or-later · сделано с ♥ и Liquid Glass</sub>
</p>
