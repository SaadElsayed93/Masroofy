# Stage 3.1 — Google Play SMS & Call Log Policy Review

**Date:** 2026-12-23  
**App:** Masroofy (`com.saad.masroofy`)  
**Decision Status:** `READ_SMS` and `RECEIVE_SMS` remain **OMITTED** from `AndroidManifest.xml` until Play Console declaration approval is confirmed.

## 1. Policy Constraint
Google Play restricts `READ_SMS` and `RECEIVE_SMS` to default SMS handlers unless the app qualifies for a specific documented exception (such as **SMS-based financial transactions / money management**). Eligibility is **not automatic** and requires:
1. Submitting a Permissions Declaration Form in Google Play Console.
2. Providing a clear in-app prominent disclosure before requesting permission.
3. Limiting processing strictly to financial provider notifications (never OTPs or personal messages) and never uploading raw SMS bodies by default.

## 2. Product Requirement Preserved
- Masroofy **must NOT** require becoming the default SMS app.
- Masroofy **must remain 100% functional** without SMS permissions.

## 3. Compliant Paths
- **Path A (Immediate, 100% Play-Safe, Zero Restricted Permissions):**
  - Manual entry + Quick Add + CSV export.
  - **User-initiated Paste / Share SMS Parser** (user pastes or shares a bank/wallet SMS text into Masroofy → processed locally by `SmsParserEngine` → review & confirm).
- **Path B (Future, Gated by Play Console Approval):**
  - Request `READ_SMS` / `RECEIVE_SMS` only after confirming current Google Play SMS exception eligibility and completing the Play Console Permissions Declaration.
