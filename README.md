# Starwright

An original word-battle RPG for Android phones and foldables. You play Wren, an apprentice star-cartographer:
spell words from a letter grid to strike the shadow creatures that have put out the stars.

Act I (Dusk) is playable: ten chapters and 47 battles, from the Dimming Shore to the Dusk Gate, with elites, a
companion trial, a two-phase finale, 31 enemy looks drawn in code, star tiles, hazards, items, charms and a familiar, levels,
bonus words and achievements. Layouts cover phones, landscape, unfolded foldables, and half-open tabletop and book
postures. See [docs/DESIGN.md](docs/DESIGN.md) for what's built and [docs/EXPANSION.md](docs/EXPANSION.md) for the plan.

## Build and run

Open this folder in Android Studio and press Run. Or, from a terminal in this folder (macOS):

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=~/Library/Android/sdk
./gradlew installDebug        # needs a device or emulator
./gradlew testDebugUnitTest   # rule tests
```

Gradle 8.14 needs JDK 17–24 (JDK 25 does not work). In Android Studio, point Settings → Build Tools → Gradle →
Gradle JDK at a JDK 21.

## Phone builds (Bitrise)

`bitrise.yml` defines the `build_for_phone` workflow: every push runs the rule tests, builds a debug APK and publishes
it on Bitrise with a public install page. Open a build's install page on an Android phone (or scan its QR code) to
install it. Bitrise signs debug builds with its own debug key, so uninstall a copy installed from Android Studio first.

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
