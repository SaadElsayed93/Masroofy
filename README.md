# مصروفي — Masroofy

> تطبيق أندرويد لإدارة المصاريف الشخصية **أوفلاين 100% (Offline-First)** وبواجهة عربية **RTL**، مصمم للسوق المصري لمتابعة المحافظ الإلكترونية والحسابات البنكية والكروت في مكان واحد.

## المميزات الرئيسية (Key Features)
- **أوفلاين 100% وخصوصية كاملة:** كل بياناتك المالية محفوظة محلياً في قاعدة بيانات **Room (SQLite)** على جهازك فقط — لا يتم حفظ أو رفع نصوص رسائل SMS الخام، ولا يتم طلب أو تخزين `PIN` أو `CVV` أو `OTP`.
- **دعم المحافظ والبنوك المصرية (عربي + إنجليزي):** Vodafone Cash، e& money (اتصالات كاش)، Orange Cash، WE Pay، QNB، CIB، البنك الأهلي، بنك مصر، بنك الإسكندرية، AAIB، HSBC، FABMISR، ADIB، Telda، و InstaPay.
- **اكتشاف تلقائي للحسابات والمعاملات:**
  - فحص محلي لرسائل SMS لاكتشاف المحافظ والكروت (مع فصل الفيزا بآخر 4 أرقام مثل `QNB •••• 1676` و `QNB •••• 6006`).
  - استقبال تلقائي للرسائل المالية الجديدة في الخلفية (`FinancialSmsReceiver`).
  - حظر تلقائي لرسائل الـ **OTP**، الدعاية والإعلانات، ورسائل النصب من الأرقام الشخصية (`010/011/012/015`).
  - إظهار أسماء المحوّلين من جهات اتصالك (`ContactsHelper`) ومن الاسم المسجل في الرسالة (`المسجل بإسم/باسم`).
- **دقة محاسبية عالية:**
  - حساب المبالغ بوحدات صحيحة (`Long` بالقروش) لمنع أخطاء الفاصلة العشرية.
  - تثبيت الرصيد الحالي على أحدث رصيد مبلّغ من المزود + تسوية الرصيد (`ADJUSTMENT`) + استعلام USSD سريع.
  - فصل إجمالي السيولة/الأصول عن مديونية الكريدت كارد، واستبعاد التحويلات الداخلية فقط من إجمالي الدخل والمصروف.
  - دمج الكروت المرتبطة بالحساب البنكي (`Account Aliases`).
- **التقارير والتصدير والأمان:**
  - رسم بياني **Donut Chart** للمصروف حسب الفئة (مع تصنيف تلقائي `AutoCategorizer`) + رسم **الاتجاه الشهري** لآخر 6 أشهر.
  - تصدير المعاملات بصيغة **CSV**.
  - قفل اختياري للتطبيق برمز **PIN** (محفوظ كـ salted SHA-256 hash) + وضع إخفاء الأرصدة (Privacy Mode) + الوضع الداكن (Dark Mode).

## التقنيات المستخدمة (Tech Stack)
- **Language:** Kotlin 2.0
- **UI:** Jetpack Compose + Material 3 (RTL + `Tajawal` font)
- **Local DB:** Room (SQLite) with non-destructive migrations (`v1 → v2 → v3`) & exported schemas
- **Async:** Kotlin Coroutines & Flow
- **Cloud-Ready (Optional):** Supabase PostgreSQL schema + Row Level Security ([001_initial_schema.sql](supabase/migrations/001_initial_schema.sql)) + local `SyncQueue`
- **Testing:** JUnit 4 (`17/17` unit tests passing)

## البناء والتشغيل (Build & Test)
```bash
# Run all unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug

# Build release APK
gradle assembleRelease
```

## التوثيق والخصوصية (Documentation)
- [MASROOFY.md](MASROOFY.md) — المواصفات الكاملة وخطة التنفيذ.
- [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md) — سياسة الخصوصية.
- [docs/DATA_SAFETY_PLAY_CONSOLE.md](docs/DATA_SAFETY_PLAY_CONSOLE.md) — دليل نموذج Google Play Data Safety.
- [docs/GOOGLE_PLAY_SMS_POLICY_REVIEW.md](docs/GOOGLE_PLAY_SMS_POLICY_REVIEW.md) — مراجعة سياسة صلاحيات SMS على Google Play.
- [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md) — قائمة الجاهزية للنشر.
