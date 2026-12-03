# OrderNest

> 🚧 **Work in Progress:** Core Android CRM, Firestore security rules, and webhook/automation foundations are implemented; Meta channel workflows and public tracking polish are actively under development.

OrderNest is a bilingual (English / Arabic RTL) Android CRM and order-tracking platform built with **Kotlin**, **Jetpack Compose**, and **Firebase (Firestore, Auth, Cloud Functions)**, paired with a TypeScript backend for multi-channel messaging automation.

## Highlights

- **Android CRM (Kotlin & Jetpack Compose):** Customer and order management, payment ledger tracking, order templates, and a Material 3 dashboard with English/Arabic RTL support and light/dark/system themes.
- **Multi-Channel Backend (`functions/`):** TypeScript Cloud Functions supporting conversational order intake and routing across WhatsApp, Messenger, and Instagram.
- **Public Order Tracking (`public/tracking/`):** Shareable token-based order status view backed by non-enumerable Firestore rules.
- **Security & Testing:**
  - Strict `firestore.rules` with per-user ownership, field-level allowlists, type/size bounds, and server-only write locks on automation/payment collections.
  - HMAC-SHA256 Meta webhook signature verification using `crypto.timingSafeEqual` and payload size limits (`functions/src/meta/security.ts`).
  - `15+` Android unit tests plus TypeScript domain, rules-emulator, and security-contract tests.

## Technology

- **Mobile:** Kotlin, Jetpack Compose, Material 3, Gradle
- **Backend & Web:** TypeScript, Firebase Cloud Functions, Cloud Firestore, Firebase Authentication, HTML/CSS/JS
- **Integrations:** Meta Graph API (WhatsApp, Messenger, Instagram webhooks)

## Local Setup

1. Open the project in Android Studio with **JDK 17**.
2. Register an Android app in your Firebase project with package name `com.rietalgharib.ordernest`.
3. Place your Firebase configuration at `app/google-services.json`.
4. Enable Email/Password authentication and deploy `firestore.rules`.
5. Run the `app` configuration on Android 8.0+ (or build a debug APK via `.\gradlew.bat assembleDebug`).

## Distribution & Privacy

GitHub test releases may contain a debug APK for private testing; production Play Store builds should use a securely signed Android App Bundle. This repository does not contain user records, authentication credentials, or local Firebase configuration files.
