# DINOVA — o'zgarishlar tarixi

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
