# meBudget — Project Map

Complete reference showing what every file in the **meBudget** repository does and how every module connects.

- **Package:** `com.mebudget.app`
- **Architecture:** Single-activity Jetpack Compose (`MainActivity`) + manual lazy DI (`AppContainer`) + Room SQLite v4 + DataStore Preferences + 6 Home-Screen Widgets (`AppWidgetProvider` + `RemoteViews`)
- **Offline Guarantee:** `android.permission.INTERNET` is strictly omitted from `AndroidManifest.xml`.

---

## 1. Dependency & Data-Flow Overview

```mermaid
flowchart TD
    App["MeBudgetApp (Application + screen-off lock + debug StrictMode)"]
    DI["AppContainer (manual lazy DI)"]
    Main["MainActivity (Compose host + Biometric gate)"]
    VM["MeBudgetViewModel (split StateFlows + actions)"]

    subgraph DataLayer["Data Layer"]
        DB["MeBudgetDatabase (Room v4)"]
        DAOs["Category / Transaction / ExchangeRate / Loan / DeletedTransaction DAOs"]
        DS["SettingsDataStore (UserSettingsReader)"]
        CSV["CsvExporter & CsvImporter"]
    end

    subgraph DomainLayer["Domain Layer"]
        Save["SaveEntryUseCase (shared save + parseForConfirmation)"]
        Parser["TransactionParser + TriggerDictionary + CategoryKeywordIndex + FuzzyMatcher"]
        Voice["OnDeviceVoiceManager + VoiceTranscriptSanitizer"]
        Cycle["BillingCycleHelper + LoanReminderHelper"]
        Lock["AppLockManager (BiometricPrompt)"]
    end

    subgraph UILayer["UI Layer (Compose)"]
        State["ui/state/* (7 @Immutable StateFlow models)"]
        Screens["Onboarding / Home / Summary (Expenses & Loans) / AllExpenses / Templates / Settings / PrivacyAbout"]
        Comps["QuickEntryDock / PreviewConfirmCard / VoiceBar / CoffeePaperBackground / SwipeableRow / Dialogs"]
        Theme["Theme / Color / Type / Shape / MeBudgetIcons"]
    end

    subgraph WidgetLayer["Home-Screen Widgets (4x1 & 2x2 x 3 Styles)"]
        Providers["6 Widget Providers (BaseQuickLogWidgetProvider)"]
        Updater["QuickLogWidgetUpdater"]
        Renderer["QuickLogWidgetRenderer + WidgetLocaleHelper"]
        QLA["QuickLogActivity (write-only translucent sheet)"]
        Draft["PendingWidgetDraftStore (atomic consume)"]
        Recv["QuickLogWidgetActionReceiver (tick / cross)"]
    end

    App --> DI
    Main --> DI
    Main --> VM
    Main --> Lock
    Main --> Voice
    VM --> DI
    VM --> Save
    VM --> Parser
    VM --> Cycle
    VM --> CSV
    VM --> Updater
    VM --> State
    State --> Screens
    Screens --> Comps
    Comps --> Theme

    DI --> DB
    DI --> DS
    DI --> CSV
    DI --> Save
    DB --> DAOs
    Save --> DS
    Save --> DAOs
    Save --> Parser
    Voice --> Parser

    Providers --> DS
    Providers --> Draft
    Providers --> Renderer
    Updater --> Providers
    Updater --> Renderer
    Renderer --> QLA
    Renderer --> Recv
    QLA --> Voice
    QLA --> Save
    QLA --> Draft
    QLA --> Updater
    Recv --> Draft
    Recv --> Save
    Recv --> Updater
```

---

## 2. File-by-File Map

### App Entry & Dependency Injection
| File | Role | Connections |
| :--- | :--- | :--- |
| `app/src/main/java/com/mebudget/app/MeBudgetApp.kt` | `Application` subclass. Holds lazy `AppContainer`, registers `ACTION_SCREEN_OFF` receiver to clear biometric unlock when the screen turns off, and enables `StrictMode` in debug builds. | Uses `AppContainer`, `AppLockManager`, `AppLogger`. |
| `app/src/main/java/com/mebudget/app/AppContainer.kt` | Manual lazy DI container (zero Hilt/Dagger overhead). Exposes `appContext`, Room database, all 5 DAOs, `SettingsDataStore`, CSV helpers, and `SaveEntryUseCase`. | Used by `MeBudgetApp`, `MainActivity`, `MeBudgetViewModel`, `QuickLogActivity`, and widget providers/receiver. |
| `app/src/main/java/com/mebudget/app/MainActivity.kt` | Single-activity `AppCompatActivity` Compose host. Handles edge-to-edge theming, SAF CSV export/import launchers, `RECORD_AUDIO` permission, biometric unlock gate, and collects narrow `StateFlow`s for each screen. | Uses `MeBudgetViewModel`, `OnDeviceVoiceManager`, `AppLockManager`, all Compose screens/dialogs. |

### Data Layer (`app/src/main/java/com/mebudget/app/data/`)
| File | Role | Connections |
| :--- | :--- | :--- |
| `local/MeBudgetDatabase.kt` | Room database **v4** (`exportSchema = true`) with migrations `1→2` (`loans`), `2→3` (`deleted_transactions`), and `3→4` (`loans.direction`). | Instantiated by `AppContainer`; exposes all 5 DAOs. |
| `local/Entities.kt` | Room table definitions: `CategoryEntity`, `TransactionEntity`, `ExchangeRateEntity`, `LoanEntity` (with `direction`), and `DeletedTransactionEntity`. | Used across DAOs, domain, ViewModel, and UI. |
| `local/LoanDirection.kt` | Constants `GIVEN` (lent / to receive) and `TAKEN` (borrowed / to give back). | Used by `Entities`, `TransactionParser`, `SaveEntryUseCase`, `MeBudgetViewModel`, `SummaryScreen`, `PreviewConfirmCard`, dialogs, and `QuickLogActivity`. |
| `local/CurrencyTypeTotal.kt` | SQL projection `(type, currencyCode, total)` for fast cycle aggregation. | Returned by `TransactionDao.observeCycleTotalsByCurrency`; consumed by `MeBudgetViewModel`. |
| `local/CategoryCurrencyTotal.kt` | SQL projection `(categoryId, currencyCode, total)` for category card totals. | Returned by `TransactionDao.observeCategoryTotalsByCurrency`; consumed by `MeBudgetViewModel`. |
| `local/CategoryDao.kt` | CRUD + reactive `observeAll()` for expense category templates. | Used by `MeBudgetViewModel`, `SaveEntryUseCase`, `CsvImporter`. |
| `local/TransactionDao.kt` | Date-range queries, SQL cycle/category sums, `observeHasTransactionsBefore()`, on-demand `observeAll()`, duplicate check, category reassignment, and CRUD. | Used by `MeBudgetViewModel`, `SaveEntryUseCase`, `CsvImporter`. |
| `local/ExchangeRateDao.kt` | Per-cycle user-entered foreign currency exchange rates. | Used by `MeBudgetViewModel`. |
| `local/LoanDao.kt` | CRUD + reactive `observeAll()` for lent and borrowed loans. | Used by `MeBudgetViewModel`, `SaveEntryUseCase`. |
| `local/DeletedTransactionDao.kt` | Persists and trims the last 10 deleted transactions for local Undo recovery in Settings. | Used by `MeBudgetViewModel`. |
| `prefs/UserSettingsReader.kt` | Read-only suspend interface over settings for unit testing without Android DataStore. | Implemented by `SettingsDataStore`; injected into `SaveEntryUseCase`. |
| `prefs/SettingsDataStore.kt` | Jetpack DataStore (`mebudget_settings`) storing base currency, reset day, UI & voice languages, theme mode, autocorrect, app lock, onboarding flag, mid-month prompt flag, and dismissed loan-reminder cycle key. | Exposed by `AppContainer`; read by `MeBudgetViewModel`, `MainActivity`, `SaveEntryUseCase`, `QuickLogActivity`, and widgets. |
| `backup/CsvExporter.kt` | Streams transactions to CSV via SAF with OWASP formula-injection neutralization (`=`, `+`, `-`, `@`, `\t`, `\r`). | Called from `MeBudgetViewModel.exportCsv`. |
| `backup/CsvImporter.kt` | Validates CSV headers, un-escapes neutralized cells, auto-creates missing categories, and skips duplicates (`timestamp + amount + rawText`). | Called from `MeBudgetViewModel.importCsv`. |

### Domain Layer (`app/src/main/java/com/mebudget/app/domain/`)
| File | Role | Connections |
| :--- | :--- | :--- |
| `entry/SaveEntryUseCase.kt` | Single shared save path for both the main app and widgets. Awaits real DataStore settings & Room categories before parsing, routes loans to `loans` and expenses/allowances to `transactions`, and provides `parseForConfirmation()` for the widget confirmation bar. | Held by `AppContainer`; called by `MeBudgetViewModel`, `QuickLogActivity`, `QuickLogWidgetActionReceiver`. |
| `entry/SaveEntryResult.kt` | Sealed result type (`Saved.Transaction`, `Saved.Loan`, `NoAmount`, `Failed`). | Returned by `SaveEntryUseCase`; handled by `MeBudgetViewModel` and `QuickLogWidgetActionReceiver`. |
| `entry/ParsedConfirmation.kt` | Parsed preview snapshot returned for the inline widget confirmation bar. | Returned by `SaveEntryUseCase.parseForConfirmation`; used by `QuickLogActivity`. |
| `parser/TriggerDictionary.kt` | Offline keyword dictionary: expense/allowance/loan triggers, `loanTakenCueWords`, currency aliases & `spokenCurrencyWords`, `usdCoinUnits`, `amountMultiplierWords` (`k`, `grand`, `m`, `million`, `lakh`, `crore`), `wordNumbers`, and 10 starter category templates. | Used by `TransactionParser`, `VoiceTranscriptSanitizer`, `OnboardingScreen`, `MeBudgetViewModel`. |
| `parser/CategoryKeywordIndex.kt` | Precomputed normalized keyword lists + exact-match map built once per category list update so typing stays fast. | Used by `TransactionParser` and `MeBudgetViewModel`. |
| `parser/FuzzyMatcher.kt` | Rolling 1D Levenshtein edit distance with length-difference early exit for typo-tolerant categorization. | Used by `TransactionParser`. |
| `parser/TransactionParser.kt` | Offline NLP parser: extracts amounts (multi-number scoring, `k`/`grand`/`m`/`lakh`/`crore` multipliers, US coins/cents/quarters → `USD`), detects currency overrides, routes any `"loan"` utterance to `LOAN` (`GIVEN` vs `TAKEN`), extracts person names, and runs 2-pass exact+fuzzy categorization. | Used by `SaveEntryUseCase`, `MeBudgetViewModel` (debounced preview & edit draft). |
| `voice/VoiceTranscriptSanitizer.kt` | Strips STT-injected `$`, `€`, `£` symbols from `SpeechRecognizer` output unless an explicit spoken currency word is present. | Called by `OnDeviceVoiceManager`. |
| `voice/OnDeviceVoiceManager.kt` | Hardened wrapper around Android 12+ `SpeechRecognizer.createOnDeviceSpeechRecognizer()` with 3s silence auto-finalize, silent-session crash/ANR guard, session IDs, deferred cleanup, and `cancel()`. | Used by `MainActivity` and `QuickLogActivity`. |
| `cycle/BillingCycleHelper.kt` | Computes billing cycle ranges (`1–28` reset day), recent 3-month cycle lists, and mid-month onboarding prompt eligibility. | Used by `MeBudgetViewModel`. |
| `cycle/LoanReminderHelper.kt` | Decides when to show the dismissible reset-day reminder banner inside **Budget → Loans**. | Used by `MeBudgetViewModel`. |
| `security/AppLockManager.kt` | Native `BiometricPrompt` (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`) plus boot-count/screen-off unlock session tracking. | Used by `MainActivity` and `MeBudgetApp`. |

### Utilities (`app/src/main/java/com/mebudget/app/util/`)
| File | Role | Connections |
| :--- | :--- | :--- |
| `AppLinks.kt` | Central URL constants for the GitHub repo, live web Privacy Policy (`https://mebudget-privacypolicy.vercel.app/`), and suggestions email (`Zilevointeractives@gmail.com`). | Used by `PrivacyAboutScreen`. |
| `AppLogger.kt` | Privacy-safe local Logcat logger (logs event names and non-sensitive metadata only, never amounts/notes). | Used across activities, ViewModel, voice manager, and lock receiver. |

### UI State, ViewModel & Formatting (`app/src/main/java/com/mebudget/app/ui/`)
| File | Role | Connections |
| :--- | :--- | :--- |
| `Formatters.kt` | `MeBudgetOptions` (12 currencies, 7 UI locales, 8 voice locales, 3 theme modes) and cached `Formatters` (`ThreadLocal<NumberFormat>` + `ConcurrentHashMap<Locale, DateTimeFormatter>`). | Used across UI screens, dialogs, `MeBudgetViewModel`, and `QuickLogActivity`. |
| `MeBudgetViewModel.kt` | Reactive coordinator connecting DAOs, DataStore, `SaveEntryUseCase`, `TransactionParser`, CSV helpers, and `QuickLogWidgetUpdater`. Exposes 7 narrow `StateFlow`s + debounced off-main preview (`90ms`). | Observed by `MainActivity` and passed down as immutable states. |
| `state/AppShellUiState.kt` | Navigation flags, settings, categories map, open dialog states, and snackbar notice. | Collected at root of `MainActivity`. |
| `state/EntryDockUiState.kt` | Typing text, listening flag, and partial voice transcript. | Collected strictly inside `QuickEntryDock` / `HomeScreen`. |
| `state/HomeUiState.kt` | Current cycle totals, Today & Yesterday lists, past-entries flag, and mid-month cycle prompt flag. | Collected strictly inside `HomeScreen`. |
| `state/BudgetUiState.kt` | Selected cycle totals, category summaries, foreign currencies/rates, loans, and reset-day reminder state. | Collected strictly inside `SummaryScreen`. |
| `state/AllExpensesUiState.kt` | Search query and off-main grouped day buckets. | Collected strictly while `AllExpensesScreen` is open. |
| `state/DayExpenseGroup.kt` | Single date section model (`dateEpochDay`, `headerLabel`, `transactions`). | Used in `AllExpensesUiState` & `AllExpensesScreen`. |
| `state/SettingsUiState.kt` | Settings snapshot, category count, and last-10 deleted entries. | Collected strictly inside `SettingsScreen`. |

### UI Screens & Components (`app/src/main/java/com/mebudget/app/ui/`)
| File | Role | Connections |
| :--- | :--- | :--- |
| `onboarding/OnboardingScreen.kt` | 2-step first-launch setup: base currency picker (12 currencies) + starter category template selector (10 templates + custom). | Launched by `MainActivity` when `onboardingComplete == false`. |
| `home/HomeScreen.kt` | Minimal default **Log** screen: cycle balance header, animated `PreviewConfirmCard`, keyed lazy Today list, expandable Yesterday list, and link to All expenses. | Receives `HomeUiState` from `MainActivity`. |
| `history/AllExpensesScreen.kt` | Full searchable, date-grouped history screen with edit & swipe-to-delete. | Opened from `HomeScreen` or `SummaryScreen` via `MeBudgetViewModel`. |
| `summary/SummaryScreen.kt` | **Budget** tab with 50/50 animated `Expenses \| Loans` switcher, 3-month cycle tabs, foreign exchange rate prompt, cascading 2-column category cards, **To receive / To give back / Settled** loan checklists, and reset-day reminder banner. | Receives `BudgetUiState` from `MainActivity`. |
| `templates/TemplatesScreen.kt` | Manage category templates, monthly caps, accent swatches, and keyword chips. | Opened from `SummaryScreen` or `SettingsScreen`. |
| `settings/SettingsScreen.kt` | Single-page non-scrollable Settings screen: important budget/lock/backup controls on top, compact theme/language/autocorrect tiles below, and **Privacy, source & feedback** row at bottom. | Receives `SettingsUiState` from `MainActivity`. |
| `settings/PrivacyAboutScreen.kt` | Offline Privacy Policy screen with GitHub link, web Privacy Policy link, and suggestions email (`ACTION_SENDTO`). | Opened from `SettingsScreen` via `MainActivity`. |
| `components/CoffeePaperBackground.kt` | Procedural coffee-stained paper background rasterized once into an offscreen `ImageBitmap` per `(size, isDark)`. | Wraps root content in `MainActivity`. |
| `components/QuickEntryDock.kt` | Shared bottom typing & mic dock pinned across all screens, with inverted slide-up Undo notice bar. | Mounted in `MainActivity`'s `Scaffold.bottomBar`. |
| `components/PreviewConfirmCard.kt` | Live parsed preview card with **Delete/Discard** trash button, **Edit**, and **Save** actions (supports Expense, Allowance, Loan to receive/give back). | Shown inside `HomeScreen`. |
| `components/VoiceBar.kt` | Live voice capture bar with draw-phase animated level bars, Cancel, and Confirm. | Shown in `QuickEntryDock` and `QuickLogActivity`. |
| `components/SwipeableTransactionRow.kt` | Swipe-left-to-delete transaction row with red reveal background and tap-to-edit. | Used in `HomeScreen` and `AllExpensesScreen`. |
| `components/AddEditCategoryDialog.kt` | Create/edit/delete category budgets with interactive keyword chips and named color swatches. | Opened from `MainActivity`. |
| `components/AddEditLoanDialog.kt` | Create/edit/delete loans with **Lent (To receive)** / **Borrowed (Give back)** toggle and currency chips. | Opened from `MainActivity`. |
| `components/EditEntryDialog.kt` | Edit or delete saved transactions and unsaved preview drafts (with Loan direction toggle when type = `LOAN`). | Opened from `MainActivity`. |
| `components/ExchangeRateDialog.kt` | Enter per-cycle foreign currency → default currency exchange rate. | Opened from `MainActivity`. |
| `theme/Color.kt` | Coffee Paper (light), Dark Espresso (dark), stain tints, and named `CategorySwatches`. | Used by `Theme.kt` and components. |
| `theme/Type.kt` | Offline bundled typography (`Crimson Pro`, `PT Sans`, `IBM Plex Mono` with tabular numerals). | Used by `Theme.kt`. |
| `theme/Shape.kt` | Crisp rounded shape scale. | Used by `Theme.kt`. |
| `theme/Theme.kt` | `MeBudgetTheme` wiring Material 3 light/dark color schemes, typography, and shapes. | Used by `MainActivity` and `QuickLogActivity`. |
| `theme/MeBudgetIcons.kt` | Custom sharp-stroke vector icon set (zero `material-icons-extended` dependency). | Used across all screens and components. |

### Home-Screen Widgets (`app/src/main/java/com/mebudget/app/widget/`)
| File | Role | Connections |
| :--- | :--- | :--- |
| `WidgetStyle.kt` | Enum: `APP_THEME`, `MINIMAL_LIGHT`, `MINIMAL_DARK`. | Shared by providers, renderer, updater. |
| `WidgetFormFactor.kt` | Enum: `BAR_4X1`, `SQUARE_2X2`. | Shared by providers, renderer, updater. |
| `QuickLogActions.kt` | Action strings and unique `PendingIntent` request codes (`1001–1004`). | Used by renderer, activity, receiver. |
| `WidgetLocaleHelper.kt` | Builds localized `Context` and detects RTL from `uiLanguageTag`. | Used by `QuickLogWidgetRenderer`. |
| `PendingWidgetDraft.kt` | Data model for the single pending entry awaiting tick/cross confirmation on widgets. | Stored by `PendingWidgetDraftStore`. |
| `PendingWidgetDraftStore.kt` | `SharedPreferences`-backed store with synchronized `consumeIfMatching()` so double-tapping tick never saves twice. | Used by `QuickLogActivity`, `BaseQuickLogWidgetProvider`, `QuickLogWidgetUpdater`, `QuickLogWidgetActionReceiver`. |
| `BaseQuickLogWidgetProvider.kt` | Shared `AppWidgetProvider` reading settings + pending draft via `goAsync()` on `Dispatchers.IO`. | Subclassed by all 6 widget providers. |
| `QuickLogWidgetProvider.kt` | `4×1` horizontal widget (App theme). | Registered in `AndroidManifest.xml`. |
| `QuickLogLightWidgetProvider.kt` | `4×1` horizontal widget (Minimal White). | Registered in `AndroidManifest.xml`. |
| `QuickLogDarkWidgetProvider.kt` | `4×1` horizontal widget (Minimal Black). | Registered in `AndroidManifest.xml`. |
| `QuickLogSquareWidgetProvider.kt` | `2×2` square widget (App theme). | Registered in `AndroidManifest.xml`. |
| `QuickLogSquareLightWidgetProvider.kt` | `2×2` square widget (Minimal White). | Registered in `AndroidManifest.xml`. |
| `QuickLogSquareDarkWidgetProvider.kt` | `2×2` square widget (Minimal Black). | Registered in `AndroidManifest.xml`. |
| `QuickLogWidgetRenderer.kt` | Builds idle and confirmation-bar `RemoteViews` using API 31+ `setColorStateList` light/dark pairs, LTR/RTL layouts, and distinct immutable `PendingIntent`s. | Called by `BaseQuickLogWidgetProvider` and `QuickLogWidgetUpdater`. |
| `QuickLogWidgetUpdater.kt` | Refreshes all active instances across all 6 widget providers. | Called by `MeBudgetViewModel`, `QuickLogActivity`, and `QuickLogWidgetActionReceiver`. |
| `QuickLogActivity.kt` | Translucent write-only sheet over the home screen (skips App Lock). Parses typed or spoken entry, stages `PendingWidgetDraft`, updates all widgets to show the confirmation bar, and finishes. Includes delete/discard button. | Launched from widget PendingIntents; uses `OnDeviceVoiceManager`, `SaveEntryUseCase`, `PendingWidgetDraftStore`, `QuickLogWidgetUpdater`. |
| `QuickLogWidgetActionReceiver.kt` | `BroadcastReceiver` handling **✓ Confirm** (atomic save via `SaveEntryUseCase` + `"Saved"` toast) and **✕ Discard** (clear draft), then resets all widgets to idle. | Registered in `AndroidManifest.xml`. |

### Resources (`app/src/main/res/`)
- `drawable/` — Adaptive launcher icons (`ic_launcher_*`), widget icons (`ic_widget_app_logo`, `ic_widget_edit_note`, `ic_widget_mic`, `ic_widget_check`, `ic_widget_close`), and tintable widget shapes (`widget_bg_surface`, `widget_bg_field`, `widget_bg_mic`, `widget_bg_action`).
- `layout/` — 14 widget `RemoteViews` layouts: `4×1` & `2×2` idle/confirm LTR/RTL layouts plus 6 static launcher previews (App, Minimal White, Minimal Black).
- `xml/` & `xml-v36/` — `locales_config.xml`, `data_extraction_rules.xml`, and 6 widget provider metadata files (`home_screen` on API 31–35, `home_screen|not_keyguard` on API 36+).
- `values*/strings.xml` — 7 locales: `en-US`, `en-GB`, `fr`, `de`, `es`, `ar` (RTL), `ur` (RTL).
- `values/themes.xml` & `values-night/themes.xml` — Light/Dark splash themes and translucent `Theme.MeBudget.QuickLog`.
- `font/` — Offline SIL-OFL fonts (`crimson_pro_semibold.ttf`, `pt_sans_regular.ttf`, `pt_sans_bold.ttf`, `ibm_plex_mono_regular.ttf`, `ibm_plex_mono_bold.ttf`).

### Unit Tests (`app/src/test/java/com/mebudget/app/`)
| File | What It Verifies |
| :--- | :--- |
| `domain/parser/TransactionParserTest.kt` | Dictionary size, fuzzy matching, auto-categorization, multi-number price scoring, `"loan"` routing + `GIVEN`/`TAKEN` directions, `k`/`grand`/`m` multipliers, and US coins/cents/quarters. |
| `domain/voice/VoiceTranscriptSanitizerTest.kt` | Strips STT-injected `$`/`£`/`€` unless a currency word is explicitly spoken. |
| `domain/entry/SaveEntryUseCaseTest.kt` | End-to-end save path (expense, allowance, lent/borrowed loans, foreign currency, uncategorized, autocorrect on/off, cold-start await, `parseForConfirmation`, DB failure). |
| `domain/cycle/BillingCycleHelperTest.kt` | Cycle range math, custom reset days, and mid-month prompt logic. |
| `domain/cycle/LoanReminderHelperTest.kt` | Reset-day and carried-over pending loan reminder visibility/dismissal. |
| `data/backup/CsvBackupTest.kt` | Formula-injection neutralization, header validation, import dedup, and missing-category creation. |

### Root, Schemas & Docs
- `app/schemas/.../{2,3,4}.json` — Exported Room SQLite schema snapshots for migration verification.
- `app/build.gradle.kts`, `build.gradle.kts`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties` — Gradle & version catalog (`compileSdk = 36`, `minSdk = 31`, `targetSdk = 35`, R8 full mode, `profileinstaller`).
- `docs/PRD.md`, `docs/PLAY_STORE_SHIPPING_PLAN.md`, `docs/privacy-policy.md`, `docs/meBudget-presentation.pptx`, `docs/PROJECT_MAP.md` — Product, shipping, legal, presentation, and architecture docs.
- `privacy-policy/index.html` — Standalone Vercel-ready privacy policy page.
- `README.md` — Repository overview and quick start.
