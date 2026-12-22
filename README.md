# Mahjong Nagyi

[English version](README.en.md)

Mahjong párkereső (pasziánsz) Androidra, **gyengénlátóknak tervezve**: nagy kövek, erős kontraszt,
nagy betűk és gombok, nincs időkorlát, és **minden szint biztosan végigvihető**. Eredetileg egy
nagymamának készült, akinek nagyon gyenge a látása.

> **Letöltés:** az aláírt APK a [kiadások oldalán](https://github.com/X1wer/Mahjong-Nagyi/releases/latest)
> érhető el (`MahjongNagyi-<verzió>.apk`). A [RepoShelf](https://github.com/X1wer/reposhelf) alkalmazás
> katalógusában is megtalálható, onnan telepíthető és frissíthető. A GitHub Actions csak tesztel és
> **debug APK-t** készít; a kiadás aláírása a repón kívül történik (a kulcs soha nem kerül ide).

## Funkciók

- **151 piramis-szint** (12 kőtől 74-ig, 3–5 réteg): a kövek már az első szinttől piramisba vannak rakva.
  Minden réteg fél kővel elcsúszva ül az alatta lévőn, így egy felső kő két vagy négy alsót takar félig,
  és felfelé egyre kisebbek a rétegek. Utána végtelenül folytatódik.
- **Új szintek naponta és sétával (1.5.0-tól):** egy új telepítésnél az első 10 szint nyitva van, utána naponta 2 új szint ingyen nyílik. Továbbiakat a
  [Sétappont](https://github.com/X1wer/Setapont) lépésszámláló pontjaiból lehet nyitni: 1000 lépés 1 pont,
  1 pont a következő 10 szintet nyitja. Pont csak egy nagy Igen/Nem kérdés után fogy, és egy félbeszakadt
  vásárlás sem von le kétszer. A már elért szintek nyitva maradnak, a kész szintek ingyen újrajátszhatók, a
  Súgó, a Vissza és a Keverés ingyenes. Sétappont nélkül is működik, akkor csak a napi 2 szint nyílik.
- **Egyszerű szabály:** egy kő akkor levehető, ha nem fekszik rajta másik kő, még részben sem; hogy mellette
  mi van, az nem számít.
- **Már az elejétől kell figyelni:** a lehető legtöbb különböző kép szerepel (legfeljebb 24), így a legtöbb
  képből csak egy pár van, és egy kő párja többnyire csak akkor kerül elő, amikor rá kerül a sor: egyszerre
  kevés pár látszik. Ha egy képből több pár van (például 4 napocska), bármelyik kettő összeillik.
- **Az első 15 szinten nincs zsákutca:** akárhogy párosítasz, a szint végigvihető marad. A gép maga
  „lebontja” a piramist csoportonként, mindig csak egyszerre szabad köveket véve, és minden csoport saját
  képet kap. Bármely állásban a legkorábbi még meglévő csoport kövei szabadok, és páros számban maradtak,
  tehát mindig van két egyforma szabad kő.
- **A 16. szinttől csapdák,** 15 szintenként eggyel több (legfeljebb 6): négy egyforma kő, az egyik a másikon
  fekszik. Amíg három látszik, az a választás rossz, amelyik a felsőt a vele egyforma alsón hagyja: azt a
  kettőt soha nem lehet levenni. A csapda mindig szem előtt van (ha a másik kettő szabad, a felső is, és az
  alsón csak az fekszik), és kikerülhető: a felső követ kell előbb levenni. Minden szint végigvihető.
- **Nagy kövek:** egy sorban legfeljebb 5 kő, legfeljebb 6 sor, így a kövek telefonon is nagyok maradnak.
  Egymás mellett legfeljebb egy réteg a különbség, így egy levehető kő képébe sem lóg bele a szomszédja.
- **Jól látható jelzések:** a levehető kövek fehérek, vastag kerettel; a többi szürkés, de a képük teljes
  erővel látszik. A kiválasztott kő vastag sárga keretet kap,
  a súgó villogó kék kerettel mutat egy párt. Az üzenetek („Ezt a követ még nem lehet levenni.”) nagy
  betűvel, a tábla fölötti sávban jelennek meg.
- **Két kőkészlet** a Beállításokban: *Képek* (24 egyszerű, színes, vastag körvonalú rajz: szív, nap,
  csepp, ház, gomba…) és *Hagyományos* (körök, bambuszok, írásjelek, szelek, sárkányok).
- **Súgó:** előre végiggondolja a játékot, és olyan párt mutat (a legfelsőt), amellyel nem akadsz el; ha
  már nem lehet minden követ levenni, szól, hogy lépj vissza vagy keverj. **Vissza** (korlátlan),
  **Keverés** (zsákutca- és csapdamentes állást ad; ha kell, át is rakja a köveket).
- Három háttér (zöld, sötét, világos), hangok, rezgés – mind kikapcsolható.
- Játék közben nem sötétül el a képernyő; minden lépés után ment, ott folytatható, ahol abbamaradt.
- A betűk akkor sem lógnak ki, ha a telefonon nagy betűméret van beállítva.
- Magyar és angol felület (a telefon nyelvét követi, minden más nyelven magyar).
- Teljesen offline: nincs internet-hozzáférés, reklám, analitika, fiók vagy engedélykérés. A Sétappont a
  telefonon belül, közvetlenül válaszol; a játék csak a pontegyenleget látja, lépésszámot nem.

## Követelmények

Android 7.0 (API 24) vagy újabb. Álló helyzetben fut. Kipróbálva Android 9 és Android 17 emulátoron.

## Telepítés

1. Töltsd le a `MahjongNagyi-<verzió>.apk` fájlt a [kiadások oldaláról](https://github.com/X1wer/Mahjong-Nagyi/releases/latest),
   vagy telepítsd a [RepoShelf](https://github.com/X1wer/reposhelf) alkalmazásból.
2. Nyisd meg a telefonon. Ha kéri, engedélyezd az „Ismeretlen alkalmazások telepítése” lehetőséget annak
   az alkalmazásnak, amelyikkel megnyitottad.
3. Az ikon felirata: **Mahjong**.

Az APK ellenőrzése: a kiadás mellett lévő `SHA256SUMS` fájl tartalmazza az ujjlenyomatát.
Az aláíró tanúsítvány SHA-256 ujjlenyomata:
`15e79b9b2b9633c9d75a226d03edb489d3f013df3410df58d45aba2616a07dde`

## Fordítás

- JDK 21 (pl. az Android Studio beépített JBR-je), Android SDK 37.
- Tesztek és debug APK: `./gradlew testDebugUnitTest assembleDebug`
- Release APK: `./gradlew assembleRelease` – aláírás csak a `RELEASE_KEYSTORE_FILE`,
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` környezeti változókkal,
  ezek nélkül aláíratlan APK készül.
- A hangeffektusok újragenerálása: `python tools/make_sounds.py`

## Felépítés

- `game/` – szabályok (`Model.kt`), osztás csapdákkal és keverés (`Dealer.kt`), előrenéző súgó
  (`Solver.kt`), szintek (`Levels.kt`), mentés (`SaveFormat.kt`); JVM-tesztekkel (véletlen párosítású
  próbajátékok, súgóval végigjátszott szintek, a csapdák ellenőrzése). A zárolt szinteknél a döntések:
  `LevelAccess.kt`, szintén tesztekkel.
- `hu/ulpifex/setapont/client/SetapontClient.kt` – a Sétappont kliense, a Sétappont repójából változtatás
  nélkül átvéve (a pontok lekérdezése és elköltése, a Sétappont aláírásának ellenőrzésével).
- `ui/` – Jetpack Compose képernyők, a tábla rajzolása (`BoardView.kt`) és a kövek képei (`FaceArt.kt`,
  minden kép kódból rajzolva, külső grafika nélkül).

## Licenc

[GPL-3.0](LICENSE). A képek és a hangok saját készítésűek, a forráskód része.
