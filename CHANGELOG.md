# DINOVA — o'zgarishlar tarixi

## 3.0.0 — Signature Edition (2026-12-02)

Loyiha noldan qayta yozilmadi. Barcha funksiyalar, navigatsiya yo'llari, eslatmalar, API integratsiyalari va
uz/ru/en tarjimalari saqlandi. versionCode 3, versionName 3.0.0.

### Dizayn tizimi — yagona palitra
- Yangi palitra: fon `#030B17` / `#061525`, karta `#081C30`, ko'tarilgan `#10283D`, ko'k `#007BFF`,
  havorang `#00C8FF`, chegara `#168DCA`, matn `#F1F5F9` / `#94B0C8`; holatlar `#10B981` / `#F59E0B` / `#EF4444`.
- Yashil/sariq/qizil endi faqat holatlar uchun: ob-havo ikonkalari, Pomodoro bosqichlari, tug'ilgan kunlar,
  bildirishnoma turlari, sozlama ikonkalari, qayd va odat yorliqlari ko'k oilasiga o'tkazildi
  (qayd/odat rang indekslari o'zgarmagan — bazadagi qiymatlar avvalgidek ishlaydi).
- Shisha kartalar (`GlassCard`), ajratilgan kartalar (`GlowCard`, 2.0 dagi `HudCard` o'rniga), HUD burchak qavslari olib tashlandi.
- Brend shrifti: Montserrat (variable, lotin + kirill, ~150 KB, SIL OFL 1.1).
- Atmosfera foni: chuqur ko'k gradient, yuqori o'ngda yorug'lik yoyi, pastda tepaliklar va nuqtali to'lqin — Canvas, rasm faylisiz.
- Kunduzgi mavzu o'sha ko'k identitetda; flip plitkalar ikkala mavzuda to'q metall.

### Logotip — "Split D"
- Yangi minimal belgi: flip-soat plitkasi kabi ikkiga bo'lingan geometrik D, bir xil qalinlik, yulduz va orbitasiz.
- So'z belgisi: Montserrat Bold, +0.14 em; SVG'da harflar konturga aylantirilgan.
- Yangilangan: adaptive launcher ikonka, monoxrom (themed) ikonka, splash, bildirishnoma ikonkasi, SVG/PNG to'plami
  (`dinova_logo_*.svg`, `dinova_symbol_*.svg`, `dinova_wordmark.svg`).

### DinovaSignatureClock — yagona doimiy soat
- 2.0 dagi uch rejim (HUD / Flip / Minimal), soatni bosib almashtirish va sozlamalardagi "Soat ko'rinishi" olib tashlandi.
- To'rtta metall flip plitka, shisha aksi, ko'k chegara, mexanik bo'linish chizig'i, haqiqiy flip animatsiyasi,
  kichik havorang ikki nuqta, alohida soniya chizig'i, mahalliy sana, vaqt zonasi, pastda tog' ufqi.
- Eski `clock_mode` sozlamasi o'qilmaydi va birinchi saqlashda o'chiriladi — dizaynga ta'sir qilmaydi.
- Faqat raqamlar o'zgarganda qayta kompozitsiya; flip va soniya chizig'i `graphicsLayer`/chizish bosqichida;
  ilova ko'rinmasa taymer to'xtaydi; "animatsiyalarni o'chirish" sozlamasiga bo'ysunadi.

### Bosh sahifa
- Sarlavha: logotip, ko'k "+" (tezkor vazifa), qo'ng'iroqcha, profil avatari.
- Salomlashuv saqlangan ism bilan ("Xayrli kun, **DINOV** 👋") va bugungi rejaga qarab xulosa.
- Bitta unumdorlik kartasi: halqa (0% da soxta yoy yo'q), bajarildi/qoldi, keyingi vazifa va jonli ortga sanoq;
  vazifa bo'lmasa — illyustratsiyali bo'sh holat.
- Ob-havo (harorat, holat, shahar, minimal illyustratsiya) va USD/UZS (kurs, o'zgarish %, 14 kunlik haqiqiy
  CBU nuqtalaridan mini grafik) kartalari; yuklanayotganda skelet, eskirgan bo'lsa "Kesh · vaqt" yorlig'i.
- Bugungi reja: vaqt chizig'i, muhimlik belgisi, holat nuqtasi, kartada "Bajarildi", "Kechiktirish"
  (+1 soat / ertaga / boshqa vaqt) va "Tahrirlash" amallari.

### Navigatsiya va ekranlar
- Suzuvchi shisha pastki menyu, outline ikonkalar, faol bo'lim — ko'k kapsula, silliq animatsiya, tizim inset'lari.
- Yangi **Profil** ekrani: ism tahriri, jami bajarilgan vazifalar, ketma-ket kunlar, jami fokus, 30 kunlik bajarish foizi.
- Barcha ekranlar (vazifa muharriri, kalendar, valyuta, ob-havo, statistika, Pomodoro, suv, odatlar, qaydlar,
  maqsadlar, xaridlar, tug'ilgan kunlar, muhim sanalar, budilnik, bildirishnomalar, sozlamalar, splash) yangi
  komponentlarda; Material FAB'lar brend tugmasiga almashtirildi; budilnik ekranida imzo soat.
- Mikro-animatsiyalar: bosilganda kichrayish, bajarishda tebranish va "sakrash", ekran o'tishlari,
  progress halqasi animatsiyasi — tizimda animatsiyalar o'chirilgan bo'lsa o'chadi.

### Ma'lumotlar xavfsizligi
- `fallbackToDestructiveMigration()` olib tashlandi. DB v2: `tasks.notifiedAt` ustuni va `seriesId` indeksi,
  aniq `MIGRATION_1_2`. Noma'lum sxema o'zgarishi ma'lumotni o'chirmaydi — xato beradi (test bilan tasdiqlangan).
- Room sxemasi eksport qilinadi (`room-schemas/2.json`).
- Ob-havo: namlik/shamol/bosim kelmasa "—" (0 emas); harorat yoki ob-havo kodi bo'lmasa javob rad etiladi
  (oldin kod yo'q bo'lsa "ochiq osmon" chiqardi). 2.0 keshi yangi model bilan o'qiladi.

### Eslatmalar ishonchliligi
- Takroriy bildirishnoma himoyasi: har eslatma bir marta ko'rsatiladi (`notifiedAt`), erta/eskirgan signal qayta rejalanadi.
- Qurilma o'chiq yoki ilova to'xtatilgan paytda o'tib ketgan eslatmalar (oxirgi 12 soat) bir marta
  "O'tkazib yuborilgan eslatma" sifatida ko'rsatiladi.
- O'tgan vaqtga qo'yilgan eslatma keyinchalik "o'tkazib yuborilgan" deb chiqmaydi.
- Zaxiradan tiklashda eski signallar bekor qilinadi.
- `BootReceiver` faqat tizim amallarini qabul qiladi (lint: UnsafeProtectedBroadcastReceiver).

### API va kesh
- Valyuta va ob-havo uchun "oxirgi yangilash muvaffaqiyatsiz" holati; UI keshdan ko'rsatayotganini aniq bildiradi.
- Avtomatik yangilash: ilova ochilganda valyuta 3 soatdan, ob-havo 30 daqiqadan eski bo'lsa (daqiqada ko'pi bilan bir marta).
- Valyuta konverteri kiritishni xavfsiz o'qiydi (`CurrencyMath`).

### Imzo va build
- `debug.keystore` repodan va loyiha arxividan olib tashlandi. Release APK Gradle'da imzolanmaydi.
- Yangi maxfiy kalit (RSA 4096) faqat shifrlangan `signing.enc` (AES-256, PBKDF2) sifatida turadi,
  ochish paroli — GitHub Secret `DINOVA_SIGNING_PASSPHRASE`.
- APK Signature Scheme v3 kalit almashtirish (`sign_release.sh`, `--rotation-min-sdk-version 28`): 1.0/2.0
  o'rnatilgan qurilmalar ma'lumotni yo'qotmasdan yangilanadi; yangilangan qurilma endi faqat eski
  (ochiq) kalit bilan imzolangan APK'ni qabul qilmaydi.
- Release lint yoqildi (`checkReleaseBuilds`, `abortOnError`), `lint.xml`.
- Ishlatilmagan `ui-tooling` bog'liqliklari, 2.0 soat rejimlari kodi olib tashlandi; eskirgan ikonkalar AutoMirrored'ga o'tdi.

### Testlar
- 50 ta JVM unit test: takrorlash, sana/format, unumdorlik, valyuta konvertatsiyasi, CBU/Open-Meteo parsing,
  sozlamalar (DataStore), oflayn holat, budilnik/eslatma vaqtlari.
- Emulator testlari: vazifalar repozitoriysi (yaratish, tahrirlash, bajarish, o'chirish, kechiktirish, takrorlash,
  takroriy signal, o'tkazib yuborilgan eslatmalar), DB migratsiyasi, budilnikni rejalash, navigatsiya.
- Emulator skripti: 1.0 → 3.0 va 2.0 → 3.0 haqiqiy APK yangilanishi, kalit almashtirish himoyasi,
  bildirishnoma tugmalari, qayta yuklashdan keyin tiklash, unumdorlik o'lchovlari.

## 2.0.0 — Obsidian HUD redesign (2026-12-02)

Loyiha noldan qayta yozilmadi: barcha funksiyalar, Room bazasidagi yozuvlar, navigatsiya yo'llari,
eslatmalar rejalashtirish, API integratsiyalari va uz/ru/en tarjimalari saqlandi.
APK 1.0 ustidan o'rnatiladi (bir xil imzo, versionCode 2) — ma'lumotlar o'chmaydi.

### Yangi dizayn tizimi — Obsidian / Titanium
- Yangi palitra: fon `#080B10`, ikkinchi fon `#0D131C`, karta `#121923`, ko'tarilgan sirt `#1B2533`,
  kobalt `#2563EB`, elektr havorang `#00C8FF`, matn `#E8EDF5` / `#94A3B8`,
  holatlar `#10B981` / `#F59E0B` / `#EF4444`.
- Binafsha, pushti va ko'p rangli gradientlar olib tashlandi. Gradient faqat kichik urg'ularda (progress, soniya chizig'i).
- Ranglar semantik nomlandi: `primary`, `accent`, `success`, `warning`, `error`, `elevated` (`Theme.kt`).
- Titan kartalar: yaxlit sirt, yuqoridan tushuvchi 1dp yorug'lik chegarasi, asosiy kartalarda havorang yuqori chiziq.
- `HudCard` — HUD burchak qavslari bilan asosiy kartalar uchun.
- Fon: obsidian gradient, yuqoridan yumshoq kobalt nur, xira HUD nuqtali to'r.
- Tugmalar: yaxlit kobalt, nozik yuqori yorug'lik; chiplar: havorang indikator nuqtasi bilan.
- Bo'lim sarlavhalari HUD uslubida (katta harf, keng oraliq, havorang marker).
- Raqamlar `tnum` (bir xil kenglik) — soat va hisoblagichlar sakramaydi.
- Pastki menyu: titan panel, tanlangan bo'lim — ko'tarilgan sirt, havorang ikonka va yuqori nur chizig'i.
- Vositalar ekrani: monoxrom havorang ikonkalar (ko'p rangli emas).
- Kunduzgi mavzu yangi palitraga moslashtirildi (WCAG AA kontrast).

### DinovaClock — imzo komponenti (`Clock.kt`)
- To'liq Compose Canvas'da chizilgan futuristik aylana HUD:
  60 ta belgi (o'tgan soniyalar yonadi), silliq animatsiyali soniya yoyi va yorqin bosh nuqtasi,
  daqiqa progressi halqasi, 12 ta soat nuqtasi, yumshoq ko'k ichki yorug'lik.
- Markazda katta ingichka HH:MM, havorang soniyalar, 12 soatlik rejimda AM/PM.
- Sana va vaqt zonasi (masalan, `GMT+5 · TASHKENT`).
- Uch rejim: **HUD halqa**, **Varaqlanuvchi (flip)** — 3D varaqlanadigan raqamlar, **Minimal** — katta ingichka raqamlar.
  Soatga bosib almashtiriladi yoki Sozlamalar → Soat ko'rinishi; tanlov saqlanadi.
- Quvvat tejamkor: taymer faqat ekran ko'rinib turganda ishlaydi (`repeatOnLifecycle(STARTED)`),
  soniya animatsiyasi har soniyada ~0,4 s davom etadi va faqat chizish bosqichida yangilanadi (qayta kompozitsiyasiz).
- O'lchami ekran kengligiga moslashadi; ekran o'quvchi uchun vaqt va sana tavsifi bor.

### Bosh sahifa — shaxsiy boshqaruv markazi
- Minimal sarlavha: logotip, bildirishnomalar, profil.
- Salomlashish va aqlli xulosa.
- Imzo soat (HUD karta).
- Bento to'r (har xil o'lchamdagi kartalar):
  - Kunlik unumdorlik halqasi (bajarildi / qoldi);
  - **Keyingi vazifa** va unga qadar jonli ortga sanoq (HH:MM:SS);
  - Ob-havo va USD/UZS vidjetlari (bosilganda tegishli bo'limga o'tadi).
- Tezkor vazifa qo'shish.
- **Bugungi reja** — vaqt chizig'i: chapda vaqt, nur va holat nuqtalari (bajarilgan / muddati o'tgan / keyingisi).
- Yaqin eslatmalar ro'yxati.
- Ekran har soniyada qayta chizilmaydi — faqat soat va ortga sanoq yangilanadi.

### Boshqa yangilanishlar
- To'liq ekranli budilnik HUD soat bilan qayta ishlandi (pulslanuvchi havorang nur).
- Ilova ikonkasi, adaptive icon, splash va bildirishnoma rangi yangi palitraga o'tkazildi; SVG logotiplar yangilandi.
- Vazifa muharririda "Eslatma" qatori to'liq bosiladigan (faqat kalit emas) — qulayroq va ekran o'quvchi uchun to'g'ri.
- Yangi matnlar uch tilda: keyingi vazifa, boshlanishiga, bugungi reja, soat ko'rinishi.

### Tekshiruv
- GitHub Actions'da release APK yig'ildi (R8).
- Android 14 emulatorida avtomatik test: onboarding, vazifa yaratish (eslatmali), soat rejimlari,
  bento va vaqt chizig'i, kalendar, valyuta (jonli CBU), ob-havo (jonli Open-Meteo), budilnik, Pomodoro,
  statistika, sozlamalar, rus tili va kunduzgi mavzu.
- **Haqiqiy eslatma testi:** emulator soati eslatma vaqtiga surildi — AlarmManager bildirishnomani o'zi chiqardi,
  "Boshqa vaqt" tugmasi ilovani ochdi.

## 1.0.0 (2026-12-02)
Birinchi versiya: vazifalar, aqlli eslatmalar, kalendar, CBU valyuta, Open-Meteo ob-havo, budilnik, qaydlar,
maqsadlar, odatlar, suv, Pomodoro, sanalar, xaridlar, statistika, sozlamalar, zaxira/tiklash, uz/ru/en.
