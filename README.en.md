# Mahjong Nagyi

[Magyar változat](README.md)

Mahjong solitaire for Android, **designed for people with low vision**: big tiles, strong contrast,
large text and buttons, no time limit, and **every level can be finished**. It was first made for a
grandmother ("nagyi" in Hungarian) whose eyesight is very weak.

> **Download:** the signed APK is on the [releases page](https://github.com/X1wer/Mahjong-Nagyi/releases/latest)
> (`MahjongNagyi-<version>.apk`). It is also listed in the [RepoShelf](https://github.com/X1wer/reposhelf)
> catalog, which can install and update it. GitHub Actions only tests and builds a **debug APK**; release
> signing happens outside the repository (the key is never stored here).

## Features

- **151 pyramid levels** (from 12 to 74 tiles, 3–5 layers): from the very first level the tiles are stacked
  in a pyramid. Each layer sits half a tile off the one below, so an upper tile half covers two or four
  tiles under it, and the layers get smaller towards the top. Then it goes on endlessly.
- **New levels every day and by walking (from 1.5.0):** a fresh install starts with the first 10 levels open, then 2 new levels open for free every day. More can be
  opened with points from the [Sétappont](https://github.com/X1wer/Setapont) step counter (*Walk Points* on an English phone): 1000 steps make
  1 point, and 1 point opens the next 10 levels. A point is spent only after a big Yes/No question, and an
  interrupted purchase never takes a point twice. The levels reached before stay open, finished levels can
  be replayed for free, and Hint, Undo and Shuffle are free. Without Sétappont only the 2 daily levels open.
- **Simple rule:** a tile can be taken when no other tile lies on it, not even partly; what is next to it
  does not matter.
- **Attention needed from the start:** as many different pictures as possible (up to 24), so most pictures
  are on two tiles only, and the partner of a tile mostly comes free just when its turn comes: few pairs are
  in sight at once. If a picture has several pairs (say four suns), any two of them match.
- **No dead ends on the first 15 levels:** however you pair the tiles, the level can still be finished. The
  game takes the pyramid apart itself, group by group, each group free all at once, and gives every group a
  picture of its own. In any position the tiles of the earliest group still on the board are free and an
  even number of them is left, so there are always two equal free tiles.
- **Traps from level 16,** one more every 15 levels (6 at most): four equal tiles, one lying on another.
  While three are in sight, the wrong choice is the one that leaves the upper tile on its equal below: those
  two can never be taken. A trap is always in sight (when the other two are free, so is the upper one, with
  only it on the lower one) and can be avoided by taking the upper tile first. Every level can be finished.
- **Big tiles:** at most 5 tiles in a row and 6 rows, so the tiles stay large on a phone. Neighbouring stacks
  differ by at most one layer, so nothing reaches into the picture of a tile you can take.
- **Clear signals:** tiles you can take are white with a bold edge; the others are greyish, but their
  pictures keep full contrast. The selected tile gets a thick yellow frame,
  the hint shows a pair with a pulsing blue frame. Messages ("This tile cannot be taken yet.") appear in
  large type in a band above the board.
- **Two tile sets** in Settings: *Pictures* (24 simple, colourful drawings with thick outlines: heart,
  sun, drop, house, mushroom…) and *Traditional* (dots, bamboo, characters, winds, dragons).
- **Hint:** looks ahead and shows a pair (the highest) that will not get you stuck; if not all tiles can be
  taken any more, it says to undo or shuffle. **Undo** (unlimited), **Shuffle** (no dead ends and no traps
  after it; moves the tiles if needed).
- Three backgrounds (green, dark, light), sounds, vibration – all optional.
- The screen stays on during a game; the game is saved after every move and continues where it stopped.
- Text stays inside the buttons even with a large system font size.
- Hungarian and English (follows the phone's language; Hungarian for any other language).
- Fully offline: no internet access, ads, analytics, account or permissions. Sétappont answers directly on
  the phone; the game sees only the point balance, never the step counts.

## Requirements

Android 7.0 (API 24) or newer. Portrait only. Tested on Android 9 and Android 17 emulators.

## Installing

1. Download `MahjongNagyi-<version>.apk` from the [releases page](https://github.com/X1wer/Mahjong-Nagyi/releases/latest),
   or install it from the [RepoShelf](https://github.com/X1wer/reposhelf) app.
2. Open it on the phone. If asked, allow "Install unknown apps" for the app you opened it with.
3. The launcher label is **Mahjong**.

To check the APK, see the `SHA256SUMS` file next to it in the release. SHA-256 fingerprint of the
signing certificate: `15e79b9b2b9633c9d75a226d03edb489d3f013df3410df58d45aba2616a07dde`

## Building

- JDK 21 (for example Android Studio's bundled JBR), Android SDK 37.
- Tests and debug APK: `./gradlew testDebugUnitTest assembleDebug`
- Release APK: `./gradlew assembleRelease` – signed only when `RELEASE_KEYSTORE_FILE`,
  `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` are set; otherwise unsigned.
- Regenerate the sound effects: `python tools/make_sounds.py`

## Layout

- `game/` – rules (`Model.kt`), deals with traps and shuffles (`Dealer.kt`), the look-ahead hint
  (`Solver.kt`), levels (`Levels.kt`), saving (`SaveFormat.kt`); covered by JVM tests (random-pairing
  playthroughs, every level played through with hints, trap checks). The decisions at a locked level:
  `LevelAccess.kt`, also tested.
- `hu/ulpifex/setapont/client/SetapontClient.kt` – the Sétappont client, copied unchanged from the Sétappont
  repository (asks for and spends points, after checking Sétappont's signature).
- `ui/` – Jetpack Compose screens, board drawing (`BoardView.kt`) and the tile pictures (`FaceArt.kt`,
  every picture drawn in code, no external artwork).

## Licence

[GPL-3.0](LICENSE). The pictures and sounds are original and part of the source code.
