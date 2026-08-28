# OrderNest

OrderNest is a bilingual Android CRM for managing customers, orders, order status, and completed revenue from a focused business dashboard.

## Highlights

- Firebase Authentication and Cloud Firestore
- Customer and order management
- Pending, in-progress, and completed order states
- English and Arabic interfaces with RTL support
- Light, dark, and system appearance modes
- Animated list updates, status transitions, and interaction feedback
- Premium Compose Material 3 design system

## Technology

- Kotlin
- Jetpack Compose and Material 3
- Firebase Authentication, Firestore, and Analytics
- Gradle

## Local setup

1. Open the project in Android Studio.
2. Use JDK 17.
3. Add an Android app in your Firebase project with package name `com.rietalgharib.ordernest`.
4. Place the Firebase configuration at `app/google-services.json`.
5. Enable Email/Password authentication and deploy the included `firestore.rules`.
6. Run the `app` configuration on an Android 8.0 or newer device.

To build a debug APK from the command line:

```powershell
.\gradlew.bat assembleDebug
```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Distribution

GitHub test releases may contain a debug APK intended for private testing. A production Play Store release should use a securely signed Android App Bundle and must not reuse debug signing credentials.

## Privacy

The repository does not contain user records or Firebase Authentication passwords. Business data remains in the configured Firebase project.
