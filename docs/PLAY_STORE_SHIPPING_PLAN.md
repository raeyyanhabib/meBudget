# meBudget — End-to-End Google Play Store Shipping Plan

This roadmap takes **meBudget** from its current source code to a live, verified release on the Google Play Store — tailored to its **100% offline / zero `INTERNET` permission** architecture and **4–8 MB APK** target.

---

## Phase 1: Local Development Environment & First Build (Day 1)

1. **Install Android Studio Ladybug (or newer)**
   - Bundle **JDK 17** (Android Studio includes JetBrains Runtime 17/21; verify `Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK = 17`).
   - Open SDK Manager and install:
     - **Android SDK Platform 35** (API 35)
     - **Android SDK Build-Tools 35.x**
     - **Android SDK Platform-Tools**
     - **Android Emulator** (API 34 or 35 image) if testing without a physical phone.
2. **Open & Sync**
   - Open `d:\Personal\Projects\meBudget` in Android Studio.
   - Let Gradle sync (`8.11.1`) and download dependencies. If `gradlew` / `gradle-wrapper.jar` are missing locally, run **File → Sync Project with Gradle Files** or `gradle wrapper --gradle-version 8.11.1` once.
3. **Compile & Run Unit Tests**
   - Run `./gradlew testDebugUnitTest` (or run `TransactionParserTest` inside Android Studio).
   - Run `./gradlew assembleDebug` and launch on an Android 12+ (API 31+) device.

---

## Phase 2: QA, Offline Voice, RTL & Edge-Case Verification (Days 2–4)

Run this checklist on at least one physical Android 12+ phone (**with Airplane Mode ON**):

- [ ] **First-launch onboarding:** Step 1 shows the one-line offline privacy promise and requires selecting a base currency; Step 2 selects starter category templates.
- [ ] **Cold start speed & headers:** Opens directly to **Log** (< ~600 ms); no "Offline" badge appears anywhere; **meBudget**, **Monthly summary**, and **Settings** are identically centered at the top.
- [ ] **Global Quick Entry dock:** Typing bar + mic appear across all tabs; tapping them from **Budget** or **Settings** jumps straight to **Log**.
- [ ] **Text quick entry & slide-up Undo:** Type `450 lunch uni` → Preview card appears only after a digit is entered → Save commits to Today's list and slides the inverted-contrast **Undo** bar underneath without blocking the input bar.
- [ ] **Swipe-to-delete & last-10 recovery:** Swipe left on any expense to reveal the red bin and delete → Undo snackbar restores it; **Settings → Recently deleted** restores any of the last 10 deleted entries.
- [ ] **Expandable Yesterday & All expenses:** Down-arrow under Today expands Yesterday inline; **See all expenses** opens the searchable, date-grouped archive for editing/deleting any past entry.
- [ ] **Voice quick entry (Airplane Mode):**
  - Tap Mic → `RECORD_AUDIO` permission prompt works.
  - Speak → live waveform & partial text appear; confirm manually or wait for 3s silence auto-finalize; verify silent tap (saying nothing) exits cleanly without crashing.
  - Test when an offline language pack is **not** installed → verify the Voice settings shortcut opens cleanly.
- [ ] **Fuzzy matching & multi-number parsing:** Test `univrsity`, `fotbal`, and strings with clock times like `9:15 am 450 coffee` with Autocorrect **ON** and **OFF**.
- [ ] **Budget tab (50/50 tabs, Loans & cascading cards):** Switch between **Expenses** and **Loans**; tap **Categories** dropdown to verify 2-column cards cascade smoothly (fill bars only on capped categories, full-width **Uncategorized** card when odd); log `"loaned 1500 to Ali"` and test the Loans checklist.
- [ ] **Allowances & multi-currency:**
  - Log `got 15000 allowance` → verifies `+` prefix and Net remaining math.
  - Log `1 USD coffee` → switch to **Budget** tab → verify foreign currency rate card prompts for `1 USD = ? PKR`, saves per cycle, and updates totals.
- [ ] **3-month history switcher & single-page Settings:** Switch between months, change Reset Day (`1–28`), and verify Settings fits cleanly on one page without scrolling.
- [ ] **RTL & Localization:** Test all 7 locales (`en-US`, `en-GB`, `fr`, `de`, `es`, `ar`, `ur`); verify mirroring, padding, and crisp font legibility in Arabic & Urdu.
- [ ] **Session-aware Biometric App Lock:** Enable in Settings, close/reopen while screen stays on (remains unlocked), then turn screen off and reopen → verify Fingerprint / Device PIN prompt.
- [ ] **CSV Export & Import (SAF):** Export to `Downloads`, delete entries, re-import the CSV → verify entries restore and re-importing again deduplicates identically.
- [ ] **Themes:** Verify both **Light (Coffee paper)** and **Dark (Espresso)** themes (plus `System` auto-follow) across all screens and dialogs.

---

## Phase 3: Size Audit & Zero-Network Guarantee (Day 5)

1. **Build Release Bundle & APK**
   - `./gradlew bundleRelease` → outputs `app/build/outputs/bundle/release/app-release.aab`
   - `./gradlew assembleRelease` → outputs `app/build/outputs/apk/release/app-release-unsigned.apk`
2. **Inspect Release APK Size**
   - Use **Android Studio → Build → Analyze APK...**
   - Target: **4–8 MB** (strictly under 12 MB).
   - Check bundled fonts (`res/font/` ≈ 878 KB), R8 shrinking, and confirm `material-icons-extended` is **not** present.
3. **Verify Merged Manifest Permissions (CRITICAL)**
   - In **Analyze APK**, open `AndroidManifest.xml` (or check `app/build/intermediates/merged_manifest/release/`).
   - Confirm **`android.permission.INTERNET` is NOT present** (check that no transitive dependency silently merged it).
   - Confirm only `RECORD_AUDIO` (plus standard internal/biometric permissions) is declared.
   - If a dependency ever tries to add `INTERNET`, block it explicitly with:
     ```xml
     <uses-permission android:name="android.permission.INTERNET" tools:node="remove" />
     ```
4. **Update Localized Strings**
   - Before launch, run a native review pass on `values-{fr,de,es,ar,ur}/strings.xml` so all new keys added to `values/strings.xml` are translated consistently across all 6 languages.

---

## Phase 4: Store Assets & Branding (Days 6–7)

Prepare these assets for Google Play Console:

| Asset | Spec | Notes |
| :--- | :--- | :--- |
| **App Icon** | `512 × 512 px` PNG (32-bit, no alpha) | Latte & Espresso ledger mark (`#6F4E37` bg, `#FAF6F1` mark) |
| **Feature Graphic** | `1024 × 500 px` PNG/JPEG | Clean headline: *"Log expenses in 20 seconds. 100% offline."* |
| **Phone Screenshots** | 4–8 images (`1080 × 2400` or `9:16`) | 1) Log screen (minimal), 2) Preview card active, 3) Live VoiceBar, 4) Monthly Summary, 5) Settings & CSV backup |
| **Short Description** | Max 80 chars | *"Ultra-fast offline expense & allowance logger with voice, CSV & zero tracking."* |
| **Full Description** | Max 4,000 chars | Highlight 20–30s flow, zero `INTERNET` permission, on-device voice, RTL support, multi-currency, and open-source transparency |

---

## Phase 5: Release Signing & Keystore Security (Day 8)

1. **Generate an Upload Keystore** (store it safely **outside** the repo — e.g., encrypted drive / password manager):
   ```powershell
   keytool -genkey -v -keystore mebudget-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mebudget-upload
   ```
2. **Never Commit Secrets:** Verify `*.jks`, `*.keystore`, and `keystore.properties` stay in `.gitignore`.
3. **Configure Release Signing in `app/build.gradle.kts`** via a local `keystore.properties` file:
   ```kotlin
   // keystore.properties (ignored by git):
   // storeFile=../keys/mebudget-upload.jks
   // storePassword=...
   // keyAlias=mebudget-upload
   // keyPassword=...
   ```
4. **Build Signed `.aab`:**
   ```powershell
   ./gradlew bundleRelease
   ```
   Test the signed bundle locally with `bundletool` or by uploading to **Internal Testing** first.

---

## Phase 6: Privacy Policy & Google Play Data Safety (Day 9)

Even an offline app **must** have a hosted Privacy Policy URL (required because `RECORD_AUDIO` is declared).

1. **Privacy Policy Ready in Repo:** Both `docs/privacy-policy.md` and standalone zero-JS `privacy-policy/index.html` already exist in the repo, stating clearly:
   - meBudget requests **no `INTERNET` permission**.
   - All transactions, categories, exchange rates, and preferences stay strictly on the user's device.
   - `RECORD_AUDIO` is used solely for Android's on-device speech recognizer; audio is never recorded, stored, or transmitted by meBudget.
   - CSV backups are created only when the user manually chooses **Export CSV** via Android's Storage Access Framework.
   - Zero ads, zero analytics, zero accounts, zero third-party SDKs.
2. **Host Free via Vercel or GitHub Pages:**
   - Deploy `privacy-policy/` on **Vercel** (zero-config static site) or enable **Settings → Pages** on GitHub for `raeyyanhabib/meBudget`.
3. **Google Play Data Safety Form Answers:**
   - *Does your app collect or share any of the required user data types?* → **No**
   - *Audio / Voice:* Not collected, not shared (processed ephemerally on-device by the OS speech recognizer).
   - *Financial info:* Stored locally on-device only; never leaves the device.
   - *App Category:* Finance.
   - *Content Rating:* Complete the IARC questionnaire (Everyone / 3+).
   - *Target Audience:* 13+ (or 18+ depending on preference — avoiding under-13 avoids Families Policy overhead).
   - *Ads declaration:* Contains **no ads**.

---

## Phase 7: Play Console Setup, Internal & Closed Testing (Days 10–25)

1. **Register Google Play Developer Account** ($25 one-time fee) and complete identity verification.
2. **Create App (`meBudget`)** and enable **Play App Signing** (upload your signed `.aab`).
3. **Internal Testing Track (Day 10–11):**
   - Upload `app-release.aab`, install on your own devices via Play link, verify update path, Room schema export, and voice/biometric behavior on the Play-signed build.
4. **Closed Testing Requirement (Days 11–25 — Required for Personal Accounts):**
   - Personal Play Console accounts created after Nov 2023 must run a **Closed Test with at least 12 opted-in testers for 14 continuous days** before applying for Production access.
   - Share your opt-in link with friends/classmates/peers using Android 12+ phones; collect feedback on logging speed, typo matching, and UI clarity.
   - Ship at least 1 bug-fix/polish build (`versionCode = 2`) during the 14-day window if feedback surfaces anything.

---

## Phase 8: Production Rollout & Post-Launch Maintenance (Day 26+)

1. **Apply for Production Access** after 14 continuous days of closed testing and summarize tester feedback in the Play Console form.
2. **Staged Rollout:**
   - Start at **10%** → monitor Android Vitals (crash rate, ANRs) for 48–72 hours.
   - Expand to **50%** → then **100%**.
3. **Tag the Release in Git:**
   ```powershell
   git tag -a v1.0.0 -m "meBudget v1.0.0 Play Store release"
   git push origin v1.0.0
   ```
4. **Post-Launch Routine:**
   - Keep `room.schemaLocation` JSON files committed in `app/schemas/` so future Room migrations (`version = 1 → 2 → 3 → ...`) can be tested safely.
   - Re-verify **merged `AndroidManifest.xml` has zero `INTERNET` permission** before every single release.
   - Link the public GitHub repo (`https://github.com/raeyyanhabib/meBudget`) inside your Play Store description so privacy-conscious users can inspect the code themselves.
