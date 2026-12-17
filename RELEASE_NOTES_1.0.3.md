# Školníček 1.0.3

> Toto vydání připravil AI agent OpenHands jménem uživatele.

Aktualizace přidává **domácí úkoly**, úvodního **průvodce nastavením** a další vrstvu Material 3 Expressive. Databáze se plynule migruje z verze 2 na verzi 3, takže o rozvrh, známky, písemky ani nastavení nepřijdeš.

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.3/assets/feature-graphic.png" alt="Školníček – rozvrh, známky a písemky" width="100%">
</p>

## Novinky

- **Domácí úkoly:** nová sekce v Písemkách i přímo v kartě hodiny v rozvrhu. Úkol se váže k předmětu, datu a konkrétní hodině, jde odškrtnout a přesune se mezi splněné. Starší JSON zálohy bez úkolů se načtou bez chyby.
- **Přesnější vazba na hodinu:** písemka i úkol si pamatují zvolenou hodinu. Když má předmět ten den více hodin, dialog nabídne konkrétní hodiny místo automatického výběru první. U dvojhodinovky se zobrazí celé časové rozpětí.
- **Průvodce nastavením:** tři krátké kroky pro vzhled a oprávnění k upozorněním, volbu vzorových dat nebo čistého startu a kontrolu školního roku se zvoněním. Průvodce lze znovu spustit v Nastavení → O aplikaci.
- **Expresivní tvary:** označení předmětů, datové štítky a ikony úkolů používají `MaterialShapes` a `toShape()`. Tagy jsou plně zaoblené, karty zůstávají tonální a bez rámečků.
- **Plynulejší stav synchronizace:** při čekání na zápis JSON souboru se zobrazí vlnový indikátor v Nastavení i v horní liště.
- **Delší seznamy známek:** karta předmětu zobrazí první tři známky a tlačítkem `Zobrazit všechny` rozbalí celý seznam.
- **Čeština:** průvodce, úkoly i nové stavy používají přirozené skloňování a správné množné číslo (`1 domácí úkol`, `3 domácí úkoly`, `7 domácích úkolů`).

## Co zůstává

- Dvouvrstvý rozvrh: výchozí rozvrh + prázdniny/volno + suplování a praktika v detailu hodiny.
- Automatické dvojhodinovky, zvonění H0–H9 a volné časování.
- Známky `1`–`5` s `-` a `*`, váha `1`–`10` a vážený průměr.
- Písemky navázané na hodinu předmětu, přesun podle suplování a uzavření známkou.
- Room úložiště, JSON záloha, import rozvrhu, SyncUp/Syncthing synchronizace a nativní notifikace.
- Dynamické barvy Material You, volba světlého/tmavého/systemového režimu a vlastní akcent.
- Tlačítko **Smazat vzor** s potvrzovacím dialogem.

## Obrazovky

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.3/assets/screenshots/01-rozvrh.png" width="45%" alt="Rozvrh">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.3/assets/screenshots/02-pisemky.png" width="45%" alt="Písemky">
</p>
<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.3/assets/screenshots/03-znamky.png" width="45%" alt="Známky">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.3/assets/screenshots/04-nastaveni.png" width="45%" alt="Nastavení">
</p>

## Technické údaje

| Položka | Hodnota |
| --- | --- |
| Package | `cz.skolnicek.app` |
| Verze | `1.0.3` (versionCode `4`) |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 37 (Android 17) |
| Compile SDK | 37.1 |
| Material 3 | `1.5.0` (Expressive) |
| AGP / Gradle / Kotlin | `9.5.3` / `9.9.4` / `2.5.0` |
| Databáze | Room, verze 3 (migrace 2→3 přidává `homework`) |
| Velikost APK | 2,3 MB (2 344 171 B) |
| SHA-256 APK | cb4be8e730abffd9a4283de88ff7257b8fab65e77e3fea359926490e42db0693 |
| Podpis SHA-256 | 7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd |
| Internet permission | ne |
| Trackery | žádné |

## Ověření

```sh
sha256sum skolnicek-1.0.3.apk
# cb4be8e730abffd9a4283de88ff7257b8fab65e77e3fea359926490e42db0693

apksigner verify --print-certs skolnicek-1.0.3.apk
# Signer #1 certificate SHA-256 digest: 7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd

aapt2 dump badging skolnicek-1.0.3.apk | head
# package: name='cz.skolnicek.app' versionCode='4' versionName='1.0.3'
```

## Testy

- 89 JVM a Robolectric testů, 0 selhání.
- Testy pokrývají migraci dat, domácí úkoly, výběr konkrétní hodiny, vazbu na dvojhodinovku, mazání vzorových dat, import webového JSON a Compose navigaci.
- Screenshot test vygeneroval aktuální snímky v `assets/screenshots/`.

## Orion Store

Release asset `skolnicek-1.0.3.apk` odpovídá `releaseKeyword: "skolnicek"`. Katalogový záznam a postup jsou v [`orion-store.json`](https://github.com/nekam13/skolni-planovac-md3/blob/main/orion-store.json) a [`docs/ORION_STORE.md`](https://github.com/nekam13/skolni-planovac-md3/blob/main/docs/ORION_STORE.md).
