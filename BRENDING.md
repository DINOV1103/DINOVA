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

1. **Geometrik "D"** — to'g'ri ustun + aniq yarim doira, ichida bir xil qalinlikdagi bo'shliq. Binafsha → elektr ko'k gradient (chap-yuqoridan o'ng-pastga).
2. **Orbital halqa** — D atrofida −28° qiyalikdagi ellips. Orqa yarmi D ortidan (40% shaffoflik), old yarmi D ustidan o'tadi — hajm hissi.
3. **Yulduz** — o'ng yuqorida 4 nurli kichik yulduz, yashil neon nur bilan. "Yangi g'oya, uchqun" ramzi.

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

## 4. Ranglar

| Nom | HEX | Qo'llanilishi |
|---|---|---|
| Background | `#080713` | Asosiy fon, splash, ikonka foni |
| Secondary | `#100D20` | Gradient fon, bottom bar, sheetlar |
| Cards | `#171329` | Karta va dialoglar (glass, 82% shaffoflik) |
| Neon Purple | `#8B35FF` | Asosiy aksent, tugmalar, tanlangan holat |
| Electric Blue | `#387BFF` | Ikkinchi aksent, gradient oxiri, ma'lumot |
| Neon Green | `#00E5A0` | Muvaffaqiyat, o'sish, yulduz nuri |
| White | `#FFFFFF` | Asosiy matn |
| Secondary Text | `#A8A2BB` | Ikkinchi darajali matn |

Qo'shimcha holat ranglari: xato/yuqori muhimlik `#FF4D6D`, ogohlantirish/o'rta `#FFB547`.
**Asosiy gradient:** `#8B35FF → #387BFF` (135°). Neon soyalar faqat asosiy kartalar va tugmalarda, 35–50% shaffoflikda.

Kunduzgi mavzu: fon `#F4F2FB`, karta `#FFFFFF`, matn `#14112A`, aksentlar biroz to'qroq (`#7A2BF0`, `#2F6BEF`, `#00A877`) — kontrast WCAG AA.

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

Fon `#080713`, markazda adaptive ikonka foreground'i (D + orbita + yulduz). Android 12+ SplashScreen API, eski versiyalarda compat kutubxona orqali bir xil ko'rinish.
