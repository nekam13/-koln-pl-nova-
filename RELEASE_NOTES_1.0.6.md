# Školníček 1.0.6

- **Verze:** `1.0.6` (versionCode `7`)
- **Package:** `cz.skolnicek.app`
- **Datum:** 18. prosince 2026
- **Release tag:** `v1.0.6`
- **APK:** `skolnicek-1.0.6.apk`
- **SHA-256:** `aff3b40abeaa4c078e4e04c170f3728bc51f929e07437357ec07709614808512`

Offline-first školní plánovač pro Android. Nová verze rozšiřuje rozvrh, nastavení a domovskou obrazovku.

## Novinky

- **Widgety na domovské obrazovce (Jetpack Glance).** Kompaktní widget ukazuje právě probíhající nebo následující hodinu, případně přehled dalšího školního dne. Denní widget nabízí rozvrh dne s časy, učiteli, učebnami, písemkami, úkoly a kroužky. Widgety se aktualizují při změně dat, v 15minutovém intervalu a na hranicích hodin přes WorkManager.
- **Denní citát.** Na obrazovkách Rozvrh, Písemky, Předměty a v detailu předmětu je jemný tonální blok s citátem dne. Běžné dny vybírají z 10 citátů pro každý den v týdnu, prázdniny z 20 citátů a 28. říjen s 17. listopadem z 5 státních citátů. Výběr je stabilní celý den.
- **Přehlednější Nastavení.** Hlavní obrazovka nabízí rychlé přepínače a přehledné karty pro Vzhled a zvonění, Docházku a prázdniny, Synchronizaci a zálohu a Školní rok a aplikaci. Každá karta otevírá vlastní přehlednou podstránku s návratem zpět.
- **Jarní prázdniny podle turnusu.** U vybraného kraje lze zvolit turnus 1–6 a aplikace předvyplní správný týden jarních prázdnin. Termíny se ukládají offline do Room a zůstávají ručně upravitelné.
- **Vyhledávání a označování.** Karta Vývoj známek a Přehled absence už neobsahují rušivé texty o přetahování; k přepínání slouží výrazné tečky a přirozený horizontální pohyb.
- **Přístupnost a čitelnost.** Časy a čísla používají tabulkové číslice, texty splňují kontrast 4,5:1, ikonová tlačítka mají české popisky a animace respektují omezení pohybu.

## Zachováno z 1.0.5

Room jako jediný zdroj pravdy, SyncUp a JSON zálohy přes SAF, pololetí a archiv známek, nový školní rok, nultá hodina H0, přetahování hodin, suplování, našeptávač učitelů a učeben, ochrana před smazáním, předvídač známek, známky z vysvědčení, plánování absence předem, opravená ikona a adaptivní rozvržení. Mimoškolní aktivity zůstávají oddělené od školní výuky i docházky a akce **Celý den přítomen** zachovává ručně zapsané absence, pozdní příchody a brzké odchody.

## Technické údaje

- Balíček: `cz.skolnicek.app`
- Verze: `1.0.6` (`versionCode = 7`)
- Databáze: verze 6, migrace 5 → 6 doplňuje `springTurnus`
- Release APK: `skolnicek-1.0.6.apk`
- SHA-256: `aff3b40abeaa4c078e4e04c170f3728bc51f929e07437357ec07709614808512`
- Minimální Android: 8.0 (API 26)
- Velikost APK: 3,1 MB
- Podpis: debug podpis v tomto prostředí (`keystore.properties` není v repozitáři); pro Orion Store je potřeba release klíč.

## Ověření

- `:app:testDebugUnitTest` – 133 testů, 0 selhání (JVM, Robolectric, Compose smoke a screenshot testy).
- `:app:assembleRelease` – univerzální APK `skolnicek-1.0.6.apk`, `versionCode = 7`, `versionName = 1.0.6`.
- SHA-256: `aff3b40abeaa4c078e4e04c170f3728bc51f929e07437357ec07709614808512`
- Screenshoty v `assets/screenshots/` a `assets/feature-graphic.png` odpovídají verzi 1.0.6.

## Instalace

```sh
adb install -r skolnicek-1.0.6.apk
```
