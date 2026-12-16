# Školníček 1.0.1

Aktualizace přináší pololetí, nový školní rok, bezpečný import rozvrhu z JSONu a nultou hodinu. Stávající rozvrh i data zůstávají zachované.

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.1/assets/feature-graphic.png" alt="Školníček – rozvrh, známky a písemky" width="100%">
</p>

## Novinky

- **Pololetí:** v Nastavení lze přepínat 1. a 2. pololetí a nastavit datum přelomu. Známky a písemky aktuálního pololetí se uloží do archivu, nové pololetí začne s čistým průměrem. Rozvrh, suplování, prázdniny a zvonění zůstanou beze změny.
- **Nový školní rok:** tlačítko v Nastavení archivuje staré známky a písemky a nabídne přenést předměty, zvonění a výchozí rozvrh. Prázdniny a suplování z předchozího roku se vyčistí.
- **Import rozvrhu z JSON:** nové tlačítko **Importovat rozvrh** načte předměty a hodiny z existující zálohy a sloučí je s aktuálními daty. Známky, písemky a aktuální pololetí zůstanou zachované. Prázdné položky v souboru nic nesmažou.
- **Nultá hodina H0:** zvonění má H0 až H9 a H0 je nově dostupná i ve výchozím rozvrhu a v úpravách hodin. H0 používá čas H0 ze zvonění, H1 čas H1 atd.
- **Archiv známek:** v Nastavení je vidět přehled starších pololetí s počtem známek a váženým průměrem.
- **Migrace dat:** starší JSON zálohy i Room databáze z verze 1.0.0 se načtou bez ztráty rozvrhu. Známky bez údaje o pololetí se přiřadí aktuálnímu pololetí.

## Obrazovky

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.1/assets/screenshots/01-rozvrh.png" width="45%" alt="Rozvrh">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.1/assets/screenshots/02-pisemky.png" width="45%" alt="Písemky">
</p>
<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.1/assets/screenshots/03-znamky.png" width="45%" alt="Známky">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.1/assets/screenshots/04-nastaveni.png" width="45%" alt="Nastavení">
</p>

## Jak nahrát existující JSON rozvrh

1. Otevři **Nastavení → Záloha a vzorová data**.
2. Klikni na **Importovat rozvrh** a vyber svůj JSON soubor.
3. Aplikace sloučí předměty a hodiny a zobrazí počet načtených hodin. Známky, písemky a pololetí zůstanou beze změny.
4. Pokud chceš obnovit úplnou zálohu včetně známek, použij **Obnovit celou zálohu**. Ta nahradí všechna data.

Před importem doporučujeme udělat zálohu tlačítkem **Stáhnout zálohu**.

## Technické údaje

| Položka | Hodnota |
| --- | --- |
| Package | `cz.skolnicek.app` |
| Verze | `1.0.1` (versionCode `2`) |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 35 (Android 15) |
| Velikost APK | 1,9 MB |
| SHA-256 APK | `434daeb93369226ce1bc712e06212c923205a78e7cbf4c25150a80b0d8b28a2c` |
| Podpis SHA-256 | `7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd` |
| Internet permission | ne |
| Trackery | žádné |

## Ověření

```sh
sha256sum skolnicek-1.0.1.apk
# 434daeb93369226ce1bc712e06212c923205a78e7cbf4c25150a80b0d8b28a2c

apksigner verify --print-certs skolnicek-1.0.1.apk
# Signer #1 certificate SHA-256 digest: 7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd
```

## Orion Store

Release asset `skolnicek-1.0.1.apk` odpovídá `releaseKeyword: "skolnicek"`. Katalogový záznam a postup jsou v [`orion-store.json`](https://github.com/nekam13/skolni-planovac-md3/blob/main/orion-store.json) a [`docs/ORION_STORE.md`](https://github.com/nekam13/skolni-planovac-md3/blob/main/docs/ORION_STORE.md).
