package cz.skolnicek.app.data.model

import java.time.LocalDate

/**
 * Offline sada denních citátů. Výběr je stabilní pro konkrétní datum, takže
 * stejný citát zůstane na všech obrazovkách celý den.
 */
object DailyQuotes {

    data class Quote(
        val text: String,
        val author: String,
        val note: String = "",
    )

    enum class Kind { DAY, HOLIDAY, STATE }

    private val monday = listOf(
        Quote("Tajemství, jak se posouvat dál, je začít.", "Mark Twain"),
        Quote("Udělej první krok s vírou. Nemusíš vidět celé schodiště, jen udělej první krok.", "Martin Luther King Jr."),
        Quote("Cesta o tisíci mílích začíná prvním krokem.", "Lao-c’"),
        Quote("Začni tam, kde jsi. Použij to, co máš. Udělej to, co můžeš.", "Arthur Ashe"),
        Quote("Každé ráno se musíš probudit s odhodláním, pokud chceš jít spát s uspokojením.", "George Lorimer"),
        Quote("Budoucnost patří těm, kdo věří v krásu svých snů.", "Eleanor Roosevelt"),
        Quote("Nejlepší čas zasadit strom byl před dvaceti lety. Druhý nejlepší čas je dnes.", "čínské přísloví"),
        Quote("Nejdůležitější je nepřestat se ptát.", "Albert Einstein"),
        Quote("Věř, že dokážeš, a jsi v půli cesty.", "Theodore Roosevelt"),
        Quote("Ať už si myslíte, že něco dokážete, nebo že to nedokážete, máte pravdu.", "Henry Ford"),
    )

    private val tuesday = listOf(
        Quote("Úspěch je součet malých snah opakovaných den za dnem.", "Robert Collier"),
        Quote("Pokud procházíš peklem, pokračuj.", "Winston Churchill", "přip."),
        Quote("Úspěch není konečný, neúspěch není fatální: důležitá je odvaha pokračovat.", "Winston Churchill", "přip."),
        Quote("Nevadí, jak pomalu jdeš, pokud se nezastavíš.", "Konfucius"),
        Quote("Génius je z jednoho procenta inspirace a z devadesáti devíti procent píle.", "Thomas Edison"),
        Quote("Padni sedmkrát, postav se osmkrát.", "japonské přísloví"),
        Quote("Neúspěch je jen příležitost začít znovu, tentokrát inteligentněji.", "Henry Ford"),
        Quote("Disciplína je most mezi cíli a jejich dosažením.", "Jim Rohn"),
        Quote("Zvyk je to, díky čemuž v tom budete pokračovat.", "Jim Ryan"),
        Quote("Nikdy jsem neselhal. Jen jsem našel 10 000 způsobů, které nefungují.", "Thomas Edison"),
    )

    private val wednesday = listOf(
        Quote("Vzdělání je nejmocnější zbraň, kterou můžeš použít k tomu, abys změnil svět.", "Nelson Mandela"),
        Quote("Kdo se přestane učit, stárne – ať je mu dvacet, nebo osmdesát.", "Henry Ford"),
        Quote("Investice do vědění přináší nejlepší úroky.", "Benjamin Franklin"),
        Quote("Člověk, kterému se nechce číst, na tom není o nic lépe než člověk, který číst neumí.", "Zig Ziglar"),
        Quote("Čím více čteš, tím více věcí budeš vědět. Čím více se budeš učit, tím více míst navštívíš.", "Dr. Seuss"),
        Quote("Vzdělání není příprava na život; vzdělání je život sám.", "John Dewey"),
        Quote("Důkazem vysokého vzdělání je schopnost mluvit o největších věcech nejjednodušším způsobem.", "Ralph Waldo Emerson"),
        Quote("Nikdy jsem nedopustil, aby škola stála v cestě mému vzdělání.", "Mark Twain", "přip."),
        Quote("Kořeny vzdělání jsou hořké, ale plody sladké.", "Aristotelés", "přip."),
        Quote("Řekni mi a zapomenu, ukaž mi a zapamatuji si, zapoj mě a pochopím.", "Konfucius", "přip."),
    )

    private val thursday = listOf(
        Quote("Naším největším rizikem není, že míříme příliš vysoko a mineme, ale že míříme příliš nízko a trefíme se.", "Michelangelo", "přip."),
        Quote("Každý den udělejte jednu věc, která vás děsí.", "Eleanor Roosevelt"),
        Quote("Nikdy nepřekonáš oceán, když se budeš bát, že ztratíš břeh z dohledu.", "Kryštof Kolumbus"),
        Quote("Uprostřed každého problému se nachází příležitost.", "Albert Einstein"),
        Quote("Buď sám tou změnou, kterou chceš vidět ve světě.", "Mahátma Gándhí", "přip."),
        Quote("Odvaha není nepřítomnost strachu, ale schopnost jednat navzdory němu.", "Nelson Mandela"),
        Quote("Dokud to není hotové, vždycky se to zdá nemožné.", "Nelson Mandela"),
        Quote("Jediné, čeho se musíme bát, je samotný strach.", "Franklin D. Roosevelt"),
        Quote("Jediný člověk, kterým je vám souzeno se stát, je ten, kterým se rozhodnete být.", "Ralph Waldo Emerson"),
        Quote("Lidé přeceňují, co mohou zvládnout za jediný den, a podceňují, co mohou dokázat během celého života.", "Bill Gates", "přip."),
    )

    private val friday = listOf(
        Quote("Jediný způsob, jak odvést skvělou práci, je milovat to, co děláte.", "Steve Jobs"),
        Quote("Dělej to, co miluješ, a nikdy nebudeš muset pracovat ani den.", "Konfucius", "přip."),
        Quote("Nejlepší způsob, jak předpovědět budoucnost, je vytvořit ji.", "Peter Drucker"),
        Quote("Štěstí není něco hotového. Pochází z vašich vlastních činů.", "Dalajláma"),
        Quote("Napište si do srdce, že každý den je nejlepším dnem v roce.", "Ralph Waldo Emerson"),
        Quote("Nic velkého nebylo nikdy dosaženo bez nadšení.", "Ralph Waldo Emerson"),
        Quote("Dokonalost není čin, ale zvyk.", "Will Durant"),
        Quote("Všechny naše sny se mohou splnit, pokud máme odvahu za nimi jít.", "Walt Disney"),
        Quote("Úspěch je schopnost jít od jednoho neúspěchu k druhému bez ztráty nadšení.", "Winston Churchill", "přip."),
        Quote("Pokud opravdu chceš něco udělat, najdeš způsob. Pokud ne, najdeš si výmluvy.", "Jim Rohn", "přip."),
    )

    private val saturday = listOf(
        Quote("Zastav se a odpočiň si; i pole musí ležet ladem, aby přineslo bohatou úrodu.", "Ovidius"),
        Quote("Kreativita potřebuje odvahu.", "Henri Matisse"),
        Quote("Představivost je důležitější než vědění.", "Albert Einstein"),
        Quote("Není důležité, kolik toho uděláš, ale kolik lásky vložíš do toho, co děláš.", "Matka Tereza"),
        Quote("Nejdůležitější investicí je investice do sebe sama.", "Warren Buffett"),
        Quote("Jen ten, kdo se odváží jít příliš daleko, zjistí, jak daleko lze dojít.", "T. S. Eliot"),
        Quote("Všechny děti se rodí jako umělci. Problém je zůstat umělcem, když vyrosteš.", "Pablo Picasso"),
        Quote("Dělej to nejlepší, co umíš, dokud nevíš lépe. A když víš lépe, dělej lépe.", "Maya Angelou"),
        Quote("Uč se, jako bys měl žít věčně; žij, jako bys měl zítra zemřít.", "Mahátma Gándhí", "přip."),
        Quote("Nejlepší způsob, jak se najít, je ztratit se ve službě druhým.", "Mahátma Gándhí", "přip."),
    )

    private val sunday = listOf(
        Quote("Kdo má proč žít, snese téměř každé jak.", "Friedrich Nietzsche"),
        Quote("Poznej sám sebe.", "Sokrates", "nápis v Delfách"),
        Quote("Nezkoumaný život nestojí za to žít.", "Sokrates"),
        Quote("Víme, co jsme, ale nevíme, čím můžeme být.", "William Shakespeare"),
        Quote("Plány jsou k ničemu, ale plánování je nezbytné.", "Dwight D. Eisenhower"),
        Quote("Nejlepší příprava na zítřek je udělat dnes to nejlepší, co umíš.", "H. Jackson Brown Jr."),
        Quote("Cíl bez plánu je jen přání.", "Antoine de Saint-Exupéry", "přip."),
        Quote("Život je dlouhý, pokud ho umíš využít.", "Seneca"),
        Quote("Nejtemnější je těsně před úsvitem.", "Thomas Fuller"),
        Quote("Jednoduchost je nejvyšší stupeň dokonalosti.", "Leonardo da Vinci", "přip."),
    )

    val holidayQuotes = listOf(
        Quote("Ještě dnes bych chtěl poděkovat člověku, který vynalezl prázdniny.", "Jean Paul"),
        Quote("Život utíká jako prázdniny. Zprvu pomalu, pak stále rychleji.", "Gilbert Cesbron"),
        Quote("Ve škole života není prázdnin, ani svátků, ani nedělí.", "Vlasta Burian"),
        Quote("Jednou za rok jděte na místo, kde jste nikdy předtím nebyli.", "Dalajláma"),
        Quote("Cestovat znamená podniknout cestu do sebe sama.", "Danny Kaye"),
        Quote("Práce vám naplní kapsu, ale dobrodružství vám naplní duši.", "Jamie Lyn Beatty"),
        Quote("Velká věc je se hýbat.", "Robert Louis Stevenson"),
        Quote("Věčná dovolená je dobrá pracovní definice pekla.", "George Bernard Shaw"),
        Quote("Bez lásky je člověk jen mrtvola na dovolené.", "Erich Maria Remarque"),
        Quote("Dovolená je čas, který pracovníkům připomene, že podnik může fungovat i bez nich.", "Earl Wilson"),
        Quote("Když děti nedělají nic, dělají neplechu.", "Henry Fielding"),
        Quote("Kalorie z dovolené se nepočítají. Že?", "neznámý autor"),
        Quote("Svět je kniha a ten, kdo necestuje, čte jen jednu stránku.", "svatý Augustin", "přip."),
        Quote("Dobrý cestovatel nemá pevný plán a nemíří k žádnému cíli.", "Lao-c’"),
        Quote("Za dvacet let budete litovat spíš toho, co jste neudělali, než toho, co jste udělali.", "H. Jackson Brown Jr.", "přip."),
        Quote("Odpočinek není nicnedělání. Ležet v létě na trávě a poslouchat šumění vody není ztráta času.", "John Lubbock", "volně"),
        Quote("Pracujeme proto, abychom měli volno.", "Aristotelés"),
        Quote("Ne každý, kdo bloudí, je ztracen.", "J. R. R. Tolkien"),
        Quote("Život je buď odvážné dobrodružství, nebo nic.", "Helen Keller"),
        Quote("Všem lidem prospívá dopřát čas od času duši uvolnění.", "Seneca", "volně"),
    )

    val stateHolidayQuotes = listOf(
        Quote("Demokracie je diskuse.", "Tomáš Garrigue Masaryk"),
        Quote("Nebát se a nekrást.", "Tomáš Garrigue Masaryk", "přip."),
        Quote("Vládu věcí tvých ať zase tobě navrátí Bůh.", "Jan Amos Komenský"),
        Quote("Pravda a láska musí zvítězit nad lží a nenávistí.", "Václav Havel"),
        Quote("Naděje není přesvědčení, že něco dobře dopadne, ale jistota, že to má smysl, ať to dopadne jakkoli.", "Václav Havel"),
    )

    fun quotesFor(dayOfWeek: Int): List<Quote> = when (dayOfWeek.coerceIn(1, 7)) {
        1 -> monday
        2 -> tuesday
        3 -> wednesday
        4 -> thursday
        5 -> friday
        6 -> saturday
        else -> sunday
    }

    fun forDate(date: LocalDate, holiday: Holiday? = null): Quote {
        val kind = kindFor(date, holiday)
        val pool = when (kind) {
            Kind.STATE -> stateHolidayQuotes
            Kind.HOLIDAY -> holidayQuotes
            Kind.DAY -> quotesFor(date.dayOfWeek.value)
        }
        val index = Math.floorMod(date.toEpochDay().toInt() + date.dayOfWeek.value, pool.size)
        return pool[index]
    }

    fun kindFor(date: LocalDate, holiday: Holiday? = null): Kind = when {
        holiday == null -> Kind.DAY
        isStateHoliday(date) -> Kind.STATE
        else -> Kind.HOLIDAY
    }

    fun isStateHoliday(date: LocalDate): Boolean =
        (date.monthValue == 10 && date.dayOfMonth == 28) ||
            (date.monthValue == 11 && date.dayOfMonth == 17)
}
