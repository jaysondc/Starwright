# Midnight and Before Dawn playtest

Phases 5–7 bring the campaign to 229 fights. Dusk has 68, Midnight has 78 and Before Dawn has 83. Every chapter offers one elite before its guardian. Existing Midnight saves keep their previous encounter order until the expedition ends.

## Try the new acts

In a debug build, open **Title → Debug**. Pick **Act II ready** for chapter 11 or **Act III ready** for chapter 21. The map opens with all prior guardians cleared. Each completed act contributes five diamonds and five elite wins. The seeds grant earned XP and guardian gear, five of each potion and a Blank Page for Act III. The first seed has one enhanced position and the second has two.

**Restore my save** removes the playtest campaign and returns to the personal campaign, including a suspended expedition. The game stores the two campaigns in separate preferences files. The test campaign persists across launches. Switching seeds discards current test progress after confirmation. Board size, accessibility and other settings are shared.

## Phone checklist

1. Pause a personal run. Note the word board and inventory. Pick a test act, finish a fight, pause, restart the app and check that the test file resumes. Restore the personal file and compare the paused fight.
2. Check the path into each act and the fork before its guardian. In Frost Fen, try a word with and without a Rimed tile against the Glass Mammoth. In the Rookery, watch every third beat of the Magistrate.
3. Compare the Astronomer Engine’s named letter with the damage preview. Try a six-letter word against the Hollow Wren and watch its next response. Repeat a word against The Unwritten, then try an anagram.
4. Check chapter 30 through both phase changes. Hold the enemy, intent and damage preview. Verify the final guardian reward, the ending on the title screen and a replay with Trail Trophy.
5. Time an ordinary expedition on each board. Watch for crowded hints and map labels, especially on nine-fight paths. Several regulars reuse existing creature drawings. Each new elite and Act III guardian has its own portrait.

## Tansy follow-up

Every four turns after the enemy acts, Tansy grants 4 Ward in Dusk, 8 in Midnight and 12 Before Dawn. She adds a Dewdrop when there is space. Full inventory still grants Ward and resets her charge.

In 320 supplied full-route 4×4 attempts per act with base slots and one of each potion, Bottle Rack, Clear Mirror and Tansy cleared 296 Midnight routes (92.5%) and 230 Before Dawn routes (71.9%). The chapter 30 build uses Supply Case. Before Tansy gained Ward, the same build cleared 254 and 136 respectively. The earlier reports below predate this change.

## Balance

Each row pools 320 supplied attempts per route. Turns count successful full runs in ordinary chapters, excluding 1, 7, 10, 17, 20, 27 and 30. Mastery counts all full starts. The control earns no earlier diamonds. The upgraded build earns every earlier diamond and unlocks the two positions at three and ten. Gear follows the available damage upgrades, including Clock Engine after chapter 21. The full route assumes earlier elite XP, so it can outperform the direct route.

| Board | Earlier diamonds | Act | Direct clear | Full clear | Mastery | Full turns |
|---|---|---|---:|---:|---:|---:|
| 4×4 | None | I | 97.8% | 96.2% | 80.3% | 36.8 |
| 4×4 | None | II | 98.4% | 91.6% | 64.7% | 48.8 |
| 4×4 | None | III | 89.7% | 86.6% | 53.1% | 61.8 |
| 5×4 | None | I | 100.0% | 98.4% | 95.3% | 30.3 |
| 5×4 | None | II | 100.0% | 99.4% | 93.8% | 38.5 |
| 5×4 | None | III | 98.8% | 99.7% | 90.0% | 49.1 |
| 4×4 | All | I | 98.4% | 98.8% | 90.3% | 33.8 |
| 4×4 | All | II | 99.4% | 97.2% | 77.5% | 43.2 |
| 4×4 | All | III | 92.8% | 89.4% | 59.7% | 58.4 |
| 5×4 | All | I | 100.0% | 100.0% | 97.8% | 28.6 |
| 5×4 | All | II | 100.0% | 100.0% | 97.8% | 34.3 |
| 5×4 | All | III | 100.0% | 99.7% | 93.4% | 45.4 |

The initial 24-trial base-slot sample cleared Frost Fen 4 times and the Ashen Orchard zero times on supplied full runs. Cutting ice armor and reducing the number of coals brought these to 29 and 30 of 32. The final pass increased pressure on the clock, pursuit, fractured armor, theft and zodiac elites. It lowered pooled Act III mastery from 66% to 53% without changing required fights.

On 4×4 with base slots, all three ordinary route lengths are inside their target bands. Midnight still clears more often than planned. Before Dawn full clears and mastery are slightly above the 72–85% and 30–50% bands. Final chapter mastery is 12/32. A single chapter result moves by about three percentage points per trial. Upgraded positions and 5×4 remain easier. Check those differences with human players before adding more HP.

## Supplies and reproduction

The alternate 4×4 build prioritizes Bottle Rack or Supply Case, Clear Mirror and Tansy when available. With no earlier diamonds, full clears were 98% / 79% / 43% across the acts. In Act III it spent 16.9 items per attempt against 6.1 for the damage build, ending with 2.3 potions against 2.5. Only two stacks reached cap across 320 full attempts. The build trades away both damage slots and Lark Mentor, so the result cannot isolate Tansy’s effect. Try a mixed loadout before changing drop rates. The current pass keeps the 30% regular drop chance and guaranteed elite supply. No campfire was added.

Each attempt starts with one of each potion. The bot spends Dewdrops at half HP, Oil at three hazards and Ember on the first turn against non-regulars. It carries stock between fights within a chapter. These runs do not measure long-term hoarding, elapsed minutes or human win rates.

[Raw reports](balance/campaign/) include supplied and unaided runs for both routes. The first digit denotes earlier diamonds. The last two columns sum remaining potions and capped potion stacks over all attempts. Run the [phase 4 command](BALANCE_PLAYTEST.md#reproduce) with 32 trials per cell. For the single extra build use the following command from the repository root.

```sh
STARWRIGHT_BUILD=stock STARWRIGHT_SUPPLIED_ONLY=1 STARWRIGHT_BOARD=4x4 \
  STARWRIGHT_MASTERY=0 STARWRIGHT_BALANCE=1 STARWRIGHT_TRIALS=32 \
  ./gradlew testDebugUnitTest --tests '*BalanceReport*' --rerun --offline
```

Copy each report before the next run on that board. The output paths are shared.
