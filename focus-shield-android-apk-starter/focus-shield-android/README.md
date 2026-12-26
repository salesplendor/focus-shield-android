# Focus Shield Android (.apk) Starter Project

This is a clean **Kotlin + Android `VpnService`** starter project that blocks domains system-wide (Chrome, Brave, Samsung Internet, and incognito tabs) with a PIN lock.

## How to Build the `.apk`
1. Unzip `focus-shield-android-apk-starter.zip`.
2. Open the `focus-shield-android` folder in **Android Studio** (free).
3. Wait for Gradle Sync to finish.
4. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Send the generated `app-debug.apk` to your Android phone and install it.

## Important Note Before Public Release
`FocusVpnService.kt` is a **starter skeleton**:
- It already extracts DNS domain queries and drops blocked domains.
- For full production browsing, replace the `else` branch in `FocusVpnService.kt` with a proper UDP socket forwarder using `protect(socket)` (so allowed DNS queries resolve cleanly against `1.1.1.1`).
