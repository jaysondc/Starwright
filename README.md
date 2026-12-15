# Starwright

An original word-battle RPG for Android phones and foldables. You play Wren, an apprentice star-cartographer:
spell words from a letter grid to strike the shadow creatures that have put out the stars.

Acts I (Dusk) and II (Midnight) are playable: twenty chapters and 93 battles, from the Dimming Shore to the Midnight
Spire, with elites, a companion trial, a five-rook sequence boss, a tide-rhythm boss, two-phase finales, 55 enemy looks
drawn in code, celestial tiles, hazards, items, charms and familiars, levels, bonus words and achievements. Layouts cover phones, landscape, unfolded foldables, and half-open tabletop and book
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

`bitrise.yml` defines two workflows. `build_for_phone` runs on every push to `main`: it runs the rule tests, builds a
debug APK and publishes it on Bitrise with a public install page. `build_for_pr` runs on every pull request (when it
opens and on each new commit): it builds the pull request merged into its target the same way, and its status shows on
the pull request. Other branches build only through a pull request. Bitrise keeps its copy of `bitrise.yml` on
bitrise.io, so a change to this file has to be made there too. Open a build's install page on an Android phone (or scan its QR code) to install it. Debug builds, local and
on Bitrise, are signed with the project's debug key (`app/debug.keystore`), so each one installs over the last. A copy
signed with another key (an older build) has to be uninstalled once first.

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
