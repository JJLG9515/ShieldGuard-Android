# ShieldGuard Privacy Policy

**Effective Date:** December 22, 2026

ShieldGuard is built to be **local-first and privacy-respecting**.

## 1. Data Collected and Processed Locally
- Installed application metadata (package names, installer source, requested permissions, and capability flags) is analyzed strictly on your device to produce heuristic risk indicators.
- Scan history summaries are stored locally in an on-device Room database excluded from cloud backups.
- User-selected APK files inspected via Android's Storage Access Framework are hashed locally using SHA-256. Any quarantined copy is stored inside ShieldGuard's private app storage.

## 2. Data NOT Collected by Default
- ShieldGuard includes **no analytics, advertising SDKs, trackers, or default telemetry**.
- ShieldGuard does **not** upload installed app lists, file contents, personal documents, SMS, contacts, call logs, or location data to any server.
- ShieldGuard does **not** log sensitive filenames, API keys, or app lists to system logs in release builds.

## 3. Optional Cloud Hash Lookup (Explicit Opt-In Only)
If you manually provide your own VirusTotal API key **and** explicitly toggle on cloud hash lookup in Settings, ShieldGuard sends only the **64-character SHA-256 hash** of a file you choose to check to VirusTotal's API. APK contents are never uploaded. Your API key is stored on-device using Android's `EncryptedSharedPreferences`.

## 4. Data Deletion
You can clear scan history, delete quarantined files, remove your optional API key, and disable scheduled scans at any time from Settings. Uninstalling ShieldGuard deletes all app-private data.

## 5. Contact
For privacy questions or security reports, replace this placeholder with your published support email before releasing to Google Play.
