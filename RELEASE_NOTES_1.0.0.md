# Školníček 1.0.0

První nativní vydání aplikace pro Android. Webový prototyp zůstává v `legacy-web/`, ale běžná aplikace je nyní Kotlin + Jetpack Compose + Material 3, offline-first a bez internetového oprávnění.

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.0/assets/feature-graphic.png" alt="Školníček – rozvrh, známky a písemky" width="100%">
</p>

## Novinky

- **Nativní Android:** Jetpack Compose, Material 3, dynamické barvy Material You na Androidu 12+ a volba světlého, tmavého nebo systémového režimu.
- **Rozvrh:** dvouvrstvý rozvrh (výchozí + suplování), volno a prázdniny, automatické dvojhodinovky, detail hodiny s úpravou předmětu, učitele, místnosti, času nebo zrušením hodiny.
- **Přetahování:** hodiny, písemky i pořadí v editoru rozvrhu lze přesouvat prstem.
- **Známky:** `1`–`5` včetně mínus (`1-` až `4-`), volitelná hvězdička `*` bez vlivu na průměr, váha `1`–`10` a vážený průměr.
- **Písemky:** navázání na hodinu předmětu, dynamický přesun podle suplování, uzavření známkou a dvoufázové připomenutí (víkend + den předem).
- **Zvonění:** časy všech hodin na jednom místě a volné časování u jednotlivých hodin a praktik.
- **Upozornění:** nativní notifikace přes WorkManager i při zavřené aplikaci, s runtime oprávněním na Androidu 13+.
- **Synchronizace:** výběr JSON souboru nebo složky SyncUp přes Storage Access Framework, automatický zápis s debounce, načtení změn z jiného zařízení a řešení konfliktů podle `updatedAt`.
- **Záloha:** export a import JSON kompatibilní s webovým prototypem, párovací kód pro jednorázový přenos.
- **Vzorová data:** tlačítko **Smazat vzor** s potvrzením odstraní pouze ukázková data a nechá prostor pro vlastní rozvrh.
- **Vzhled:** žádné emoji v UI, pouze ikony `androidx.compose.material.icons`.

## Obrazovky

<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.0/assets/screenshots/01-rozvrh.png" width="45%" alt="Rozvrh">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.0/assets/screenshots/02-pisemky.png" width="45%" alt="Písemky">
</p>
<p align="center">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.0/assets/screenshots/03-znamky.png" width="45%" alt="Známky">
  <img src="https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/v1.0.0/assets/screenshots/04-nastaveni.png" width="45%" alt="Nastavení">
</p>

## Technické údaje

| Položka | Hodnota |
| --- | --- |
| Package | `cz.skolnicek.app` |
| Verze | `1.0.0` (versionCode `1`) |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 35 (Android 15) |
| Velikost APK | 1,9 MB |
| Podpis SHA-256 | `7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd` |
| Internet permission | ne |
| Trackery | žádné |

## Instalace

1. Stáhni `skolnicek-1.0.0.apk` z tohoto release.
2. Povol instalaci z neznámých zdrojů pro prohlížeč nebo správce souborů.
3. Nainstaluj a otevři aplikaci. Při prvním spuštění se načtou vzorová data; v Nastavení je můžeš smazat tlačítkem **Smazat vzor**.
4. Volitelně povol upozornění a v Nastavení → Synchronizace vyber JSON soubor ve složce SyncUp.

Data z webového prototypu přeneseš v Nastavení → Záloha → Import JSON.

## Ověření

```sh
sha256sum skolnicek-1.0.0.apk
# 85264ca41765212f80267328dc718bc0e581a679db75ebcc3334ff03861e3077

apksigner verify --print-certs skolnicek-1.0.0.apk
# Signer #1 certificate SHA-256 digest: 7f297f487bac07acc642c60c9a0875bee7b546f088421899495aee919dc8c5fd
```

## Orion Store

Aplikace je připravená k zařazení do Orion Store. Katalogový záznam je v [`orion-store.json`](https://github.com/nekam13/skolni-planovac-md3/blob/main/orion-store.json), postup v [`docs/ORION_STORE.md`](https://github.com/nekam13/skolni-planovac-md3/blob/main/docs/ORION_STORE.md). Release asset `skolnicek-1.0.0.apk` odpovídá `releaseKeyword: "skolnicek"`.
