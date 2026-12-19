# Expedition playtest · phases 2–4

This report covers the [mastery and expedition plan](EXPEDITION_REWORK.md) through
Act I. The [pre-change campaign](EXPEDITION_BASELINE.md) is the comparison point.
That build had 68 encounters in Dusk and 46 in Midnight. See the [three-act report](MIDNIGHT_DAWN.md) for phases 5–7 and the debug saves.

## What to try on a phone

1. Start a fresh expedition. A suspended trip keeps its original route and equipped positions
   until it ends. Existing mastery counts toward upgrades at the next departure.
2. In the tent, compare Brass Spurs in the left and right slots with 3–9 diamonds.
   The left slot takes +1 to +3 damage. At 10 diamonds both positions improve. Hold a charm
   during battle to read its active level. Companions do not occupy either slot.
3. In chapter 2, Old Snapjaw is required. After the Marsh Skater, skip or fight Grandmother
   Mire. Let one Lure burst, then try spending it early. Check the seal in the Bestiary.
4. In chapter 4, spell beside a Root during the Miller's wind-up. Rooted letters cannot be
   selected. Oil or Halo can also remove the Roots. In chapter 7 try spending stars before
   the Black Beacon snuffs them. Wick has 108 HP and still escapes after eight turns.
5. In chapters 9 and 10, note supplies spent, retries and time from departure to guardian.
   Hold the enemy or intent for counters. Compare the pace entering chapter 11.

## Matched experiments

The reference bot used the [baseline method](EXPEDITION_BASELINE.md#method-and-limits)
with 64 paired seeds per chapter, board, supply policy and route. Each comparison contains
20,480 departures. The control has no mastery. The other arm grants every prior diamond
while holding route-specific XP, inventory and gear choices fixed. Thus the first upgrade
starts in chapter 4 and the second in 11. The direct arm with diamonds is a controlled
comparison, possible after replays. It does not predict the unlock schedule of someone
who always skips elites. These figures measure a single offensive loadout progression.

Supplied full routes below pool 640 departures per act. Turns average successful runs in
ordinary chapters, excluding 1, 7, 10, 17 and 20. Counts include those special chapters.
Turns include retries and redraws. No elapsed time or human win rate was measured.

| Build | Board | Act | Ordinary turns, base → upgraded | Clears | Masteries | Retries |
|---|---|---|---|---|---|---|
| Slots only | 4×4 | I | 24.4 → 22.8 | 637 → 639 | 595 → 625 | 56 → 17 |
| Slots only | 4×4 | II | 29.0 → 25.6 | 638 → 640 | 607 → 634 | 41 → 6 |
| Slots only | 5×4 | I | 20.5 → 19.5 | 640 → 640 | 633 → 635 | 8 → 5 |
| Slots only | 5×4 | II | 23.5 → 21.1 | 640 → 640 | 638 → 639 | 2 → 1 |
| Expanded Dusk | 4×4 | I | 36.6 → 33.7 | 621 → 636 | 523 → 576 | 161 → 85 |
| Expanded Dusk | 4×4 | II | 29.5 → 25.9 | 639 → 640 | 595 → 630 | 55 → 10 |
| Expanded Dusk | 5×4 | I | 30.4 → 28.5 | 635 → 640 | 613 → 628 | 33 → 12 |
| Expanded Dusk | 5×4 | II | 23.6 → 21.2 | 640 → 640 | 640 → 638 | 0 → 2 |

## Decisions

* Early upgrades shortened both acts. Preserve the old required XP total per chapter
  and distribute it by role using cumulative rounding. Elites earn about one eighth of
  that budget, including on unexpanded routes. Replays pay half rounded up. Previous XP stays.
* Regular supply chance falls from 40% to 30% on expanded routes. Mid-bosses roll 70%.
  Elites guarantee supplies and retain Halo when space allows. On 4×4 the final supplied
  full route used 5.01 items per departure without mastery and 4.47 with early upgrades.
  Test inventory accumulation over several chapters. The simulator resets stock per departure.
* Initial 4×4 supplied full routes without upgrades cleared chapters 7, 9 and 10 on
  47, 38 and 45 of 64 attempts. Easing the Beacon, Whisper and Exiled Warden, and lowering
  Wick by 7 HP, brought these to 61, 58 and 61. The Stag also received lighter hits.
* The supplied direct route cleared 628/640 without upgrades and 631/640 with upgrades
  on 4×4. The full upgraded route still exceeds the proposed mastery target (90%).
  The finale reached 43/64 masteries with upgrades and 40/64 without. Check the jump in
  chapter 5, the Lighthouse timer and the shorter Act II before further tuning.

## Reproduce

[Slot comparison](balance/slots/) uses commit `8bc1f1d`.
[Expanded routes](balance/dusk/) use the phase 4 build. Each file starts with 0 for control
or 1 for all prior diamonds. The battles files cover first attempts on full routes without
items. Each report overwrites the matching output in app/build. From the repository root
with JDK 21 and the Android SDK configured, run

```sh
for slots in 0 1; do
  for board in 4x4 5x4; do
    STARWRIGHT_BOARD="$board" STARWRIGHT_MASTERY="$slots" STARWRIGHT_BALANCE=1 STARWRIGHT_TRIALS=64 \
      ./gradlew testDebugUnitTest --tests '*BalanceReport*' --rerun --offline || exit 1
    shape=SQUARE
    if [ "$board" = 5x4 ]; then shape=WIDE; fi
    cp "app/build/expeditions-$shape.txt" "app/build/$slots-$board.txt"
  done
done
```
