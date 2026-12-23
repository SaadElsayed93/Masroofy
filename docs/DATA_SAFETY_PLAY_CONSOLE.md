# Google Play Data Safety & Permissions Declaration Guide

**Package:** `com.saad.masroofy`  
**Current Version:** `1.0.0` (Offline-First Local Release)

## Permissions Used
- **None** (Zero dangerous permissions; `READ_SMS` and `RECEIVE_SMS` are NOT declared in `AndroidManifest.xml`).

## Data Safety Form Answers (Current Offline-First Build)
- **Does your app collect or share any of the required user data types?** → **No** (All financial accounts, transactions, and categories are stored strictly on-device in local SQLite/Room storage).
- **Is all user data encrypted in transit?** → N/A while offline-only; HTTPS/TLS enforced when optional Supabase cloud sync is enabled in Stage 4.
- **Data deletion:** Users can void/delete individual records, clear app data, or uninstall the app to remove all local records immediately.
