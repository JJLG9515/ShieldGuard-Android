# ShieldGuard — Privacy-First Android Security App

ShieldGuard is a Kotlin / Jetpack Compose / Material 3 Android application designed to help users audit installed apps, detect evidence-based spyware and suspicious capability indicators, inspect local APK files, and review device hardening posture strictly within official Android APIs.

## Architecture

- `ui/` — Jetpack Compose Material 3 screens (`Dashboard`, `Scan`, `ScanResults`, `AppDetails`, `Tools`, `PrivacyPermissions`, `Settings`, `AboutLimitations`), navigation, theme, and `MainViewModel`.
- `domain/` — Immutable models and `ScanRepository` interface.
- `scanner/` — Pure heuristic engine (`HeuristicRules`, `AppScannerEngine`), `DeviceSecurityInspector`, and SAF-based `ApkFileScanner`.
- `security/` — App-private `QuarantineManager`, `EncryptedSharedPreferences` `SecureKeyStore`, opt-in hash-only `VirusTotalHashClient`, and read-only `RootIndicatorChecker`.
- `data/` — Room `ShieldGuardDatabase`, Jetpack `SettingsDataStore`, and `ScanRepositoryImpl`.
- `worker/` — User-configured, battery-aware `ScheduledScanWorker`.
- `utils/` — Streaming SHA-256 helper and safe Android Settings intent launcher.

## Build Instructions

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
