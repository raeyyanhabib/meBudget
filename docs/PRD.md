# Product Requirements Document (PRD): Me Budget

**Version:** 1.0  
**Platform:** Native Android (Kotlin, Jetpack Compose, Room/SQLite)  
**Target Release APK Size:** 4–8 MB (strictly under 8–12 MB)  
**Core Goal:** Ultra-fast, 100% offline personal expense & allowance logging designed to complete a full entry within a **20–30 second window** (e.g., paying at a stand and logging while walking to your table).

---

## 1. Product Vision & Non-Negotiables

* **Zero Network / 100% Offline:** The `INTERNET` permission is strictly omitted from `AndroidManifest.xml`. All data stays on the phone. No accounts, no logins, no cloud sync, no telemetry.
* **Sub-Second Startup & 20–30s Logging Flow:** Cold start under **~600 ms** by using manual Dependency Injection (no Hilt/Dagger reflection), lazy database initialization, and landing directly on the Quick Entry screen with both **Voice** and **Text** inputs immediately ready.
* **Ultra-Lightweight Footprint:** Achieved via Native Kotlin, Jetpack Compose, Android's built-in SQLite (Room), Android's built-in on-device speech recognizer (**0 MB** added), R8 full-mode shrinking, resource shrinking, `androidx.profileinstaller` (~32 KB), and custom stroke vector icons in `MeBudgetIcons.kt` (no `material-icons-core` or `material-icons-extended`).

---

## 2. Target Tech Stack & Build Configuration

| Layer | Technology | Why |
| :--- | :--- | :--- |
| **Language & UI** | Kotlin + Jetpack Compose (Material 3) | Fast UI iteration, native RTL support, ~3–6 MB release APK with R8 |
| **Database** | Room (SQLite) | Uses OS-bundled SQLite; instant offline queries & aggregations |
| **Preferences** | Jetpack DataStore (Preferences) | Lightweight async storage for settings & onboarding flags |
| **Offline Voice** | `SpeechRecognizer.createOnDeviceSpeechRecognizer()` | Built into Android 12+ (API 31+); **0 MB** APK overhead |
| **App Lock** | `androidx.biometric:biometric` | Native fingerprint / face / device PIN lock (~150 KB) |
| **DI** | Manual `AppContainer` | Zero runtime reflection, faster cold startup, smaller APK |
| **Min SDK** | `minSdk = 31` (Android 12+) | Guarantees on-device speech API and avoids legacy compat bloat |

### Key `app/build.gradle.kts` Flags
```kotlin
android {
    compileSdk = 36
    defaultConfig {
        minSdk = 31
        targetSdk = 35
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

---

## 3. Functional Requirements

### 3.1 Fast Startup, Onboarding & 20–30 Second Logging Flow
1. **2-Step First-Launch Onboarding:** Opens with a one-line offline privacy promise, requires choosing a base currency from 12 major currencies (`PKR`, `USD`, `EUR`, `GBP`, `AED`, `SAR`, `CAD`, `AUD`, `INR`, `TRY`, `MYR`, `JPY`), and lets users pick from 10 pre-built category templates (each with 18–19 trigger words) or add custom ones.
2. **Instant Home Screen:** Subsequent launches open directly to **Log** (after optional Biometric unlock if enabled and not yet unlocked in the current screen-on session).
3. **Global Quick Entry Dock:** Pinned across all post-onboarding screens (`Log`, `Budget`, `Settings`, `Templates`, `All expenses`). Tapping the typing bar or mic from any screen jumps straight to **Log**:
   * **Text Input Bar:** Type (e.g., `450 lunch uni` or `loaned 1500 to Ali`) and hit Done/Save.
   * **Voice Input Button:** Tap mic to open a live audio bar with **OK / Confirm** and **3-second silence auto-finalize** (with silent-mic ANR/crash protection).
4. **Delayed Preview & Inverted Undo Bar:** Preview card appears once at least one digit is typed, displaying parsed **Amount**, **Currency**, **Type (Expense / Allowance / Loan)**, **Category**, and **Note**. Saving or swipe-deleting triggers an inverted-contrast **Undo** bar directly underneath the Quick Entry dock, sliding the typing bar and mic upward so new entries can still be logged immediately.
5. **Expandable Yesterday & All Expenses:** **Today** stays focused on **Log**. An animated down-arrow expands **Yesterday** inline and leads to a searchable, date-grouped **All expenses** screen for viewing, editing, or swipe-deleting entries from any past date.
6. **Three Quick Log Home-Screen Widgets (4×2) with App Icon & Inline Confirmation Bar:** Three interchangeable widgets (all using `AppWidgetProvider` + `RemoteViews`) share the exact same behavior:
   * **Quick Log (App theme):** follows the in-app **Appearance** setting (`System`, `Light` Coffee Paper, `Dark` Espresso).
   * **Quick Log (Minimal White):** clean white with warm coffee undertones.
   * **Quick Log (Minimal Black):** plain black with warm coffee and white undertones.
   * Each widget shows a small **meBudget** logo icon at the start, an **"Add expense"** field button, and a **mic** button — **zero saved data while idle**. After typing or speaking an entry in `QuickLogActivity`, the entire widget switches into an inline **confirmation bar** displaying the parsed amount/category (or loan), the note text, a **tick (✓)** button to save atomically, and a **cross (✕)** button to discard. Both work without unlocking App Lock and stay off the lock screen on API 36+ (`home_screen|not_keyguard`).

### 3.2 Localization & Voice Languages
* **6 UI Display Languages (with variants):**
  1. English (`en-US`, `en-GB`)
  2. French (`fr`)
  3. German (`de`)
  4. Urdu (`ur`, RTL layout) & Urdu/Hindi (Roman/Hinglish keyword support)
  5. Spanish (`es`)
  6. Arabic (`ar`, RTL layout)
* **Decoupled Voice Language:** Users can pick their **Voice Recognition Language** independently from the **UI Language** (e.g., English UI with `ur-PK` or `en-PK` speech input).
* **Offline Pack Check:** If the selected OS offline speech pack is not downloaded on the device, the app prompts the user with a one-tap shortcut to Android's Voice Input settings and seamlessly allows typing in the meantime.

### 3.3 Spelling Tolerance & Autocorrect
* **Fuzzy Category Matching:** Uses Levenshtein edit-distance matching so minor typos or offline speech mishearings (e.g., `"univrsity"`, `"fotbal"`, `"petrl"`) still map to the right template.
* **Autocorrect Toggle:** **ON by default** in Settings. When ON, recognized template words are cleanly normalized; when OFF, raw transcribed/typed text is preserved verbatim.

### 3.4 Expense-First, Allowances, Budget Cards & Friend Loans
* **Everything Budget + 2-Column Category Cards:** Every expense logs to the `transactions` table and links to a category template (e.g., *University*, *Sports*, *Travelling*, *Food & Dining*). On **Budget**, a full-width 50/50 `Expenses | Loans` bar switches between cycle spending and friend loans. Tapping **Categories** cascades 2-column rectangular category cards downward with spring physics; fill bars appear only when a monthly cap is set, and an odd final **Uncategorized** card spans the full row at the same height.
* **Non-Rigid Allowances:** Users can optionally log incoming allowances (e.g., *"got 15000 allowance"*) to view Net Remaining Balance alongside total expenses.
* **Friend Loans Checklist (Lent & Borrowed + Reset-Day Reminder):** Any entry containing `"loan"` (e.g., *"loan 500 to Ali"*, *"loaned 1500 to Ali"*, *"borrowed 2000 from Sara"*, *"took loan 1000 from Ahmed"*) always routes to `loans` inside **Budget → Loans** — never into Expenses. Tracks both **To receive** (`GIVEN`) and **To give back** (`TAKEN`) with repayment checkboxes, `returnedAt` timestamps, and a dismissible **reset-day reminder** card listing pending loans to give and receive each cycle.

### 3.5 Multi-Currency & Offline Conversion
* **Default Currency:** Selected on first launch from 12 major currencies (`PKR`, `USD`, `EUR`, `GBP`, `AED`, `SAR`, `CAD`, `AUD`, `INR`, `TRY`, `MYR`, `JPY`). Text/voice parsing currently recognizes 6 currency aliases (`USD`, `EUR`, `GBP`, `PKR`, `AED`, `SAR`).
* **Foreign Currency Logging:** If a user logs another currency (e.g., *"spent 1 USD coffee"* while default is `PKR`), it is stored separately with its original `amount` and `currencyCode`.
* **User-Entered Exchange Rate:** When viewing the **Monthly Summary / Income Report**, if foreign-currency transactions exist without a saved rate for that cycle, the app prompts the user to enter their exchange rate (e.g., `1 USD = 278 PKR`). The rate is saved locally for that cycle (editable anytime) and used to compute converted totals.

### 3.6 Budget Cycles & History
* **Default Reset:** 1st of every month (**1st to 1st**).
* **Mid-Month Onboarding Prompt:** If the user first launches on a day other than the 1st (e.g., the 15th), the app logs normally until the 1st, then asks: *"Switch to a 15th–15th cycle, or stay on 1st–1st?"*
* **Custom Reset Day:** Users can set any reset day (`1–28`, e.g., **5th to 5th**) in Settings at any time.
* **History:** Retains at least the **previous 3 months** (and scales effortlessly to years in SQLite), browsable **Month-wise**, **Category-wise**, and **Spending-wise**.

### 3.7 Local Backup, Undo Recovery & Portability (CSV)
* **Recently Deleted Recovery:** Deleting a transaction stores a snapshot in `deleted_transactions` (trimmed to the last 10 entries), recoverable anytime from **Settings → Recently deleted** with foreign-key-safe category validation.
* **Export:** Saves a clean `.csv` file locally via Android's Storage Access Framework (SAF) with OWASP formula-injection neutralization (`=`, `+`, `-`, `@`, `\t`, `\r`).
* **Import / Restore:** Users can send the `.csv` to another phone (Quick Share, Bluetooth, etc.) and open it inside **meBudget**. The importer validates headers, un-escapes neutralized cells, creates any missing categories, deduplicates identical entries (`timestamp + amount + rawText`), and restores the data into Room.

### 3.8 Optional Built-In App Lock, Themes & Privacy Page
* **Single-Page Settings:** Important budget, biometric lock, and CSV backup actions sit at the top; compact **Appearance** (`System` / `Light` Coffee Paper / `Dark` Espresso), **Display language**, **Voice language**, and **Autocorrect** controls sit below, followed by a single **Privacy, source & feedback** row opening the in-app **Privacy & About** page (GitHub link, live web Privacy Policy link, suggestions email `raeyyanhabib12@gmail.com`, and full offline privacy summary).
* **Mechanism:** Uses Android's native `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (OFF by default). Once unlocked, the session remains unlocked across app switches until the phone screen turns off (`ACTION_SCREEN_OFF`) or the device reboots (`BOOT_COUNT`). The Quick Log home-screen widget is write-only and intentionally bypasses App Lock without revealing any saved data.

---

## 4. Database Schema (Room v4 / SQLite)

Migrations `1 → 2` (`loans`), `2 → 3` (`deleted_transactions`), and `3 → 4` (`loans.direction`) are exported under `app/schemas/`.

```kotlin
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,                  // e.g., "University", "Sports", "Travelling", "Groceries"
    val keywords: String,              // comma-separated: "uni,university,canteen,جامعہ"
    val monthlyLimit: Double? = null,  // optional category cap
    val colorHex: String               // e.g., "#7C5A43"
)

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(
        entity = CategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("timestamp"), Index("categoryId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,                  // "EXPENSE" | "ALLOWANCE"
    val amount: Double,                // original amount
    val currencyCode: String,          // e.g., "PKR", "USD"
    val categoryId: Int?,              // null if uncategorized
    val rawText: String,               // original or autocorrected text
    val note: String,                  // cleaned note
    val timestamp: Long                // epoch millis
)

@Entity(tableName = "exchange_rates", primaryKeys = ["cycleKey", "fromCurrency"])
data class ExchangeRateEntity(
    val cycleKey: String,              // e.g., "2026-12"
    val fromCurrency: String,          // e.g., "USD"
    val toDefaultRate: Double          // e.g., 278.5
)

@Entity(
    tableName = "loans",
    indices = [Index("timestamp"), Index("isReturned")]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val personName: String,
    val amount: Double,
    val currencyCode: String,
    val note: String,
    val timestamp: Long,
    val isReturned: Boolean = false,
    val returnedAt: Long? = null,
    val direction: String = "GIVEN"    // "GIVEN" (lent) | "TAKEN" (borrowed)
)

@Entity(
    tableName = "deleted_transactions",
    indices = [Index("deletedAt")]
)
data class DeletedTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalId: Int,
    val type: String,
    val amount: Double,
    val currencyCode: String,
    val categoryId: Int?,
    val categoryName: String?,
    val rawText: String,
    val note: String,
    val timestamp: Long,
    val deletedAt: Long
)
```

---

## 5. Project Folder Structure

```text
app/
├── schemas/                                 # Exported Room SQLite schemas (v2, v3)
├── src/main/
│   ├── AndroidManifest.xml                  # RECORD_AUDIO only; NO INTERNET permission
│   ├── res/
│   │   ├── font/                            # Bundled SIL-OFL fonts (Crimson Pro, PT Sans, IBM Plex Mono)
│   │   ├── layout/                          # Static widget LTR/RTL & preview RemoteViews layouts
│   │   ├── mipmap-anydpi/                   # Adaptive & monochrome launcher icons
│   │   ├── values/                          # en-US strings & light/QuickLog themes
│   │   ├── values-night/                    # Dark Espresso & QuickLog themes
│   │   ├── values-{en-rGB,fr,de,es,ar,ur}/  # Localized strings (RTL for ar, ur)
│   │   ├── xml/                             # locales_config.xml, data_extraction_rules.xml, widget info
│   │   └── xml-v36/                         # API 36+ widget info (home_screen|not_keyguard)
│   └── java/com/mebudget/app/
│       ├── AppContainer.kt                  # Manual lazy DI container (incl. SaveEntryUseCase)
│       ├── MeBudgetApp.kt                   # Application + ACTION_SCREEN_OFF + debug StrictMode
│       ├── MainActivity.kt                  # AppCompatActivity + Compose host + Biometric gate
│       ├── data/
│       │   ├── local/                       # Entities, DAOs (SQL totals, LoanDao, DeletedDao), DB v3
│       │   ├── prefs/                       # SettingsDataStore & UserSettingsReader
│       │   └── backup/                      # CsvExporter & CsvImporter
│       ├── domain/
│       │   ├── entry/                       # SaveEntryUseCase & SaveEntryResult (shared save path)
│       │   ├── parser/                      # CategoryKeywordIndex, FuzzyMatcher, TriggerDictionary, TransactionParser
│       │   ├── voice/                       # OnDeviceVoiceManager (3s silence timeout, silent guard, cancel)
│       │   ├── security/                    # AppLockManager (BiometricPrompt + boot-count session)
│       │   └── cycle/                       # BillingCycleHelper
│       ├── widget/                          # QuickLogWidgetProvider, Renderer, Updater, Activity, Submitter
│       ├── util/
│       │   ├── AppLinks.kt                  # GitHub repo, live privacy policy URL & suggestions email
│       │   └── AppLogger.kt                 # Privacy-safe local Logcat logger
│       └── ui/
│           ├── Formatters.kt                # Cached NumberFormat & DateTimeFormatter helpers
│           ├── MeBudgetViewModel.kt         # Split @Immutable StateFlow VM + debounced preview
│           ├── state/                       # Narrow @Immutable UI state classes
│           ├── theme/                       # Coffee Paper & Dark Espresso palettes, shapes, fonts, icons
│           ├── components/                  # QuickEntryDock, CoffeePaperBackground (bitmap-cached), VoiceBar, dialogs
│           ├── onboarding/                  # 2-step base currency & category template picker
│           ├── home/                        # Minimal Log screen (keyed lazy Today & Yesterday)
│           ├── history/                     # Searchable, date-grouped All Expenses screen
│           ├── summary/                     # 50/50 Expenses|Loans, cascading 2-col Budget cards
│           ├── templates/                   # Edit categories, caps & keyword chips
│           └── settings/                    # Single-page Settings + PrivacyAboutScreen + Recently deleted
├── src/test/                                # JUnit tests (parser, SaveEntryUseCase, QuickLogSubmitter, cycle, CSV)
└── build.gradle.kts
docs/
├── PRD.md
├── PLAY_STORE_SHIPPING_PLAN.md
├── privacy-policy.md
└── meBudget-presentation.pptx
privacy-policy/
└── index.html
```
