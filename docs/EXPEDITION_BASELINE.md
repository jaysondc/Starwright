# Expedition baseline · 18 December 2026

Phase 1 of the [rework](EXPEDITION_REWORK.md), using gameplay at `d86eae7` and the revised
[BalanceReport](../app/src/test/java/com/starwright/game/logic/BalanceReport.kt).
The [older baseline](EXPEDITION_BALANCE.md) used different gear and assumptions.

## What to tune first

* **Act II needs more room for encounters.** On 4×4 with supplies the full route in ordinary
  chapters averages 24.4 turns in Act I and 29.0 in Act II. Proposed targets are 28–38 and
  40–50 words. Turns include retries and redraws, so measure successful casts separately
  before locking those targets. The simulation cannot measure minutes.
* **Mastery is front-loaded in difficulty.** With supplies on 4×4 the full route mastered
  595/640 in Act I and 607/640 in Act II. Chapters 1–6 each went 64/64. Chapter 10 scored
  49/64, chapter 20 scored 58/64. Expect early slot unlocks under this model. Test the
  later encounters with and without upgrades, particularly after Lark Mentor becomes available.
* **Protect the Lighthouse trial from incidental difficulty increases.** Wick escaped on
  33/64 first tries without supplies on the full 4×4 route. With supplies, 45/64 mastered
  and 62/64 cleared. Recheck the timer with carried boards before lengthening the approach.
* **Check the incentive to take elites.** Direct routes used more retries even with supplies.
  Chapter 10 cleared 59/64 direct versus 64/64 full. Prior XP, board carry, Halo, drops
  and random sequences all differ. Run a matched-XP comparison before attributing this to Halo.
* **5×4 is substantially easier.** With supplies all departures cleared. Keep this accessibility
  option and tune on the standard board first.

## Results

Each row pools 64 departures per chapter across ten chapters (640 attempts). Retries are totals.
Turns are player turns per successful expedition including retries. Ordinary excludes tutorial,
set pieces and finales (1, 7, 10, 17, 20). Items are uses per departure including failures.
Direct skips all available elites, so mastery totals are shown only for full routes.

| Board | Act | Route | Supplies | Clears | Masteries | Retries | Turns | Ordinary turns | Items |
|---|---|---|---|---:|---:|---:|---:|---:|---:|
| 4×4 | 1 | direct | yes | 627 | — | 98 | 19.8 | 19.6 | 2.5 |
| 4×4 | 1 | full | yes | 637 | 595 | 56 | 23.5 | 24.4 | 2.9 |
| 4×4 | 1 | direct | no | 609 | — | 195 | 20.8 | 20.5 | 0.0 |
| 4×4 | 1 | full | no | 626 | 549 | 116 | 24.3 | 25.0 | 0.0 |
| 4×4 | 2 | direct | yes | 633 | — | 107 | 24.0 | 24.2 | 2.2 |
| 4×4 | 2 | full | yes | 638 | 607 | 41 | 28.5 | 29.0 | 2.5 |
| 4×4 | 2 | direct | no | 622 | — | 158 | 24.6 | 24.5 | 0.0 |
| 4×4 | 2 | full | no | 639 | 589 | 58 | 29.1 | 29.8 | 0.0 |
| 5×4 | 1 | direct | yes | 640 | — | 22 | 16.2 | 16.3 | 1.9 |
| 5×4 | 1 | full | yes | 640 | 633 | 8 | 19.3 | 20.5 | 2.3 |
| 5×4 | 1 | direct | no | 640 | — | 61 | 16.8 | 16.7 | 0.0 |
| 5×4 | 1 | full | no | 639 | 608 | 34 | 20.0 | 21.0 | 0.0 |
| 5×4 | 2 | direct | yes | 640 | — | 11 | 18.8 | 18.9 | 1.8 |
| 5×4 | 2 | full | yes | 640 | 638 | 2 | 23.0 | 23.5 | 2.2 |
| 5×4 | 2 | direct | no | 638 | — | 32 | 19.2 | 19.2 | 0.0 |
| 5×4 | 2 | full | no | 640 | 632 | 8 | 23.4 | 24.0 | 0.0 |

[4×4 departures](baseline/expeditions-SQUARE.txt) · [5×4 departures](baseline/expeditions-WIDE.txt)
· [4×4 encounters](baseline/balance.txt) · [5×4 encounters](baseline/balance-5x4.txt)

## Method and limits

10,240 simulated departures across 20 playable chapters, two boards, two route histories
and two supply policies. The same 64 seeds per chapter (7919 × trial number from 1 + chapter)
are reused across variants. One outcome moves a chapter rate by 1.56 percentage points.
These are reference bot results, not player success probabilities. Act III is still planned.

Each chapter starts independently with first-win XP from all previous required fights,
plus earlier elites on full routes. Use earned guardian gear only. Equip Brass Spurs when
available, alongside Trail Ration, then Painter’s Ledger, Prism Chain and Prism Staff as
unlocked. Chapter 1 uses Trail Ration alone. Companion progression is Tansy, Lantern Moth,
then Lark Mentor. The bot prioritizes offense and uses one build per chapter.

Start each departure with standard starting supplies and fresh luck. The supplied bot tries
one Dewdrop at or below half HP, Oil with three or more hazards and an opening Ember Vial
against non-regulars, subject to availability. The other bot spends nothing. Drops, board
carry, XP, companions and retries use real expedition rules within the chapter. Long-term
stockpiling, inventory caps across chapters and alternate builds need separate tests.

The reference search samples two weighted words with an extra search for Lures. It prefers
literal tiles before Aurora substitutes and resolves selected wildcards through the engine.
It scores damage, immediate costs, thawing, shattering and lingering hazards. The changing
skill curve and gear both influence later results. It does not plan multiple moves ahead.

Encounter files cover first attempts among those reaching each fight on full routes without
consumables. HP loss uses the lowest observed HP as a percentage of maximum. Escapes can
cost zero HP. Damage per turn counts enemy HP removed during casts, excluding subsequent
enemy-turn damage. Departure files give total turns on clears and total item uses.

## Reproduce

From the repository root with JDK 21 and the Android SDK configured, run

```sh
for board in 4x4 5x4; do
  STARWRIGHT_BOARD="$board" STARWRIGHT_BALANCE=1 STARWRIGHT_TRIALS=64 \
    ./gradlew testDebugUnitTest --tests '*BalanceReport*' --rerun --offline || exit 1
done
```

Compare the four matching files in `app/build/` with `docs/baseline/`. Keep this snapshot
fixed when measuring later phases.
