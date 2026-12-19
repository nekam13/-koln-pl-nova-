# Code audit Školníčku 1.0.6

Tento soubor je zadání pro implementačního agenta. Cílem není redesignovat UX ani měnit datový formát. Cílem je odstranit konkrétní chyby, tiché ztráty dat, duplicity a technický dluh, které se v kódu release 1.0.6 našly.

UX nálezy jsou popsané v `ux-update.md`. Tento audit se soustředí na kód, data, repository, synchronizaci, upozornění, widgety a testy. Kde se oba audity překrývají, je to výslovně uvedené.

## Jak byl audit proveden

- Release 1.0.6, `versionCode 7`, balíček `cz.skolnicek.app`.
- `:app:testDebugUnitTest` proběhl úspěšně: 138 testů, 0 selhání, 0 chyb.
- `:app:assembleRelease` proběhl úspěšně, APK má cca 3,1 MB.
- Prošel jsem 56 zdrojových souborů v `app/src/main/java` (cca 14 350 řádků) a 20 testovacích souborů (cca 2 280 řádků).
- Prošel jsem datový model, všechny enginy, repository, Room DAO a migrace, synchronizaci, WorkManager upozornění, widgety, ViewModel, navigaci, všechny obrazovky, dialogy a sdílené komponenty.
- Kontroloval jsem konkrétně: duplicitní logiku, mrtvý kód, nesedící komentáře a invarianty, chybové stavy, date/parse cesty, práci s `periodId`, unikátnost ID a klíčů, testovatelnost a chybějící testy.
- Statická analýza typu detekt/ktlint v projektu není. Kontrolu nepoužitých importů a mrtvých symbolů jsem dělal skriptem a ručním dohledáním.
- Do repa se neukládaly žádné dočasné soubory ani screenshoty.

## Co funguje a má se zachovat

- Doménové enginy (`ScheduleEngine`, `AttendanceEngine`, `SchoolPeriods`, `CzechCalendar`, `Grades`, `WidgetContentBuilder`) jsou oddělené od UI a dobře testované.
- Repository je jediný zdroj pravdy, používá `Mutex`, zvyšuje `revision`, nastavuje `updatedAt` a umí vrátit změnu zpět přes undo.
- JSON formát zůstává kompatibilní s webovým prototypem, umí ignorovat neznámé klíče a zvládá staré záznamy bez `periodId`.
- Room migrace 1→2→3→4→5→6 jsou v kódu vedle sebe a staré záznamy se při načtení normalizují.
- Widgety mají konkrétní fallback (`Víkend`, `Bez výuky`) a nespadnou do loading layoutu.
- U mazání písemky, úkolu, známky, aktivity a absence existuje undo nebo potvrzovací dialog.
- V kódu nejsou žádné `TODO`, `FIXME` ani `HACK` značky. To je dobrý signál, že dluh není odkládaný komentářem.

## Priority

| ID | Priorita | Téma |
|---|---|---|
| C-01 | P0 | `clearDemoData()` maže uživatelská data navázaná na vzorové předměty |
| C-02 | P0 | Import a persist propouští duplicitní klíče, data se tiše přepíšou |
| C-03 | P1 | Písemka a úkol ztratí vazbu, když zmizí nebo odpadne zvolená hodina |
| C-04 | P1 | Hvězdička u známky vstupuje do průměru, test to neodhalí |
| C-05 | P1 | Widget o prázdninách označí svátek za „další školní den“ |
| C-06 | P1 | Výchozí rozvrh nemá unikátní sloty a nový rok může nechat osiřelá data |
| C-07 | P1 | `action()` polyká zrušení a ukazuje technické chyby, sync hlásí úspěch i při chybě |
| C-08 | P1 | Start aplikace může na jeden frame ukázat prázdný Rozvrh místo onboardingu |
| C-09 | P1 | Dialog docházky může spadnout na `LocalDate.parse()` |
| C-10 | P1 | `ExamDialog` ztrácí `periodId` při úpravě písemky |
| C-11 | P2 | `ExamCard` a `HomeworkCard` mají nepoužívaný `onDelete` |
| C-12 | P2 | Sync watcher zbytečně čte soubor každých 5 s, mrtvé parametry |
| C-13 | P2 | Každá změna přepisuje celou databázi |
| C-14 | P2 | Mrtvý kód, nepoužité importy a chybějící lint v CI |
| C-15 | P2 | Duplicitní date/plural/locale utility a dva `slotLabel` |
| C-16 | P2 | Vypnutí dynamických barev nechá vybrané „Systémové barvy“ |
| C-17 | P2 | Drag targety se neodregistrují, scroll a výběr se ztrácí při přepnutí záložky |
| C-18 | P2 | Příliš velké soubory, chybějící migrační testy a zastaralý údaj o DB |
| C-19 | P1 | Vlastní paleta je HSL, ne tonální M3; chybí kontrastní test |
| C-20 | P2 | `DropdownField` je pro čtečku obrazovky nejasný |

---

## C-01: `clearDemoData()` maže uživatelská data navázaná na vzorové předměty

**Kde:** `data/repo/AppRepository.kt:636–660`, hlavně `removedSubjects` na řádku 641 a filtry na řádcích 645–650.

**Co se děje:** Vzorová data jsou označená v `demo_markers`. Když uživatel přidá vlastní známku, úkol, absenci, vysvědčení nebo hodinu k některému vzorovému předmětu, nový záznam marker nemá. `clearDemoData()` ale odstraní celý předmět a spolu s ním i všechny záznamy, které na něj odkazují:

- `grades.filterNot { "grade:${it.id}" in markers || it.subjectId in removedSubjects }`,
- stejně `exams`, `homework`, `attendance`, `reportGrades`,
- `schedule.filterNot { it.id in removedLessons || it.subjectId in removedSubjects }`,
- změny v `exceptions`, jejichž `subjectId` je v `removedSubjects`.

To je v rozporu s invariantem z `AGENTS.md`: „`clearDemoData()` smaže jen označené položky a ponechá uživatelská data.“ Test `deleting demo keeps user data` přidává jen nový předmět `bio`, takže tento případ nechytí.

**Proč to vadí:** Uživatel si může omylem smazat vlastní známky nebo úkoly, které si k vzorovému předmětu přidal. Data se nenávratně ztratí a uživatel to zjistí až podle chybějícího průměru.

**Doporučení:**

- Mazat pouze záznamy, které mají vlastní marker. Marker předmětu nesmí automaticky znamenat smazání uživatelských záznamů, které na předmět odkazují.
- Pokud má být vzorový předmět odstraněn, nejdřív zjistit, zda k němu existuje alespoň jeden nemarkovaný záznam. Pokud ano, předmět ponechat a smazat jen markované záznamy. Alternativně převést nemarkované záznamy na nový uživatelský předmět.
- Stejné pravidlo použít pro `schedule` a `exceptions`.
- Přidat testy: uživatelská známka na vzorovém předmětu, uživatelský úkol, absence, vysvědčení a mimořádná hodina musí po `clearDemoData()` zůstat.
- Zvážit, zda při první uživatelské editaci vzorového předmětu nemá marker předmětu zmizet a předmět se tím stát uživatelským.

**Hotovo když:** Testy výše projdou a `clearDemoData()` nikdy nesmaže záznam bez vlastního markeru.

---

## C-02: Import a persist propouští duplicitní klíče, data se tiše přepíšou

**Kde:** `data/model/BackupCodec.kt:40–129` (`validateState`), `:143–190` (`validateScheduleState`), `data/repo/AppRepository.kt:880–1010` (`persist`).

**Co se děje:** Validace kontroluje unikátnost jen u předmětů:

```kotlin
if (state.subjects.map { it.id }.toSet().size != state.subjects.size) {
    errors += "Některé předměty mají stejné ID."
}
```

U ostatních kolekcí se kontroluje jen prázdné ID, ne duplicita. Přitom `persist()` používá `@Insert(onConflict = OnConflictStrategy.REPLACE)`. Duplicitní primární klíč tedy validaci projde a při zápisu se jeden záznam tiše přepíše. Platí to pro:

- `lesson.id`,
- `grade.id`, `exam.id`, `homework.id`, `attendance.id`, `reportGrade.id`, `activity.id`,
- dvojice `(weekday, slot)` v `schedule`,
- `bell.slot`,
- `exception.date`,
- dvojici `(subjectId, semester)` u `reportGrades`.

Navíc `validateState` obsahuje stejné kontroly zvonění a upozornění dvakrát (`řádky 81 a 124`, `91–92 a 127–128`). To znamená duplicitní chybové hlášky a dva zdroje pravdy, které se mohou rozejít.

**Proč to vadí:** Záloha nebo synchronizace může vypadat jako úspěšná, ale část známek, hodin nebo absencí se při importu ztratí. Uživatel to zjistí až mnohem později a bez jasné chyby.

**Doporučení:**

- Doplnit validace unikátnosti pro všechny kolekce a klíče výše. Chyba musí být konkrétní, například „Dvě hodiny mají stejný den a slot.“
- Ověřit, že `validateState` i `validateScheduleState` sdílejí společnou část pro předměty, rozvrh a suplování. Duplicitní bloky odstranit.
- Před `persist()` případně data normalizovat, ale normalizace nesmí nahradit validaci. Uživatel má dostat chybu, ne tiše jiná data.
- Přidat testy pro každý duplicitní klíč. Minimálně: dvě hodiny se stejným `(weekday, slot)`, dvě známky se stejným ID, dvě zvonění se stejným slotem, dvě `DayException` se stejným datem.
- Zkontrolovat, zda `importSchedule` nemá stejný problém při slévání rozvrhu.

**Hotovo když:** Duplicitní data import odmítne s konkrétní chybou a testy pokryjí všechny uvedené klíče.

---

## C-03: Písemka a úkol ztratí vazbu, když zmizí nebo odpadne zvolená hodina

**Kde:** `data/model/ScheduleEngine.kt:149–155` (`lessonForExam`) a `:167–173` (`lessonForHomework`), `data/repo/AppRepository.kt:715–735` (`bindExam`, `bindHomework`).

**Co se děje:** Pokud má písemka nebo úkol uložené `lessonId`, hledá se pouze přesná shoda:

```kotlin
return if (lessonId != null) {
    lessons.firstOrNull { it.id == lessonId || it.sourceId == lessonId }
} else {
    lessons.firstOrNull { it.subjectId == exam.subjectId }
}
```

Když se hodina z výchozího rozvrhu smaže, přesune nebo se v daný den označí jako `dropped`, `lessonId` zůstane starý. `lessonForExam()` vrátí `null`, i když předmět má v ten den jinou dostupnou hodinu. `bindExam()` umí fallback jen při uložení, ne při pozdější změně rozvrhu.

Následky:

- karta písemky zobrazí „Předmět ten den nemá hodinu“,
- `lessonRange` je `null`,
- upozornění „za chvíli písemka“ se nenaváže,
- `MainViewModel.saveExam()` tvrdí „Písemka je navázaná na hodinu.“ podle `saved.lessonId`, ne podle skutečného `attachExams`.

**Proč to vadí:** To je přesně případ, který `AGENTS.md` popisuje: „pokud zvolená hodina zanikne, použije se první dostupná hodina předmětu.“ Aktuální kód to splní jen při ukládání, ne při pozdějším zániku hodiny.

**Doporučení:**

- V `lessonForExam()` a `lessonForHomework()` udělat fallback i pro neprázdné `lessonId`: pokud se přesná hodina nenajde, vrátit první nedropped hodinu stejného předmětu.
- Stejné chování použít pro `dropped` vybranou hodinu.
- V `MainViewModel.saveExam()` a `saveHomework()` rozhodovat zprávu podle `ScheduleEngine.attachExams/attachHomework`, ne podle uloženého `lessonId`.
- Přidat testy: písemka s neexistujícím `lessonId` a dostupnou jinou hodinou; písemka s `dropped` hodinou; stejně pro úkol.

**Hotovo když:** Po smazání nebo zahození zvolené hodiny se písemka i úkol navážou na první dostupnou hodinu předmětu a UI to správně ukáže.

---

## C-04: Hvězdička u známky vstupuje do průměru, test to neodhalí

**Kde:** `data/model/Grades.kt:19–25`, `app/src/test/java/cz/skolnicek/app/GradesTest.kt:30–34`.

**Co se děje:** `weightedAverage()` sčítá všechny známky bez ohledu na `star`:

```kotlin
val total = grades.sumOf { gradeNumber(it.value) * it.weight }
```

`AGENTS.md` říká: „hvězdička `*` do průměru nevstupuje“. UI v `GradeDialog` zase říká: „Hvězdička je jen pro radost, výpočet průměru nemění.“ To je minimálně nejednoznačné. Test `star does not change the average` porovnává stejnou známku s hvězdičkou a bez ní, takže projde i při chybném chování.

**Proč to vadí:** Pokud učitel zapíše hvězdičkovou známku 5 a běžnou 1, průměr se může zhoršit, i když hvězdička nemá do průměru patřit. U známek je to citlivá chyba.

**Doporučení:**

- V `weightedAverage()` filtrovat `!it.star`.
- V `simulatedAverage()` a `averageOf()` zajistit, že se hvězdičkové reálné známky do simulace nepřidají. `averageOf()` dostává jen dvojice hodnota/váha, takže filtrování musí být před převodem.
- `GradeAnalytics.trend()` používá `weightedAverage()`, takže se oprava projeví i v grafu.
- Test změnit tak, aby měl hvězdičkovou známku s jinou hodnotou, například `1` bez hvězdičky a `5` s hvězdičkou, a očekával průměr `1.0`.
- Sjednotit text v dialogu s `AGENTS.md`.

**Hotovo když:** Hvězdičková známka neovlivní žádný průměr ani trend a test to prokazuje.

---

## C-05: Widget o prázdninách označí svátek za „další školní den“

**Kde:** `data/model/WidgetContent.kt:259–271` (`nextSchoolDay`).

**Co se děje:** `nextSchoolDay()` hledá 21 dní dopředu. První průchod hledá den, který není víkend, není svátek a má alespoň jednu hodinu. Druhý průchod se vrací na začátek a hledá jen den, který není víkend a není svátek. Pokud je celých 21 dní v kuse svátek, vrátí `start`, tedy svátek.

Příklad: 1. července, `Letní prázdniny` od 1. 7. do 31. 8. První průchod projde 1.–21. 7. a nic nenajde. Druhý průchod projde znovu 1.–21. 7. a vrátí 1. 7. `nextDayDetail()` pak napíše „Volno: Letní prázdniny“ a `nextSchoolDetail()` to označí jako „Další školní den“.

**Proč to vadí:** Widget v létě tvrdí nesmysl. Uživatel vidí „Další školní den: středa 1. července · Volno: Letní prázdniny“. To je horší než prázdný stav, protože to vypadá jako konkrétní, ale špatná informace.

**Doporučení:**

- Prohledávat alespoň 370 dní, ne 21.
- Pokud se nenajde den s výukou, vrátit `null` a ve widgetu zobrazit „Prázdniny“ nebo „Začátek školního roku“ s datem prvního školního dne, ne „Další školní den“.
- Druhý průchod nepoužívat na vrácení svátku. Může sloužit jen jako „první volný všední den“, ale text musí být „Volno“.
- Přidat testy pro letní prázdniny, vánoční prázdniny a školní rok bez rozvrhu.

**Hotovo když:** Widget o letních prázdninách nikdy neoznačí svátek za další školní den a testy to pokryjí.

---

## C-06: Výchozí rozvrh nemá unikátní sloty a nový rok může nechat osiřelá data

**Kde:** `data/repo/AppRepository.kt:176–178` (`saveDefaultDay`), `:204–226` (`moveLesson`), `:547–586` (`startNewSchoolYear`), `ui/dialogs/Dialogs.kt:1197–1209` (`buildRows`).

**Co se děje:** `saveDefaultDay()` jen odebere hodiny daného dne a přidá nový seznam:

```kotlin
state.copy(schedule = state.schedule.filterNot { it.weekday == weekday } + lessons)
```

Nekontroluje, zda mají hodiny unikátní `id`, zda mají unikátní `(weekday, slot)` ani zda se časy nepřekrývají. `buildRows()` při otevření dialogu používá `lessons.firstOrNull { it.weekday == weekday && it.slot == slot }`, takže při duplicitě jednu hodinu neukáže a při uložení ji může ztratit.

`startNewSchoolYear()` při `carrySubjects = false` zachová jen předměty, na které odkazují známky nebo písemky:

```kotlin
val archivedSubjectIds = current.grades.map { it.subjectId }.toSet() +
    current.exams.map { it.subjectId }.toSet()
```

Ale `attendance` a `reportGrades` se nefiltrují. Předmět, který má jen absenci nebo vysvědčení, se tedy odstraní a jeho záznamy zůstanou osiřelé.

**Proč to vadí:** Duplicitní slot znamená, že se v rozvrhu může zobrazit jen jedna ze dvou hodin, případně se při uložení jedna ztratí. Osiřelá data se špatně dohledávají a mohou se objevit v exportu.

**Doporučení:**

- Před uložením výchozího rozvrhu validovat unikátní `id` a `(weekday, slot)`. Při konfliktu vrátit chybu a v dialogu ji zobrazit.
- V `buildRows()` případně seskupit podle slotu a duplicity označit, ale lepší je je vůbec nepustit do dat.
- `startNewSchoolYear()` buď filtrovat i `attendance` a `reportGrades` podle zachovaných předmětů, nebo je ponechat jen tehdy, když jejich předmět zůstává.
- U `moveLesson()` rozhodnout, zda má jít o přesun s přepsáním cíle, nebo o prohození. Aktuální chování cíl nechává na místě a může vytvořit překryv. Přidat test.
- Přidat testy pro duplicitní slot, duplicitní ID a nový rok s absencí/vysvědčením bez známek.

**Hotovo když:** Duplicitní rozvrh se neuloží, nový rok nezanechá záznamy bez předmětu a testy to pokryjí.

---

## C-07: `action()` polyká zrušení a ukazuje technické chyby, sync hlásí úspěch i při chybě

**Kde:** `ui/MainViewModel.kt:569–576` (`action`), `:549–558` (`keepLocal`, `loadRemote`), `:559–567` (`syncMessage`).

**Co se děje:** Pomocná funkce `action()` obaluje každou akci takto:

```kotlin
try {
    block()?.let { _messages.emit(it) }
} catch (error: Exception) {
    _messages.emit(error.message ?: "Akci se nepodařilo dokončit.")
}
```

`CancellationException` je potomek `Exception`, takže se při zrušení `viewModelScope` zachytí a aplikace se pokusí zobrazit zprávu místo toho, aby se korektně zrušila. Zároveň se do UI může dostat technický text z výjimky, často anglicky nebo s cestou k souboru.

`keepLocal()` a `loadRemote()` ignorují výsledek `syncManager.sync()` a vždy hlásí úspěch:

```kotlin
fun keepLocal() = action {
    syncManager.sync(manual = true, preferLocal = true)
    "Data z tohoto zařízení byla zapsána do souboru."
}
```

Když zápis selže, uživatel dostane „Data byla zapsána“, i když se nic nezapsalo. `syncNow()` přitom `SyncResult` zpracovává správně.

**Proč to vadí:** Zrušená práce se může chovat divně, chybové hlášky jsou nesrozumitelné a synchronizace může lhát o úspěchu. U zálohy a synchronizace je to důvěryhodnostní problém.

**Doporučení:**

- V `action()` explicitně znovu vyhodit `CancellationException`:

```kotlin
catch (error: CancellationException) {
    throw error
} catch (error: Exception) {
    _messages.emit(czechMessageFor(error))
}
```

- Zavést mapování známých výjimek na české věty. Neznámou výjimku zalogovat a uživateli dát obecnou větu, ne `error.message`.
- `keepLocal()` a `loadRemote()` předat výsledek do `syncMessage()` a hlásit úspěch jen pro `WROTE_LOCAL`, `PULLED_REMOTE` nebo `UP_TO_DATE`.
- Přidat testy pro `SyncResult.ERROR` a `CONFLICT` u obou akcí, ideálně přes fake `SyncManager`.

**Hotovo když:** Zrušení se nepolyká, uživatel nikdy nevidí surový text výjimky a sync akce hlásí skutečný výsledek.

---

## C-08: Start aplikace může na jeden frame ukázat prázdný Rozvrh místo onboardingu

**Kde:** `ui/MainViewModel.kt:69` (`onboardingDone: Boolean = true`), `:113` (`initialValue = UiState(state = repository.state.value)`), `ui/AppRoot.kt:81`.

**Co se děje:** `UiState` má výchozí `onboardingDone = true`. `stateIn` začíná s `UiState(state = repository.state.value)`, kde je ještě prázdný stav z `DemoData.emptyState()`. Teprve po emisi `prefs.settings` a `repository.state` se `onboardingDone` nastaví podle DataStore. `AppRoot` přitom hned na začátku dělá:

```kotlin
if (!ui.onboardingDone) {
    OnboardingScreen(ui, viewModel)
    return
}
```

Při studeném startu tedy může na jeden nebo několik framů vykreslit hlavní obrazovku s prázdným rozvrhem, a teprve pak přepnout na onboarding. U vracejícího se uživatele se zase může objevit prázdný Rozvrh, než se načte Room.

**Proč to vadí:** Je to viditelný blikající stav. U nového uživatele může vypadat, že aplikace nemá data. U vracejícího se uživatele to vypadá jako ztráta dat.

**Doporučení:**

- Přidat do `UiState` pole `loaded: Boolean = false` nebo `initializing: Boolean`.
- Initial value nastavit `loaded = false`; `AppRoot` při `!loaded` zobrazí splash/loading, ne hlavní obsah.
- `loaded` nastavit po první emisi settings i repository, ideálně v `combine`.
- `onboardingDone` v initial value nedefaultovat na `true`. Klidně použít `false` a čekat na `loaded`.
- Přidat smoke test pro studený start s `onboardingDone = false` a s neinicializovaným repository.

**Hotovo když:** Start nikdy neukáže prázdný hlavní Rozvrh před onboardingem ani před načtením dat.

---

## C-09: Dialog docházky může spadnout na `LocalDate.parse()`

**Kde:** `ui/dialogs/AttendanceDialogs.kt:133`.

**Co se děje:**

```kotlin
Text("$subjectName · ${ScheduleEngine.formattedDateShort(LocalDate.parse(record.date))}")
```

`LocalDate.parse()` vyhodí `DateTimeParseException` při neplatném nebo prázdném datu. Záznam se může dostat z legacy DB, z ručně upraveného JSONu nebo z budoucnosti, kdy se formát změní. Jinde v projektu se používá bezpečný `ScheduleEngine.parseDate()`.

**Proč to vadí:** Otevření detailu docházky může shodit aplikaci. To je zbytečné, protože zbytek aplikace s neplatným datem umí pracovat.

**Doporučení:**

- Použít `ScheduleEngine.parseDate(record.date)?.let(ScheduleEngine::formattedDateShort) ?: record.date`.
- Zkontrolovat další místa, která parsují datum přímo. Většina UI už `ScheduleEngine.parseDate` používá, ale je lepší to mít jednotně.
- Přidat test s neplatným datem, který ověří, že se zobrazí fallback a nic nespadne.

**Hotovo když:** Neplatné datum v docházce se zobrazí jako text a aplikace nespadne.

---

## C-10: `ExamDialog` ztrácí `periodId` při úpravě písemky

**Kde:** `ui/dialogs/Dialogs.kt:347–355`, `data/repo/AppRepository.kt:227–239` (`saveExam`).

**Co se děje:** `ExamDialog` vytváří nový `Exam` bez `periodId`:

```kotlin
Exam(
    id = exam?.id ?: UUID.randomUUID().toString(),
    title = title.trim(),
    ...
    gradeId = exam?.gradeId,
)
```

`Exam` má `periodId` default `""`. Repository při uložení doplní aktuální `state.periodId`. Pokud se upravuje písemka z archivu nebo se během dialogu přepne pololetí, písemka se přesune do aktuálního pololetí. `HomeworkDialog` naopak `homework?.periodId.orEmpty()` zachovává, takže chování není konzistentní.

**Proč to vadí:** Archivní data se mohou nechtěně přesunout do aktuálního pololetí a změnit průměr nebo seznam aktivních písemek. I když UI dnes ukazuje hlavně aktuální písemky, je to latentní chyba pro archiv, import a budoucí obrazovky.

**Doporučení:**

- V `ExamDialog` předat `periodId = exam?.periodId.orEmpty()`.
- V `AppRepository.saveExam()` zachovat neprázdné `periodId` a doplňovat jen prázdné.
- Přidat test: upravená písemka z předchozího pololetí zůstane ve starém `periodId`.
- Zkontrolovat stejný vzor u všech dialogů, které vytvářejí entity s `periodId` (`HomeworkDialog`, `GradeDialog`).

**Hotovo když:** Úprava písemky nikdy nezmění její `periodId`.

---

## C-11: `ExamCard` a `HomeworkCard` mají nepoužívaný `onDelete`

**Kde:** `ui/components/ExamCard.kt:50`, `ui/components/HomeworkCard.kt:49`; volání `ui/screens/ScheduleScreen.kt:742` a `:777`, `ui/screens/ExamsScreen.kt`.

**Co se děje:** Obě karty mají parametr `onDelete`, ale nikde ho nepoužívají. `ExamCard` v akcích zobrazuje jen „uzavřít známkou“, „upravit“ a drag handle. `HomeworkCard` jen checkbox a „upravit“. Mazání je dostupné pouze po otevření dialogu a kliknutí na „Smazat“.

**Proč to vadí:** Je to mrtvé API, které mate implementátora. Zároveň je mazání hůř objevitelné: uživatel musí otevřít editaci, aby zjistil, že tam jde smazat. Na kartách působí neúplně.

**Doporučení:**

- Buď `onDelete` skutečně použít v overflow menu nebo v ikoně koše s potvrzením, nebo parametry odstranit a nechat mazání výhradně v dialogu.
- Sjednotit obě karty. Dnes se chovají stejně, ale každá má jiné importy a jiné mrtvé parametry.
- Pokud se přidá ikona koše, musí mít `contentDescription` a potvrzovací dialog, stejně jako dnešní mazání.
- Přidat Compose test, že akce je dostupná a otevře potvrzení.

**Hotovo když:** Žádná karta nemá nepoužívaný `onDelete` a mazání je na obou kartách konzistentní.

---

## C-12: Sync watcher zbytečně čte soubor každých 5 s, mrtvé parametry

**Kde:** `data/sync/SyncManager.kt:91–112` (`startWatcher`), `:148–153` (`disconnect`), `:177` (`sync(manual = ...)`), `notify/ReminderScheduler.kt:60–75` (`KEY_TITLE`, `KEY_BODY`).

**Co se děje:**

- `sync(manual: Boolean = false, ...)` má parametr `manual`, který se nikde v těle nepoužívá. Volající ho předávají, ale nemá efekt.
- `ReminderScheduler` počítá `title` a `body` pro každý trigger, ukládá je do `workDataOf(KEY_TITLE, KEY_BODY)`, ale `ReminderWorker` je nikdy nečte. Worker si zprávu znovu sestaví z aktuálního stavu. Je to zbytečná práce a mrtvá data.
- `startWatcher()` každých 5 sekund načte `prefs.current()`, otevře URI a přečte soubor. Když poskytovatel vrací `lastModified() == 0`, podmínka `modified != 0L && modified == lastSeenModified` nikdy nezkratuje čtení. Watcher tak neustále čte soubor i bez změny.
- `disconnect()` zruší WorkManager, ale nezruší `watcherJob`. Ten dál běží, i když `syncUri` je `null`, a každých 5 s zbytečně kontroluje předvolby.

**Proč to vadí:** Zbytečná baterie, I/O a práce na pozadí. U velkého JSONu to může být znát. Mrtvé parametry ztěžují pochopení, které cesty jsou skutečně používané.

**Doporučení:**

- `manual` buď použít (např. pro status nebo logování), nebo odstranit.
- `KEY_TITLE` a `KEY_BODY` odstranit z `ReminderScheduler` i workeru, nebo je skutečně použít. Preferoval bych odstranit a nechat worker sestavit text z aktuálního stavu.
- Watcher zpomalit (např. 30–60 s) a používat `ContentObserver` tam, kde to SAF dovolí. Když `lastModified` není dostupné, použít hash souboru a číst jen při změně velikosti/času.
- `disconnect()` má zrušit `watcherJob` a `attachDocument/attachFolder` ho znovu spustit.
- Přidat test nebo alespoň instrumentovaný scénář pro odpojení a opětovné připojení.

**Hotovo když:** Odpojení zastaví watcher, watcher nečte beze změny a žádný mrtvý parametr nezůstane.

---

## C-13: Každá změna přepisuje celou databázi

**Kde:** `data/repo/AppRepository.kt:880–1010` (`persist`).

**Co se děje:** `persist()` v transakci smaže všechny tabulky a znovu vloží celý stav. To zahrnuje předměty, hodiny, výjimky, změny, svátky, známky, písemky, úkoly, docházku, vysvědčení, aktivity, zvonění, metadata i demo markery.

Pro malou školní databázi to funguje a atomicita transakce je dobrá. Je to ale největší technický dluh pro budoucnost: každé zaškrtnutí úkolu nebo přidání známky přepíše celou databázi, zvýší se I/O, WAL a práce Roomu.

**Proč to vadí:** Zbytečné zápisy, horší výkon na starším zařízení a větší riziko, že se při změně schématu rozbije celý zápis. Zároveň to maskuje problémy s duplicitami, protože `REPLACE` tiše přepíše.

**Doporučení:**

- Zavést cílené DAO operace: `upsertSubject`, `deleteSubject`, `upsertGrade`, `deleteGrade`, `upsertLesson`, `deleteLesson` atd.
- V repository měnit jen dotčené kolekce. Transakci zachovat.
- Pokud to je příliš velký zásah, alespoň rozdělit `persist()` na části a přepisovat jen tabulky, které se změnily. To ale vyžaduje diff, který je náchylný k chybám; cílené DAO je čistší.
- Přidat test, že po cílené změně zůstanou ostatní tabulky nedotčené.
- Neměnit formát JSON ani veřejné chování.

**Hotovo když:** Běžná změna (známka, úkol, docházka) nezapisuje celou databázi a testy repository projdou.

---

## C-14: Mrtvý kód, nepoužité importy a chybějící lint v CI

**Kde:** například `ui/components/Common.kt:83` (`ConcentricCard`), `:102` (`MaxWidthContent`), `:505` (`LabeledValue`), `:517` (`PrimaryAction`), `:522` (`SmallSpacer`), `:527` (`WidthSpacer`); `data/model/Grades.kt:30` (`label`), `:44` (`reportValues`), `:46` (`gradeWord`); `data/model/AttendanceEngine.kt` (`daysBetween`); `data/model/DemoData.kt:8` (`subjectIds`); `util/Czech.kt` (`today`, `clock`, `decimal`, `days`, `records`); `notify/ReminderScheduler.kt` (`cancelAll`).

**Co se děje:** V projektu je řada veřejných symbolů, které nikdo nevolá. `MaxWidthContent` je obzvlášť zajímavý: `SettingsScreen` místo něj hardcoduje `Modifier.widthIn(max = 840.dp)`. Tím vznikají dva zdroje pravdy pro maximální šířku.

Skript na nepoužité importy našel například:

- `ReminderScheduler`: `DayOfWeek`, `TemporalAdjusters`,
- `Dialogs`: `Icons`, `DragIndicator`, `Surface`,
- `SettingsScreen`: `ExperimentalMaterial3Api`, `SyncStatus`,
- `ScheduleScreen`: `Add`,
- `SubjectsScreen`: `Add`, `HorizontalDivider`,
- `ExamCard`: `DeleteOutline`, `Color`,
- `HomeworkCard`: `DeleteOutline`,
- `GradeTrendChart`: `Color`, `Stroke`, `FontWeight`,
- `CalendarStrip`: `Box`, `fillMaxWidth`, `width`,
- `Common`: `RowScope`, `CompositionLocalProvider`.

Některé další jsou jen falešné poplachy kvůli delegátům `getValue`/`setValue`. I tak je seznam dost dlouhý.

V CI je jen `testDebugUnitTest` a `assembleRelease`. Není tam Android Lint, ktlint ani detekt. Nepoužité importy a mrtvý kód tedy nikdo nechytí.

**Proč to vadí:** Mrtvý kód mate implementátora, zvětšuje API a ztěžuje refaktoring. Dva zdroje pravdy pro šířku obsahu se rozejdou. Nepoužité importy jsou signál, že soubory nejsou udržované.

**Doporučení:**

- Přidat do CI `./gradlew lintDebug` a alespoň ktlint nebo detekt. Nejdřív ve warn režimu, pak postupně opravit.
- Odstranit nepoužité symboly, nebo je použít. `MaxWidthContent` použít v `SettingsScreen` a dalších obrazovkách, nebo smazat.
- Odstranit nepoužité importy. Android Studio to umí hromadně.
- Zvážit `allWarningsAsErrors` pro nový kód, ne pro celý projekt najednou.
- Přidat do CI kontrolu, že se necommitne `keystore.properties` ani `*.keystore` (to už částečně řeší `.gitignore`, ale explicitní kontrola je levná).

**Hotovo když:** Lint/ktlint projde bez nových chyb a v produkčním kódu nezůstanou nepoužité veřejné symboly bez vysvětlení.

---

## C-15: Duplicitní date/plural/locale utility a dva `slotLabel`

**Kde:** `data/model/ScheduleEngine.kt` (`parseDate`, `czechLocale`), `data/model/SchoolPeriods.kt:96` (`parse`), `data/model/BackupCodec.kt:191` (`isIsoDate`), `util/Czech.kt:9` (`locale`), `data/model/DemoData.kt:220` (`schoolYearEnd`), `data/model/SchoolPeriods.kt:84` (`schoolYearEnd`), `data/model/WidgetContent.kt` (`lessonWord`), `util/Czech.kt:17` (`lessons`), `ui/dialogs/Dialogs.kt:1213` (`slotLabel`), `ui/dialogs/AttendanceDialogs.kt` (`slotLabel`), `data/model/Grades.kt:27` (`formatAverage`), `util/Czech.kt:46` (`decimal`).

**Co se děje:** Stejné nebo téměř stejné pomocné funkce existují na více místech:

- `ScheduleEngine.parseDate`, `SchoolPeriods.parse` a `BackupCodec.isIsoDate` řeší parsování data každý jinak. `BackupCodec` navíc validuje regexem a `LocalDate.parse`.
- `ScheduleEngine.czechLocale` a `Czech.locale` jsou dva zdroje české locale.
- `DemoData.schoolYearEnd` a `SchoolPeriods.schoolYearEnd` mají stejnou logiku.
- `WidgetContentBuilder.lessonWord` a `Czech.lessons` řeší české plurály.
- `slotLabel` je dvakrát jako privátní funkce ve dvou dialogových souborech.
- `Grades.formatAverage` a `Czech.decimal` řeší české číslo.
- `Czech.timeAgo` používá vlastní plurál a pro 1 den vypíše „před 1 dny“.

**Proč to vadí:** Časem se funkce rozejdou. U data je to obzvlášť citlivé: jedna cesta může přijmout formát, který druhá odmítne. U plurálů vznikají gramatické chyby.

**Doporučení:**

- Zavést jeden `Dates` nebo rozšířit `ScheduleEngine` o `parseDateOrNull` a používat ho všude. `BackupCodec.isIsoDate` může volat stejnou funkci.
- Sjednotit locale do `Czech.locale` a `ScheduleEngine.czechLocale` odstranit nebo naopak.
- `DemoData.schoolYearEnd` nahradit voláním `SchoolPeriods.schoolYearEnd`.
- `WidgetContentBuilder.lessonWord` nahradit `Czech.lessons`.
- `slotLabel` přesunout do jednoho helperu, ideálně do `ScheduleEngine` nebo `Czech`.
- `Czech.timeAgo` opravit: „před 1 dnem“, „před 2 dny“, „před 5 dny“.
- Přidat testy pro hraniční data a plurály.

**Hotovo když:** Existuje jedna date utilita, jedna locale a jeden plurál helper; `slotLabel` je jen jednou.

---

## C-16: Vypnutí dynamických barev nechá vybrané „Systémové barvy“

**Kde:** `ui/MainViewModel.kt:453–457` (`setDynamicColor`), `data/prefs/UserPrefs.kt:63–70` (mapování accent), `ui/screens/SettingsScreen.kt:797–827`, `ui/theme/Theme.kt:64–71`.

**Co se děje:** `UserSettings` má default `accent = DYNAMIC`, `dynamicColor = true`. Když uživatel vypne dynamické barvy, `setDynamicColor(false)` jen zapíše `dynamicColor = false`; `storedAccent` zůstane `DYNAMIC`. `UserPrefs.settings` vrátí `accent = DYNAMIC`. `SettingsScreen` má chip „Systémové barvy (Material You)“ vybraný, ale switch je vypnutý. `Theme` při `dynamicColor = false` a `accent == DYNAMIC` použije `TealSeed`, tedy modrozelenou, ne systémové barvy.

**Proč to vadí:** UI říká něco jiného než skutečný stav. Uživatel vypne dynamické barvy a nechápe, proč jsou najednou modrozelené a proč je pořád vybraná „Systémová“ volba.

**Doporučení:**

- V `setDynamicColor(false)` zkontrolovat, zda je aktuální accent `DYNAMIC`; pokud ano, nastavit konkrétní výchozí akcent (`TEAL` nebo poslední uložený konkrétní akcent).
- V `UserPrefs.settings` při `dynamicColor = false` a `storedAccent = DYNAMIC` mapovat na `TEAL`, aby UI i theme viděly stejnou věc.
- V `SettingsScreen` a `OnboardingScreen` sjednotit logiku `manualAccentsEnabled`; dnes je dvakrát zkopírovaná.
- Přidat test přepnutí dynamic off/on a ověřit `accent`.

**Hotovo když:** Po vypnutí dynamických barev je vybraný konkrétní akcent a theme odpovídá UI.

---

## C-17: Drag targety se neodregistrují, scroll a výběr se ztrácí při přepnutí záložky

**Kde:** `ui/components/DragDrop.kt:53–87`, `ui/screens/ScheduleScreen.kt:140` (`rememberLazyListState`), `ui/AppRoot.kt:187` (`AnimatedContent`).

**Co se děje:** `DragDropState` má `targets = mutableMapOf<String, Rect>()`. `register()` jen zapisuje, `cancel()` jen vyčistí aktuální item a hover, ale targety nikdy neodstraní. Když se karta hodiny nebo písemky přestane skládat (scroll, změna dne, přepnutí záložky), její obdélník zůstane v mapě. `targetAt()` bere první shodu v mapě, takže může vrátit zastaralý nebo překrývající se target. Repository sice neplatný `findLesson` vrátí `null`, ale drop se může chovat nepředvídatelně.

`ScheduleScreen` používá `rememberLazyListState()` bez `rememberSaveable`. `AppRoot` obsah obrazovky skládá přes `AnimatedContent`, takže při přepnutí záložky se screen dispose a scroll se vrátí na začátek. Podobně se mohou ztratit `rememberSaveable` stavy uvnitř obrazovek, pokud nejsou pod `SaveableStateHolder` (například vybraný předmět v `SubjectsScreen`).

**Proč to vadí:** Drag and drop může cílit na něco, co už na obrazovce není. Uživatel po přepnutí záložky ztratí místo, kde byl, což je u rozvrhu a seznamu předmětů otravné.

**Doporučení:**

- V `dropTarget()` použít `DisposableEffect` a při opuštění composition target odregistrovat. `DragDropState` rozšířit o `unregister(key)`.
- Při `cancel()` případně vyčistit targety, které už nejsou platné; ideálně je spravovat přes `DisposableEffect`.
- `LazyListState` hoistovat do `AppRoot` pro každou obrazovku, nebo použít `rememberSaveable(saver = LazyListState.Saver)`.
- Zvážit `SaveableStateHolder` pro obsah `AnimatedContent`, aby se zachoval scroll a výběr.
- Přidat test, že po přepnutí záložky a zpět zůstane scroll a vybraný předmět.

**Hotovo když:** Drag targety odpovídají aktuálně složeným kartám a přepnutí záložky neztratí scroll ani výběr.

---

## C-18: Příliš velké soubory, chybějící migrační testy a zastaralý údaj o DB

**Kde:** `ui/screens/SettingsScreen.kt` (1 284 řádků), `ui/dialogs/Dialogs.kt` (1 262 řádků), `data/repo/AppRepository.kt` (1 032 řádků), `data/db/AppDatabase.kt:27` (`version = 6`), `AGENTS.md:26` („Databáze je verze 5“).

**Co se děje:**

- `SettingsScreen` je jeden composable s lokálním stavem pro všechny podstránky, všemi dialogy a celým obsahem. Je těžké najít, která část patří které stránce, a každá změna může nechtěně ovlivnit jinou podstránku.
- `Dialogs.kt` obsahuje všechny dialogy a bottom sheety v jednom souboru.
- `AppRepository.kt` obsahuje CRUD, import, demo data, persist a mapování entit.
- `AppDatabase` je verze 6 s migrací 5→6 (`springTurnus`), ale `AGENTS.md` stále říká verze 5 a migrace končí 4→5. Dokumentace je zastaralá.
- V testech chybí migrační testy. `AppRepositoryTest` používá in-memory DB, takže migrace 1→6 se netestují.
- Chybí testy pro `SyncManager`, `ReminderScheduler`, `WidgetUpdateScheduler`, `nextSchoolDay` v létě, `clearDemoData` s uživatelskými daty na vzorovém předmětu, hvězdičku v průměru, duplicitní import a stale binding.

**Proč to vadí:** Velké soubory zvyšují riziko regresí a ztěžují review. Zastaralý `AGENTS.md` může zmást dalšího agenta. Netestované migrace jsou riskantní při aktualizaci z 1.0.0 nebo starší.

**Doporučení:**

- Rozdělit `SettingsScreen` na `SettingsOverview`, `AppearanceSettings`, `AttendanceSettings`, `SyncSettings`, `SchoolSettings` a dialogy přesunout k nim.
- Rozdělit `Dialogs.kt` po entitách: `ExamDialog.kt`, `HomeworkDialog.kt`, `GradeDialog.kt`, `ActivityDialog.kt`, `SubjectDialog.kt`, `SchoolDialogs.kt`.
- `AppRepository` rozdělit na `SubjectRepository`, `ScheduleRepository`, `GradesRepository`, `AttendanceRepository`, `BackupRepository` nebo alespoň na partial soubory.
- Aktualizovat `AGENTS.md` na verzi 6 a migraci 5→6.
- Přidat migrační testy s `MigrationTestHelper` a exportovaným schématem (`exportSchema = true`).
- Doplnit testy uvedené výše. Prioritně C-01, C-02, C-03, C-04 a C-05.

**Hotovo když:** Soubory jsou rozdělené, `AGENTS.md` odpovídá kódu a migrace 1→6 mají test.

---

## C-19: Vlastní paleta je HSL, ne tonální M3; chybí kontrastní test

**Kde:** `ui/theme/Theme.kt:86–170`, `data/model/SubjectColors.kt:28–39`, `ui/components/Common.kt:267–287` (`SubjectMark`).

**Co se děje:** `schemeFromSeed()` vyrábí paletu z HSL a komentář tvrdí, že „drží stejné tonální kroky jako výchozí Material schéma“. To není pravda. UX audit už ukázal konkrétní kontrastní hodnoty:

- `primary` na `background` cca 3,94 : 1,
- bílá na `primary` cca 4,06 : 1,
- oranžová varianta cca 3,37 : 1.

`SubjectMark` navíc používá pevný inkoust `#161616` na středně světlém akcentu. U modré, fialové a indiga je kontrast nízký. V projektu není test, který by kontrast hlídal.

**Proč to vadí:** Toto je UX-03 z předchozího auditu, ale v kódu zůstává neřešené. Regrese se vrátí při každé změně akcentu nebo barvy předmětu.

**Doporučení:**

- Pro vlastní akcenty použít HCT / Material Color Utilities a tonální paletu, nebo světlost volit tak, aby `primary`/`background` a `onPrimary`/`primary` měly alespoň 4,5 : 1.
- Doplnit chybějící role (`inverseSurface`, `inverseOnSurface`, `surfaceTint`, `surfaceDim`, `surfaceBright`, `scrim`).
- `SubjectMark` vybírat obsah podle skutečného kontrastu, ne pevnou barvou.
- Přidat unit test, který projde všech 11 akcentů a odstíny předmětů 0–360° po 5° a ověří kontrast.
- Zachovat `MaterialExpressiveTheme` a `MotionScheme.expressive()`.

**Hotovo když:** Všechny akcenty a značky předmětů mají dostatečný kontrast a test to hlídá.

---

## C-20: `DropdownField` je pro čtečku obrazovky nejasný

**Kde:** `ui/components/Common.kt:349–385`.

**Co se děje:** `DropdownField` je `OutlinedTextField` s `readOnly = true` a přes něj je položený průhledný `Box` s `clickable`. Textové pole má label, ale klikatelná vrstva nemá `contentDescription` ani roli. TalkBack může vidět dvě vrstvy: jedno read-only pole a jedno neoznačené klikatelné místo. `DropdownMenu` není ukotvené k poli pomocí `ExposedDropdownMenuBox`.

**Proč to vadí:** Uživatel s TalkBackem nemusí zjistit, že pole otevírá nabídku, nebo uslyší duplicitní prvek. To je přístupnostní dluh, který se týká všech dialogů.

**Doporučení:**

- Přepsat na `ExposedDropdownMenuBox` + `ExposedDropdownMenu` s `Modifier.menuAnchor()`.
- Nebo alespoň na overlay přidat `semantics { role = Role.Button; contentDescription = label }` a `testTag`.
- Zajistit, že se po výběru vrátí fokus na pole a že jde zavřít zpět.
- Přidat Compose test s `onNodeWithContentDescription(label)`.

**Hotovo když:** TalkBack ohlásí jedno srozumitelné pole s rolí a otevírání nabídky je dostupné.

---

## Doporučené pořadí implementace

1. **C-01 a C-02** — tiché ztráty dat. Bez nich nemá smysl řešit kosmetiku.
2. **C-03, C-04, C-05, C-09** — správnost dat a pád dialogu. Rychlé, dobře testovatelné opravy.
3. **C-06, C-07, C-08, C-10** — integrita rozvrhu, chybové stavy, start a `periodId`.
4. **C-19** — kontrast a test, pokud ještě není hotový z UX auditu.
5. **C-11, C-12, C-16, C-17** — mrtvé API, sync watcher, barevný stav a stav obrazovek.
6. **C-13, C-14, C-15, C-18, C-20** — technický dluh, lint, rozdělení souborů, migrační testy a přístupnost.

## Jak ověřit

- Build a testy:

```sh
export ANDROID_HOME=$HOME/android-sdk
$HOME/gradle-9.9.4/bin/gradle :app:testDebugUnitTest :app:assembleRelease --no-daemon
```

- Přidat a spustit cílené testy pro každou opravu. U repository používat Robolectric/in-memory Room stejně jako `AppRepositoryTest`.
- U importu testovat jak `BackupCodec.validate`, tak `AppRepository.importState`, protože validace a persist jsou dvě místa, kde se data mohou ztratit.
- U widgetů testovat `WidgetContentBuilder.compactSafe` a `daySafe` i s letními prázdninami a prázdným rozvrhem.
- U synchronizace použít fake `SyncManager` nebo izolovaný `SyncManager` s dočasným souborem; netestovat jen šťastnou cestu.
- Po změně UI znovu spustit `ScreenshotTest` a zkopírovat screenshoty do `assets/screenshots/` podle `AGENTS.md`.
- Po změně databáze aktualizovat `AGENTS.md` a přidat migrační test.

## Co neměnit

- Neměnit invarianty z `AGENTS.md`: výchozí rozvrh se nepřepisuje suplováním, dvojhodinovka se spojuje jen při stejné trojici předmět + učitel + místnost, barva předmětu je hash názvu, repository je jediný zdroj pravdy.
- Neměnit formát JSON ani `version = 1` bez migračního plánu.
- Nepřidávat emoji. Používat `Icons.Rounded.*` / `Icons.Outlined.*`.
- Zachovat `MaterialExpressiveTheme`, `MotionScheme.expressive()`, tonální plochy a české texty.
- Nedělat z oprav velký redesign. C-01 až C-10 jsou cílené změny, ne přepis aplikace.
- Neměnit databázové schéma, pokud to není nutné. C-18 je o testech a dokumentaci, ne o nové verzi.

## Poznámka pro implementačního agenta

Tento soubor je zadání, ne věčná dokumentace. Po dokončení změn a ověření ho smazat. Pokud některé doporučení nejde bezpečně provést v rozsahu 1.0.6, označit ho v commit message jako odložené a vysvětlit proč. U oprav, které mění data, nejdřív napsat test, který současnou chybu reprodukuje, a teprve pak měnit kód.
