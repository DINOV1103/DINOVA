# DINOVA 3.0 — Smart Life Assistant (Signature Edition)

**Bitta ilova. Hammasi nazoratda.** · *One App. Everything in Control.*

Native Android ilova (Kotlin + Jetpack Compose + Material 3): vazifalar, aqlli eslatmalar, kalendar, Markaziy bank valyuta kurslari, ob-havo va unumdorlik vositalari — bitta premium ilovada.

## APK yuklab olish

Har bir `main` ga push qilinganda GitHub Actions avtomatik release APK yig'adi:

- **Releases → `latest` → `DINOVA.apk`** — telefondan to'g'ridan-to'g'ri yuklab o'rnating.
- Yoki **Actions → oxirgi ishga tushirish → Artifacts → `DINOVA-apk`**.

Release APK `sign_release.sh` bilan imzolanadi: maxfiy kalit repoda faqat shifrlangan `signing.enc` ko'rinishida turadi,
ochish paroli GitHub Secret `DINOVA_SIGNING_PASSPHRASE`da. APK Signature Scheme v3 kalit almashtirish tufayli 1.0/2.0
o'rnatilgan telefonlar ma'lumotni yo'qotmasdan 3.0 ga yangilanadi. Secret o'rnatilmagan bo'lsa, CI imzolanmagan APK
yig'adi va Release'ni yangilamaydi.

Secret qo'shish: **Settings → Secrets and variables → Actions → New repository secret** →
`DINOVA_SIGNING_PASSPHRASE`.

## Imkoniyatlar

| Bo'lim | Nimalar bor |
|---|---|
| **Bosh sahifa** | Shaxsiy boshqaruv markazi: DinovaSignatureClock (yagona flip soat, tog' ufqi), ism bilan salomlashuv, unumdorlik + keyingi vazifa va ortga sanoq, ob-havo, USD/UZS mini grafik, tezkor vazifa, bugungi reja vaqt chizig'i (bajarish / kechiktirish / tahrirlash), yaqin eslatmalar |
| **Vazifalar** | Yaratish/tahrirlash/o'chirish, sana va aniq vaqt, tavsif, muhimlik (past/o'rta/yuqori), eslatma (vaqtida / 5–60 daq oldin), takrorlash (har kuni/hafta/oy/maxsus kunlar), bajarildi, kechiktirish, boshqa sanaga ko'chirish |
| **Eslatmalar** | AlarmManager (aniq vaqt, Doze'da ham), 4 tezkor tugma: *Bajarildi / +10 daq / +30 daq / Boshqa vaqt*, ovoz rejimi (ovoz/tebranish/ovozsiz + o'z ringtone), qayta yuklanganda tiklash |
| **Kalendar** | Oylik to'r, nuqta-indikatorlar (muhimlik rangida), bugungi kun, swipe/strelka bilan oy almashtirish, kunlik reja, tezkor qo'shish |
| **Valyuta** | USD, EUR, RUB, GBP, KZT, CNY — **cbu.uz rasmiy kursi**, o'zgarish va foiz, konverter (UZS bilan), 7/30/90 kunlik grafik, yangilangan vaqt, oflayn kesh |
| **Ob-havo** | Open-Meteo: harorat, holat, sezilishi, namlik, shamol, bosim, quyosh chiqishi/botishi, 24 soatlik va 5 kunlik prognoz, shahar qidirish, ixtiyoriy joylashuv |
| **Boshqalar** | Budilnik (to'liq ekran), qaydlar, kunlik maqsadlar, odatlar (streak), suv ichish (+eslatma), tug'ilgan kunlar, muhim sanalar, Pomodoro, xaridlar ro'yxati, statistika |
| **Statistika** | Kunlik/haftalik/oylik grafiklar, bajarish foizi, o'tkazib yuborilganlar, ketma-ket kunlar, 16 haftalik faollik xaritasi |
| **Profil** | Ism, jami bajarilgan vazifalar, ketma-ket kunlar, jami fokus, 30 kunlik bajarish foizi |
| **Sozlamalar** | Til (uz/ru/en), mavzu (tungi/kunduzgi/tizim), bildirishnomalar va ruxsatlar, ovoz, 12/24 soat, vaqt zonasi (standart Asia/Tashkent), hafta boshi, joylashuv, zaxira nusxa/tiklash (JSON), ilova haqida, maxfiylik siyosati |

## Arxitektura

```
uz.dinova.app
├── DinovaApp, AppContainer (qo'lda DI), MainActivity
├── core      — vaqt/format, takrorlash hisobi, uz/ru/en tarjimalar (Strings*.kt)
├── data      — Room (12 jadval), DataStore sozlamalar, repozitoriylar, zaxira
│   └── remote — Retrofit: CBU, Open-Meteo forecast + geocoding
├── notify    — Notifier, ReminderScheduler (AlarmManager), receiverlar, WorkManager, Pomodoro, AlarmActivity
└── ui        — dizayn tizimi (Theme, Components, Charts, Logo), navigatsiya (Root)
    └── screens — Home, Calendar, Currency, Weather, Tools, Insight, Settings
```

MVVM: har ekranning ViewModel'i `StateFlow` chiqaradi, UI `collectAsStateWithLifecycle` bilan kuzatadi.
Texnologiyalar: Kotlin 2.0, Compose BOM 2024.12, Material 3, Navigation Compose, Room 2.6 (KSP), DataStore, WorkManager, AlarmManager, Retrofit 2.11 + kotlinx.serialization, Coroutines/Flow, SplashScreen API. minSdk 26 (Android 8.0), targetSdk 35.

## Repo tuzilmasi (papkasiz)

Telefondan GitHub'ga yuklash qulay bo'lishi uchun barcha fayllar repo ildizida:

| Repo'dagi fayl | Android loyihadagi joyi |
|---|---|
| `*.kt` | `app/src/main/java/<package>/` (fayldagi `package` qatoriga ko'ra) |
| `test__X.kt` | `app/src/test/java/<package>/X.kt` — JVM unit testlar |
| `androidTest__X.kt` | `app/src/androidTest/java/<package>/X.kt` — emulator testlari |
| `app.lint.xml` | `app/lint.xml` |
| `res__<papka>__<fayl>` | `app/src/main/res/<papka>/<fayl>` |
| `app.build.gradle.kts` | `app/build.gradle.kts` |
| `AndroidManifest.xml`, `proguard-rules.pro` | `app/src/main/`, `app/` |

`assemble.sh` shu tuzilmani avtomatik yig'adi.

## Android Studio'da ochish va yig'ish

```bash
bash assemble.sh build-project       # standart loyiha papkasi yaratiladi
cd build-project
gradle wrapper --gradle-version 8.11.1   # (bir marta, agar gradlew kerak bo'lsa)
./gradlew assembleRelease            # APK: app/build/outputs/apk/release/app-release.apk
```

Yoki `build-project` papkasini Android Studio'da **Open** qiling. Talablar: JDK 17, Android SDK 35.

Testlar va lint:

```bash
./gradlew testReleaseUnitTest lintRelease      # JVM testlar + release lint
./gradlew connectedDebugAndroidTest            # emulator/telefon ulangan bo'lsa
```

Mahalliy `assembleRelease` imzolanmagan APK beradi (`app-release-unsigned.apk`); imzolash uchun
`DINOVA_SIGNING_PASSPHRASE=... bash ../sign_release.sh app/build/outputs/apk/release/app-release-unsigned.apk DINOVA.apk`.

## Ruxsatlar

`INTERNET` (kurs va ob-havo), `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM` (aniq eslatma), `USE_FULL_SCREEN_INTENT` (budilnik), `RECEIVE_BOOT_COMPLETED` (tiklash), `VIBRATE`, `ACCESS_COARSE_LOCATION` (ixtiyoriy, ob-havo).

Samsung/Xiaomi kabi qurilmalarda eslatmalar kechikmasligi uchun: **Sozlamalar → Batareya optimallashtirish → DINOVA → Cheklovsiz**.

## Ma'lumot manbalari

- Valyuta: O'zbekiston Respublikasi Markaziy banki — `https://cbu.uz/uz/arkhiv-kursov-valyut/json/`
- Ob-havo: Open-Meteo — `https://api.open-meteo.com/v1/forecast` (API kalit talab qilinmaydi)

Ilova soxta yoki taxminiy moliyaviy ma'lumot ko'rsatmaydi: grafik nuqtalari faqat CBU javobidagi haqiqiy sanalar bilan saqlanadi.

Brend qo'llanmasi: [BRENDING.md](BRENDING.md) · O'zgarishlar: [CHANGELOG.md](CHANGELOG.md)
