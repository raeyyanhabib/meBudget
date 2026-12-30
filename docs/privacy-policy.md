# Privacy Policy — meBudget

**Effective Date:** December 26, 2026  
**Last Updated:** December 30, 2026  
**Application:** meBudget (`com.mebudget.app`)  
**Developer:** Raeyyan  
**Contact Email:** [Zilevointeractives@gmail.com](mailto:Zilevointeractives@gmail.com)  
**Source Code:** [github.com/raeyyanhabib/meBudget](https://github.com/raeyyanhabib/meBudget)

---

## Summary

**meBudget does not collect, store on external servers, transmit, sell, or share any personal or financial data.**

The app is built to operate **100% offline**. The `android.permission.INTERNET` permission is strictly omitted from the Android application manifest, which prevents the app from making network requests of any kind.

---

## 1. Data We Collect

**None.**

meBudget has no user accounts, no sign-in flows, no cloud synchronization, no analytics SDKs, no crash-reporting SDKs, no advertising networks, and no third-party tracking libraries.

All information you enter into meBudget — including expenses, allowances, friend loans, category templates, keywords, monthly caps, user-entered currency exchange rates, up to 10 recently deleted entries for local Undo recovery, and app preferences — is stored **exclusively on your device** using Android's local SQLite database (Room) and Jetpack DataStore.

---

## 2. Device Permissions & Features

meBudget only interacts with the minimum Android capabilities required for its optional features:

| Permission / Feature | Purpose | Data Leaves Device? |
| :--- | :--- | :--- |
| **`RECORD_AUDIO`** *(Optional)* | Used only when you tap the microphone button to dictate an expense or allowance using Android's built-in on-device speech recognizer (`SpeechRecognizer.createOnDeviceSpeechRecognizer()`). Audio is never recorded to disk or transmitted by meBudget. | **No** |
| **Biometric / Device Credential Lock** *(Optional, OFF by default)* | Uses Android's native `BiometricPrompt` (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`) to verify your fingerprint, face, or device PIN. meBudget never receives, stores, or accesses your biometric templates or PIN. | **No** |
| **Storage Access Framework (CSV Backup)** *(User-initiated)* | When you tap **Export CSV** or **Import CSV**, Android's system file picker lets you choose where to save or read a `.csv` file. meBudget only accesses the specific file you select. | **Only if you manually share the exported CSV** |
| **`INTERNET`** | **Not requested and strictly omitted.** meBudget cannot connect to the internet. | **No** |

---

## 3. On-Device Voice Processing & Quick Log Widget

If you choose to use voice logging:
- Speech recognition is delegated directly to Android's **on-device** speech recognition service (Android 12+, API 31+).
- If the required offline language pack is not installed on your phone, meBudget prompts you to open Android's Voice Input settings so you can install it, and lets you continue typing in the meantime.
- meBudget does not save raw audio recordings and does not send audio to any server operated by the developer.

**Home-Screen Quick Log Widgets (`4×1` & `2×2`, 3 Styles Each):**
- The optional home-screen widgets (**App theme**, **Minimal White**, and **Minimal Black** in `4×1` or `2×2` size) never display balances, totals, categories, history, or any saved data while idle.
- After you type or dictate a new entry, the widget temporarily switches into a confirmation bar showing only that single pending entry with **tick (✓)** and **cross (✕)** buttons before saving to local storage.
- They allow adding a new entry **without unlocking App Lock** and are marked `home_screen|not_keyguard` on Android 16+ (API 36+) so they cannot appear on the lock screen.
- You can also read a summary of this policy offline inside the app under **Settings → Privacy, source & feedback**.

---

## 4. Local Backups & Android System Backup

- **Manual CSV Export/Import:** Exported `.csv` files are saved solely to the location you choose on your device. If you later send that file to another device or cloud service (for example, via Quick Share, Bluetooth, or email), that transfer is initiated by you and governed by the receiving service's privacy policy.
- **Android Auto Backup:** Using Android's `dataExtractionRules` configuration in the manifest, Android itself may include local Room database and DataStore files in your personal Google account device backup or device-to-device transfer depending on your phone's system settings. You can disable this anytime in your device's **Settings → System → Backup**. The developer has zero access to your Android device backups.

---

## 5. Third-Party Services, Ads & Analytics

meBudget does **not** integrate:
- Advertising SDKs
- Analytics or telemetry tools
- Third-party authentication or cloud databases
- Data brokers or marketing platforms

Your financial entries and settings are never sold, rented, or shared with third parties.

---

## 6. Data Retention & Deletion

Because all data is stored locally on your device, you have complete control over retention and deletion:
- **Single entry:** Swipe left on any entry on **Log** or **All expenses**, or tap an entry and choose **Delete entry**. (Deleted entries are kept locally in **Settings → Recently deleted** up to the last 10 items so you can undo mistakes, and older items are automatically purged.)
- **Category templates or loans:** Tap any category in **Budget** / **Category budgets** (or any loan in **Budget → Loans**) and choose **Delete**.
- **All app data:** Clear storage via Android **Settings → Apps → meBudget → Storage & cache → Clear storage**, or uninstall the app.
- **Exported CSV files:** Delete any `.csv` files you manually exported using your device's Files app.

Because we store nothing on our servers, uninstalling the app or clearing its storage permanently removes your data from the app (unless you exported a CSV backup or enabled Android system backup).

---

## 7. Children's Privacy

meBudget is a general-purpose personal budgeting utility not directed toward children under 13. Because meBudget collects no personal information from anyone, it does not knowingly collect personal data from children.

---

## 8. Open-Source Transparency

The complete source code for meBudget is publicly available at [https://github.com/raeyyanhabib/meBudget](https://github.com/raeyyanhabib/meBudget). Anyone can inspect the codebase and `app/src/main/AndroidManifest.xml` to independently verify that no `INTERNET` permission, tracking SDK, or remote data transmission exists.

---

## 9. Changes to This Privacy Policy

If this Privacy Policy is updated in a future release (for example, if app capabilities or legal requirements change), the updated policy will be published at this page with a revised **Effective Date** and **Last Updated** date.

---

## 10. Contact

If you have any questions or concerns about this Privacy Policy or meBudget, please contact:

- **Developer:** Raeyyan  
- **Email:** [Zilevointeractives@gmail.com](mailto:Zilevointeractives@gmail.com)  
- **GitHub:** [https://github.com/raeyyanhabib/meBudget](https://github.com/raeyyanhabib/meBudget)
