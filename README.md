# Školníček

Offline-first český školní plánovač pro rozvrh, písemky a známky. Aplikace běží bez závislostí a uchovává data v IndexedDB s místní záložní kopií v localStorage.

## Spuštění

Vyžaduje Python 3 a moderní prohlížeč. V kořenové složce spusť:

```sh
npm start
```

Otevři <http://localhost:4173>. Service worker a instalace PWA fungují na localhostu nebo přes HTTPS. Základní datové výpočty ověříš příkazem `npm test`.

## Co aplikace umí

- Týdenní minikalendář, denní rozvrh, dvojhodinovky, editor výchozího rozvrhu a denní úpravy nebo mimořádné hodiny.
- Předměty, známky s váhou 1–10, vážené průměry a hvězdičky bez vlivu na výpočet.
- Písemky navázané na hodiny; přetažení mezi dny/hodinami myší i dotykem a uzavření známkou.
- Volno a prázdniny, nastavitelné zvonění, export a obnova JSON zálohy.
- Upozornění v době, kdy je aplikace otevřená; prohlížeč musí mít povolené notifikace.
- Jednorázový přenos zálohy pomocí kódu a sledování JSON souboru v prohlížečích s File System Access API. Jinak použij stažení a import.
- Ukázková data lze kdykoliv obnovit v Nastavení.

Data jsou uložená v zařízení. Párování a synchronizace přes Syncthing používají přenášený JSON soubor; aplikace neprovozuje vlastní synchronizační server. Prohlížečová upozornění se plánují pouze při otevřené aplikaci.