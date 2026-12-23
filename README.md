# ShieldGuard v2.0 — Privacy-First Android Security Suite

ShieldGuard v2.0 is a lightweight, ad-free Kotlin / Jetpack Compose / Material 3 Android application inspired by the strongest real-world mobile security pillars:

- **Pre-Install APK Deep Scanner**: Inspects standalone `.apk` files **before** installation via Android Storage Access Framework + `PackageManager.getPackageArchiveInfo()`, extracting internal package name, version, requested dangerous permissions, cleartext flag, signing certificate SHA-256 fingerprint, and file SHA-256 hash.
- **Dual-Engine Spyware & Hidden App Detector**:
  - **Engine A (Behavioral & Privilege)**: Flags Accessibility, Device Admin, Notification Listener (OTP risk), Screen Overlay, dropper permissions, VPN capabilities, and SMS+camera/mic/location combos.
  - **Engine B (Stealth & Anomaly)**: Flags apps with no launcher icon, obfuscated/random package names, unknown/sideloaded installer origins, and double-extension/dropper APK lures.
- **Web, Link & QR Anti-Scam Shield**: Offline analyzer for URLs, shorteners (`bit.ly`, `tinyurl`), punycode (`xn--`), direct `.apk` downloads, open/WEP `WIFI:` QR codes, `SMSTO:` / `TEL:` QR lures, and Spanish/English scam terms. Supports **zero-permission camera QR scanning** via Google Play Services Code Scanner and receiving shared links directly from WhatsApp, SMS, or Chrome (`ACTION_SEND`).
- **Lightweight & Battery-Friendly**: Zero bloated signature databases on disk, zero ads, zero third-party trackers, optional Wi-Fi-only battery-aware WorkManager scans, and optional opt-in hash-only VirusTotal lookup (never uploads APKs or app lists).
- **Full ES / EN Bilingual UI**: Instant runtime Spanish and English switching with Material 3 Light / Dark themes and a custom vector adaptive launcher icon.

## Build Instructions

### Option A — GitHub Actions (Included)
Push this repository to GitHub. The included `.github/workflows/build-apk.yml` automatically runs `gradle testDebugUnitTest` and `gradle assembleDebug` and uploads **ShieldGuard-v2-debug-apk** under the Actions tab.

### Option B — Android Studio
1. Open this project root in Android Studio Ladybug (or newer) with JDK 17.
2. Sync Gradle (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, minSdk 26).
3. Run unit tests: `./gradlew testDebugUnitTest`.
4. Build debug APK: `./gradlew assembleDebug`.

## Permissions Rationale

| Permission | Why It Is Needed |
| --- | --- |
| `QUERY_ALL_PACKAGES` | Core security auditing: reads installed package metadata, installer source, permissions, and exported service flags to compute local heuristics. Requires Google Play Declaration Form under the Antivirus/Security exception. |
| `ACCESS_NETWORK_STATE` | Checks Wi-Fi/VPN/captive-portal transport metadata via `ConnectivityManager`. Never inspects packet payloads. |
| `INTERNET` | Inactive by default. Only used if the user explicitly opts in to VirusTotal SHA-256 hash lookups using their own API key. |
| `POST_NOTIFICATIONS` | Optional runtime prompt on Android 13+ for user-scheduled WorkManager scan notifications. |

Intentionally omitted: `MANAGE_EXTERNAL_STORAGE`, `REQUEST_DELETE_PACKAGES`, `REQUEST_INSTALL_PACKAGES`, `BIND_ACCESSIBILITY_SERVICE`, SMS/Call Log/Contacts/Camera/Microphone/Location.

## Honest Limitations

- ShieldGuard cannot remove system apps, silently uninstall apps, or delete other apps' private data.
- Android does not expose a direct public API for third-party apps to read Google Play Protect's toggle state or guarantee absence of kernel/firmware malware.
- Heuristic rules produce **Low / Medium / High risk** indicators with confidence levels — never claims of 100% certainty.
- Quarantine copies user-selected APK files into non-executable app-private storage (`filesDir/quarantine`). Original APK deletion and app uninstallation always require user action.

## Play Store Policy Considerations

1. Submit the **QUERY_ALL_PACKAGES Declaration** documenting core device-security scanning functionality.
2. Never upload installed app lists or APK file contents without prominent, explicit in-app disclosure and opt-in consent.
3. Keep the Privacy Policy accessible in-app and in the Play Console listing.
4. Do not use `AccessibilityService` or Device Admin APIs for monitoring or removal blocking.
5. Ensure no misleading fear-based language or claims of guaranteed virus removal.

## Testing Plan

1. **Unit tests**: Verify `AppScannerEngineTest` covers clean apps, triple-capability combinations, obfuscated package names, and device posture score deductions.
2. **Device smoke test**: Run Quick Scan on Android 11–15 device; confirm `QUERY_ALL_PACKAGES` visibility and safe fallbacks when settings APIs return null.
3. **SAF APK inspection**: Select a test APK via document picker and confirm real SHA-256 output without storage permissions.
4. **Offline guarantee**: Run scans in Airplane Mode; verify zero network failures or outbound requests.
5. **Opt-in cloud lookup**: Verify `VirusTotalHashClient` returns `Disabled` until both explicit consent and a valid API key are present.
