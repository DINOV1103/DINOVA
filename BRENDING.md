# DINOVA — Brend qo'llanmasi

## 1. Nom va shior

- **Rasmiy nom:** DINOVA
- **To'liq nom:** DINOVA Smart Life Assistant
- **Shior:** One App. Everything in Control. · *Bitta ilova. Hammasi nazoratda.* · *Одно приложение. Всё под контролем.*
- **Yozilishi:** har doim katta harflarda — `DINOVA`. "Dinova", "DiNova" emas.

## 2. Brend xarakteri

Futuristik · Aqlli · Premium · Minimal · Innovatsion · Ishonchli.
Ovoz ohangi: qisqa, aniq, do'stona, maqtanchoqliksiz. Ilova "aqlli yordamchi" sifatida gapiradi: *"Bugun 3 ta vazifa qoldi. Keyingisi: «Uchrashuv» — 14:30."*

## 3. Logotip

**Belgi** uch qismdan iborat:

1. **Geometrik "D"** — to'g'ri ustun + aniq yarim doira, ichida bir xil qalinlikdagi bo'shliq. Kobalt → elektr havorang gradient (chap-yuqoridan o'ng-pastga).
2. **Orbital halqa** — D atrofida −28° qiyalikdagi ellips. Orqa yarmi D ortidan (40% shaffoflik), old yarmi D ustidan o'tadi — hajm hissi.
3. **Yulduz** — o'ng yuqorida 4 nurli kichik yulduz, havorang nur bilan. "Yangi g'oya, uchqun" ramzi.

| Fayl | Qo'llanilishi |
|---|---|
| `dinova_logo_primary.svg/.png` | Asosiy: belgi + DINOVA yozuvi + shior (gorizontal) |
| `dinova_logo_secondary.svg/.png` | Ikkilamchi: belgi + yozuv (vertikal, kvadrat) |
| `dinova_logo_icon.svg`, `dinova_icon_512.png` | Ilova ikonkasi, Play Market 512×512 |
| `res__drawable__ic_launcher_foreground.xml` + `_background` | Android adaptive icon (108dp, xavfsiz zona 66dp) |
| `res__drawable__ic_launcher_monochrome.xml` | Android 13+ "themed icon" |
| `res__drawable__ic_notification.xml` | Bildirishnoma kichik ikonkasi (oq siluet) |
| `Charts.kt → DinovaLogo()` | Ilova ichidagi animatsiyali logotip (yulduz miltillaydi) |

**Bo'sh joy:** logotip atrofida kamida "D" ustuni kengligiga teng bo'sh maydon qoldiring.
**Minimal o'lcham:** belgi — 24 px; yozuvli logotip — 96 px kenglik.

**Qilmang:** ranglarni almashtirmang, orbitani olib tashlamang, logotipni cho'zmang/aylantirmang, och fon ustiga to'q-binafsha D'ni qo'ymang (o'rniga monoxrom versiya), soya va boshqa effektlar qo'shmang.

## 4. Ranglar (2.0 — Obsidian / Titanium)

| Nom | HEX | Qo'llanilishi |
|---|---|---|
| Primary background | `#080B10` | Asosiy fon, splash, ikonka foni |
| Secondary background | `#0D131C` | Fon gradienti, varaqlar |
| Card | `#121923` | Oddiy kartalar |
| Elevated | `#1B2533` | Ko'tarilgan sirtlar: asosiy kartalar, tanlangan menyu, chiplar |
| Cobalt | `#2563EB` | Asosiy amal (tugmalar, FAB, tanlangan kun), logotip D boshlanishi |
| Electric cyan | `#00C8FF` | HUD yorug'ligi: soniya yoyi, indikatorlar, havolalar, yulduz nuri |
| Primary text | `#E8EDF5` | Asosiy matn |
| Secondary text | `#94A3B8` | Ikkinchi darajali matn, HUD yorliqlari |
| Success | `#10B981` | Bajarildi, o'sish |
| Warning | `#F59E0B` | O'rta muhimlik, ogohlantirish |
| Error | `#EF4444` | Yuqori muhimlik, xato, pasayish |

**Qoida:** binafsha, pushti va ko'p rangli gradientlar ishlatilmaydi. Gradient (`#2563EB → #00C8FF`) faqat kichik
urg'ularda — progress chiziqlari, logotip. Yorug'lik effekti yaxlit rang + nozik havorang chiziq bilan beriladi.

Kunduzgi mavzu: fon `#F3F6FA`, karta `#FFFFFF`, ko'tarilgan `#EEF2F7`, matn `#0B1220` / `#475569`,
kobalt `#2563EB`, havorang `#0891B2` (kontrast uchun to'qroq).

## 5. Tipografiya

Tizim shrifti (Roboto / One UI Sans) — har qanday qurilmada tez va o'qiluvchan.

| Daraja | O'lcham | Og'irlik |
|---|---|---|
| Display (soat, harorat) | 44–56 sp | Bold, −1 letter-spacing, gradient |
| Headline | 22–30 sp | Bold |
| Title | 14–20 sp | SemiBold / Bold |
| Body | 12–16 sp | Regular |
| Label | 11–14 sp | Medium / SemiBold |

Yozuvli logotipda: Montserrat/Poppins ExtraBold, 6–8% harf oralig'i.

## 6. Shakl va oraliqlar

- Burchaklar: karta 24dp, tugma 16dp, chip 50%, bottom bar 28dp.
- Oraliqlar: 4 / 8 / 12 / 16 / 20 / 24dp tizimi; ekran chetlari 16–18dp.
- Glass karta: fon `Cards` 82% + 1dp gradient chegara (oq 16% → 3%).
- Animatsiyalar: 200–300ms fade/slide, tanlovlarda bouncy spring; ortiqcha effekt yo'q — o'qiluvchanlik birinchi.

## 7. Ikonkalar

Material Symbols **Rounded** to'plami. Faol holat: oq ikonka gradient "pill" ichida; nofaol: `Secondary Text` rangida. Ikonkalar badge ichida — aksent rangning 16% fonida.

## 8. Splash ekran

Fon `#080B10`, markazda adaptive ikonka foreground'i (D + orbita + yulduz). Android 12+ SplashScreen API, eski versiyalarda compat kutubxona orqali bir xil ko'rinish.

## 9. DinovaClock

Brendning imzo elementi. HUD rejimida: tashqi xira halqa, 60 ta belgi (o'tgan soniyalar havorang), havorang soniya yoyi
dumi xiralashib boradi, ichki kobalt daqiqa halqasi, markazda ingichka (Light) katta raqamlar.
Boshqa rejimlar — varaqlanuvchi va minimal. Soat hech qachon ko'p rangli bo'lmaydi: faqat matn rangi + kobalt + havorang.
