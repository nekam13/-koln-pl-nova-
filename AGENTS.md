# AGENTS.md

## Projekt

Nativní Android aplikace Školníček (`cz.skolnicek.app`). Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager. Původní webový prototyp je v `legacy-web/` a slouží jen jako reference chování a formátu dat.

## Build a testy

```sh
export ANDROID_HOME=$HOME/android-sdk
$HOME/gradle-9.9.4/bin/gradle :app:testDebugUnitTest :app:assembleRelease --no-daemon
```

Wrapper `./gradlew` používá Gradle 9.9.4. V tomto prostředí je spolehlivější lokální Gradle 9.9.4 a Android SDK 37.1. SDK je v `local.properties`.

## Klíčové invarianty

- Výchozí rozvrh se nikdy nepřepisuje suplováním. Suplování je `DayException` vázaná na datum.
- Dvojhodinovka se spojuje jen při stejné trojici předmět + učitel + místnost a navazujících slotech.
- Známka `x-` má hodnotu `x + 0.5`; hvězdička `*` do průměru nevstupuje; váha je 1–10.
- Písemka i domácí úkol se po uložení navážou na zvolenou hodinu předmětu v daný den; pokud zvolená hodina zanikne, použije se první dostupná hodina předmětu. Po vložení známky dostane písemka `gradeId` a zmizí z aktivních.
- Barva předmětu je hash názvu, ne náhodná.
- Vzorová data jsou označená v tabulce `demo_markers`. `clearDemoData()` smaže jen označené položky a ponechá uživatelská data. Zvonění se do markerů počítá, ale `demoPresent` se podle něj nevyhodnocuje.
- Repository je jediný zdroj pravdy; každá změna zvyšuje `revision` a nastavuje `updatedAt`. `persist()` přepisuje jen tabulky, jejichž data se změnila.
- Známky, písemky a domácí úkoly nesou `periodId` (`2025/2026-1`). Obrazovky a průměry používají `currentGrades` / `currentExams` / `currentHomework`; starší pololetí zůstávají v `grades` / `exams` / `homework` jako archiv.
- `SchoolPeriods.normalize()` doplní školní rok, pololetí a datum přelomu. Databáze je verze 6 s migracemi 1→2 (`periodId`, školní rok), 2→3 (`homework`), 3→4 (`attendance`, `report_grades`, poznámka ke známce, nastavení docházky), 4→5 (`activities`, kraj v `app_meta`, zdroj volna) a 5→6 (`springTurnus`); staré záznamy bez `periodId` se při načtení přiřadí aktuálnímu pololetí.
- Mimoškolní aktivity jsou jen v `activities` a `ScheduleEngine.activitiesForDate`; nikdy nevstupují do `lessonsForDate`, `AttendanceEngine` ani do odučených hodin.
- `AttendanceStatus.PRESENT` je potvrzená přítomnost. `markDayPresent()` doplní PRESENT jen do hodin, které už skončily a nemají žádný záznam; existující ABSENT/LATE/EARLY nepřepisuje.
- `CzechCalendar` je offline zdroj svátků a prázdnin. `applyCzechCalendar(region)` nahradí jen záznamy se `source == CzechCalendar.SOURCE`; ruční volno (`source == ""`) zůstává. Jarní prázdniny se řídí turnusem kraje a rotačním pořadím podle roku.
- Docházka se počítá z `ScheduleEngine.lessonsForDate`, takže respektuje volno, suplování, praktika i odpadlé hodiny. Plánovaná absence v budoucnosti se do procenta nezapočítá, ale zobrazí se jako `planned`. Budoucí rychlé označení v rozvrhu se ukládá jako plánovaná absence.
- Nový školní rok archivuje známky a písemky. Předměty, na které archiv odkazuje, zůstávají i při volbě „nepřenášet předměty“.
- Synchronizace zapisuje JSON přes SAF, řeší konflikty podle `updatedAt` a používá debounce + mutex.
- Týdenní PDF se skládá z `ScheduleEngine.scheduleForDate` a `groupLessons`, takže respektuje volno, suplování, H0 i dvojhodinovky. Ukládá se přes SAF nebo se sdílí přes `FileProvider` z `cacheDir/exports`.
- Notifikace se plánují přes WorkManager; plánovač nesmí shodit aplikaci, když WorkManager není inicializovaný.
- Widgety jsou Glance (`CompactWidget`, `DayWidget`) a čtou data přes `WidgetContentBuilder` z repository. Obnovují se při uložení, v 15minutovém intervalu a na hranicích hodin; mimoškolní aktivity se do počtu školních hodin nezapočítávají. O víkendu, o svátku a při prázdném rozvrhu musí vždy zobrazit konkrétní stav (`Víkend` / `Bez výuky` + nejbližší školní den), nikdy nesmí zůstat na loading layoutu; `compactSafe` / `daySafe` vrací fallback i při chybě dat.
- `DailyQuotes` vybírá stabilní citát dne: 10 na každý den v týdnu, 20 na prázdniny a 5 na státní svátky 28. 10. a 17. 11.
- Nastavení je rozdělené na přehled a podstránky; `springTurnus` (0 = výchozí podle kraje, 1–6 = ruční volba) se ukládá v `AppSettings`.

## UI konvence

- Žádné emoji. Pouze `Icons.Rounded.*` / `Icons.Outlined.*`.
- Material 3 Expressive komponenty (`MaterialExpressiveTheme`, `MotionScheme.expressive()`), české texty, číselné formátování s českou čárkou.
- Tonální plochy (`surfaceContainer*`), žádné `OutlinedCard`/`BorderStroke`; primární akce jako `FilledTonalButton` nebo ExtendedFAB.
- Přístupnost: každé ikonové tlačítko má `contentDescription`.
- Obrazovky: `Rozvrh`, `Písemky`, `Předměty`, `Nastavení` ve `NavigationBar`; na širokých displejích `NavigationRail`. Detail předmětu je součást obrazovky Předměty (na tabletu dvousloupcově).
- `ExpandableFabMenu` je na Rozvrhu (hodina + aktivita), Předmětech (známka + absence) a Písemkách. Na Předmětech je `Přidat předmět` až pod seznamem, ne ve FAB.
- Předměty mají `HorizontalPager` s kartou Vývoj známek a Přehled absence (jen při zapnuté docházce) a viditelnými tečkami. Aktuální hodina v rozvrhu má tonální okraj a popisek „Právě probíhá“; docházku lze zadat až po jejím konci.
- Onboarding má tři kroky: Vzhled → Zvonění/rozvrh/oblast → Sledování absence. Musí jít znovu spustit z Nastavení.
- Expresivní vrstva: `PageHeader` má gradientní hero s dekorativními `MaterialShapes`, `expressiveShape(seed)` vybírá stabilní tvar pro předměty, kalendář, statistiky a ikony. Neměň náhodně tvary ani barvy mimo hash předmětu.
- Screenshoty se generují testem `ScreenshotTest` do `app/build/screenshots` a kopírují na stejné cesty `assets/screenshots/`; obrazovka Předměty je `03-predmety.png`, onboarding `05-uvitani.png`.

## Testy

`app/src/test` obsahuje 148 JVM testů, Robolectric repository testy a Compose smoke testy (včetně `MainActivity`). Při změně modelu nebo repository spusť celou sadu. `ScreenshotTest` generuje reálné screenshoty do `app/build/screenshots`; po změně UI je zkopíruj do `assets/screenshots/`.

## Release a Orion Store

- Veřejný release APK sestavuje a podepisuje CI workflow `.github/workflows/release.yml`; lokálně se release APK nepodepisuje.
- Workflow se spouští pushnutím tagu `v*` nebo ručně přes `workflow_dispatch`. Nainstaluje JDK 21, Android `platforms;android-37.1` a `build-tools;36.0.0`, spustí `:app:lintDebug`, `:app:testDebugUnitTest` a `:app:assembleRelease`.
- Repository secrets pro podpis: `SIGNING_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- Workflow dekóduje keystore do dočasného `skolnicek-release.keystore`, vytvoří dočasný `keystore.properties`, ověří, že tag/input odpovídá `versionName` a že výsledné APK není podepsané debug certifikátem. APK přejmenuje na `skolnicek-<verze>.apk` a přiloží ho k GitHub Release. Keystore, properties i pomocný release body vždy smaže přes `if: always()`.
- Před vydáním zvyš `versionCode` a `versionName` v `app/build.gradle.kts`, aktualizuj `RELEASE_NOTES_<verze>.md`, screenshoty a metadata. Workflow odmítne tag, jehož verze neodpovídá `versionName`.
- Vydání se provádí pushnutím tagu, např. `git tag -a v1.0.7 -m "Školníček 1.0.7" && git push origin v1.0.7`.
- `.gitignore` musí vždy obsahovat `*.keystore`, `*.jks` a `keystore.properties`; žádný klíč ani properties se nesmí commitnout.
- Lokální build bez `keystore.properties` používá debug podpis jen pro vývoj a testování, nikdy pro publikaci.
- Release tag má tvar `v<verze>` a asset `skolnicek-<verze>.apk` (musí obsahovat `skolnicek` kvůli `releaseKeyword`).
- Katalogový záznam je `orion-store.json`, postup a ověření v `docs/ORION_STORE.md`.
- Ikona `assets/icon-512.png`, screenshoty `assets/screenshots/`, promo `assets/feature-graphic.png`.
