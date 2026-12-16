# Školníček 1.0.2

Aktualizace přináší oficiální **Material 3 Expressive**, opravené dynamické barvy Material You a doladěné rozhraní bez zbytečných rámečků. Data, Room databáze ani formát JSON zálohy se nemění, takže o rozvrh, známky ani písemky nepřijdeš.

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.2/assets/feature-graphic.png" alt="Školníček – rozvrh, známky a písemky" width="100%">
</p>

## Novinky

- **Material 3 Expressive:** aplikace používá `androidx.compose.material3:material3:1.5.0`, `MaterialExpressiveTheme` a `MotionScheme.expressive()`. Karty, tlačítka a spodní lišty mají expresivnější tvary i pohyb.
- **Dynamické barvy Material You:** na Androidu 12+ se barvy skutečně načítají z tapety. Na starších verzích se použije modrozelená Material 3 paleta. Vlastní akcent lze zvolit až po vypnutí dynamických barev, takže se už nemíchá tapeta s ručně zvolenou barvou.
- **Stavový a navigační pruh:** ikony v systémových pruzích sledují světlý nebo tmavý režim aplikace.
- **Tonální plochy místo rámečků:** `OutlinedCard` a `BorderStroke` jsou pryč. Sekce používají `surfaceContainer*`, karty mají 24–28dp zaoblení a jemné animace velikosti.
- **ExtendedFAB:** na Rozvrhu přidává hodinu nebo předmět, na Písemkách přidává písemku. Při scrollování se plynule sbalí na ikonu.
- **Přechody:** přepínání záložek používá jemný fade-through a posun mezi dny v rozvrhu horizontální slide s fade efektem.
- **Spodní sheety:** editors hodin a výchozího rozvrhu mají 28dp zaoblení a tonální pozadí.
- **Čeština:** opraveno skloňování dne v hlavičce rozvrhu (`čtvrtek` místo `čtvrtka`).
- **Settings:** sekce Vzhled nově vysvětluje vztah mezi dynamickými barvami a vlastním akcentem. Akční tlačítka v Nastavení jsou `FilledTonalButton` bez rámečků.

## Obrazovky

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.2/assets/screenshots/01-rozvrh.png" width="45%" alt="Rozvrh">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.2/assets/screenshots/02-pisemky.png" width="45%" alt="Písemky">
</p>
<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.2/assets/screenshots/03-znamky.png" width="45%" alt="Známky">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.2/assets/screenshots/04-nastaveni.png" width="45%" alt="Nastavení">
</p>

## Co zůstává

- Dvouvrstvý rozvrh: výchozí rozvrh + prázdniny/volno + suplování a praktika v detailu hodiny.
- Automatické dvojhodinovky, zvonění a volné časování.
- Známky `1`–`5` s `-` a `*`, váha `1`–`10` a vážený průměr.
- Písemky navázané na hodinu předmětu, přesun podle suplování a uzavření známkou.
- Room úložiště, JSON záloha, import rozvrhu, SyncUp/Syncthing synchronizace a nativní notifikace.
- Tlačítko **Smazat vzor** s potvrzovacím dialogem.

## Technické údaje

| Položka | Hodnota |
| --- | --- |
| Package | `cz.skolnicek.app` |
| Verze | `1.0.2` (versionCode `3`) |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 37 (Android 17) |
| Compile SDK | 37.1 |
| Material 3 | `1.5.0` (Expressive) |
| AGP / Gradle / Kotlin | `9.5.3` / `9.9.4` / `2.5.0` |
| Velikost APK | 2,2 MB |
| SHA-256 APK | `2ce4fba13f9810e256490606ac368bfd7814ebfd05f079c3e5fa37756ff1f26e` |
| Podpis SHA-256 | `7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd` |
| Internet permission | ne |
| Trackery | žádné |

## Ověření

```sh
sha256sum skolnicek-1.0.2.apk
# 2ce4fba13f9810e256490606ac368bfd7814ebfd05f079c3e5fa37756ff1f26e

apksigner verify --print-certs skolnicek-1.0.2.apk
# Signer #1 certificate SHA-256 digest: 7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd

aapt2 dump badging skolnicek-1.0.2.apk | head
# package: name='cz.skolnicek.app' versionCode='3' versionName='1.0.2'
```

## Testy

- 74 JVM a Robolectric testů, 0 selhání.
- Compose smoke testy ověřují navigaci mezi obrazovkami, mazání vzorových dat i načtení ukázkových dat.
- Screenshot test vygeneroval aktuální snímky v `assets/screenshots/`.

## Orion Store

Release asset `skolnicek-1.0.2.apk` odpovídá `releaseKeyword: "skolnicek"`. Katalogový záznam a postup jsou v [`orion-store.json`](https://github.com/nekam13/skolni-planovac-md3/blob/main/orion-store.json) a [`docs/ORION_STORE.md`](https://github.com/nekam13/skolni-planovac-md3/blob/main/docs/ORION_STORE.md).
