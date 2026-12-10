# Starwright

An original word-battle RPG for Android phones and foldables. You play Wren, an apprentice star-cartographer:
spell words from a letter grid to strike the shadow creatures that have put out the stars.

This is v0.1, the first playable version: chapter 1 (six battles, ending with a boss), Starlight abilities, enemy hazards,
saved progress, and layouts for phones, landscape, unfolded foldables, and half-open tabletop and book postures.
See [docs/DESIGN.md](docs/DESIGN.md) for the rules and numbers.

## Build and run

Open this folder in Android Studio and press Run. Or, from a terminal in this folder:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat installDebug
```

Unit tests for the rules:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat testDebugUnitTest
```

Gradle 8.14 needs JDK 17–24 to run. Android Studio's bundled JDK (21) works; JDK 25 does not.

## Layout

| Where | What |
|---|---|
| `app/src/main/java/com/starwright/game/logic/` | The rules as plain Kotlin with no Android code: letters, board, damage, enemies, battle engine |
| `app/src/main/java/com/starwright/game/ui/` | Compose UI: title, chapter map, battle screen, art drawn in code, fold-aware layout |
| `app/src/main/assets/words.txt` | Accepted words |
| `app/src/test/` | Unit tests for the rules |

## Word list

`words.txt` is the ENABLE word list, which is in the public domain, filtered to 3–15 letter words
that can be spelled on the board (every `q` followed by `u`, since `Qu` is one tile).
