# Školníček 1.0.7

- **Verze:** `1.0.7` (versionCode `8`)
- **Datum:** 18. 12. 2026
- **Release tag:** `v1.0.7`
- **APK:** `skolnicek-1.0.7.apk`
- **Balíček:** `cz.skolnicek.app`

## Co je nového

### Týdenní rozvrh do PDF
- Nová akce **Sdílet rozvrh do PDF** v horní liště obrazovky Rozvrh a v Nastavení → Synchronizace a záloha.
- PDF je jednostránkové A4 na šířku s mřížkou pondělí–pátek, časy hodin, předměty, učiteli, místnostmi, suplováním, odpadlými hodinami i legendou.
- Týden odpovídá právě zvolenému dni v Rozvrhu. PDF se ukládá přes SAF nebo se rovnou sdílí do jiné aplikace.
- Mřížka respektuje nultou hodinu H0, dvojhodinovky, volno, prázdniny i suplování. Kreslí se lokálně bez internetu.

### Webový prototyp sladěný s aplikací
- Web nyní načítá a ukládá stejný JSON model jako aplikace: `periodId`, školní rok a pololetí, domácí úkoly, docházku, známky z vysvědčení, mimoškolní aktivity, kraj a turnus jarních prázdnin.
- Hvězdička se do váženého průměru nezapočítává. Zobrazení používá známky a písemky aktuálního pololetí.
- Podpora nulté hodiny H0 ve výchozím rozvrhu i v editaci hodiny.
- Nová obrazovka **Předměty** s přehledem docházky, prázdnin podle kraje a souhrnem školního roku.
- Mimoškolní aktivity se zobrazují odděleně od školní výuky a nevstupují do odučených hodin.
- Čistý tisk týdne přes `Tisk týdne` s mřížkou Po–Pá na šířku.

### Kvalita a přístupnost
- Jednotné české pojmy, žádné emoji v uživatelském rozhraní.
- Ověření zálohy přijímá starší i nové zálohy a kontroluje data, časy, rozsahy známek, váhy, docházku, aktivity i nastavení kraje.
- Zachované funkce z 1.0.6: Room jako zdroj pravdy, SyncUp/JSON přes SAF, pololetí a nový školní rok, suplování, přetahování, našeptávač učitelů a učeben, ochrana před smazáním, předvídač známek, známky z vysvědčení, plánovaná absence, adaptivní rozvržení a widgety Glance.


### UI a čitelnost
- Rozbalovací plovoucí `+` na Rozvrhu, Předmětech i Písemkách používá v light režimu světlý scrim a v dark režimu tmavý. Položky menu mají rozdílné tonální kontejnery, takže jsou vidět odděleně od pozadí i od sebe.
- Karty, seznamy a souhrny používají vyšší tonální vrstvy `surfaceContainer*`. Drobné popisky jsou větší a kontrastnější, aniž by se změnil obsah nebo hustota informací.
- Přepínač **Vývoj známek / Přehled absence** drží stabilní výšku a při změně stránky plynule mění rozměr. 30denní kalendářní teplotní mapa je kompaktnější a zůstává čitelná i na užším displeji.
- Launcher ikona je vycentrovaná v bezpečné zóně adaptive icon, má samostatnou monochrome vrstvu a odpovídá `assets/icon-512.png` i feature graphic.
- Widgety mají časový limit na načtení dat. Místo nekonečného načítání zobrazí konkrétní stav a při další aktualizaci se samy obnoví.

## Ověření

- `:app:lintDebug` – bez chyb.
- `:app:testDebugUnitTest` – 153 testů, 0 selhání (JVM, Robolectric, Compose i screenshoty).
- `legacy-web/tests/model.test.js` – 8 testů modelu a kompatibility zálohy prošlo.
- `:app:assembleRelease` – univerzální APK `skolnicek-1.0.7.apk` (3,2 MB), versionCode `8`.
- SHA-256 vydaného APK: `800aedcb12848312f7815062985f56e7420477a46b32e875cde47c26e4b5dfaf`.
- SHA-256 lokálního ověřovacího APK: `7834db3a14055a8dfb4af83a3ff8ec1282a4889876f128a8e963c1dcb5f8f46b` (vývojový podpis).

## Instalace

```sh
adb install -r skolnicek-1.0.7.apk
```

Aplikace je offline-first. Data zůstávají v zařízení, zálohu lze uložit přes SAF a synchronizovat přes SyncUp/Syncthing. Denní citát, turnus jarních prázdnin a widgety Glance zůstávají součástí aplikace.
