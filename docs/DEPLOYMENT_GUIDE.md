# HIDAYA – هداية: Comprehensive Engineering, Deployment & Store Publishing Guide

## 1. Architecture Overview
- **Frontend & Shared Codebase**: React 19 + TypeScript + Vite + Tailwind CSS v4.
- **Native Mobile Packaging**: Capacitor (`com.hidaya.islamicapp`, appName `HIDAYA`) targeting Android and iOS from the single `dist/` web build.
- **Backend & Sync**: Firebase Authentication (Google Sign-In), Cloud Firestore (owner-isolated security rules in `firestore.rules`), Firebase Analytics, App Check, and Firebase Cloud Messaging (optional env keys in `.env.example`).
- **Guest Mode**: Fully functional out of the box using `localStorage` and `IndexedDB` (`hidaya_offline_db`) without requiring sign-in.

---

## 2. Local Development & Testing
```bash
npm install
npm run dev          # Starts Vite dev server on port 3000
npm run lint         # TypeScript check (tsc --noEmit)
npm run test         # Runs unit & integration test suite (Vitest)
npm run build        # Builds production bundle into dist/
```

---

## 3. Verified Religious Data Sources & Integrity Policy
- **Prayer Times & Qibla**: Computed deterministically offline via the astronomical `adhan` library (`src/services/prayerService.ts`) using verified coordinate, calculation method, Asr madhab, high-latitude rules, and IANA timezone / DST handling.
- **Hijri Calendar**: Umm al-Qura calendar via `Intl.DateTimeFormat('en-u-ca-islamic-umalqura')` with tabular fallback (`src/services/calendarService.ts`), clearly stating crescent-sighting dependence.
- **Holy Quran**: Verified Uthmani script (`quran-uthmani`), Sahih International (`en.sahih`), Tafsir Al-Muyassar (`ar.muyassar`), and verified audio recitations sourced from `https://api.alquran.cloud/v1` and cached offline in IndexedDB. **No AI-generated Quranic text is permitted.**
- **Hadith, Adhkar, Duas & Knowledge**: Verified classical collections (*Sahih al-Bukhari*, *Sahih Muslim*, *Hisn al-Muslim*, *Ar-Raheeq Al-Makhtum*, *Fiqh as-Sunnah*) with explicit book, chapter, number, and grade metadata (`src/data/`). General supplications are explicitly separated from Ma'thur Sunnah texts.

---

## 4. Firebase Configuration & Security
- `firebase-blueprint.json`: Canonical schema for `/users/{userId}` and subcollections (`settings`, `progress`, `favorites`, `reminders`, `worshipLogs`).
- `firestore.rules`: Enforces `email_verified == true`, strict `request.auth.uid == userId`, bounded strings/arrays, server timestamp validation, and zero cross-user listing.
- **No Secret Keys in Client Code**: Never commit service account JSONs or private keys. Configure optional public Web keys (`VITE_FIREBASE_VAPID_KEY`, `VITE_FIREBASE_APPCHECK_RECAPTCHA_KEY`, `VITE_FIREBASE_MEASUREMENT_ID`) via `.env`.

---

## 5. Google AdMob, GDPR/UMP Consent & `app-ads.txt`
- Integrated via `@capacitor-community/admob` in `src/services/admobService.ts`.
- **Development Safety**: Defaults to Google's official Test Ad Unit IDs (`VITE_ADMOB_TESTING_MODE="true"`).
- **Devotional Zone Protection**: Ads are programmatically blocked on Quran, Prayer Times/Adhan, Adhkar, Tasbih, Duas, Qibla, and Hadith screens.
- **Consent Management**: EEA/UK compliant consent controls (`personalized`, `non_personalized`, `declined`) available in `ConsentBanner` and `SettingsView`.
- **`app-ads.txt`**: Update `/public/app-ads.txt` with your verified AdMob Publisher ID (`pub-XXXXXXXXXXXXXXXX`) and host it at the root of your developer website domain.

---

## 6. Capacitor Android & iOS Build Instructions

### A. Initial Native Project Generation
```bash
npm run build
npx cap add android
npx cap add ios
npx cap sync
```

### B. Android (Google Play `.aab` Release)
1. Ensure Android Studio & JDK 17+ are installed.
2. Add your AdMob Application ID to `android/app/src/main/AndroidManifest.xml`:
   ```xml
   <meta-data
       android:name="com.google.android.gms.ads.APPLICATION_ID"
       android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY"/>
   ```
3. Verify permissions in `AndroidManifest.xml`: `INTERNET`, `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `VIBRATE`.
4. Run `npm run cap:android` to open Android Studio.
5. Generate an upload keystore (`keytool -genkey -v -keystore hidaya-release.jks ...`) and configure signing in `android/app/build.gradle`.
6. Build release bundle: **Build > Generate Signed Bundle / APK > Android App Bundle (.aab)** or `./gradlew bundleRelease`.
7. Upload the signed `.aab` to **Google Play Console**.

### C. iOS (App Store Connect & TestFlight — Requires macOS + Xcode)
> **Note**: Building, signing, and archiving an iOS binary requires a **Mac running macOS and Xcode**.
1. Run `npm run cap:sync` and `npm run cap:ios` on a Mac with Xcode & CocoaPods installed (`cd ios/App && pod install`).
2. In Xcode, configure **Signing & Capabilities**: select your Apple Developer Team, Bundle Identifier (`com.hidaya.islamicapp`), and enable **Push Notifications** (if using FCM).
3. In `ios/App/App/Info.plist`, add required usage descriptions and AdMob `GADApplicationIdentifier`:
   - `NSLocationWhenInUseUsageDescription`: Used to calculate accurate local prayer times and Qibla direction.
   - `GADApplicationIdentifier`: Your iOS AdMob App ID.
4. Select **Any iOS Device (arm64)** > **Product > Archive** > **Distribute App** > **App Store Connect** (TestFlight & Production release).

---

## 7. App Store & Google Play Store Listings (AR & EN)

### Arabic Listing
- **اسم التطبيق**: HIDAYA – هداية
- **الوصف المختصر**: منصة إسلامية يومية شاملة لمواقيت الصلاة والقرآن الكريم والأذكار والقبلة والتقويم الهجري.
- **الوصف الكامل**: تطبيق هداية يجمع احتياجات المسلم اليومية في تصميم هادئ ومنظم: مواقيت الصلاة الدقيقة حسب موقعك ومدينتك، مصحف إلكتروني كامل بـ ١١٤ سورة بالرسم العثماني مع التفسير والتلاوة والاستخدام دون إنترنت، تقويم هجري وميلادي، بوصلة القبلة، أذكار الصباح والمساء، المسبحة الإلكترونية، أحاديث وأدعية موثقة، حاسبة الزكاة، ومركز رمضان. يعمل في وضع الزائر دون تسجيل مع مزامنة سحابية اختيارية.

### English Listing
- **App Name**: HIDAYA – هداية
- **Short Description**: All-in-one daily Islamic platform for Prayer Times, Holy Quran, Qibla, Adhkar & Hijri Calendar.
- **Full Description**: HIDAYA brings essential daily Islamic tools together in a serene, thoughtfully structured interface: accurate astronomical Prayer Times & Adhan alerts, full 114-Surah Uthmani Quran with Tafsir, audio reciters and offline download, Hijri & Gregorian calendar, Qibla compass, verified Adhkar & Hadith, Duas, Digital Tasbih, Zakat calculator, Ramadan Hub, and Islamic Knowledge quizzes. Works completely in Guest Mode with optional Google cloud sync.
