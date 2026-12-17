# Školníček 1.0.4

Balíček `cz.skolnicek.app`, release `v1.0.4`, asset `skolnicek-1.0.4.apk`.

Tato verze přidává docházku, novou obrazovku Předměty s detailem, grafy vývoje známek, chytřejší doplňování učitelů a místností a adaptivní rozvržení pro tablety. Vše zůstává offline-first a plně v češtině.

## Doladění rozhraní
- Karty hodin se rozbalují klepnutím a nabízejí docházku přímo v kartě. Tlačítka **Pozdní**, **Absence** a **Brzký** se zobrazí až po skončení hodiny.
- Tři segmenty docházky mají jasné ikony, popisek „do 10 min“ a po výběru se zvýrazní. Teplá mapa a legenda jsou přehlednější.
- Přidávání předmětů, známek, absencí, písemek a úkolů je v rozbalovacím FAB menu. V seznamu předmětů už není přeplněná lišta ani tlačítko pro přidání u každé karty.
- Souhrn předmětů je kompaktnější, takže seznam předmětů je vidět hned pod ním.
- Kalendářní pruh se vejde i při větším systémovém písmu a tlačítko **Dnes** zůstává dostupné.

## Docházka a absence
- Evidence absence, pozdního příchodu a brzkého odchodu přímo z rozvrhu.
- Plánovaná absence dopředu pro zadaný rozsah dní, volitelně jen pro jeden předmět nebo hodinu.
- Přehled absence pro předmět i celkově: odučené hodiny, zameškané hodiny, procenta, pozdní příchody a brzké odchody.
- Teplá mapa posledních 30 dní s rozlišením výuky, absence, plánované absence a dne bez výuky.
- Nastavitelný práh absence a rozsah výpočtu (aktuální pololetí nebo celý školní rok).
- Výpočet respektuje volno, suplování, praktika, odpadlé hodiny i mimořádné hodiny.

## Předměty a trendy
- Nová obrazovka **Předměty** nahrazuje původní přehled známek. Každá dlaždice ukazuje průměr, počet známek a absenci.
- Detail předmětu obsahuje známky s poznámkou, výsledné známky z vysvědčení za obě pololetí, docházku, teplou mapu a předvídač průměru.
- Graf vývoje průměru za posledních 8 týdnů nebo měsíců, volitelně filtrovaný podle předmětu.
- Simulované známky (`What if`) jde převést na skutečné známky jedním tlačítkem.

## Chytřejší editor hodin
- Editor hodiny nabízí učitele a místnosti, kteří se u daného předmětu skutečně vyskytují.
- Doporučení se učí z výchozího rozvrhu i ze suplování, takže se v nabídce objeví i praktika a změny místností.

## Adaptivní rozvržení
- Na tabletech a širokých displejích se místo spodní navigační lišty použije `NavigationRail`.
- Předměty se na tabletu zobrazí jako seznam a detail vedle sebe.
- Nastavení má omezenou maximální šířku, aby zůstalo čitelné.

## Opravy a vylepšení
- Připomenutí písemky o předcházejícím víkendu se nově počítá přesně od soboty před testem, včetně testů v pondělí a o víkendu.
- Klíče upozornění na hodiny jsou unikátní i pro mimořádné hodiny.
- Mazání písemky a domácího úkolu nově vždy prochází potvrzovacím dialogem. Mazání známky má potvrzení i možnost vrácení zpět.
- Databáze Room je na verzi 4 s migrací, která zachová stávající data a přidá docházku, výsledné známky a poznámky ke známkám.
- Záloha a synchronizace JSON obsahuje nová pole `attendance`, `reportGrades` a poznámku u známky. Starší zálohy se načtou bez chyby.
- Tlačítko **Smazat vzor** čistí i ukázkovou docházku a výsledné známky.

## Ověření
- 104 JVM a Robolectric testů, včetně nových testů docházky, rozbalovacího FAB menu a trendů známek.
- Ověřené sestavení release APK a kontrola podpisu.
