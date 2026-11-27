# Orbcast – Android weather app

Native weather app (Kotlin + Jetpack Compose). The full specification is in
`Prompt pentru Claude Code - Aplicatie meteo.txt`, and the visual references are in `Imagini/`.

## Name and identifier

- App name: **Orbcast** (orb = the sphere + forecast); the working name was „Sfera” (“The Sphere”).
- Application ID and Kotlin package: `app.orbcast.weather`. It can no longer be changed after the first
  release on Google Play.
- The Google Play title and short description (EN / RO) are in [store-listing.md](store-listing.md).

## Status

- [x] **Stage 1**: skeleton, theme, Inter font, main screen with mock data (like `02-Zi-ora-12`)
- [x] **Stage 2**: pure logic + tests (`domain/`, 60 JUnit tests: `.\gradlew.bat testDebugUnitTest`)
- [x] **Stage 3**: sky + stars + crossfade + 60 s ticker + demo mode

## Demo mode

A long press on the place name opens the hidden settings: fixed time (slider),
day phase (auto / dawn / day / dusk / night), date (today, 21 March, 21 June,
15 September, 21 December) and weather (partly cloudy, clear, cloudy, rain, snow).
“Reset” returns to the real time and weather.
- [x] **Stage 4**: the sphere with all variants (~1 s color transition) + reflection + animated rays
- [x] **Stage 5**: animated weather effects (clouds, rain, snow) in the sphere and on screen, blur through cards (Android 12+), stopped by “Remove animations” and in the background
- [x] **Stage 6**: real data (Open-Meteo), location + place name, offline cache, pull-to-refresh, loading skeleton, periodic refresh ~1 h

## Hourly and daily forecast

- “Next 8 hours”: “More” expands to 24 hours (“Next 24 hours”, “Less” button).
- “Next 7 days”: “More” expands, animated, to 14 days (“Next 14 days”).
- The buttons announce the “Expanded” / “Collapsed” state for TalkBack.

## City search

The magnifier button opens search: suggestions appear as you type (“Bu” → Buenos Aires,
București, Budapesta, Buzău…). When you pick a result, the app asks “Save X to your
locations?” — **Save** (goes into the drawer) or **Just view** (a temporary, unsaved
page). “My location” returns to the phone's location.

- **Results from the country you are in come first** („Per” → Periș, then Perth). The country comes from the
  GPS location (reverse geocoding), then from the last saved location, then from the phone's region. Two
  requests are made in parallel (with and without `countryCode`), without duplicates; same for the built-in list.

- From 3 letters on, suggestions come from the [Open-Meteo geocoding](https://open-meteo.com/en/docs/geocoding-api).
- For 1–2 letters (where the API only searches exact names), the app has its own list of ~200
  large cities, in `app/src/main/assets/cities.json`. The list is generated from the same geocoding, which
  uses [GeoNames](https://www.geonames.org) data (CC BY 4.0 license).

## Saved locations

- The menu button (top left) opens the **“My locations”** drawer (75% of the width; the rest of the
  screen dims, and tapping it or swiping back closes the drawer). The first one is always
  “My location” (from GPS), then the saved locations.
- The white minus in a red circle deletes a location, after the confirmation “Remove this location from your
  list?” (Yes / No). Pressing and holding a location and dragging changes the order (TalkBack: the
  “Move up / Move down” actions).
- Swiping right → left on the main screen goes through the locations, in drawer order; the dots
  under the city name show the page. Each location has its own sky, sphere and rays, based on its
  sunrise, sunset and time zone.
- The locations and the last forecast for each are kept after a restart (DataStore, `data/SavedPlaces.kt`)
  and are refreshed together with “My location” (on open, pull-to-refresh, periodically).

## Test ad

The ad is **off by default** (neither the banner nor its space). In the test (debug) build, the
“Turn on test ad” button next to “Weather data: Open-Meteo.com” shows the fixed bottom banner with
the reserved 320×50 space (“Ad space”), without real ads; the choice is kept.

## Widgets

The “Orbcast” widget, in **6 sizes, from 1×2 to 4×4** (rows × columns), with one
layout per size, based on images 14–18. The widget list shows one entry per size
(“Orbcast 1×2” … “Orbcast 4×4”, for launchers that show a single size per entry, like
Xiaomi); they are all the same responsive widget and, where the launcher allows it, can be resized.

| Size | Content |
|---|---|
| 1×2 | small sphere, condition, ↓min ↑max |
| 2×2 | city, sphere, condition, ↓min ↑max, next event („Ploaie de la 17:00” / “Rain from 17:00”) |
| 1×4 | sphere, city, condition, wind + humidity, max/min |
| 2×4 | like 1×4 + the next 6 hours + the next event |
| 3×4 | large sphere, details + sunrise/sunset, 6 hours, the next event |
| 4×4 | like 3×4 + the next 4 days |

The next event is the same text as the summary line in the app („Ploaie ușoară de la ora 17:00” / “Light rain from 17:00”),
in the short form at 2×2; if no precipitation is coming: „Fără precipitații azi” (“No precipitation today”).

- Same logic as the app (`UiStateBuilder`, `Scenes`, `Rays`, `Texts`, `OrbStyle`); the data
  comes from the same cache, with no request of its own. The texts are RO/EN, following the phone's language.
- The sphere (color by weather, rays lit by hour) and the stars are drawn as images
  (`widget/OrbBitmap.kt`); the sky is a vector gradient per day phase (`res/drawable/widget_sky_*.xml`).
- It redraws itself, without network, at every full hour and at the day-phase boundaries
  (sunrise −40/+60 min, sunset −60/+40 min) — `domain/Redraws.kt` + an inexact alarm
  (`widget/WidgetUpdates.kt`); likewise on a change of time, time zone, date and after a
  reboot; plus after every data refresh.
- Screenshot tests: the 6 sizes × 4 day phases, in `app/src/test/screenshots/widget/`.
- TalkBack reads “Popești-Leordeni, 6 degrees, partly cloudy, low 2, high 9”.

## Language

The app uses the device language: Romanian for phones set to Romanian, English for
any other language. On Android 13+, the language can also be chosen for the app only
(*Settings › Apps › Orbcast › Language*). The texts are in `domain/RoTexts.kt` and `domain/EnTexts.kt`;
a new language means one more implementation of the `Texts` interface.

## Weather API configuration (Open-Meteo)

The Open-Meteo URLs and key live in a single place: `local.properties` (not in git) →
`app/build.gradle.kts` → `BuildConfig.WEATHER_BASE_URL`, `BuildConfig.WEATHER_GEOCODING_URL`,
`BuildConfig.WEATHER_API_KEY`. The template is in [`local.properties.example`](local.properties.example).
An OkHttp interceptor (`data/ApiKeyInterceptor.kt`) adds `apikey=` to every request only if
the key is filled in; the rest of the code knows nothing about the plan.

**Now: the free plan** (non-commercial use). Nothing needs to be filled in: by default
`https://api.open-meteo.com/` and `https://geocoding-api.open-meteo.com/`, no key.

### Switching to the paid Open-Meteo plan

1. Subscribe on [open-meteo.com/en/pricing](https://open-meteo.com/en/pricing) and
   get an API key.
2. In `local.properties` (project root) add:
   ```properties
   weather.baseUrl=https://customer-api.open-meteo.com/
   weather.geocodingUrl=https://customer-geocoding-api.open-meteo.com/
   weather.apiKey=YOUR_KEY
   ```
3. Rebuild the app (in Android Studio: *Build › Rebuild Project*, then Run).

That's it: the parameters and the response format are identical, the code doesn't change. The key is never
written in code and never reaches GitHub (`local.properties` is in `.gitignore`). If you add other
Open-Meteo APIs (e.g. air quality), add their URL here too and use the same OkHttp
client, so they get the key automatically.

The attribution required by the data license (CC BY 4.0) is the “Weather data: Open-Meteo.com” line at
the end of the main page, which opens open-meteo.com.

## Data and location

- The forecast comes from [Open-Meteo](https://open-meteo.com): free for personal use, no API key
  (check the terms before any release).
- Approximate location is requested only once, on first launch. Without permission, “My location”
  uses the last known location, then Popești-Leordeni (the test location).
- The last response is kept locally: the app shows the data instantly on launch and offline, with
  “Updated X min ago” when it is older than 30 minutes.
- On the emulator, the default location is Mountain View; for another place use
  *Extended controls › Location* in the emulator.
- [x] **Stage 7**: accessibility, small screens (360 dp), enlarged font (130%), tablets, screenshot tests

## Tests

```powershell
.\gradlew.bat testDebugUnitTest        # logic + screenshot tests
.\gradlew.bat verifyRoborazziDebug     # compares the screens with the references in app/src/test/screenshots
.\gradlew.bat recordRoborazziDebug     # regenerates the references after an intended design change
```

Screenshot tests (Roborazzi + Robolectric, on the JVM, no emulator) cover the 13 variants from
`Imagini/`, the full page, English, a 360 dp screen with the font at 130%, a tablet, the locations
drawer and a saved location's page (with dots), plus the widgets. 143 tests in total.

## Accessibility

- TalkBack: the sphere has a full description (“Now 6 degrees, feels like 4…”), each hour and day
  has its own sentence, the buttons have labels; the sky, clouds and rays are not read.
- Touch targets of at least 48 dp; text grows with the system font (up to ~130% without
  being cut off): columns widen, long texts shrink, the summary wraps onto two lines.
- On narrow screens the sphere shrinks proportionally; on tablets the content is at most 560 dp wide.
- The system's “Remove animations” stops all effects (static frame).

## Running

1. Android Studio → **File › Open** → choose this folder → **Trust Project**.
2. Wait for Gradle Sync (the first time it downloads the dependencies).
3. Choose the `Medium Phone API 37` emulator (or a phone with USB debugging) and press **Run ▶**.

From the command line: `.\gradlew.bat assembleDebug` (with `JAVA_HOME` set to the JDK from Android Studio).

## Publishing on Google Play

The store texts, the Play Console answers and the graphics list are in [store-listing.md](store-listing.md).

### 1. The upload key (once)

Create it with the `keytool` from Android Studio; it asks for a password and a few details:

```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Then copy `keystore.properties.example` to `keystore.properties` and fill in the passwords. Both files
are ignored by git. Keep a backup of `upload-key.jks` and the passwords outside the project: Google
holds the final app signing key (Play App Signing), but you need the upload key for every update.

### 2. The bundle

```powershell
.\gradlew.bat bundleRelease
```

The signed bundle is `app/build/outputs/bundle/release/app-release.aab`; upload it in Play Console.
For every new upload, raise `versionCode` (and `versionName`) in `app/build.gradle.kts`.

To try the minified release on an emulator first (signed with the debug key, never for upload):
`.\gradlew.bat assembleRelease -PreleaseWithDebugKey=true`.

### 3. The privacy policy

[docs/privacy-policy.html](docs/privacy-policy.html) (EN and RO) is published from the separate public repository
[patraionutgit/orbcast-privacy](https://github.com/patraionutgit/orbcast-privacy) (its `index.html`, GitHub Pages),
at https://patraionutgit.github.io/orbcast-privacy/. After changing the policy here, copy it there as `index.html`
and push.

### 4. The graphics

In [store/](store/): the 512×512 icon, the 1024×500 feature graphic and 1080×1920 phone screenshots in
English and Romanian. To regenerate them after a design change:

```powershell
$env:ORBCAST_STORE_ASSETS = "1"; .\gradlew.bat testDebugUnitTest --tests "*StoreAssetsTest*"
```

## Structure

```
app/src/main/java/app/orbcast/weather/
  MainActivity.kt
  domain/       pure logic, no Android: SunCalc, DayPhase, Rays, Weather (WMO codes),
                Scene (sphere + rays), Summaries (summaries), Texts/RoTexts/EnTexts (texts), Format
  model/        UiModel.kt (UI states), MockWeather.kt (the data from the images)
  ui/MainScreen.kt
  ui/components/ Sky, Cloud, Orb, OrbStyle, Header, GlassCard, ForecastCards
  ui/icons/     OrbcastIcons.kt (line icons as ImageVector)
  ui/theme/     Theme.kt (colors, Inter, text shadow)
```

The Inter font (SIL Open Font License) is in `app/src/main/res/font`, with the license in `app/INTER-LICENSE.txt`.
