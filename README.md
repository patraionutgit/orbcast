# Orbcast – aplicație meteo Android

Aplicație meteo nativă (Kotlin + Jetpack Compose). Specificația completă e în
`Prompt pentru Claude Code - Aplicatie meteo.txt`, iar referințele vizuale în `Imagini/`.

## Nume și identificator

- Numele aplicației: **Orbcast** (orb = sfera + forecast); numele de lucru a fost „Sfera”.
- Application ID și pachetul Kotlin: `app.orbcast.weather`. Nu se mai poate schimba după prima
  publicare pe Google Play.
- Titlul și descrierea scurtă pentru Google Play (EN / RO) sunt în [store-listing.md](store-listing.md).

## Stadiu

- [x] **Etapa 1**: schelet, temă, font Inter, ecran principal cu date mock (ca `02-Zi-ora-12`)
- [x] **Etapa 2**: logică pură + teste (`domain/`, 60 de teste JUnit: `.\gradlew.bat testDebugUnitTest`)
- [x] **Etapa 3**: cer + stele + crossfade + ticker la 60 s + mod demo

## Mod demo

Apăsare lungă pe numele localității deschide setările ascunse: oră fixă (slider),
moment (auto / răsărit / zi / apus / noapte), dată (azi, 21 martie, 21 iunie,
15 septembrie, 21 decembrie) și vreme (parțial înnorat, senin, înnorat, ploaie, ninsoare).
„Resetează” revine la ora și vremea reale.
- [x] **Etapa 4**: sfera cu toate variantele (tranziție de culoare ~1 s) + reflexie + raze animate
- [x] **Etapa 5**: efecte meteo animate (nori, ploaie, ninsoare) în sferă și pe ecran, blur prin carduri (Android 12+), oprire la „Elimină animațiile” și în fundal
- [x] **Etapa 6**: date reale (Open-Meteo), locație + nume localitate, cache offline, pull-to-refresh, schelet de încărcare, reîmprospătare periodică ~1 h

## Prognoza pe ore și pe zile

- „Următoarele 8 ore”: „Mai mult” extinde la 24 de ore („Următoarele 24 de ore”, buton „Mai puțin”).
- „Următoarele 7 zile”: „Mai mult” extinde animat la 14 zile („Următoarele 14 zile”).
- Butoanele anunță starea „Extins” / „Restrâns” pentru TalkBack.

## Căutare de oraș

Butonul lupă deschide căutarea: sugestiile apar pe măsură ce scrii („Bu” → Buenos Aires,
București, Budapesta, Buzău…). La alegerea unui rezultat, aplicația întreabă „Salvezi X în
locațiile tale?” — **Salvează** (intră în sertar) sau **Doar vizualizează** (o pagină temporară,
nesalvată). „Locația mea” revine la locația telefonului.

- **Întâi rezultatele din țara în care te afli** („Per” → Periș, apoi Perth). Țara vine din locația
  GPS (reverse geocoding), apoi din ultima locație salvată, apoi din regiunea telefonului. Se fac
  două cereri în paralel (cu și fără `countryCode`), fără dubluri; la fel pentru lista proprie.

- De la 3 litere, sugestiile vin din [geocoding-ul Open-Meteo](https://open-meteo.com/en/docs/geocoding-api).
- Pentru 1–2 litere (unde API-ul caută doar nume exacte), aplicația are o listă proprie cu ~200 de
  orașe mari, în `app/src/main/assets/cities.json`. Lista e generată din același geocoding, care
  folosește date [GeoNames](https://www.geonames.org) (licență CC BY 4.0).

## Locații salvate

- Butonul de meniu (stânga sus) deschide sertarul **„Locațiile mele”** (75% din lățime; restul
  ecranului se întunecă, atingerea lui sau glisarea înapoi închide sertarul). Prima e mereu
  „Locația mea” (după GPS), apoi locațiile salvate.
- Minusul alb în cerc roșu șterge o locație, după confirmarea „Dorești să ștergi locația din lista
  ta?” (Da / Nu). Ținând apăsat pe o locație și trăgând se schimbă ordinea (TalkBack: acțiunile
  „Mută mai sus / mai jos”).
- Swipe dreapta → stânga pe ecranul principal trece prin locații, în ordinea din sertar; punctulețele
  de sub numele orașului arată pagina. Fiecare locație are cerul, sfera și razele ei, după
  răsăritul, apusul și fusul ei orar.
- Locațiile și ultima prognoză a fiecăreia se păstrează după repornire (DataStore, `data/SavedPlaces.kt`)
  și se reîmprospătează odată cu „Locația mea” (deschidere, pull-to-refresh, periodic).

## Reclamă de test

Reclama e **oprită implicit** (nici banda, nici spațiul ei). În versiunea de test (debug), butonul
„Pornește reclama (test)” de lângă „Date meteo: Open-Meteo.com” afișează banda fixă de jos cu
spațiul rezervat 320×50 („Spațiu publicitar”), fără reclame reale; alegerea se păstrează.

## Widget-uri

Widget-ul „Orbcast”, în **6 mărimi, de la 1×2 la 4×4** (rânduri × coloane), cu câte un
aranjament pe mărime, după imaginile 14–18. În lista de widget-uri apare câte o intrare pe mărime
(„Orbcast 1×2” … „Orbcast 4×4”, pentru launcher-ele care arată o singură mărime pe intrare, ca
Xiaomi); toate sunt același widget responsive și, unde launcher-ul permite, se pot redimensiona.

| Mărime | Conținut |
|---|---|
| 1×2 | sfera mică, starea, ↓min ↑max |
| 2×2 | orașul, sfera, starea, ↓min ↑max, evenimentul următor („Ploaie de la 17:00”) |
| 1×4 | sfera, orașul, starea, vânt + umiditate, max/min |
| 2×4 | ca 1×4 + următoarele 6 ore + evenimentul următor |
| 3×4 | sfera mare, detalii + răsărit/apus, 6 ore, evenimentul următor |
| 4×4 | ca 3×4 + următoarele 4 zile |

Evenimentul următor e același text ca rândul-rezumat din aplicație („Ploaie ușoară de la ora 17:00”),
în forma scurtă la 2×2; dacă nu urmează precipitații: „Fără precipitații azi”.

- Aceeași logică ca aplicația (`UiStateBuilder`, `Scenes`, `Rays`, `Texts`, `OrbStyle`); datele
  vin din același cache, fără request propriu. Textele sunt RO/EN, după limba telefonului.
- Sfera (culoare după vreme, raze aprinse după oră) și stelele sunt desenate ca imagini
  (`widget/OrbBitmap.kt`); cerul e un gradient vectorial pe moment (`res/drawable/widget_sky_*.xml`).
- Se redesenează singur, fără rețea, la fiecare oră întreagă și la granițele momentelor zilei
  (răsărit −40/+60 min, apus −60/+40 min) — `domain/Redraws.kt` + o alarmă inexactă
  (`widget/WidgetUpdates.kt`); la fel la schimbarea orei, a fusului orar, a datei și după
  repornire; plus după fiecare reîmprospătare a datelor.
- Screenshot tests: cele 6 mărimi × 4 momente, în `app/src/test/screenshots/widget/`.
- TalkBack citește „Popești-Leordeni, 6 grade, parțial înnorat, minim 2, maxim 9”.

## Limbă

Aplicația folosește limba dispozitivului: română pentru telefoanele în română, engleză pentru
orice altă limbă. Pe Android 13+, limba se poate alege și doar pentru aplicație
(*Setări › Aplicații › Orbcast › Limbă*). Textele sunt în `domain/RoTexts.kt` și `domain/EnTexts.kt`;
o limbă nouă înseamnă încă o implementare a interfeței `Texts`.

## Configurarea API-ului meteo (Open-Meteo)

Adresele și cheia Open-Meteo stau într-un singur loc: `local.properties` (nu intră în git) →
`app/build.gradle.kts` → `BuildConfig.WEATHER_BASE_URL`, `BuildConfig.WEATHER_GEOCODING_URL`,
`BuildConfig.WEATHER_API_KEY`. Modelul e în [`local.properties.example`](local.properties.example).
Un interceptor OkHttp (`data/ApiKeyInterceptor.kt`) adaugă `apikey=` la fiecare cerere doar dacă
cheia e completată; restul codului nu știe nimic de plan.

**Acum: planul gratuit** (uz necomercial). Nu trebuie completat nimic: implicit
`https://api.open-meteo.com/` și `https://geocoding-api.open-meteo.com/`, fără cheie.

### Trecerea pe planul plătit Open-Meteo

1. Îți faci abonamentul pe [open-meteo.com/en/pricing](https://open-meteo.com/en/pricing) și
   primești o cheie API.
2. În `local.properties` (rădăcina proiectului) adaugi:
   ```properties
   weather.baseUrl=https://customer-api.open-meteo.com/
   weather.geocodingUrl=https://customer-geocoding-api.open-meteo.com/
   weather.apiKey=CHEIA_TA
   ```
3. Recompilezi aplicația (în Android Studio: *Build › Rebuild Project*, apoi Run).

Atât: parametrii și formatul răspunsului sunt identice, codul nu se schimbă. Cheia nu se scrie
niciodată în cod și nu ajunge pe GitHub (`local.properties` e în `.gitignore`). Dacă adaugi alte
API-uri Open-Meteo (ex. calitatea aerului), adaugă-le adresa tot aici și folosește același client
OkHttp, ca să primească automat cheia.

Atribuirea cerută de licența datelor (CC BY 4.0) e rândul „Date meteo: Open-Meteo.com” de la
finalul paginii principale, care deschide open-meteo.com.

## Date și locație

- Prognoza vine de la [Open-Meteo](https://open-meteo.com): gratuit pentru uz personal, fără cheie API
  (verifică termenii înainte de o eventuală publicare).
- Locația aproximativă e cerută o singură dată, la prima pornire. Fără permisiune „Locația mea”
  folosește ultima locație cunoscută, apoi Popești-Leordeni (locația de test).
- Ultimul răspuns e păstrat local: aplicația arată datele instant la pornire și offline, cu
  „Actualizat acum X min” când sunt mai vechi de 30 de minute.
- Pe emulator, locația implicită e Mountain View; pentru alt loc folosește
  *Extended controls › Location* din emulator.
- [x] **Etapa 7**: accesibilitate, ecrane mici (360 dp), font mărit (130%), tablete, screenshot tests

## Teste

```powershell
.\gradlew.bat testDebugUnitTest        # logica + screenshot tests
.\gradlew.bat verifyRoborazziDebug     # compară ecranele cu referințele din app/src/test/screenshots
.\gradlew.bat recordRoborazziDebug     # regenerează referințele după o schimbare de design voită
```

Screenshot tests (Roborazzi + Robolectric, pe JVM, fără emulator) acoperă cele 13 variante din
`Imagini/`, pagina întreagă, engleza, un ecran de 360 dp cu font la 130%, o tabletă, sertarul cu
locații și pagina unei locații salvate (cu punctulețe), plus widget-urile. În total 143 de teste.

## Accesibilitate

- TalkBack: sfera are o descriere completă („Acum 6 grade, se simte ca 4…”), fiecare oră și zi
  are propoziția ei, butoanele au etichete; cerul, norii și razele nu sunt citite.
- Ținte de atingere de cel puțin 48 dp; textul crește cu fontul din sistem (până la ~130% fără
  să se taie): coloanele se lățesc, textele lungi se micșorează, rezumatul trece pe două rânduri.
- Pe ecrane înguste sfera se micșorează proporțional; pe tablete conținutul are cel mult 560 dp.
- „Elimină animațiile” din sistem oprește toate efectele (cadru static).

## Rulare

1. Android Studio → **File › Open** → alege folderul acesta → **Trust Project**.
2. Așteaptă Gradle Sync (prima dată descarcă dependențele).
3. Alege emulatorul `Medium Phone API 37` (sau un telefon cu USB debugging) și apasă **Run ▶**.

Din linia de comandă: `.\gradlew.bat assembleDebug` (cu `JAVA_HOME` setat pe JDK-ul din Android Studio).

## Structură

```
app/src/main/java/app/orbcast/weather/
  MainActivity.kt
  domain/       logică pură, fără Android: SunCalc, DayPhase, Rays, Weather (coduri WMO),
                Scene (sferă + raze), Summaries (rezumate), Texts/RoTexts/EnTexts (texte), Format
  model/        UiModel.kt (stări UI), MockWeather.kt (datele din imagini)
  ui/MainScreen.kt
  ui/components/ Sky, Cloud, Orb, OrbStyle, Header, GlassCard, ForecastCards
  ui/icons/     OrbcastIcons.kt (iconițe liniare ImageVector)
  ui/theme/     Theme.kt (culori, Inter, umbra textului)
```

Fontul Inter (SIL Open Font License) e în `app/src/main/res/font`, cu licența în `app/INTER-LICENSE.txt`.
