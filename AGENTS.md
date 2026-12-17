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
- Repository je jediný zdroj pravdy; každá změna zvyšuje `revision` a nastavuje `updatedAt`.
- Známky, písemky a domácí úkoly nesou `periodId` (`2025/2026-1`). Obrazovky a průměry používají `currentGrades` / `currentExams` / `currentHomework`; starší pololetí zůstávají v `grades` / `exams` / `homework` jako archiv.
- `SchoolPeriods.normalize()` doplní školní rok, pololetí a datum přelomu. Databáze je verze 4 s migracemi 1→2 (`periodId`, školní rok), 2→3 (`homework`) a 3→4 (`attendance`, `report_grades`, poznámka ke známce, nastavení docházky); staré záznamy bez `periodId` se při načtení přiřadí aktuálnímu pololetí.
- Docházka se počítá z `ScheduleEngine.lessonsForDate`, takže respektuje volno, suplování, praktika i odpadlé hodiny. Plánovaná absence v budoucnosti se do procenta nezapočítá, ale zobrazí se jako `planned`. Budoucí rychlé označení v rozvrhu se ukládá jako plánovaná absence.
- Nový školní rok archivuje známky a písemky. Předměty, na které archiv odkazuje, zůstávají i při volbě „nepřenášet předměty“.
- Synchronizace zapisuje JSON přes SAF, řeší konflikty podle `updatedAt` a používá debounce + mutex.
- Notifikace se plánují přes WorkManager; plánovač nesmí shodit aplikaci, když WorkManager není inicializovaný.

## UI konvence

- Žádné emoji. Pouze `Icons.Rounded.*` / `Icons.Outlined.*`.
- Material 3 Expressive komponenty (`MaterialExpressiveTheme`, `MotionScheme.expressive()`), české texty, číselné formátování s českou čárkou.
- Tonální plochy (`surfaceContainer*`), žádné `OutlinedCard`/`BorderStroke`; primární akce jako `FilledTonalButton` nebo ExtendedFAB.
- Přístupnost: každé ikonové tlačítko má `contentDescription`.
- Obrazovky: `Rozvrh`, `Písemky`, `Předměty`, `Nastavení` ve `NavigationBar`; na širokých displejích `NavigationRail`. Detail předmětu je součást obrazovky Předměty (na tabletu dvousloupcově).
- Expresivní vrstva: `PageHeader` má gradientní hero s dekorativními `MaterialShapes`, `expressiveShape(seed)` vybírá stabilní tvar pro předměty, kalendář, statistiky a ikony. Neměň náhodně tvary ani barvy mimo hash předmětu.
- Screenshoty se generují testem `ScreenshotTest` do `app/build/screenshots` a kopírují na stejné cesty `assets/screenshots/`; obrazovka Předměty je `03-predmety.png`, onboarding `05-uvitani.png`.

## Testy

`app/src/test` obsahuje JVM testy, Robolectric repository testy a Compose smoke testy (včetně `MainActivity`). Při změně modelu nebo repository spusť celou sadu. `ScreenshotTest` generuje reálné screenshoty do `app/build/screenshots`; po změně UI je zkopíruj do `assets/screenshots/`.

## Release a Orion Store

- Release tag `v1.0.4`, asset `skolnicek-1.0.4.apk` (musí obsahovat `skolnicek` kvůli `releaseKeyword`).
- Katalogový záznam je `orion-store.json`, postup a ověření v `docs/ORION_STORE.md`.
- Ikona `assets/icon-512.png`, screenshoty `assets/screenshots/`, promo `assets/feature-graphic.png`.
- APK je univerzální, podepsané release klíčem z `keystore.properties`; bez souboru se použije debug podpis, což pro publikaci nestačí.
