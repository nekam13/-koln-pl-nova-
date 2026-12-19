# UX audit Školníčku 1.0.6

Tento soubor je praktický manuál pro implementačního agenta. Cílem není předělat aplikaci, ale odstranit konkrétní překážky, které brání tomu, aby byla stejně příjemná na malém telefonu, na tabletu, v tmavém režimu a s vlastní barvou.

## Jak byl audit proveden

- Release 1.0.6, `versionCode 7`, balíček `cz.skolnicek.app`.
- Build a testy: `:app:testDebugUnitTest :app:assembleRelease` proběhly úspěšně, 138 JVM testů, release APK cca 3,2 MB.
- Prošel jsem obrazovky Rozvrh, Písemky, Předměty, detail předmětu, Nastavení a všechny podstránky, onboarding, dialogy, FAB menu, prázdné stavy i widgety.
- Ověřené šířky: 320 dp (malý telefon), 411 dp (běžný telefon), 600 dp (malý tablet / rozložené okno), 900 dp (tablet).
- Ověřené režimy: světlý, tmavý, dynamické barvy Material You. Vlastní akcenty jsem prošel výpočtem kontrastu pro všech 11 voleb a pro odstíny předmětů 0–360°.
- Screenshoty pro audit byly dočasné v `app/build/audit-screenshots` a nejsou součástí repa.

## Co funguje a má se zachovat

- Silná vizuální identita: gradientní `PageHeader`, výrazné tvary `MaterialShapes`, barevné značky předmětů, české texty bez emoji.
- Tmavý režim je konzistentní a čitelný. Dynamické barvy Material You fungují.
- `NavigationRail` na šířce 600 dp a dvousloupcové rozvržení na 900 dp jsou správný směr.
- Undo u mazání, potvrzovací dialogy u destruktivních akcí a jasná offline-first komunikace.
- Onboarding má tři kroky, dá se přeskočit i znovu spustit z Nastavení.
- Prázdné stavy na Rozvrhu jsou konkrétní a lidské („Víkendový klid“, „Výuka skončila“).

## Priority

| ID | Priorita | Téma |
|---|---|---|
| UX-01 | P0 | Rozbité rozvržení na 600 dp |
| UX-02 | P0 | FAB a statistiky na 320 dp |
| UX-03 | P0 | Kontrast vlastních akcentů a značek předmětů |
| UX-04 | P0 | Sekundární text na kartách hodin a aktivit |
| UX-05 | P0 | Příliš malé dotykové cíle |
| UX-06 | P1 | Domácí úkoly: neviditelné tlačítko a obrovská mezera |
| UX-07 | P1 | Předměty: seznam je utopený pod souhrnem |
| UX-08 | P1 | Výběr barev v Nastavení a onboardingu |
| UX-09 | P1 | Přístupnost: čtečka, stavy, kroky |
| UX-10 | P1 | Písemky: citát dne vypadá jako prázdný stav |
| UX-11 | P1 | Hvězdička u známky a mazání vysvědčení |
| UX-12 | P2 | Docházka v rozvrhu je vizuálně těžká |
| UX-13 | P2 | Šířka obsahu a prázdné stavy na tabletu |
| UX-14 | P2 | Velikost písma a pevné rozměry |
| UX-15 | P2 | Drobnosti v copy a startu aplikace |

---

## UX-01: Rozvržení na 600 dp se láme

**Kde:** `ui/AppRoot.kt:89`, `ui/screens/ScheduleScreen.kt:241` a `:272`, `ui/screens/SubjectsScreen.kt:173` a `:190`.

**Co se děje:** Jedna hodnota `wide` se používá pro dvě různé věci: zapnutí `NavigationRail` a zapnutí dvousloupcového rozvržení. `wide` se zapíná už na 600 dp. Na 600 dp tak zůstane rail cca 80 dp a na obsah zbude cca 520 dp. Rozvrh si ho rozdělí 42/58, takže levý sloupec má jen cca 220–290 dp. Následky na screenshotu 600 dp:

- „prosinec 2026“ se láme po jednom znaku,
- sedm sloupců kalendáře má méně než 48 dp a data jsou nečitelná,
- nadpis „Tvůj rozvrh“ a karta průměru se zbytečně láme,
- seznam předmětů je v levém sloupci ještě hlouběji pod souhrnem.

**Doporučení:** Oddělit `rail` a `split`.

- `rail = šířka >= 600 dp` — jen `NavigationRail`, obsah zůstává jednosloupcový.
- `split = šířka >= 840 dp` — teprve tam zapnout dvousloupcové rozvržení.
- V pásmu 600–839 dp použít `MaxWidthContent(maxWidth = 840.dp)` a jednu kolonu.
- U rozvrhu na šířce 840+ použít poměr 0.5/0.5 nebo 0.48/0.52, ne 0.42/0.58. Levý sloupec potřebuje minimálně cca 360 dp, aby se do něj vešel kalendář.
- Na 900 dp uživatel uvidí seznam i detail; na 600 dp uvidí velký, pohodlný jeden sloupec.

**Hotovo když:** Na 600 dp se „prosinec 2026“ vejde na jeden řádek, všech 7 dní má dotykovou plochu alespoň 48 dp, nic se neláme po znacích a seznam předmětů je dostupný bez bočního panelu. Na 900 dp zůstane dvousloupcové rozvržení.

---

## UX-02: FAB a statistiky na malém telefonu

**Kde:** `ui/screens/ScheduleScreen.kt:472–501`, `ui/components/Expressive.kt:77–111`, `ui/components/ExpandableFabMenu.kt`.

**Co se děje:** Tři `StatTile` mají pevných 96 dp. Na 320 dp je obsahová šířka 288 dp, takže 3 × 96 + 2 × 8 = 304 dp. Třetí dlaždice přeteče a FAB ji překryje. Na obrazovce Předměty FAB překrývá nadpis „Předměty“ a počet předmětů, na Písemkách zase citát. FAB menu navíc nemá scrim, takže při otevření splývá s obsahem.

**Doporučení:**

- `StatTile` nesmí mít pevných 96 dp na šířku. V `ScheduleStats` dej každé dlaždici `Modifier.weight(1f)` a `heightIn(min = 96.dp)`; na běžném telefonu tak zůstanou stejně velké, na 320 dp se zmenší.
- Uvnitř `StatTile` použít `fillMaxWidth()` a `heightIn(min = 96.dp)` místo `size(96.dp)`.
- FAB nechat v `Scaffold`, ale obsah pod ním nesmí končit pod ním. Na malých displejích přidat spodní `contentPadding` podle skutečné výšky FAB, nebo FAB přesunout do docked `BottomAppBar`.
- Když je `FloatingActionButtonMenu` otevřené, přidat jemný scrim (`scrim` role, cca 32% černé) a zavírání klepnutím mimo. Menu musí jít zavřít i zpět.
- Na Předmětech a Písemkách dát seznamu `contentPadding(end = ...)` nebo FAB posunout tak, aby nepřekrýval nadpisy sekcí.

**Hotovo když:** Na 320 dp jsou vidět všechny tři dlaždice celé, FAB nepřekrývá žádný nadpis ani dlaždici a otevřené FAB menu má zřetelný scrim. Na 411 dp se nic nerozbije.

---

## UX-03: Kontrast vlastních akcentů a značek předmětů

**Kde:** `ui/theme/Theme.kt:86` a `:104–135`, `data/model/SubjectColors.kt:28–29`, `ui/components/Common.kt:267–287`.

**Co se děje:** `schemeFromSeed()` vyrábí paletu z HSL, ne z tonální palety Material 3. Komentář u funkce slibuje stejné tonální kroky, ale barvy tomu neodpovídají. Orientační výpočet pro modrozelenou:

- `primary` na `background`: cca 3,94 : 1,
- bílá na `primary`: cca 4,06 : 1,
- oranžová varianta je ještě horší, cca 3,37 : 1 a 3,46 : 1.

To se projeví u odkazů, ikon, vyplněných tlačítek a textů v `primary`. Zároveň `SubjectMark` používá pevný inkoust `#161616` na středně světlém akcentu. U modré, fialové a indiga je kontrast jen cca 1,85–3,46 : 1, takže zkratky předmětů jsou v některých barvách špatně čitelné.

**Doporučení:**

- Pro vlastní akcenty použít HCT / tonální paletu (Material Color Utilities), nebo alespoň volit světlost tak, aby `primary` měl vůči `background` alespoň 4,5 : 1 a `onPrimary` vůči `primary` také 4,5 : 1.
- Doplnit chybějící role (`inverseSurface`, `inverseOnSurface`, `surfaceTint`, `surfaceDim`, `surfaceBright`, `scrim`), aby snackbar a sheets nepadaly do výchozí fialové.
- U `SubjectMark` vybírat text podle skutečného kontrastu: bílá vs. tmavá varianta, nebo použít dvojici `lightContent` / `lightContainer` a `darkContent` / `darkContainer`.
- Přidat unit test, který projde všech 11 akcentů a odstíny předmětů 0–360° po 5° a ověří kontrast. Pro malý text 4,5 : 1, pro velký text a ikony 3 : 1.

**Hotovo když:** Všechny akcenty v light i dark režimu mají textové role alespoň 4,5 : 1 a žádná zkratka předmětu není nečitelná. Test kontrastu je součástí sady.

---

## UX-04: Sekundární text na kartách hodin a aktivit

**Kde:** `ui/components/LessonCard.kt:107`, `:132`, `:164`, `ui/components/ActivityCard.kt:78`, `:110`.

**Co se děje:** Konec hodiny, učitel, místnost a další drobné údaje používají `content.copy(alpha = 0.7f)` nebo `0.75f`. Na světlých kontejnerech předmětů to u žlutých, zelených a tyrkysových odstínů dává kontrast cca 3,2–3,4 : 1. Text je malý (`labelSmall` / `bodySmall`), takže na 4,5 : 1 nemá.

**Doporučení:**

- Pro malé texty na barevné kartě nepoužívat průhlednost. Použít plný `content`, nebo `content.copy(alpha = 0.9f)`.
- Ideálně zavést roli `onSurfaceVariant` odvozenou z barvy karty a používat ji pro sekundární údaje.
- Stejné pravidlo použít v `ActivityCard`.

**Hotovo když:** Všechny časy, učitelé, místnosti a poznámky na kartách mají alespoň 4,5 : 1 ve všech barvách předmětů a v obou režimech.

---

## UX-05: Malé dotykové cíle

**Kde:** `ui/components/AttendanceComponents.kt:102–170`, `ui/screens/SubjectsScreen.kt:609–614`, `ui/components/CalendarStrip.kt:95–155`.

**Co se děje:**

- Heatmapa docházky má v přehledu předmětů `cellSize = 32.dp`, v detailu 42 dp. Material minimum je 48 dp.
- Kalendářní den na 320 dp vychází na cca 40 dp na šířku.
- Ikony uvnitř heatmapy mají 13 dp, což je pro orientaci v legendě hodně malé.

**Doporučení:**

- Zvětšit heatmapu na minimálně 48 dp, nebo zmenšit počet sloupců a dát jí vlastní horizontální scroll.
- U kalendářního dne použít `heightIn(min = 48.dp)` a na úzkých displejích zmenšit vnitřní padding, ne plochu.
- Ikony v heatmapě zvětšit na 16–18 dp a stav popsat i textem/legendou.
- U malých obrazovek zvážit 5 sloupců místo 6, aby buňky zůstaly velké.

**Hotovo když:** Všechny klikací buňky mají alespoň 48 × 48 dp a TalkBack dokáže přečíst jejich stav.

---

## UX-06: Domácí úkoly mají neviditelné tlačítko a obrovskou mezeru

**Kde:** `ui/screens/ScheduleScreen.kt:746–758`.

**Co se děje:** `SectionTitle` má uvnitř `Modifier.fillMaxWidth()`. Je vložený do `Row` s `TextButton("Přidat úkol")`. `SectionTitle` si vezme celou šířku a tlačítku zbyde 0 dp. Text tlačítka se láme po znacích, tlačítko není vidět a řádek je kvůli tomu velmi vysoký. Na screenshotech je mezi „Domácí úkoly“ a prázdným stavem obrovská mezera.

**Doporučení:** Nepoužívat `SectionTitle` s `fillMaxWidth` uvnitř dalšího `Row`. `SectionTitle` už má parametr `action`:

```kotlin
SectionTitle(
    title = "Domácí úkoly",
    trailing = ...,
    action = if (hasSubjects) {
        { TextButton(onClick = onAddHomework) { Text("Přidat úkol") } }
    } else null,
)
```

Tím se tlačítko posune doprava, bude viditelné a mezera zmizí.

**Hotovo když:** Tlačítko „Přidat úkol“ je viditelné, klikatelné a mezi nadpisem a obsahem je jen běžná mezera 10 dp.

---

## UX-07: Předměty: seznam je utopený pod souhrnem

**Kde:** `ui/screens/SubjectsScreen.kt:340–420`, `:519–585`, `:686–760`.

**Co se děje:** Obrazovka Předměty začíná hero kartou, kartou celkového průměru a velkou kartou Vývoj známek. Seznam předmětů je až pod nimi. Na telefonu zabere první obrazovka hlavně souhrn a graf, na tabletu levý sloupec úplně zmizí pod stejným souhrnem. Graf je navíc při jednom nebo dvou záznamech skoro prázdný a zabírá cca 118 dp výšky.

**Doporučení:**

- Zkrátit hero na kompaktnější variantu (menší `displaySmall`, kratší podtitul) nebo ho na Předmětech nahradit kompaktním nadpisem.
- Karty Celkový průměr a Vývoj známek sloučit do jednoho kompaktního bloku. Graf zobrazit jen když má období alespoň 2–3 známky; jinak zobrazit krátký text „Zatím málo známek pro vývoj“.
- Přidat období „Pololetí“ (nebo „Školní rok“) a defaultně ho použít. Týden je pro školní známky příliš úzké okno.
- Filtr předmětů řešit horizontálně scrollovatelným `Row` nebo `DropdownMenu` s barevnou tečkou předmětu. Aktuální `FlowRow` láme „F“ samotné na nový řádek.
- Na tabletu držet seznam předmětů v levém sloupci nahoře a souhrn přesunout do pravého detailu nebo do kolapsovatelné karty.

**Hotovo když:** Na telefonu je první předmět vidět bez scrollování nebo po jednom krátkém scrollu. Graf nezabírá půl obrazovky, když nemá data. Filtr se vejde na jeden řádek nebo je zjevně scrollovatelný.

---

## UX-08: Výběr barev v Nastavení a onboardingu

**Kde:** `ui/screens/SettingsScreen.kt:790–845`, `ui/screens/OnboardingScreen.kt:315–345`.

**Co se děje:** V sekci Vzhled je zároveň přepínač „Dynamické barvy systému (Material You)“ a chip „Systémové barvy (Material You)“. Když je přepínač zapnutý, všechny barevné chipy jsou šedé a neaktivní. V onboardingu není vysvětleno, proč nejdou kliknout. Uživatel vidí 11 chipů ve čtyřech řádcích a musí pochopit vztah mezi přepínačem a chipem.

**Doporučení:**

- Udělat dvouúrovňový výběr:
  1. přepínač „Barvy z tapety (Material You)“,
  2. pokud je vypnutý, zobrazit mřížku barevných kroužků s fajfkou a názvem (ne 11 textových chipů).
- „Systémové barvy“ nedávat jako další chip; je to režim, ne barva.
- V onboardingu při zapnutém dynamickém režimu chipy buď skrýt, nebo k nim dát větu „Vlastní barvu zapneš po vypnutí přepínače“.
- U každé barvy zobrazit malý náhled (kroužek + vzorek textu), aby uživatel viděl, jak bude vypadat.
- Zachovat české názvy a `MaterialShapes` pro vybraný kroužek.

**Hotovo když:** Uživatel na první pohled chápe, že jsou dvě možnosti: barvy z tapety, nebo vlastní barva. Žádný chip není matoucně vybraný, když je aktivní dynamický režim.

---

## UX-09: Přístupnost a stavy

**Kde:** `ui/AppRoot.kt:150–185`, `ui/components/CalendarStrip.kt:95–155`, `ui/screens/OnboardingScreen.kt:223–240`, `ui/components/AttendanceComponents.kt:163`.

**Co se děje:**

- `NavigationBarItem` a `NavigationRailItem` mají `Icon(contentDescription = item.label)` a zároveň viditelný `label`. TalkBack pak řekne „Rozvrh, Rozvrh“.
- Kalendářní den je `clickable`, ale nemá semantics `selected` ani `contentDescription` typu „Pátek 18. prosince, vybraný, dnes“.
- Tečky v onboardingu nemají text „Krok 1 ze 3“.
- Heatmapová buňka má popis jen na ikoně, ne na celé klikací ploše.
- `PagerDots` už popis má, to je dobré.

**Doporučení:**

- U navigačních ikon nastavit `contentDescription = null`, protože popisek je vedle.
- U kalendářního dne přidat `semantics { selected = ...; contentDescription = ... }` a případně `stateDescription`.
- `StepDots` nahradit `LinearProgressIndicator` nebo doplnit `contentDescription = "Krok ${step + 1} ze 3"`.
- U heatmapy dát `contentDescription` na `Surface`, ne jen na ikonu.
- Zkontrolovat pořadí čtení u FAB menu a u karet hodin.

**Hotovo když:** TalkBack přečte každou navigační položku jednou, u kalendáře oznámí vybraný den a onboarding oznámí průběh.

---

## UX-10: Písemky a citát dne

**Kde:** `ui/screens/ExamsScreen.kt`, `ui/components/DailyQuoteFooter.kt` (nebo příslušná komponenta).

**Co se děje:** Na Písemkách je pod nadpisem „Dokončené písemky“ a větou „Po dopsání písemky ji uzavři výslednou známkou.“ hned citát dne. Vypadá to, jako by citát patřil k prázdnému stavu dokončených písemek. Na Předmětech je citát také hned za seznamem.

**Doporučení:**

- Citát dne nechat jako podepsanou kartu, ale oddělit ho `SectionTitle("Citát dne")` nebo větší vertikální mezerou.
- Na Písemkách ho posunout až za dokončené písemky, případně ho zobrazit jen na Rozvrhu.
- Pokud je citát součástí prázdného stavu, nedávat ho za nadpis „Dokončené písemky“, ale do samostatné karty na konci obrazovky.

**Hotovo když:** Citát je vizuálně samostatná sekce a neplete se s prázdným stavem.

---

## UX-11: Hvězdička u známky a mazání vysvědčení

**Kde:** `data/model/Grades.kt:14–22`, `ui/dialogs/Dialogs.kt:540–610`, `ui/screens/SubjectDetailScreen.kt:258–274`, `AGENTS.md`.

**Co se děje:**

- UI říká „Hvězdička je jen pro radost, výpočet průměru nemění.“
- `AGENTS.md` říká „hvězdička `*` do průměru nevstupuje“.
- `Grades.weightedAverage()` hvězdičku nefiltruje, takže do průměru vstupuje.
- Test `star does not change the average` porovnává stejnou známku se stejnou vahou, takže chybu neodhalí.
- Ve vysvědčení je možnost „—“, ale `onSelect` prázdnou hodnotu ignoruje, takže uloženou známku nejde smazat.

**Doporučení:** Rozhodnout jednu definici a sjednotit ji.

- Pokud má být hvězdička dekorativní: upravit `AGENTS.md` a text v UI na „Oblíbená známka, do průměru se počítá“.
- Pokud má známku z průměru vyloučit: filtrovat `!it.star` ve `weightedAverage` a přepsat test tak, aby porovnal seznam s hvězdičkou a bez ní s rozdílným výsledkem.
- V obou případech zobrazovat hvězdičku jako ikonu (`Icons.Rounded.Star`) nebo jako samostatný `Tag`, ne jako `1-*`, aby nebyla zaměnitelná s mínusem.
- U vysvědčení přidat možnost „Vymazat známku“ nebo povolit prázdnou hodnotu a volat `deleteReportGrade`.

**Hotovo když:** Kód, UI a dokumentace říkají totéž a vysvědčení lze vymazat.

---

## UX-12: Docházka v rozvrhu je vizuálně těžká

**Kde:** `ui/components/AttendanceComponents.kt:220–280`, `ui/screens/ScheduleScreen.kt`.

**Co se děje:** Každá ukončená hodina má tři velká tlačítka „Pozdní do 10 min“, „Absence“, „Brzký do 10 min“. Při čtyřech hodinách je to 12 tlačítek a karta hodiny je vyšší než samotný obsah. Na malém displeji to vytlačí aktivity a úkoly hluboko dolů.

**Doporučení:**

- Zkusit kompaktnější segmentový ovládací prvek: jedna řada se třemi ikonami a textem, vybraný stav tonálně zvýrazněný, minimálně 48 dp.
- Nebo nechat jen jedno tlačítko „Docházka“ a otevřít `ModalBottomSheet` s volbami. Ušetří to výšku a zůstane to přístupné.
- „Celý den přítomen“ ponechat jako klidnou, výraznou akci na konci dne.
- Stav „Přítomen“ vysvětlit: dnes je výchozí, ale uživatel má mít možnost potvrdit ho i po hodině.

**Hotovo když:** Karta hodiny s docházkou není výrazně vyšší než karta bez ní a všechny volby jsou dostupné na jedno klepnutí.

---

## UX-13: Šířka obsahu a prázdné stavy na tabletu

**Kde:** `ui/screens/ExamsScreen.kt`, `ui/screens/OnboardingScreen.kt`, `ui/components/Common.kt:104–112`.

**Co se děje:** Nastavení má `widthIn(max = 840.dp)`, ale Písemky a onboarding ne. Na 900 dp tak Písemky roztáhnou jednu kartu přes celou šířku a řádky jsou dlouhé. Na tabletu v Předmětech je pravý sloupec prázdný, dokud uživatel něco nevybere; to je správné, ale prázdný stav by mohl nabídnout rychlou akci.

**Doporučení:**

- Použít `MaxWidthContent(maxWidth = 840.dp)` i na Písemkách, onboardingu a dalších jednostránkových obrazovkách.
- Prázdný stav v pravém sloupci Předmětů doplnit tlačítkem „Přidat první předmět“ nebo „Načíst vzorová data“, pokud ještě žádný předmět není.
- Na tabletu dát `Písemky` dvousloupcově: aktivní písemky vlevo, úkoly vpravo. Není to nutné pro 1.0.6, ale je to přirozené rozšíření.

**Hotovo když:** Na 900 dp nemá žádná obrazovka nepohodlně dlouhé řádky a prázdný stav nabízí další krok.

---

## UX-14: Velikost písma a pevné rozměry

**Kde:** `ui/components/Expressive.kt:77–111`, `ui/components/LessonCard.kt:98–110`, `ui/components/Common.kt:267–287`.

**Co se děje:** `StatTile` má pevných 96 × 96 dp, časový sloupec v kartě hodiny 48 dp a značka předmětu 42/52 dp. Při systémovém zvětšení písma na 200 % se hodnota a popisek do dlaždice nevejdou, čas se může zalomit a zkratka předmětu se ohne.

**Doporučení:**

- Nahradit pevné `size()` za `heightIn(min = ...)` a `widthIn(min = ...)`.
- U dlaždic použít `Modifier.weight(1f)` a `aspectRatio(1f)` nebo `heightIn(min = 96.dp)`.
- Otestovat `fontScale = 2.0` na Rozvrhu, Předmětech a Nastavení. Text nesmí být oříznutý ani překrývat ikonu.
- U časového sloupce použít `widthIn(min = 48.dp)` a povolit zalomení jen tam, kde to nevadí.

**Hotovo když:** Při 200% písmu jsou všechny hodnoty a popisky čitelné, nic není oříznuté a dlaždice se jen zvětší.

---

## UX-15: Drobnosti v copy a startu aplikace

**Kde:** `ui/screens/SettingsScreen.kt:1190–1195`, `res/values/colors.xml`, `res/values/themes.xml`, `values-night/themes.xml`.

**Co se děje:**

- V přehledu Nastavení je „SyncUp · Pouze lokálně · JSON záloha“. „SyncUp“ je název, který uživatel nezná.
- `window_background` je staticky `#FBF8FF`, takže splash při vlastním akcentu nebo v tmavém režimu na chvíli blikne jinou barvou.
- `Theme.Skolnicek` používá platformní `android:Theme.Material.*`, ne theme s `windowSplashScreenBackground` / `windowSplashScreenAnimatedIcon` pro Android 12+.

**Doporučení:**

- Copy změnit na „Zatím jen v tomto zařízení · JSON záloha“ nebo „Lokální data · JSON záloha“.
- Pro Android 12+ přidat splash theme s pozadím odpovídajícím `window_background` a ikonou; případně použít `androidx.core:core-splashscreen`.
- `window_background` v light režimu sladit s výchozím `surface` (ne fialovou), aby start neluštil jinou barvu.
- Zkontrolovat, že tmavý splash používá tmavé pozadí a ikona je viditelná.

**Hotovo když:** Start aplikace nebliká fialově a text v Nastavení popisuje skutečnost bez interního názvu.

---

## Doporučené pořadí implementace

1. UX-01 a UX-02 — rozbité rozměry a FAB. Bez toho nejde poctivě testovat zbytek.
2. UX-03 a UX-04 — kontrast. Přidat testy, aby se regrese nevrátily.
3. UX-06 — rychlá oprava `SectionTitle`, okamžitě viditelný výsledek.
4. UX-07 a UX-08 — hierarchie Předmětů a výběr barev.
5. UX-05, UX-09, UX-11 — přístupnost a sjednocení hvězdičky.
6. UX-10, UX-12, UX-13, UX-14, UX-15 — polish.

## Jak ověřit

- Build a testy: `export ANDROID_HOME=$HOME/android-sdk && $HOME/gradle-9.9.4/bin/gradle :app:testDebugUnitTest :app:assembleRelease --no-daemon`.
- Screenshot matrix: 320, 411, 600, 900 dp; light a dark; dynamické barvy a alespoň tři vlastní akcenty (modrozelená, oranžová, fialová).
- Kontrast: doplnit unit test, který projde všechny akcenty a barvy předmětů.
- TalkBack: navigace, kalendář, FAB menu, heatmapa.
- Font scale 2.0: Rozvrh, Předměty, Nastavení.
- Po změně UI znovu vygenerovat screenshoty testem `ScreenshotTest` a zkopírovat je do `assets/screenshots/` podle `AGENTS.md`.

## Co neměnit

- Neměnit invarianty z `AGENTS.md`: výchozí rozvrh se nepřepisuje suplováním, dvojhodinovka se spojuje jen při stejné trojici předmět + učitel + místnost, barva předmětu je hash názvu, repository je jediný zdroj pravdy.
- Nepřidávat emoji. Používat `Icons.Rounded.*` / `Icons.Outlined.*`.
- Zachovat `MaterialExpressiveTheme`, `MotionScheme.expressive()`, tonální plochy a české texty.
- Nedělat z aplikace přehlídku animací. Hravost má být v tvarech, barvách a copy, ne v pomalém UI.
- Neměnit databázové schéma, pokud to není nutné. Většina doporučení je čistě UI.

## Poznámka pro implementačního agenta

Tento soubor je zadání, ne věčná dokumentace. Po dokončení změn a ověření ho smazat. Pokud některé doporučení nejde bezpečně provést v rozsahu 1.0.6, označit ho v commit message jako odložené a vysvětlit proč.
