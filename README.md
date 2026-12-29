# meBudget

Ultra-fast, **100% offline** personal expense & allowance tracker for Android — designed to complete a full entry within a **20–30 second window** (pay at a stand, log while walking to your table).

> **Current Status:** The **Latte & Espresso** Jetpack Compose UI, crisp offline bundled typography, reactive `MeBudgetViewModel` (Room + DataStore + on-device voice + biometric lock + SAF CSV), adaptive launcher icon, and end-to-end [Play Store Shipping Plan](docs/PLAY_STORE_SHIPPING_PLAN.md) are implemented. Ready for Gradle sync and device QA in Android Studio.

---

## Core Non-Negotiables

- **Zero Network / 100% Offline:** `android.permission.INTERNET` is strictly omitted from `AndroidManifest.xml`. Only `RECORD_AUDIO` is requested for optional voice entry. No accounts, logins, cloud sync, or telemetry.
- **Sub-Second Startup (~600 ms):** Manual Dependency Injection (`AppContainer`), lazy Room database initialization, and direct launch into Quick Entry.
- **Ultra-Lightweight Release APK (4–8 MB target):** Native Kotlin + Jetpack Compose, OS-bundled SQLite (Room), OS-bundled on-device `SpeechRecognizer` (0 MB overhead), R8 full-mode shrinking, resource shrinking, crisp bundled offline fonts (`Crimson Pro`, `PT Sans`, `IBM Plex Mono` ≈ 878 KB), and lightweight custom vector icons (zero `material-icons-extended`).

---

## Key Features

- **20–30s Dual-Input Logging:** Text entry bar and Gemini-style on-device voice bar with manual **OK/Confirm** button and **3-second silence auto-finalize**, followed by a one-tap Preview & Confirm card.
- **6 UI Languages + Decoupled Voice Language:** `en-US`, `en-GB`, `fr`, `de`, `es`, `ar` (RTL), and `ur` (RTL), plus Roman Urdu/Hinglish keyword support. Voice recognition language can be configured independently of the UI language.
- **Spelling Tolerance & Autocorrect:** Levenshtein edit-distance fuzzy matching maps minor typos or speech mishearings to category templates. Autocorrect is toggleable (ON by default).
- **Expense-First + Optional Allowances:** Master *Everything Budget* plus optional category caps and non-rigid allowance logging for net remaining balance.
- **Multi-Currency (Offline):** Foreign-currency entries preserve their original amount and currency code. Cycle exchange rates are entered locally by the user and saved per cycle.
- **Flexible Billing Cycles & History:** Default 1st-to-1st cycle, custom reset day (`1–28`), mid-month onboarding prompt, and 3+ months of browsable history.
- **Coffee Paper & Dark Espresso Themes:** Follows the system theme by default with an in-app **Appearance** switcher (`System`, `Light` papery off-white with subtle procedural coffee stains, `Dark` espresso).
- **Safer Deletes, Swipe-to-Delete & Undo History:** Swipe left on any expense to reveal a red bin and delete with a brief **Undo** snackbar; restore any of your last 10 deleted entries from **Settings → Recently deleted** (persisted in Room v3).
- **Past-Day & Full History:** **Today** stays focused on the Log screen; an animated down-arrow expands **Yesterday** inline and opens a searchable, date-grouped **All expenses** screen for editing or deleting any past entry.
- **Loans Checklist:** Log `"loaned 1500 to Ali"` by text or voice and track repayment inside **Budget → Loans**.
- **Local CSV Backup & Restore:** Export/import via Android's Storage Access Framework (SAF) with OWASP formula-injection neutralization, header validation, missing-category creation, and duplicate detection (`timestamp + amount + rawText`).
- **Optional App Lock:** Off by default. Uses native `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`).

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
| SDK Levels | `minSdk = 31` (Android 12+), `targetSdk = 35` (Android 15) |

---

## Project Structure

```text
app/
├── schemas/                                 # Exported Room SQLite schemas (v2, v3) for migrations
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
│           ├── components/                  # CoffeePaperBackground, SwipeableTransactionRow, VoiceBar, dialogs
│           ├── onboarding/                  # First-launch currency & category template picker
│           ├── home/                        # Minimal Log screen (Today, expandable Yesterday, Quick Entry)
│           ├── history/                     # Searchable, date-grouped All Expenses history screen
│           ├── summary/                     # Monthly summary, progress bars & discreet Loans sub-tab
│           ├── templates/                   # Category templates, caps & removable keyword chips
│           └── settings/                    # Decluttered 4-section Settings + Recently deleted recovery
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

- See [`docs/PRD.md`](docs/PRD.md) for the complete Product Requirements Document, schema specification, and design goals.
- See [`docs/PLAY_STORE_SHIPPING_PLAN.md`](docs/PLAY_STORE_SHIPPING_PLAN.md) for the end-to-end Google Play Store build, signing, testing, privacy policy, and rollout plan.
