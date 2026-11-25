# Sfera – aplicație meteo Android

Aplicație meteo nativă (Kotlin + Jetpack Compose). Specificația completă e în
`Prompt pentru Claude Code - Aplicatie meteo.txt`, iar referințele vizuale în `Imagini/`.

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
- [ ] Etapa 6: date reale (Open-Meteo, locație, cache)
- [ ] Etapa 7: accesibilitate + screenshot tests

## Rulare

1. Android Studio → **File › Open** → alege folderul acesta → **Trust Project**.
2. Așteaptă Gradle Sync (prima dată descarcă dependențele).
3. Alege emulatorul `Medium Phone API 37` (sau un telefon cu USB debugging) și apasă **Run ▶**.

Din linia de comandă: `.\gradlew.bat assembleDebug` (cu `JAVA_HOME` setat pe JDK-ul din Android Studio).

## Structură

```
app/src/main/java/ro/sfera/meteo/
  MainActivity.kt
  domain/       logică pură, fără Android: SunCalc, DayPhase, Rays, Weather (coduri WMO),
                Scene (sferă + raze), Summaries (rezumate), RoFormat (texte în română)
  model/        UiModel.kt (stări UI), MockWeather.kt (datele din imagini)
  ui/MainScreen.kt
  ui/components/ Sky, Cloud, Orb, OrbStyle, Header, GlassCard, ForecastCards
  ui/icons/     SferaIcons.kt (iconițe liniare ImageVector)
  ui/theme/     Theme.kt (culori, Inter, umbra textului)
```

Fontul Inter (SIL Open Font License) e în `app/src/main/res/font`, cu licența în `app/INTER-LICENSE.txt`.
