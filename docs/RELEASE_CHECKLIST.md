# Stage 6 — Google Play Release Readiness Checklist

**Package:** `com.saad.masroofy`  
**Version:** `1.0.0` (`versionCode = 1`)  
**Target SDK:** `35` (`minSdk = 26`)

## 1. Security & Privacy Verification
- [x] Zero dangerous permissions in `AndroidManifest.xml` (`READ_SMS` and `RECEIVE_SMS` omitted).
- [x] No hardcoded secrets, API keys, or Supabase `service_role` credentials in source control.
- [x] `android:allowBackup="false"` set in `AndroidManifest.xml`.
- [x] Optional 4-digit PIN lock stored as salted SHA-256 hash only.
- [x] No raw SMS bodies saved to Room or uploaded to cloud.
- [x] Privacy Policy (`docs/PRIVACY_POLICY.md`) and Data Safety guide (`docs/DATA_SAFETY_PLAY_CONSOLE.md`) prepared.

## 2. Database & Testing Verification
- [x] Non-destructive Room migrations (`MIGRATION_1_2`, `MIGRATION_2_3`) with exported schemas (`1.json`, `2.json`, `3.json`).
- [x] Unit tests (`MoneyAndBalanceTest`, `SmsParserEngineTest`) passing 100%.

## 3. Release Signing & Play Console Upload
To generate a signed Google Play App Bundle (`.aab`):
1. Create a release keystore **outside** the git repository (e.g. `D:\Android\keys\masroofy-release.jks`).
2. Configure `signingConfigs.release` via `keystore.properties` (gitignored).
3. Run `gradle bundleRelease` and upload `app/build/outputs/bundle/release/app-release.aab` to **Google Play Internal Testing**.
