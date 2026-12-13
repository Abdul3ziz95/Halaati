# حالاتـي | Halaati

تطبيق أندرويد أصلي (Kotlin + Jetpack Compose + Material 3) لتقطيع الفيديوهات إلى مقاطع مناسبة لحالات واتساب، واستعراض وحفظ حالات واتساب (صور وفيديو) المتاحة محلياً على الجهاز.

**مجاني بالكامل • بدون إعلانات • بدون اشتراكات • بدون حساب • بدون صلاحية إنترنت — كل المعالجة تتم على جهازك.**

- اسم الحزمة: `com.abdul3ziz.halaati`
- المطوّر: Abdulaziz Khalifa
- الرخصة: MIT
- الحد الأدنى: Android 8.0 (API 26) — المستهدف: API 37

## الوظائف

| الوظيفة | ملاحظات |
|---|---|
| تقطيع الفيديو (15/30/45/60/90 ث) | Media3 Transformer، قص دقيق بالإطار، الصوت محفوظ، الاتجاه ونسبة الأبعاد محفوظان |
| الجودة الأصلية | نسخ مباشر للتيار مع إعادة ترميز إطارات قليلة عند نقطة القص فقط (Trim Optimization)، وتراجع تلقائي لترميز كامل بنفس البت-ريت الأصلي عند تعذّره |
| جودة عالية/متوسطة/منخفضة | H.264/AAC، بدون تكبير للدقة، بت-ريت لا يتجاوز المصدر (1080p/720p/480p) |
| تقدم بالنسبة المئوية + إلغاء | إشعار تقدم مع زر إلغاء، خدمة أمامية (mediaProcessing/dataSync) |
| حفظ المقاطع تلقائياً | ألبوم `Movies/Halaati` في المعرض عبر MediaStore (أو مجلد SAF مخصص) |
| مشاركة مقطع/كل المقاطع بالترتيب | Sharesheet الرسمي أو واتساب/واتساب الأعمال مباشرة متى كانا مثبتين |
| حالات الصور والفيديوهات | منح مجلد واتساب/الأعمال بمنتقي النظام (SAF) مرة واحدة — يشمل الحسابات المتعددة |
| حفظ الحالات | نسخ بايت-ببايت بدون إعادة ضغط إلى `Pictures/Halaati` أو `Movies/Halaati` |
| الملفات المحفوظة | معاينة/تشغيل/مشاركة/حذف + الحجم والتاريخ + فتح موقع الحفظ |
| الإعدادات | اللغة، المظهر، مدة/جودة افتراضية، مجلد الحفظ، مجلدات الحالات — محفوظة بـ DataStore |
| العربية (افتراضية) والإنجليزية | تبديل داخل التطبيق بدون إعدادات النظام، RTL/LTR تلقائي |
| الوضع الداكن/الفاتح/حسب النظام | هوية بصرية أصلية |

## القيود المعروفة (بصدق)

1. **مجلد الحالات على أندرويد 11+**: النظام يحمي `Android/media`. يمنح المستخدم الوصول مرة واحدة عبر منتقي المجلدات الرسمي. بعض الأجهزة/الإصدارات (خصوصاً أندرويد 14+ وبعض واجهات الشركات) قد ترفض منح هذا المجلد؛ عندها تظهر شاشة إرشادية واضحة بدل ادعاء عمل الوظيفة. لا يمكن تجاوز حماية النظام، ولا تظهر حالات لم يشاهدها المستخدم.
2. **النشر على واتساب**: الترتيب داخل المشاركة محفوظ، لكن واتساب نفسه يطلب تأكيد النشر لكل مقطع؛ لا يوجد نشر تلقائي للحالات (قيود واتساب).
3. **موت العملية**: إذا قتل النظام التطبيق أثناء التصدير تُنظَّف الملفات المؤقتة عند التشغيل التالي؛ المقاطع المكتملة تبقى محفوظة في المعرض. لا يُستأنف التصدير تلقائياً.
4. **الجزء الأخير**: الذيل الأقصر من ثانية يُدمج في المقطع الأخير (ما دام الناتج ≤ 90 ث)؛ وإلا يصبح مقطعاً مستقلاً.
5. **حالات الصوت (Voice)**: خارج النطاق — صور وفيديو فقط.
6. أندرويد 8/9 يحتاج صلاحية `WRITE_EXTERNAL_STORAGE` للحفظ في المعرض؛ أندرويد 10+ لا يحتاج أي صلاحية تخزين.

## البناء من الهاتف عبر GitHub Actions (بدون كمبيوتر)

1. تبويب **Actions** → **Build Halaati APK** → **Run workflow**.
2. انتظر اكتمال التشغيل (أول بناء يستغرق عدة دقائق لتنزيل الاعتماديات).
3. نزّل **Halaati-debug-APK** من قسم Artifacts أسفل صفحة التشغيل (ملف zip يحتوي APK).
4. فك الضغط وافتح الـ APK واسمح بالتثبيت من مصادر غير معروفة.

لأي تعديل لاحق: عدّل الملفات من واجهة GitHub وسيُبنى تلقائياً مع كل push.

### توقيع نسخة Release (اختياري)

أضف في **Settings → Secrets and variables → Actions**:
`SIGNING_KEYSTORE_BASE64` (ملف jks بترميز base64)، `SIGNING_STORE_PASSWORD`، `SIGNING_KEY_ALIAS`، `SIGNING_KEY_PASSWORD`.
بدونها تُوقَّع نسخة Release بمفتاح debug وتبقى قابلة للتثبيت. **لا تضع أي مفاتيح داخل المستودع.**

### البناء محلياً (للمطورين على كمبيوتر)

Android Studio الحديث، أو: `gradle wrapper --gradle-version 9.8.0` ثم `./gradlew :app:assembleDebug`.

## الصلاحيات ولماذا

| الصلاحية | السبب |
|---|---|
| `FOREGROUND_SERVICE` + `DATA_SYNC` + `MEDIA_PROCESSING` | استمرار التقطيع الطويل في الخلفية مع إشعار تقدم |
| `POST_NOTIFICATIONS` (13+) | إظهار إشعار التقدم/الانتهاء (يُطلب مرة واحدة) |
| `WAKE_LOCK` | عدم توقف المعالج عند انطفاء الشاشة أثناء التصدير |
| `WRITE_EXTERNAL_STORAGE` (حتى API 28 فقط) | الحفظ في المعرض على أندرويد 8/9 |
| لا `INTERNET` ولا `READ_EXTERNAL_STORAGE` | التطبيق لا يتصل بالإنترنت إطلاقاً؛ الوصول للملفات عبر Photo Picker وSAF وMediaStore فقط |

## البنية

    app/src/main/java/com/abdul3ziz/halaati/
    |-- data/     النماذج + مستودع الإعدادات (DataStore)
    |-- video/    SegmentPlanner + QualitySpec + SplitEngine (Media3) + ExportService
    |-- media/    MediaRepository (MediaStore/SAF) + StatusRepository (.Statuses) + Thumbnails
    |-- share/    ShareHelper (Sharesheet / WhatsApp / Business)
    |-- ui/       Compose: الثيم، التنقل والقائمة الجانبية، الشاشات + ViewModels
    |-- util/     تنسيق المدة/الحجم/التاريخ (مختبَر على JVM)

## الاختبارات

- `gradle :app:testDebugUnitTest` — اختبارات JVM لرياضيات التقطيع (تغطية كاملة بلا فجوات/تداخل، الذيل، سقف 90ث)، مواصفات الجودة (عدم التكبير، سقف البت-ريت)، والتنسيق. تُنفَّذ تلقائياً في CI.
- `assembleDebugAndroidTest` — يُترجَم اختبار الإطلاق الآلي في CI (تشغيله يحتاج جهازاً/محاكياً).
- اختبار الجهاز الفعلي (HONOR/Samsung، الصوت، المشاركة، RTL) يتم بتثبيت APK الناتج.

## الخصوصية

لا جمع بيانات، لا تتبع، لا إعلانات، لا رفع ملفات. كل شيء محلي. الملفات الأصلية لا تُحذف أبداً دون تأكيد صريح داخل التطبيق.

## الاعتمادات والرخص

- الكود أصلي لهذا المشروع برخصة MIT © 2026 Abdulaziz Khalifa.
- مرجع وظيفي/تقني: [StatusCut](https://github.com/DeveloperSarim/StatusCut) برخصة MIT © 2026 DeveloperSarim — دُرس منه نمط Trim Optimization والوصول لمجلد الحالات عبر SAF ونمط الخدمة الأمامية؛ الاسم والهوية والتصميم وبنية الكود مستقلة. التفاصيل في `THIRD_PARTY.md`.
- Media3 / AndroidX / Compose / أيقونات Material: Apache 2.0.

---

## English (summary)

Halaati is a fully offline, ad-free Android app (Kotlin, Compose, Material 3) that splits long videos into WhatsApp-status clips (15–90 s) with Media3 Transformer — frame-accurate, audio preserved, original-quality fast path with automatic full-quality fallback — and browses/saves watched WhatsApp photo & video statuses via the official SAF folder grant (WhatsApp + Business, multi-account aware). Ordered sharing via the Android Sharesheet or directly to WhatsApp/Business. Arabic-first (RTL) with in-app English switch, light/dark themes, persistent settings, gallery albums `Movies/Halaati` & `Pictures/Halaati`. Cloud-built via GitHub Actions. Known limits: Android 11+ folder restrictions vary by OEM/OS; WhatsApp confirms each post itself; exports do not survive process death. MIT licensed.
