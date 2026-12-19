# Publikace v Orion Store

Tento dokument obsahuje vše, co Orion Store potřebuje k zařazení aplikace a k nalezení správného APK v GitHub release.

## Stav publikace

| Položka | Hodnota |
| --- | --- |
| Název | Školníček |
| Package | `cz.skolnicek.app` |
| Verze | `1.0.6` (versionCode `7`) |
| Kategorie | Education |
| Platforma | Android |
| Min SDK | 26 (Android 8.0) |
| Target SDK | 37 |
| GitHub repo | `nekam13/skolni-planovac-md3` |
| Release tag | `v1.0.6` |
| APK asset | `skolnicek-1.0.6.apk` |
| Release keyword | `skolnicek` |
| Velikost APK | 3,1 MB |
| APK SHA-256 | `aff3b40abeaa4c078e4e04c170f3728bc51f929e07437357ec07709614808512` |
| Podpis SHA-256 | `2e08e623fa0a38554f046c3ddecab8491a6a628731a319d0a12f9a08962a252d` (debug podpis v tomto prostředí; release klíč z `keystore.properties` jej nahradí) |
| Internet permission | ne (čistě offline) |

## Katalogový záznam

Soubor [`orion-store.json`](../orion-store.json) je hotový objekt pro `apps.json` v repozitáři [RookieEnough/Orion-Data](https://github.com/RookieEnough/Orion-Data).

```json
{
  "id": "skolnicek",
  "name": "Školníček",
  "description": "…",
  "icon": "https://raw.githubusercontent.com/nekam13/skolni-planovac-md3/main/assets/icon-512.png",
  "version": "Latest",
  "latestVersion": "Latest",
  "downloadUrl": "#",
  "repoUrl": "https://github.com/nekam13/skolni-planovac-md3",
  "githubRepo": "nekam13/skolni-planovac-md3",
  "releaseKeyword": "skolnicek",
  "packageName": "cz.skolnicek.app",
  "category": "Education",
  "platform": "Android",
  "size": "2,4 MB",
  "author": "nekam13",
  "screenshots": ["…"]
}
```

`downloadUrl: "#"` znamená, že Orion má release dohledat sám z GitHubu. `releaseKeyword` musí odpovídat názvu APK assetu. Aktuální asset `skolnicek-1.0.6.apk` obsahuje `skolnicek`, takže filtr sedí.

## Postup podání

1. Ujisti se, že je commit s `assets/icon-512.png` a `assets/screenshots/` na `main` a že existuje release `v1.0.6` s assetem `skolnicek-1.0.6.apk`.
2. Otevři [RookieEnough/Orion-Data](https://github.com/RookieEnough/Orion-Data), vytvoř fork a přidej objekt z `orion-store.json` do `apps.json`.
3. Otevři pull request s názvem `Add Školníček` a v popisu uveď package name, odkaz na release a že jde o offline aplikaci bez internetového oprávnění.
4. Orion Data po sloučení spustí `Build Data Plane` a záznam se objeví v katalogu. Klient Orion Store ho načte při dalším obnovení katalogu.
5. Alternativně lze aplikaci podat přímo z klienta Orion Store přes formulář pro novou aplikaci.

## Co musí release splňovat

- Tag ve formátu `v1.0.6` a release není draft ani prerelease.
- APK je univerzální (bez ABI splitů), podepsané release klíčem, ne debug klíčem.
- Název assetu obsahuje `skolnicek` a koncovku `.apk`.
- `versionName` a `versionCode` v APK odpovídají release.
- Ikona a screenshoty jsou dostupné přes HTTPS a veřejné.
- Aplikace neobsahuje trackery a nevyžaduje účet.

## Podepisování v GitHub Actions

Veřejný release APK sestavuje workflow `.github/workflows/release.yml` při pushnutí tagu `v*` nebo ručním spuštění. Z repository secrets dekóduje `SIGNING_KEYSTORE_BASE64` do dočasného `skolnicek-release.keystore`, vytvoří `keystore.properties`, spustí testy a `:app:assembleRelease`, ověří, že APK není podepsané debug klíčem, a přiloží `skolnicek-<verze>.apk` k release. Dočasné soubory se na konci vždy smažou. Tag musí odpovídat `versionName` v `app/build.gradle.kts`.

## Ověření APK

```sh
sha256sum skolnicek-1.0.6.apk
apksigner verify --print-certs skolnicek-1.0.6.apk
aapt2 dump badging skolnicek-1.0.6.apk | head
```

Očekávané hodnoty:

```text
package: name='cz.skolnicek.app' versionCode='7' versionName='1.0.6'
sdkVersion:'26'
targetSdkVersion:'37'
application-label:'Školníček'
```

## Oprávnění

| Oprávnění | Proč |
| --- | --- |
| `POST_NOTIFICATIONS` | Upozornění před hodinou a před písemkou (Android 13+). |
| `RECEIVE_BOOT_COMPLETED` | Obnovení naplánovaných upozornění po restartu. |
| `WAKE_LOCK` | Dokončení práce WorkManageru na pozadí. |
| `ACCESS_NETWORK_STATE` | WorkManager interně; aplikace síť nepoužívá. |
| `FOREGROUND_SERVICE` | WorkManager interně pro spolehlivé naplánování. |

Aplikace nemá oprávnění `INTERNET`. Synchronizace probíhá pouze přes soubor, který spravuje SyncUp/Syncthing.

## Assety v repozitáři

- `assets/icon-512.png` – 512 × 512, zdroj pro `icon` v katalogu.
- `assets/screenshots/01-rozvrh.png` … `16-nastaveni-vzhled.png` – reálné screenshoty z aplikace včetně nových karet Vývoj známek a Přehled absence, kroužků v rozvrhu, rozbalovacího `+`, kroků průvodce, citátu dne a nového přehledu nastavení.
- `assets/feature-graphic.png` – 1024 × 500, volitelné promo do release/README.
