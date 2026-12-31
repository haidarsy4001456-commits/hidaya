# هداية (HIDAYA) — مشروع Android Studio الجاهز للبناء والنشر المحلي (`com.hidaya.app`)

هذا المجلد يحتوي على مشروع **Android Kotlin / Jetpack Compose** متكامل وجاهز للاستيراد مباشرة في **Android Studio**، ويعمل **100% أوفلاين بدون إعلانات أو مفاتيح API**.

> **تنبيه مهم:** المعاينة التفاعلية الحية داخل المتصفح تعمل عبر تطبيق الويب/PWA (`src/`)، بينما تُبنى حزمة **APK / AAB** الموقّعة محلياً عبر **Android Studio** من هذا المجلد.

## محتويات المشروع الجاهزة
- **ملفات Gradle الكاملة:** `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `app/build.gradle.kts`, `app/proguard-rules.pro`.
- **نقطة التطبيق والخلفيات:** `HidayaApplication.kt` (`@HiltAndroidApp` + `HiltWorkerFactory`) مع إزالة المهيّئ الافتراضي لـ WorkManager في `AndroidManifest.xml`.
- **أيقونات التطبيق بكافة الكثافات:** أيقونة تكيّفية (`mipmap-anydpi-v26/`) + أيقونات PNG حقيقية (`mdpi`–`xxxhdpi`).
- **ويدجت الشاشة الرئيسية أوفلاين:** `widget/HidayaCounterWidget.kt` + `res/layout/widget_hidaya_counter.xml` + `res/xml/hidaya_counter_widget_info.xml` لعدّ التسبيح بنقرة واحدة مباشرة من الشاشة الرئيسية.
- **الشاشات الخمس الكاملة:**
  - `ui/counter/` — شاشة العداد (5 أنماط تبدأ بالمسبحة كوضع أول وافتراضي + خاتم التسبيح + اهتزاز `VibrationEffect` متدرج).
  - `ui/athkar/` — بطاقتا الصباح والمساء مع نسبة إنجاز مستقلة + بحث سريع + إضافة/حذف أذكار مخصصة.
  - `ui/reminders/` — جدولة الصلاة على النبي ﷺ «كل وقت بوقته» + الصباح والمساء + استيراد صوت محلي + ساعات الهدوء.
  - `ui/stats/` — الإحصائيات والرسوم البيانية والخريطة الحرارية وسلسلة الالتزام.
  - `ui/settings/` — المظهر (زمردي داكن / عاجي فاتح)، طلاء الخاتم، الأهداف اليومية، والنسخ الاحتياطي JSON Schema v2.
- **اختبارات الوحدة:** `HidayaDomainTest.kt` و`BackupAndWirdEdgeCasesTest.kt`.

## خطوات البناء والتوقيع والنشر المحلي
1. افتح مجلد `native-android/` مباشرة داخل **Android Studio Ladybug أو أحدث** (JDK 17).
2. أضف ملفات خط **Tajawal** (`tajawal_regular.ttf`, `tajawal_medium.ttf`, `tajawal_bold.ttf`) داخل `app/src/main/res/font/` وحدّث `TajawalFamily` في `ui/theme/Type.kt`.
3. شغّل الاختبارات المحلية:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. لتوليد نسخة **APK موقّعة للتوزيع المحلي**:
   - من Android Studio: **Build → Generate Signed App Bundle / APK → APK → Release**.
   - أو عبر Gradle بعد ضبط مفتاح التوقيع (`keystore.properties` خارج Git):
     ```bash
     ./gradlew assembleRelease
     ```
5. لتوليد نسخة **AAB** لمتجر Google Play:
   ```bash
   ./gradlew bundleRelease
   ```
