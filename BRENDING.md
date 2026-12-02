# DINOVA — Brend qo'llanmasi (3.0 Signature Edition)

## 1. Nom va shior

- **Rasmiy nom:** DINOVA · **To'liq nom:** DINOVA Smart Life Assistant
- **Shior:** One App. Everything in Control. · *Bitta ilova. Hammasi nazoratda.* · *Одно приложение. Всё под контролем.*
- **Yozilishi:** har doim katta harflarda — `DINOVA`.

## 2. Brend xarakteri

Obsidian Dark · Electric Blue Glass · Futuristik hashamat · Premium minimalizm · Boshqaruv markazi.
Ovoz ohangi: qisqa, aniq, do'stona. Ilova "aqlli yordamchi" sifatida gapiradi:
*"Bugun 3 ta vazifa qoldi. Keyingisi: «Uchrashuv» — 14:30."*

## 3. Logotip — "Split D"

**G'oya.** Geometrik "D" harfi flip-soat plitkasi kabi gorizontal tirqish bilan ikki yarimga bo'lingan.
Tirqish DINOVA'ning imzo soatidagi mexanik bo'linish chizig'ini takrorlaydi: belgi — vaqt, o'zgarish
lahzasi va "keyingi qadam" ramzi. Yulduz, orbita, soya va murakkab effektlar yo'q.

**Qurilish (balandlik H ga nisbatan):**

| Parametr | Qiymat |
|---|---|
| Umumiy proporsiya (kenglik : balandlik) | 0.80 : 1 |
| Chiziq qalinligi (ustun va yoy) | 0.20 H — hamma joyda bir xil |
| Gorizontal tirqish | 0.075 H, aniq o'rtada |
| Yuqori/pastki to'g'ri qism | 0.30 H (chapdan yoy markazigacha) |
| Yoy | tashqi radius 0.5 H, ichki radius 0.3 H |

Geometriya bitta manbada: `Charts.kt → DinovaMarkGeometry`. SVG, launcher ikonkasi va ilova ichidagi
belgi shu formuladan yasalgan (`dinova_symbol*.svg`, `res__drawable__ic_launcher_*.xml`).

**Ranglar:** yuqori yarim — elektr havorang `#00C8FF`, pastki yarim — elektr ko'k `#007BFF`
(plitka yuqoridan yoritilgan kabi). Gradient ishlatilmaydi.

| Fayl | Qo'llanilishi |
|---|---|
| `dinova_logo_primary.svg/.png` | Asosiy: belgi + DINOVA so'z belgisi (gorizontal, to'q fon uchun) |
| `dinova_logo_secondary.svg/.png` | Vertikal: belgi + so'z belgisi, to'q fonda |
| `dinova_logo_icon.svg` | Belgi (ikki rangli) |
| `dinova_symbol_mono.svg` · `_white.svg` · `_blue.svg` | Monoxrom: qora, oq, elektr ko'k |
| `dinova_wordmark.svg` | Faqat so'z belgisi (harflar konturga aylantirilgan) |
| `dinova_icon_512.png` | Ilova ikonkasi (do'kon/ko'rgazma), 512×512 |
| `res__drawable__ic_launcher_foreground.xml` + `_background` | Android adaptive icon (108dp, belgi 48 birlik, xavfsiz zona r=33) |
| `res__drawable__ic_launcher_monochrome.xml` | Android 13+ themed icon |
| `res__drawable__ic_notification.xml` | Bildirishnoma kichik ikonkasi (oq) |
| `res__values__themes.xml → Theme.Dinova.Starting` | Splash: `#030B17` fon, markazda belgi |

**So'z belgisi:** Montserrat Bold, harflar orasi +0.14 em (ilovada `letterSpacing = 2.6.sp` @ 19sp).
Belgi balandligi so'z bosh harfidan ~1.6 baravar katta, oraliq — belgi balandligining 0.38 qismi.

**Bo'sh joy:** belgi atrofida kamida bitta ustun qalinligi (0.2 H). **Minimal o'lcham:** belgi 16 px,
so'z belgisi bilan 96 px kenglik. **Qilmang:** cho'zish, aylantirish, gradient/soya/nur qo'shish,
tirqishni olib tashlash, yarimlarning ranglarini almashtirish, och fonda havorang yuqori yarmni ishlatish
(och fonda — monoxrom ko'k).

## 4. Ranglar (3.0 — yagona palitra)

| Nom | HEX | Qo'llanilishi |
|---|---|---|
| Primary background | `#030B17` | Asosiy fon, splash, ikonka foni |
| Secondary background | `#061525` | Fon gradienti, varaqlar |
| Card | `#081C30` | Shisha kartalar (80–88% shaffoflik bilan) |
| Elevated | `#10283D` | Ko'tarilgan sirtlar, dialoglar, menyular |
| Primary blue | `#007BFF` | Asosiy amallar, tanlangan holat, belgining pastki yarmi |
| Electric cyan | `#00C8FF` | Urg'u: soniya chizig'i, ikki nuqta, belgilar, havolalar |
| Border blue | `#168DCA` | Karta chegaralari, ajratgichlar |
| Primary text | `#F1F5F9` | Asosiy matn, flip raqamlar |
| Secondary text | `#94B0C8` | Ikkinchi darajali matn, yorliqlar |
| Success | `#10B981` | **Faqat holat:** bajarildi, kurs o'sishi |
| Warning | `#F59E0B` | **Faqat holat:** qolgan vazifalar, o'rta muhimlik, kesh ma'lumoti |
| Error | `#EF4444` | **Faqat holat:** yuqori muhimlik, muddati o'tgan, xato, kurs pasayishi |

**Qoidalar:** binafsha, pushti, kamalak va boshqa urg'u ranglar ishlatilmaydi. Yashil/sariq/qizil —
faqat ma'noli holat ko'rsatkichlari (ob-havo ikonkalari, odat/qayd yorliqlari, menyu ikonkalari ham ko'k oilada).
Yorqin nur faqat asosiy bloklarda (imzo soat, unumdorlik kartasi, faol menyu) — hamma kartalar porlamaydi.

**Kunduzgi mavzu** — o'sha ko'k identitet: fon `#EEF4FA`, karta `#FFFFFF`, ko'tarilgan `#E6EEF7`,
chegara `#D3E1EE`, matn `#0A1A2F` / `#46617C`, ko'k `#007BFF`, havorang `#0087C2` (kontrast uchun to'qroq).
Flip plitkalar ikkala mavzuda ham to'q metall.

## 5. Tipografiya

**Montserrat** (variable, SIL OFL 1.1, lotin + kirill to'plami, ~150 KB) — ilova va brendning yagona shrifti.
`res__font__montserrat.ttf`, litsenziya: `OFL-Montserrat.txt`.

| Uslub | O'lcham / vazn | Qo'llanilishi |
|---|---|---|
| Flip raqamlar | plitka balandligining 66%, Bold, tabular | Imzo soat |
| headlineMedium | 24sp Bold | Salomlashuv ("Xayrli kun, **DINOV** 👋") |
| headlineSmall | 21sp Bold | Ekran sarlavhalari |
| titleMedium / titleSmall | 15 / 13.5sp SemiBold | Bo'lim va karta sarlavhalari |
| bodyLarge / Medium / Small | 15 / 13.5 / 12sp | Matn |
| HudLabel | 11.5sp SemiBold, +1.4sp, KATTA HARF | Karta yorliqlari ("UNUMDORLIK", "OB-HAVO") |
| NumberStyle | Bold, tabular, −0.5sp | Harorat, kurs, foiz, hisoblagichlar |

Raqamlar `fontFeatureSettings = "tnum"` bilan — soat va hisoblagichlar "sakramaydi".

## 6. Komponentlar

- **Kartalar:** 22dp burchak, shisha sirt (`#081C30` 80%), 1dp ko'k chegara (yuqorida yorqinroq).
  Ajratilgan karta (`GlowCard`): 26dp, havorang chegara va yumshoq tashqi nur.
- **Tugmalar:** asosiy — elektr ko'k (yuqoridan biroz yorug'), 16dp; ikkinchi darajali — shisha + rangli chegara.
  Bosilganda 3% kichrayadi, muhim amallarda yengil tebranish (tizim sozlamasiga bo'ysunadi).
- **Pastki menyu:** suzuvchi shisha panel, 28dp; faol bo'lim — ko'k kapsula, havorang chegara, belgi + yozuv.
  Ikonkalar — Material Outlined (bir xil chiziq qalinligi), faolida to'ldirilgan versiya.
- **Holatlar:** bo'sh holat — shisha plitkadagi belgi va ikki uchqun; yuklanish — skelet (animatsiya
  tizimda o'chirilgan bo'lsa statik); kesh ma'lumoti — sariq nuqtali "Kesh · 12:40" yorlig'i.

## 7. Imzo soat — DinovaSignatureClock

Yagona, doimiy dizayn (tanlov yo'q, bosilganda o'zgarmaydi). `Clock.kt`.

- To'rtta metall plitka (HH:MM), yuqori yarimda shisha aksi, ingichka ko'k chegara, o'rtada mexanik bo'linish
  chizig'i va yon "ilmoqlar".
- Raqam o'zgarganda haqiqiy flip: yuqori qanot pastga buriladi, yangi pastki yarim tushadi (640 ms).
  Animatsiya faqat `graphicsLayer`da — ekranning qolgan qismi qayta chizilmaydi.
- Kichik havorang ikki nuqta (statik nur), alohida soniya chizig'i + soniya raqami.
- Mahalliy sana ("Chorshanba, 2-dekabr, 2026") va vaqt zonasi ("GMT+5 · TASHKENT").
- Pastda uch qatlamli tog' silueti va ufqdagi havorang nur — bir marta chiziladi (kesh).
- Taymer faqat ekran ko'rinib turganda ishlaydi; tizimda animatsiyalar o'chirilgan bo'lsa flip va
  soniya chizig'i animatsiyasiz almashadi.

## 8. Fon

Chuqur ko'k gradient, yuqori o'ngda yorug'lik yoyi, pastda tepaliklar va nuqtali to'lqin. Hammasi Compose
Canvas'da, rasm faylisiz; bir marta chiziladi va matn/tugmalardan uzoqda joylashgan.
