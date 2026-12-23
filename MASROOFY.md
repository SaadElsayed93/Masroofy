# MASROOFY --- Agent Handoff & Implementation Specification

> **Document purpose:** This is the single source of truth for an AI
> coding agent implementing Masroofy. **Project status:** Planning and
> starter scaffold only. The full application has NOT been implemented,
> built, or tested. **Last updated:** 2026-12-19

------------------------------------------------------------------------

## 1. Product overview

**Masroofy** is an Android-first personal finance tracker for
consolidating financial transactions from Egyptian mobile wallets, bank
accounts, and payment cards.

The central idea is to turn eligible financial SMS notifications into
structured transactions, associate each transaction with the correct
account, and provide a unified view of balances, transfers, income,
expenses, and analytics.

The app should support:

-   Vodafone Cash
-   Orange Cash
-   Etisalat Cash
-   Bank accounts
-   Debit, credit, and prepaid cards
-   Additional Egyptian banks and financial providers through an
    extensible parser system

The product is intended initially for personal use, but its architecture
and privacy practices should be suitable for a possible future Google
Play release and eventual multi-user product.

### Product principles

1.  **Accuracy before automation:** Never invent a transaction or
    silently guess when parsing is uncertain.
2.  **Offline-first:** Core financial records must remain available
    locally without internet.
3.  **Cloud backup and sync:** Cloud synchronization is planned, but
    local data remains the operational source when offline.
4.  **Privacy by default:** Do not upload complete SMS message bodies by
    default.
5.  **Extensible providers:** Add or update a provider parser without
    rewriting the transaction engine.
6.  **Auditable corrections:** Preserve user corrections and avoid
    overwriting them during reprocessing or sync.
7.  **No false financial certainty:** Distinguish calculated balances
    from verified bank/provider balances.

------------------------------------------------------------------------

## 2. Confirmed product decisions

These decisions were explicitly selected and must be treated as
requirements unless the owner changes them.

  -----------------------------------------------------------------------
  Decision                            Approved choice
  ----------------------------------- -----------------------------------
  Platform                            Android

  Distribution target                 Google Play in the future

  Existing SMS app                    Keep the current/default SMS app;
                                      do not require Masroofy to become
                                      the default SMS handler

  Parsing strategy                    Deterministic rules and
                                      provider-specific parsers first; no
                                      AI dependency in the initial parser

  Storage                             Local database plus planned cloud
                                      backup/synchronization

  Providers                           Vodafone Cash, Orange Cash,
                                      Etisalat Cash, bank cards, bank
                                      accounts, and other banks

  Initial development stage           Phase 1 foundation

  Working language                    Arabic-first interface, RTL, with
                                      support for Arabic and English SMS
                                      formats

  Currency baseline                   EGP; design currency fields so
                                      additional currencies can be
                                      supported later

  Application ID / package            `com.saad.masroofy`

  Android SDK targets                 `minSdk = 26`, `targetSdk = 35`

  Starting point                      Start clean from scratch (no demo
                                      Vodafone Cash seed data)

  App lock (PIN / Biometric)          Deferred to a later phase
  -----------------------------------------------------------------------

### Critical SMS policy constraint

The user wants to keep the existing SMS app as the default. Do not
silently change this decision.

Google Play restricts SMS permissions and access. A personal-finance or
money-management use case may potentially qualify for an applicable
exception, but eligibility is not automatic. The exact current Play
policy, permission declarations, disclosure requirements, and approval
process must be checked before implementation or release.

**Do not assume that `READ_SMS` and `RECEIVE_SMS` can be used simply
because the app tracks money.**

Before implementing inbox reading or background SMS reception:

1.  Review the current Google Play SMS and Call Log Permissions policy.
2.  Confirm whether the app's precise core functionality qualifies for
    the relevant SMS-based money management exception.
3.  Confirm whether the exception permits the required permissions while
    Masroofy is not the default SMS handler.
4.  Confirm the exact permission set and Play Console declaration
    requirements.
5.  If the required access is not allowed, do not bypass the policy or
    use hidden workarounds. Propose a compliant user-initiated import or
    other supported alternative and explain its limitations.
6.  Do not add SMS permissions to the manifest until this policy
    decision is documented.

Phase 1 must work without SMS permissions.

------------------------------------------------------------------------

## 3. User journeys

### 3.1 First launch

1.  User opens Masroofy.
2.  User sees an Arabic RTL onboarding flow.
3.  User creates or unlocks a local profile.
4.  User adds one or more financial accounts.
5.  User enters an opening balance, or marks it as unknown.
6.  User can use the app locally before signing in to cloud services.

### 3.2 Add an account

The user can add a financial account with:

-   Display name
-   Provider
-   Account type
-   Currency
-   Optional masked identifier (e.g. last four digits)
-   Opening balance
-   Opening balance date
-   Optional notes
-   Active/archived state

Never store a card PIN, CVV, full card number, wallet PIN, banking
password, or OTP.

### 3.3 Add a transaction manually

The user can create, edit, and delete or void a transaction, subject to
audit rules.

Transaction fields should include:

-   Account
-   Transaction type
-   Direction
-   Amount
-   Currency
-   Date and time
-   Counterparty name, if known
-   Counterparty phone/account identifier, if known
-   Reference number, if available
-   Balance after transaction, if present in the source
-   Category
-   Notes
-   Source (manual, SMS import, or other future source)
-   Review/verification status

### 3.4 SMS import (future phase, policy-dependent)

If and only if a compliant access route is confirmed:

1.  Explain clearly why SMS access is needed.
2.  Request only the approved permissions.
3.  Import historical messages in bounded batches.
4.  Process only messages that match known financial sender/provider
    patterns.
5.  Do not collect or upload unrelated personal conversations or OTP
    content.
6.  Show import progress and a review summary.
7.  Keep uncertain messages out of confirmed transactions.
8.  Make import resumable and idempotent.

### 3.5 Automatic transaction capture (future phase, policy-dependent)

If background reception is approved and technically allowed:

1.  Receive an eligible new message.
2.  Identify sender/provider.
3.  Match a parser.
4.  Extract structured fields.
5.  Validate amount, date, direction, and account association.
6.  Save locally.
7.  Queue cloud synchronization.
8.  Notify the user only when useful; avoid exposing sensitive amounts
    on lock screens by default.

------------------------------------------------------------------------

## 4. Recommended technology stack

Use stable, mutually compatible versions and verify the current
Android/Gradle compatibility before upgrading dependencies.

  -----------------------------------------------------------------------
  Area                                Preferred technology
  ----------------------------------- -----------------------------------
  Language                            Kotlin

  UI                                  Jetpack Compose + Material 3

  Architecture                        Feature-oriented modular
                                      organization; MVVM where useful

  Local database                      Room over SQLite

  Async work                          Kotlin Coroutines and Flow

  Background work                     WorkManager for durable sync/import
                                      jobs where appropriate

  Networking                          Retrofit or Ktor client; choose one
                                      and use consistently

  Cloud                               Supabase

  Cloud database                      PostgreSQL

  Authentication                      Supabase Auth

  Access control                      PostgreSQL Row Level Security

  Secret storage                      Android Keystore

  Local sensitive data                Encrypt sensitive fields where
                                      justified; keep encryption keys out
                                      of source control

  Charts                              A maintained Compose-compatible
                                      chart library, selected when
                                      analytics phase begins

  Testing                             JUnit, coroutine test utilities,
                                      Room tests, Compose UI tests
  -----------------------------------------------------------------------

### Important implementation guidance

-   Use integer minor currency units (`Long` piasters for EGP), not
    `Double`, for money calculations.
-   Keep provider-specific parsing independent from UI and database
    implementation.
-   Use stable IDs and idempotency keys for imported transactions.
-   Do not put Supabase `service_role` keys in the Android app.
-   RLS must be enabled and tested for every user-owned cloud table.
-   Cloud synchronization must tolerate retries, duplicate uploads,
    offline periods, and partial failures.
-   Do not make network access a prerequisite for viewing or entering
    local transactions.

------------------------------------------------------------------------

## 5. Proposed architecture

Use a local-first architecture:

``` text
Android App
  |
  +-- Presentation (Compose screens, ViewModels)
  |
  +-- Domain (transaction rules, account calculations, parser contracts)
  |
  +-- Data
       |
       +-- Room / SQLite (local source of operational truth)
       |
       +-- Repositories
       |
       +-- Sync queue
       |
       +-- Supabase API
                |
                +-- Auth
                +-- PostgreSQL + RLS
                +-- Optional Edge Functions
```

### Data flow

``` text
Manual entry / Approved SMS import / Approved SMS receiver
                         |
                         v
                  Input normalization
                         |
                         v
                 Provider detection
                         |
                         v
                  Message classifier
                         |
                         v
                 Provider-specific parser
                         |
                         v
                 Validation + confidence
                         |
              +----------+----------+
              |                     |
          Confident              Uncertain
              |                     |
              v                     v
       Local transaction      Review inbox
              |                     |
              +----------+----------+
                         |
                         v
                   Room database
                         |
                         v
                    Sync queue
                         |
                         v
                  Supabase cloud
```

### Suggested project packages

Prefer a structure that is clear and maintainable. Do not create empty
abstractions or excessive layers without a real use case.

``` text
com.saad.masroofy/
├── app/
│   ├── MasroofyApp.kt
│   └── navigation/
├── core/
│   ├── common/
│   ├── database/
│   ├── designsystem/
│   ├── security/
│   └── network/
├── data/
│   ├── local/
│   │   ├── dao/
│   │   ├── entities/
│   │   └── migrations/
│   ├── remote/
│   ├── repository/
│   └── sync/
├── domain/
│   ├── model/
│   ├── money/
│   └── usecase/
├── features/
│   ├── onboarding/
│   ├── dashboard/
│   ├── accounts/
│   ├── transactions/
│   ├── import_review/
│   ├── analytics/
│   ├── categories/
│   ├── contacts/
│   ├── settings/
│   └── backup/
└── sms/
    ├── contracts/
    ├── classifier/
    ├── normalization/
    ├── parsers/
    │   ├── common/
    │   ├── vodafone/
    │   ├── orange/
    │   ├── etisalat/
    │   └── banks/
    └── import/
```

SMS packages may exist as parser contracts and test fixtures before any
restricted SMS permissions are added. Keep platform access adapters
isolated so they can be omitted or replaced if Play policy does not
allow the desired access.

------------------------------------------------------------------------

## 6. Data model

The following is a logical model. The implementation agent should refine
constraints, indexes, migrations, and relations before finalizing the
schema.

### 6.1 Financial accounts

`financial_accounts`

  -----------------------------------------------------------------------
  Field                               Type / meaning
  ----------------------------------- -----------------------------------
  `id`                                UUID/string primary key

  `user_id`                           Owner ID; nullable only for a
                                      strictly local-only profile if
                                      architecture requires it

  `name`                              User-facing account name

  `provider`                          `VODAFONE`, `ORANGE`, `ETISALAT`,
                                      bank/provider identifier, or
                                      `OTHER`

  `account_type`                      `WALLET`, `BANK_ACCOUNT`,
                                      `DEBIT_CARD`, `CREDIT_CARD`,
                                      `PREPAID_CARD`, `CASH`, `OTHER`

  `currency`                          ISO currency code; default `EGP`

  `masked_identifier`                 Optional masked/last-four
                                      identifier only

  `opening_balance_minor`             Integer minor units

  `opening_balance_date`              Date/time

  `is_archived`                       Boolean

  `created_at`, `updated_at`          Timestamps
  -----------------------------------------------------------------------

### 6.2 Transactions

`transactions`

  -----------------------------------------------------------------------
  Field                               Type / meaning
  ----------------------------------- -----------------------------------
  `id`                                Stable UUID

  `user_id`                           Owner

  `account_id`                        Account affected

  `type`                              `TRANSFER`, `CASH_WITHDRAWAL`,
                                      `CASH_DEPOSIT`, `PURCHASE`,
                                      `BILL_PAYMENT`, `REFUND`, `FEE`,
                                      `INTEREST`, `ADJUSTMENT`, `OTHER`

  `direction`                         `IN`, `OUT`

  `amount_minor`                      Positive integer amount; direction
                                      carries sign

  `currency`                          ISO currency code

  `occurred_at`                       Transaction time

  `counterparty_name`                 Nullable

  `counterparty_identifier`           Nullable; mask or minimize

  `reference_number`                  Nullable; unique only within a
                                      suitable provider/account scope

  `balance_after_minor`               Nullable

  `category_id`                       Nullable

  `source`                            `MANUAL`, `SMS_IMPORT`,
                                      `SMS_RECEIVED`, `STATEMENT_IMPORT`,
                                      etc.

  `review_status`                     `CONFIRMED`, `NEEDS_REVIEW`,
                                      `REJECTED`, `VOIDED`

  `parser_id` / `parser_version`      Nullable

  `source_fingerprint`                Nullable idempotency fingerprint;
                                      do not expose raw SMS

  `notes`                             Nullable

  `created_at`, `updated_at`          Timestamps
  -----------------------------------------------------------------------

### 6.3 Transfers

Use a transfer entity or a linked group of transaction entries so an
internal transfer is not counted as income or expense.

`transfers`

-   `id`
-   `user_id`
-   `source_transaction_id`
-   `destination_transaction_id`
-   `transfer_group_id`
-   `fee_transaction_id` (optional)
-   `status`
-   `created_at`

A transfer between two user-owned accounts should normally create two
linked ledger entries:

-   Outgoing entry from source account.
-   Incoming entry to destination account.

The pair should be treated as one internal transfer in consolidated
income/expense analytics. Fees, if any, are separate expenses.

Do not automatically pair two similar transactions unless there is
sufficient evidence. Provide a manual linking/review flow.

### 6.4 Other tables

Suggested future tables:

-   `profiles`
-   `categories`
-   `counterparties`
-   `provider_sender_patterns`
-   `parser_versions`
-   `import_batches`
-   `imported_message_fingerprints`
-   `sync_queue` (local Room table)
-   `device_sync_state`
-   `audit_logs`
-   `account_balance_snapshots`

Do not create all tables prematurely. Add them when their feature is
implemented.

------------------------------------------------------------------------

## 7. Money and balance rules

These rules are critical.

1.  Store money as integer minor units. For EGP, 1 EGP = 100 piasters.

2.  Store transaction amount as a positive value; `direction` determines
    whether it increases or decreases the account ledger.

3.  For an account with a known opening balance:

    `calculated_balance = opening_balance + sum(IN amounts) - sum(OUT amounts)`

4.  Internal transfers affect individual account balances but should net
    to zero in consolidated assets, excluding fees.

5.  A credit-card purchase is not necessarily a cash expense in the same
    sense as a debit-card purchase. Support account-type-aware reporting
    and avoid double counting credit-card settlement.

6.  A credit-card bill payment should reduce the bank/cash account and
    reduce the credit-card liability; it must not be counted as a second
    purchase expense.

7.  Distinguish:

    -   **Calculated balance:** based on opening balance and recorded
        transactions.
    -   **Provider-reported balance:** explicitly extracted from a
        trusted notification or statement.
    -   **Verified balance:** confirmed by the user against the
        provider.

8.  Missing SMS notifications mean calculated balances may be
    incomplete. Never label them as exact current bank balances.

9.  Handle reversals, refunds, fees, chargebacks, and corrected
    transactions explicitly.

10. Preserve transaction time and timezone information. Display local
    time appropriately.

### 7.1 Finalized business rules (Phase 1)

-   **Unknown opening balance:** If an account is created with an
    unknown opening balance, display the balance as **"غير محدد"**
    (Unknown) and show net movement since the account creation date. Do
    not silently assume `0`.
-   **Credit card presentation on Dashboard:** Separate **"إجمالي
    السيولة / الأصول"** (liquid assets / wallets / bank accounts / cash)
    from **"مديونية الكريدت كارد"** (credit card liability). Do not
    collapse them into a single ambiguous number.
-   **Balance reconciliation / adjustment:** Provide a **"تسوية الرصيد"**
    action that calculates the difference between the calculated balance
    and the user's actual balance and creates an explicit `ADJUSTMENT`
    transaction for the difference.
-   **Transfer fees:** The internal transfer form includes an optional
    **"رسوم التحويل"** field. When non-zero, it automatically creates a
    separate `FEE` expense transaction on the source account linked via
    `fee_transaction_id`.
-   **Void vs. permanent delete:** Default to `VOIDED` so the audit
    history is preserved and excluded from balance/analytics totals.
    Allow permanent deletion for manually created transactions only
    after an explicit confirmation dialog.
-   **Default categories (single level, editable):** Seed standard
    editable Arabic categories on first launch:
    -   Expenses: أكل، مواصلات، فواتير، تسوق، صحة، ترفيه، رسوم، أخرى
    -   Income: راتب، أخرى
    -   System/Transfer: تحويل
-   **Multi-currency:** Display each currency's totals separately. Do
    not apply exchange-rate conversion in Phase 1.

------------------------------------------------------------------------

## 8. SMS parsing engine (future, policy-dependent access)

### 8.1 Parser design

Define a parser contract independent of Android SMS APIs. Example
conceptual interface:

``` kotlin
interface FinancialMessageParser {
    val providerId: String
    val parserId: String
    val version: Int

    fun canParse(message: NormalizedMessage): Boolean
    fun parse(message: NormalizedMessage): ParseResult
}
```

The exact implementation may differ, but keep parsing deterministic and
testable.

### 8.2 Normalization

Normalize text carefully without destroying original meaning:

-   Normalize Arabic and English digits.
-   Normalize whitespace and line endings.
-   Handle Arabic and English currency forms.
-   Handle Arabic and English date formats.
-   Preserve decimal separators correctly.
-   Normalize common Arabic spelling variants only where safe.
-   Do not strip minus signs, decimal points, reference IDs, or account
    suffixes.
-   Keep raw message text in memory only as long as needed for
    parsing/review, unless the user explicitly opts into a clearly
    explained local retention feature.

### 8.3 Provider identification

Do not rely only on a display sender name. Sender IDs can vary by bank,
route, language, or message type.

Use a configurable set of sender patterns and content signatures. Each
pattern should have:

-   Provider ID
-   Known sender ID/pattern
-   Locale/language
-   Message category
-   Parser version
-   Active flag
-   Test fixtures

Avoid broad matching that could classify personal messages as financial.

### 8.4 Parse result

A parser should return structured fields plus diagnostics:

-   Provider
-   Transaction type
-   Direction
-   Amount
-   Currency
-   Date/time (or explicit unknown)
-   Counterparty (optional)
-   Reference number (optional)
-   Balance after (optional)
-   Confidence
-   Warnings
-   Parser ID/version

A parser must not invent missing fields. Unknown values remain null.

### 8.5 Confidence and review

Suggested behavior:

-   High confidence and all required fields valid: eligible for
    automatic local recording, if the user has enabled it.
-   Medium confidence: `NEEDS_REVIEW`.
-   Low confidence or invalid amount/direction: do not create a
    confirmed transaction; show a review candidate or discard with a
    diagnostic.
-   User correction should create a durable override or corrected record
    and must survive parser upgrades.

Thresholds should be calibrated using real, consented test messages. Do
not choose arbitrary thresholds and claim reliability.

### 8.6 Duplicate detection

Use multiple signals:

1.  Provider reference number, scoped to provider/account where
    possible.
2.  Stable normalized fingerprint.
3.  Amount + account + direction + time window + counterparty as a
    fallback heuristic.

Never rely only on amount and date; two legitimate identical purchases
can occur.

Idempotency must apply to:

-   Repeated inbox imports
-   Receiver retries
-   WorkManager retries
-   Cloud upload retries
-   Restoring backups

### 8.7 Test fixtures

Create sanitized fixtures for every supported parser:

-   Incoming transfer
-   Outgoing transfer
-   Cash withdrawal
-   Cash deposit
-   Card purchase
-   Bill payment
-   Fee
-   Refund/reversal
-   Balance-only alert
-   OTP/non-financial message (must not parse as transaction)
-   Ambiguous/unsupported message

Use fabricated or redacted examples in source control. Do not commit the
user's real private SMS.

------------------------------------------------------------------------

## 9. Cloud sync and security

Cloud is planned, but should be implemented after the local data model
and transaction rules are stable.

### 9.1 Sync requirements

-   Local write succeeds even when offline.
-   A local sync queue records pending operations.
-   Each operation has an idempotency key.
-   Retry with bounded exponential backoff.
-   Track `PENDING`, `SYNCING`, `SYNCED`, and `FAILED` states.
-   Do not lose local records after network errors.
-   Define conflict behavior for edits made on multiple devices.
-   Prefer explicit versioning and audit metadata over silent
    last-write-wins for financial records.
-   User deletions should propagate as tombstones or audited voids where
    appropriate.

### 9.2 Security requirements

-   HTTPS only.
-   Supabase anonymous/public key may be used only with correctly
    configured RLS; never embed service-role credentials.
-   RLS policies must restrict every row to its owner.
-   Test unauthorized reads/writes using separate test users.
-   Store secrets and encryption keys using platform-secure mechanisms.
-   Do not log full SMS, account identifiers, tokens, or financial
    details.
-   Do not send SMS contents to analytics/crash reporting.
-   Avoid exposing amounts and counterparties in notification previews
    by default.
-   Provide logout, account deletion, data export, and cloud-data
    deletion flows.
-   Document what is stored locally versus in the cloud.

### 9.3 SMS privacy

Default behavior:

-   Process eligible messages locally.
-   Upload structured transaction fields only.
-   Do not upload complete message bodies.
-   Avoid retaining raw messages after processing.
-   If local retention is needed for review, make it opt-in, encrypted,
    and time-limited.
-   Never collect OTP messages for this product.

------------------------------------------------------------------------

## 10. UI and UX requirements

Arabic-first, RTL, clean and accessible. English provider/message
support is required even if the UI is Arabic.

### Main navigation

1.  الرئيسية (Dashboard)
2.  الحسابات (Accounts)
3.  المعاملات (Transactions)
4.  التقارير (Analytics)
5.  الإعدادات (Settings)

### Dashboard

Show:

-   Combined calculated balance, clearly labeled.
-   Total income for selected period.
-   Total expenses for selected period.
-   Recent transactions.
-   Account summaries.
-   Pending reviews/import status.
-   Date-range selector.

Do not show fabricated balances or demo values as real user data.

### Accounts

-   Add/edit/archive account.
-   Account detail screen.
-   Opening balance and date.
-   Calculated balance.
-   Provider-reported balance, if available.
-   Account transaction history.
-   Masked account identifier.

### Transactions

-   Search by name, phone/identifier, reference, amount, and notes.
-   Filter by date, account, provider, direction, type, category, and
    status.
-   Transaction detail and edit.
-   Link/unlink internal transfer.
-   Review uncertain imported records.

### Analytics

-   Income vs expense.
-   Spending by category.
-   Monthly trend.
-   Account activity.
-   Counterparty summaries only where the data supports them.
-   Exclude internal transfers from income/expense totals.
-   Clearly label incomplete periods and missing data.

### Design

-   Material 3.
-   **Primary color palette:** Emerald Green (`Primary`) for trust and
    finance, paired with neutral blue-gray surfaces.
-   **Semantic colors:**
    -   Income (`IN`): Green
    -   Expense (`OUT`): Red
    -   Internal transfer: Blue / Slate
    -   Needs review (`NEEDS_REVIEW`): Amber / Orange
-   **Typography:** `Tajawal` (Arabic-first, light and modern).
-   **Number formatting:** Western/English digits (`1,250.50`), showing
    piasters/decimals only when non-zero (e.g., `1,250` for whole
    amounts, `1,250.50` when fractional).
-   **Quick dashboard controls:**
    -   Eye icon toggle (**Privacy Mode**) to mask/unmask balances.
    -   Floating Action Button (**FAB**) for quick entry: expense,
        income, or internal transfer.
-   RTL layout.
-   Light and dark themes.
-   Accessible contrast and touch targets.
-   Avoid overly dense tables on mobile.
-   Support large text and screen readers.

------------------------------------------------------------------------

## 11. Phase-by-phase implementation roadmap

The agent should work incrementally. Do not attempt the entire product
in one change.

### Phase 0 --- Repository and build baseline

Tasks:

-   Inspect the repository and existing files before editing.
-   Confirm Gradle wrapper, JDK, Android Gradle Plugin, Kotlin, SDK, and
    dependency compatibility.
-   Establish application ID and package namespace.
-   Add `.gitignore`.
-   Ensure the project syncs and builds.
-   Record exact build/run commands.

Acceptance:

-   Clean Gradle sync.
-   Debug APK builds.
-   App launches on emulator/device.
-   No SMS permissions are present.

### Phase 1 --- Local foundation

Tasks:

1.  Create Compose app shell and navigation.
2.  Set up Room database.
3.  Implement account entity, DAO, repository, and UI.
4.  Implement transaction entity, DAO, repository, and UI.
5.  Add manual transaction creation/editing.
6.  Implement account balance calculation.
7.  Add internal transfer model and linking.
8.  Add categories and filters.
9.  Add database migrations and schema export.
10. Add unit and database tests.
11. Add empty states and loading/error states.
12. Ensure Arabic RTL is correct.

Acceptance:

-   User can create, edit, archive, and view accounts.
-   User can create, edit, and void transactions.
-   Amounts are stored in minor units.
-   Account balances calculate correctly.
-   Internal transfers do not inflate income/expense totals.
-   Data persists after app restart.
-   No SMS permissions or SMS receiver are required.

### Phase 2 --- Parser engine without inbox access

This phase can be developed and tested using sanitized fixture strings,
without requesting SMS permissions.

Tasks:

-   Define normalized message and parse result models.
-   Implement digit/date/currency normalization.
-   Implement provider parser contract.
-   Implement provider identification rules.
-   Add fixture tests for each parser.
-   Add confidence and review statuses.
-   Add fingerprint/idempotency logic.
-   Add an in-app test harness or developer-only parser preview using
    sample fixtures.

Acceptance:

-   Parser tests cover supported patterns.
-   Unsupported and OTP-like fixtures do not create financial
    transactions.
-   Unknown values remain unknown.
-   Duplicate fixtures are handled idempotently.
-   No real inbox access is used.

### Phase 3 --- SMS access feasibility and compliant import

This phase is gated by a documented policy review.

Tasks only after confirming eligibility:

-   Implement only the approved Android SMS access mechanism.
-   Keep the existing default SMS app.
-   Request permissions with a clear disclosure.
-   Implement a user-initiated historical import if allowed.
-   Implement background reception only if specifically allowed.
-   Add progress, cancellation, retry, and review.
-   Test on multiple Android versions and OEM devices.

Acceptance:

-   Policy basis and Play Console declaration are documented.
-   Permission denial does not break the rest of the app.
-   No unrelated SMS are retained or uploaded.
-   Import is resumable and duplicate-safe.
-   No SMS content is logged.

If access is not approved, stop this phase and implement only a
compliant alternative. Do not attempt to evade Play policy.

### Phase 4 --- Cloud and synchronization

Tasks:

-   Design Supabase schema and migrations.
-   Configure Auth.
-   Configure and test RLS.
-   Add local sync queue.
-   Add secure sync worker.
-   Add conflict resolution and tombstones.
-   Add backup/restore and export.
-   Add account deletion and cloud-data deletion.

Acceptance:

-   Offline changes sync after connectivity returns.
-   Retries do not create duplicates.
-   Two users cannot access each other's records.
-   Local records survive failed sync.
-   Sensitive credentials are not embedded in the app.

### Phase 5 --- Analytics and polish

Tasks:

-   Income/expense summaries.
-   Category charts.
-   Monthly and yearly reports.
-   Account and counterparty filters.
-   Excel/CSV/PDF export as appropriate.
-   Accessibility, dark mode, localization.
-   Performance and large-dataset tests.

Acceptance:

-   Reports exclude internal transfers from income/expense.
-   Credit card settlement is not double-counted as a purchase.
-   Totals reconcile with transaction ledger.
-   Empty and incomplete datasets are labeled honestly.

### Phase 6 --- Release readiness

Tasks:

-   Privacy policy and data safety disclosures.
-   Google Play permission declaration, if applicable.
-   Security review.
-   Backup/restore test.
-   Migration test from previous versions.
-   Crash and performance tests.
-   Release signing and Play internal testing.
-   User-facing support and deletion instructions.

Acceptance:

-   Release build succeeds.
-   No debug secrets or test data.
-   All permissions are justified.
-   Play policy declarations match actual behavior.
-   Privacy disclosures accurately describe collection, processing,
    retention, and sharing.

------------------------------------------------------------------------

## 12. Starter scaffold already prepared

A preliminary ZIP was created in the conversation:

`Masroofy-Phase1-Starter.zip`

It contains an initial Android project scaffold with:

-   Gradle Kotlin DSL configuration
-   Kotlin and Compose setup
-   Room dependencies
-   Account and transaction entities
-   Account and transaction DAOs
-   Room database singleton
-   A basic Arabic dashboard
-   A demo Vodafone Cash account seed
-   Manifest with no SMS permissions

**Important limitations of this scaffold:**

-   It has not been verified by a successful Gradle build.
-   It is not a finished application.
-   It does not contain complete account/transaction CRUD screens.
-   It does not contain Supabase integration.
-   It does not read SMS.
-   It does not implement cloud sync.
-   It uses an initial/demo account seed that must be clearly marked as
    demo or removed before production.
-   Dependency versions and SDK availability must be checked against the
    installed Android Studio environment.

If the ZIP is available to the agent, inspect it first and continue from
it rather than recreating files blindly. If it is unavailable, create a
clean project from this specification.

------------------------------------------------------------------------

## 13. Coding-agent operating instructions

The AI agent must follow these rules:

1.  **Inspect before changing.** Read the repository and identify what
    already exists.
2.  **Do not assume a build passes.** Run the build and report the
    actual result.
3.  **Work in small milestones.** Finish one phase or coherent feature
    at a time.
4.  **Preserve user decisions.** Do not change platform, default SMS
    app, parsing strategy, or storage direction without asking.
5.  **Do not add SMS permissions prematurely.** Complete the policy
    feasibility check first.
6.  **No fake functionality.** Do not add buttons that do nothing or
    claim a feature is complete when it is only a placeholder.
7.  **No fake financial data.** Demo records must be labeled and
    excluded from real totals.
8.  **Money correctness is mandatory.** Use integer minor units and add
    tests for calculations.
9.  **No raw SMS upload by default.**
10. **No secrets in source control.**
11. **Use migrations.** Never casually destructively recreate a user's
    database.
12. **Test parsing with fixtures.** Do not commit real private SMS.
13. **Keep the UI Arabic-first and RTL.**
14. **Document every meaningful architecture decision.**
15. **Update this handoff document** as implementation decisions change.
16. At the end of each milestone, report:
    -   Files created/modified
    -   Features completed
    -   Commands run
    -   Build/test results
    -   Known limitations
    -   Next recommended task

### Expected agent response at the start

The agent should first:

1.  Confirm whether it can access the starter ZIP/repository.
2.  Inspect the current project.
3.  Report the actual build environment and any compatibility issues.
4.  Propose a short Phase 1 task breakdown.
5.  Begin implementation only after identifying the current state; do
    not claim previous scaffold code is tested.

------------------------------------------------------------------------

## 14. Definition of done for the first usable version

The first usable local version is complete when:

-   The app launches reliably.
-   The user can add multiple wallets, bank accounts, and cards.
-   The user can add and edit transactions.
-   Balances calculate correctly from opening balances and ledger
    entries.
-   Internal transfers are represented and reported correctly.
-   Search and filters work.
-   Data survives app restarts.
-   Arabic RTL UI is usable.
-   Automated tests cover money calculations and core database behavior.
-   The app works without SMS permission and without internet.
-   No demo values are presented as actual user finances.

SMS automation and cloud sync are subsequent milestones, not
prerequisites for a correct local foundation.

------------------------------------------------------------------------

## 15. External policy and technical references to verify

The agent must consult current official documentation before
implementing policy-sensitive or version-sensitive functionality.

-   Google Play SMS and Call Log Permissions policy:\
    https://support.google.com/googleplay/android-developer/answer/9047303
-   Android SMS APIs / Telephony documentation:\
    https://developer.android.com/reference/android/provider/Telephony
-   Android permissions overview:\
    https://developer.android.com/guide/topics/permissions/overview
-   Android Room:\
    https://developer.android.com/training/data-storage/room
-   Android WorkManager:\
    https://developer.android.com/topic/libraries/architecture/workmanager
-   Supabase Android/Kotlin documentation:\
    https://supabase.com/docs
-   PostgreSQL Row Level Security:\
    https://www.postgresql.org/docs/current/ddl-rowsecurity.html

Do not rely on old blog posts or assumptions for Google Play permission
eligibility. Re-check the live policy at the time of submission.

------------------------------------------------------------------------

## 16. Immediate next action

**Start with Phase 0 and Phase 1 only.**

Inspect the starter scaffold, make the project build, then implement:

1.  Account CRUD.
2.  Manual transaction CRUD.
3.  Correct ledger and balance calculations.
4.  Internal transfer linking.
5.  Tests and Arabic RTL polish.

Do not implement SMS inbox access or Supabase synchronization until the
local foundation is stable. Keep the existing SMS app as default and
keep the app fully useful without SMS permissions.

**End of handoff specification.**
