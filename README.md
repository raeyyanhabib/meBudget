# meBudget

Ultra-fast, **100% offline** personal expense & allowance tracker for Android — designed to complete a full entry within a **20–30 second window** (pay at a stand, log while walking to your table).

> **Current Status:** Production release build verified (~3.65 MB R8-shrunk APK, **537.5 ms** baseline median cold start on Infinix X6840 / Android 16). Includes the **Latte & Espresso** Compose UI, performance optimizations, shared `SaveEntryUseCase`, 4×2 write-only **Quick Log** home-screen widget, in-app **Privacy & About** screen, and [Play Store Shipping Plan](docs/PLAY_STORE_SHIPPING_PLAN.md).

---

## Core Non-Negotiables

- **Zero Network / 100% Offline:** `android.permission.INTERNET` is strictly omitted from `AndroidManifest.xml`. Only `RECORD_AUDIO` is requested for optional voice entry. No accounts, logins, cloud sync, or telemetry.
- **Sub-Second Startup (~600 ms):** Manual Dependency Injection (`AppContainer`), lazy Room database initialization, and direct launch into Quick Entry.
- **Ultra-Lightweight Release APK (4–8 MB target):** Native Kotlin + Jetpack Compose, OS-bundled SQLite (Room), OS-bundled on-device `SpeechRecognizer` (0 MB overhead), R8 full-mode shrinking, resource shrinking, crisp bundled offline fonts (`Crimson Pro`, `PT Sans`, `IBM Plex Mono` ≈ 878 KB), and lightweight custom vector icons (zero `material-icons-extended`).

---

## Key Features

- **20–30s Global Quick Entry & Voice:** A shared **Quick Entry** dock (typing bar + raised mic button) is pinned across every screen—tapping it from **Budget**, **Settings**, or history jumps straight to **Log** and starts entry. Supports manual **OK/Confirm**, **3-second silence auto-finalize**, and an inverted-contrast **Undo** bar that slides the input bar upward without blocking immediate entry.
- **2-Step First-Launch Onboarding:** Opens with a one-line offline privacy promise, requires choosing a base currency from 12 major currencies, and lets you pick from 10 starter category templates (with 18–19 trigger keywords each) or add custom categories.
- **7 UI Locales + Decoupled Voice Language:** `en-US`, `en-GB`, `fr`, `de`, `es`, `ar` (RTL), and `ur` (RTL), plus Roman Urdu/Hinglish keyword support. Voice recognition language can be configured independently of the UI language.
- **Spelling Tolerance & Smart Price Parsing:** Levenshtein edit-distance fuzzy matching maps minor typos to category templates, while scored multi-number extraction ignores clock times (like `9:15 am`) and prioritizes currency-tagged amounts. Autocorrect is toggleable (ON by default).
- **2-Column Budget Cards & Cascading Categories:** **Budget** features a full-width 50/50 animated `Expenses | Loans` switcher, a larger **Categories** dropdown with spring-drop card animation, 2-column rectangular category cards (fill bars shown only when a monthly cap is set), and a full-width **Uncategorized** card when odd.
- **Multi-Currency (Offline):** Foreign-currency entries preserve their original amount and currency code. Cycle exchange rates are entered locally by the user and saved per cycle.
- **Flexible Billing Cycles & Full History:** Default 1st-to-1st cycle, custom reset day (`1–28`), mid-month onboarding prompt, 3+ months of browsable cycles, expandable **Yesterday** section on **Log**, and a searchable, date-grouped **All expenses** history screen.
- **Coffee Paper & Dark Espresso Themes:** Follows the system theme by default with an in-app **Appearance** switcher (`System`, `Light` papery off-white with subtle procedural coffee stains, `Dark` espresso).
- **Safer Deletes, Swipe-to-Delete & Undo History:** Swipe left on any expense to reveal a red bin and delete with a brief **Undo** bar; restore any of your last 10 deleted entries from **Settings → Recently deleted** (persisted in Room v3).
- **Loans Checklist (Lent & Borrowed + Reset-Day Reminder):** Any entry containing `"loan"` (`"loaned 1500 to Ali"`, `"borrowed 2000 from Sara"`, `"took loan 1000 from Ahmed"`) always routes to **Budget → Loans** (never Expenses). Supports **To receive** (`GIVEN`) and **To give back** (`TAKEN`) checklists plus a dismissible **reset-day reminder** for pending loans.
- **Single-Page Settings + Privacy & About:** Important budget, biometric lock, and backup actions sit on top; compact icon + dropdown preferences sit below without scrolling, plus a **Privacy, source & feedback** row opening the in-app Privacy Policy, GitHub source link, live web policy link, and suggestions email (`Zilevointeractives@gmail.com`).
- **Home-Screen Widgets (`4×1` & `2×2`, 3 Styles Each) + Inline Confirmation Bar:** Choose **App theme** (syncs with Appearance), **Minimal White** (white with coffee accents), or **Minimal Black** (black with coffee & white undertones) in either a compact **`4×1` bar** or a **`2×2` square tile** (outlined logo top-left, `meBudget` wordmark top-right, Type & Mic buttons in the middle). Zero saved data while idle; after entering an item, the widget switches into a confirmation bar with amount, note, **tick (✓)**, and **cross (✕)** — working without unlocking App Lock and hidden from the lock screen on API 36+.
- **Local CSV Backup & Restore:** Export/import via Android's Storage Access Framework (SAF) with OWASP formula-injection neutralization, header validation, missing-category creation, and duplicate detection (`timestamp + amount + rawText`).
- **Session-Aware App Lock:** Off by default. Uses native `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) and stays unlocked across app switches until the phone screen turns off or the device reboots.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| Language & UI | Kotlin 2.1 + Jetpack Compose (Material 3) |
| Database | Room (SQLite) |
| Preferences | Jetpack DataStore (Preferences) |
| Offline Voice | `SpeechRecognizer.createOnDeviceSpeechRecognizer()` (API 31+) |
| App Lock | `androidx.biometric:biometric` |
| DI | Manual `AppContainer` |
| SDK Levels | `compileSdk = 36`, `minSdk = 31` (Android 12+), `targetSdk = 35` (Android 15) |

---

## Project Structure

```text
app/
├── schemas/                                 # Exported Room SQLite schemas (v2, v3, v4)
├── src/main/
│   ├── AndroidManifest.xml                  # RECORD_AUDIO only; NO INTERNET permission
│   ├── res/
│   │   ├── font/                            # Bundled SIL-OFL fonts (Crimson Pro, PT Sans, IBM Plex Mono)
│   │   ├── mipmap-anydpi/                   # Adaptive & monochrome launcher icons
│   │   ├── values/                          # en-US strings & light splash theme
│   │   ├── values-night/                    # Dark Espresso splash theme
│   │   ├── values-{en-rGB,fr,de,es,ar,ur}/  # Localized strings (RTL for ar, ur)
│   │   └── xml/                             # locales_config.xml & data_extraction_rules.xml
│   └── java/com/mebudget/app/
│       ├── AppContainer.kt                  # Manual lazy DI container
│       ├── MeBudgetApp.kt                   # Application subclass
│       ├── MainActivity.kt                  # AppCompatActivity + Compose host
│       ├── data/
│       │   ├── local/                       # Room entities, DAOs (incl. LoanDao, DeletedTransactionDao), DB v3
│       │   ├── prefs/                       # SettingsDataStore (theme, language, cycle, lock)
│       │   └── backup/                      # CsvExporter & CsvImporter
│       ├── domain/
│       │   ├── parser/                      # FuzzyMatcher, TriggerDictionary & TransactionParser
│       │   ├── voice/                       # OnDeviceVoiceManager (3s timeout, silent-guard)
│       │   ├── security/                    # AppLockManager (BiometricPrompt)
│       │   └── cycle/                       # BillingCycleHelper
│       ├── util/
│       │   └── AppLogger.kt                 # Privacy-safe local Logcat logger
│       └── ui/
│           ├── Formatters.kt                # Currency, rate, ordinal & day-header formatters
│           ├── MeBudgetViewModel.kt         # Reactive StateFlow VM (Room, DataStore, CSV, Undo)
│           ├── theme/                       # Coffee Paper & Dark Espresso palette, shapes, fonts, icons
│           ├── components/                  # QuickEntryDock, CoffeePaperBackground, SwipeableTransactionRow, VoiceBar, dialogs
│           ├── onboarding/                  # 2-step base currency & category template picker
│           ├── home/                        # Minimal Log screen (Today, expandable Yesterday)
│           ├── history/                     # Searchable, date-grouped All Expenses history screen
│           ├── summary/                     # 50/50 Expenses|Loans, cascading 2-col Budget cards
│           ├── templates/                   # Category templates, caps & removable keyword chips
│           └── settings/                    # Single-page Settings + Recently deleted recovery
├── src/test/                                # JUnit unit tests (parser, billing cycle, CSV backup)
└── build.gradle.kts
docs/
├── PRD.md                                   # Full Product Requirements Document
├── PLAY_STORE_SHIPPING_PLAN.md              # Start-to-finish Google Play Store roadmap
├── privacy-policy.md                        # Markdown privacy policy
└── meBudget-presentation.pptx               # 8-slide coffee-themed deck (scenarios & palettes)
privacy-policy/
└── index.html                               # Standalone Vercel-ready privacy policy page
```

---

## Prerequisites & Build Instructions

1. Install **Android Studio Ladybug** (or newer) with **JDK 17** and **Android SDK 35** (`minSdk = 31`).
2. Open the `meBudget` folder in Android Studio. It will sync Gradle (`8.11.1`) and generate/resolve any missing wrapper artifacts if needed.
3. Run the app on an Android 12+ (API 31+) device or emulator.
4. For release APK size verification, run the `assembleRelease` task (R8 full mode + resource shrinking enabled).

---

## Documentation

- See [`docs/PROJECT_MAP.md`](docs/PROJECT_MAP.md) for the full file-by-file map and dependency diagram.
- See [`docs/PRD.md`](docs/PRD.md) for the complete Product Requirements Document, schema specification, and design goals.
- See [`docs/PLAY_STORE_SHIPPING_PLAN.md`](docs/PLAY_STORE_SHIPPING_PLAN.md) for the end-to-end Google Play Store build, signing, testing, privacy policy, and rollout plan.
