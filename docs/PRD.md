# Product Requirements Document (PRD): Me Budget

**Version:** 1.0  
**Platform:** Native Android (Kotlin, Jetpack Compose, Room/SQLite)  
**Target Release APK Size:** 4–8 MB (strictly under 8–12 MB)  
**Core Goal:** Ultra-fast, 100% offline personal expense & allowance logging designed to complete a full entry within a **20–30 second window** (e.g., paying at a stand and logging while walking to your table).

---

## 1. Product Vision & Non-Negotiables

* **Zero Network / 100% Offline:** The `INTERNET` permission is strictly omitted from `AndroidManifest.xml`. All data stays on the phone. No accounts, no logins, no cloud sync, no telemetry.
* **Sub-Second Startup & 20–30s Logging Flow:** Cold start under **~600 ms** by using manual Dependency Injection (no Hilt/Dagger reflection), lazy database initialization, and landing directly on the Quick Entry screen with both **Voice** and **Text** inputs immediately ready.
* **Ultra-Lightweight Footprint:** Achieved via Native Kotlin, Jetpack Compose, Android's built-in SQLite (Room), Android's built-in on-device speech recognizer (**0 MB** added), R8 full-mode shrinking, resource shrinking, and Material Core vector icons (no `material-icons-extended`).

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

### 3.1 Fast Startup & 20–30 Second Logging Flow
1. **Instant Home Screen:** App opens directly to Quick Entry (after optional Biometric unlock if enabled).
2. **Dual Input Always Ready:**
   * **Text Input Bar:** Tap and type (e.g., `450 lunch uni`) and hit Enter.
   * **Voice Input Button:** Tap mic to open a Gemini-style live audio/upload bar.
3. **Voice Confirmation Mechanics:**
   * **Manual Send:** Tap the **OK / Confirm** button on the audio bar as soon as you finish speaking.
   * **3-Second Auto-Finalize:** If there are **3 seconds of silence / no input**, the app automatically stops listening and transcribes the speech.
4. **Preview & Confirm Card:** Displays parsed **Amount**, **Currency**, **Type (Expense / Allowance)**, **Category**, and **Note**. One tap on **Save** commits it to SQLite.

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

### 3.4 Expense-First + Optional Allowances
* **Everything Budget + Category Budgets:** Every expense logs to the master `transactions` table (your **Everything Budget**) and links to a category template (e.g., *University*, *Football / Sports*, *Petrol*, *Leisure*).
* **Non-Rigid Allowances:** Users can optionally log incoming allowances/money (e.g., *"got 15000 allowance"*) to view Net Remaining Balance alongside total expenses.

### 3.5 Multi-Currency & Offline Conversion
* **Default Currency:** Selected on first launch (e.g., `PKR`, `USD`, `EUR`, `GBP`, `AED`, `SAR`).
* **Foreign Currency Logging:** If a user logs another currency (e.g., *"spent 1 USD coffee"* while default is `PKR`), it is stored separately with its original `amount` and `currencyCode`.
* **User-Entered Exchange Rate:** When viewing the **Monthly Summary / Income Report**, if foreign-currency transactions exist without a saved rate for that cycle, the app prompts the user to enter their exchange rate (e.g., `1 USD = 278 PKR`). The rate is saved locally for that cycle (editable anytime) and used to compute converted totals.

### 3.6 Budget Cycles & History
* **Default Reset:** 1st of every month (**1st to 1st**).
* **Mid-Month Onboarding Prompt:** If the user first launches on a day other than the 1st (e.g., the 15th), the app logs normally until the 1st, then asks: *"Switch to a 15th–15th cycle, or stay on 1st–1st?"*
* **Custom Reset Day:** Users can set any reset day (`1–28`, e.g., **5th to 5th**) in Settings at any time.
* **History:** Retains at least the **previous 3 months** (and scales effortlessly to years in SQLite), browsable **Month-wise**, **Category-wise**, and **Spending-wise**.

### 3.7 Local Backup & Portability (CSV)
* **Export:** Saves a clean `.csv` file locally to `Downloads/MeBudget/` via Android's Storage Access Framework (SAF).
* **Import / Restore:** Users can send the `.csv` to another phone (Quick Share, Bluetooth, etc.) and open it inside **Me Budget**. The importer validates headers, creates any missing categories, deduplicates identical entries (`timestamp + amount + rawText`), and restores the data into Room.

### 3.8 Optional Built-In App Lock
* **Toggleable in Settings:** **OFF by default** for maximum speed; users can enable **App Lock** in Settings.
* **Mechanism:** Uses Android's native `BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (supports Fingerprint, Face Unlock, and Device PIN/Pattern fallback) with zero custom password storage.

---

## 4. Database Schema (Room / SQLite)

```kotlin
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,                  // e.g., "University", "Football", "Petrol", "Leisure"
    val keywords: String,              // comma-separated: "uni,university,canteen,جامعہ"
    val monthlyLimit: Double? = null,  // optional category cap
    val colorHex: String               // e.g., "#4CAF50"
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
```

---

## 5. Project Folder Structure

```text
app/
├── src/main/
│   ├── AndroidManifest.xml                  # RECORD_AUDIO only; NO INTERNET permission
│   ├── res/
│   │   ├── values/strings.xml               # en-US (default)
│   │   ├── values-en-rGB/strings.xml        # en-GB
│   │   ├── values-fr/strings.xml            # French
│   │   ├── values-de/strings.xml            # German
│   │   ├── values-es/strings.xml            # Spanish
│   │   ├── values-ar/strings.xml            # Arabic (RTL)
│   │   └── values-ur/strings.xml            # Urdu (RTL)
│   └── java/com/mebudget/app/
│       ├── MeBudgetApp.kt                   # Lightweight Application + lazy AppContainer
│       ├── MainActivity.kt                  # Single-activity Compose host + Biometric gate
│       ├── data/
│       │   ├── local/
│       │   │   ├── MeBudgetDatabase.kt
│       │   │   ├── CategoryDao.kt
│       │   │   ├── TransactionDao.kt
│       │   │   ├── ExchangeRateDao.kt
│       │   │   └── Entities.kt
│       │   ├── prefs/
│       │   │   └── SettingsDataStore.kt     # Currency, cycle day, languages, autocorrect, appLock
│       │   └── backup/
│       │       ├── CsvExporter.kt
│       │       └── CsvImporter.kt
│       ├── domain/
│       │   ├── parser/
│       │   │   ├── TransactionParser.kt
│       │   │   └── FuzzyMatcher.kt
│       │   ├── voice/
│       │   │   └── OnDeviceVoiceManager.kt  # SpeechRecognizer + 3s silence timeout
│       │   ├── security/
│       │   │   └── AppLockManager.kt        # BiometricPrompt wrapper
│       │   └── cycle/
│       │       └── BillingCycleHelper.kt    # 1st-to-1st vs custom day math & 3-month history
│       └── ui/
│           ├── theme/
│           ├── components/
│           │   ├── VoiceBar.kt              # Gemini-style audio bar + manual OK button
│           │   ├── PreviewConfirmCard.kt
│           │   └── ExchangeRateDialog.kt
│           ├── home/                        # Fast Quick Entry + Today's logs
│           ├── summary/                     # Everything & Category breakdown + 3-month switcher
│           ├── templates/                   # Edit categories, caps & multilingual keywords
│           └── settings/                    # Languages, autocorrect, cycle day, app lock, CSV
└── build.gradle.kts
```
