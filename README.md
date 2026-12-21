# DeepSeek 2.2

Native Android root verification, Magisk/KernelSU/APatch detection, overlay status inspection, and installed game launcher built with Kotlin, Jetpack Compose, Material 3, and `libsu`.

## Build the APK with GitHub Actions

No Android Studio installation is required.

1. Push this project to your GitHub repository (on `main` or `master`).
2. Open the **Actions** tab in GitHub.
   - Pushing code triggers **Build Android APK** automatically.
   - You can also run it manually via **Actions → Build Android APK → Run workflow**.
3. When the workflow finishes, scroll to **Artifacts** and download **`DeepSeek-2.2-debug-apk`**.

### Optional Release Builds
To build a signed release APK from **Run workflow → `release`**, add these repository secrets under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: Base64-encoded upload keystore (`.jks`)
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Key alias (`upload`) password
