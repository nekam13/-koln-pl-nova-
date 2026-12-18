# Školníček 1.0.5

- **Verze:** `1.0.5` (versionCode `6`)
- **Package:** `cz.skolnicek.app`
- **Datum:** 18. prosince 2026
- **Release tag:** `v1.0.5`
- **APK:** `skolnicek-1.0.5.apk`
- **SHA-256:** `8354b73cf12fc89f95b89bebaa3f4e8caa696f8503d656b836c5d43f40196ff3`

## Co je nové

### Předměty
- Pod celkovým váženým průměrem jsou dvě vodorovně posuvné karty s ukazatelem stránky:
  - **Vývoj známek** – přepínač Týden / Měsíc, filtr podle předmětu a graf vážených průměrů.
  - **Přehled absence** – odučené hodiny, absence, procenta, pozdní a brzké odchody a 30denní kalendářní teplotní mapa. Karta se zobrazí jen při zapnutém sledování absence.
- **Přidat předmět** se přesunulo pod poslední předmět. Plovoucí `+` na Předmětech nabízí jen každodenní akce: přidat známku a přidat absenci.

### Rozvrh
- Plovoucí `+` je rozbalovací a nabízí **Přidat hodinu** i **Přidat aktivitu / kroužek**.
- Mimoškolní aktivity mají název, opakování podle dne nebo jednorázové datum, čas začátku a konce, místo, poznámku, ikonu a barvu. Zobrazují se v přehledu dne vizuálně odlišené a nepočítají se do školních hodin ani docházky.
- Právě probíhající hodina má výrazný tonální okraj a popisek **Právě probíhá**. Tlačítka docházky se objeví až po skončení hodiny.
- Po skončení poslední hodiny lze zvolit **Celý den přítomen**. Akce doplní přítomnost jen do nevyplněných hodin, existující absence a pozdní/brzké odchody nechá být, a tlačítka docházky sbalí. Tlačítko **Upravit** je kdykoli vrátí.

### Průvodce a kalendář
- Úvodní průvodce má tři přehledné kroky: Vzhled, Zvonění/rozvrh/oblast a volitelné Sledování absence. Lze ho znovu spustit v Nastavení.
- Výběr kraje předvyplní státní svátky a školní prázdniny pro aktuální školní rok, včetně jarních prázdnin podle turnusu. Data jsou uložená offline v Room a každý den lze ručně upravit nebo doplnit.
- Nový školní rok obnoví prázdniny podle zvoleného kraje.

### UI a přístupnost
- Soustředné rohy, tonální plochy, tabulkové číslice u časů a statistik, české formátování a popisky ikonových tlačítek.
- Plynulé animace přechodu karet, ukazatele stránky a zvýraznění aktuální hodiny respektují nastavení omezení pohybu.
- Databáze je verze 5 s migrací 4 → 5 (`activities`, kraj u nastavení, zdroj u volna). Starší data se načtou bez ztráty.

## Ověření

- `:app:testDebugUnitTest` – všechny JVM, Robolectric a Compose testy prošly, včetně nových testů pro mimoškolní aktivity, akci **Celý den přítomen**, načítání svátků a prázdnin podle kraje a perzistenci nových dat.
- `:app:assembleRelease` – univerzální APK `skolnicek-1.0.5.apk`.
- Screenshoty v `assets/screenshots/` a `assets/feature-graphic.png` odpovídají verzi 1.0.5.

## Instalace

```sh
adb install -r skolnicek-1.0.5.apk
```

Release je podepsaný klíčem z `keystore.properties`. Pokud soubor v prostředí není, sestavení použije debug podpis; pro publikaci v Orion Store je potřeba release podpis.
