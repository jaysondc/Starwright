# Campaign balance pass

Keep all seven supplies available. A single special per turn makes timing matter without asking the
player to guess which counter they will find along the route. On the full 4×4 route in Act III, the
reference player cleared **61% without retries** with the full satchel, **55%** with just the three
potions and **47%** without supplies. With retries, those figures were **90%, 88% and 83%**.
The three-potion test represents one fixed selection. It does not optimize a three-slot belt per chapter.

## What changes along the route

- Chapters 1–3 retain the introduction. Starseed arrives in 4, Clarity Salt in 5, Quiet Bell in 13 and
  Blank Page in 20. All remain farmable in Dawn. The tent, Codex, enemy cards and actual drops use
  the same supply list and enemy weights. Replays and saved inventories retain the existing stack caps.
- Dusk puts more pressure on the Cinder Matriarch and Gorge Choir. Midnight asks for cures against
  the Mycelial Crown and Moth Abbess, shining tiles against the Briar Duke and sustained damage
  through the Parliament, lake and Night Mother. A stronger guardian follows the optional elite's Halo.
- Dawn shifts some ordinary strikes to Scorch, Wound and Venom. The Thunderhead, Astronomer Engine,
  Hollow Wren and Unwritten last longer. The Broken Zodiac has a little less HP. The Hollow now opens
  with a poison pattern, changes to a wound pattern and finishes with a stronger volley.
- Damage adaptation keeps its thresholds and caps. Strong spelling can already drive the bonus
  high. Fixed-strength ailments and hazard costs preserve the value of cleansing at any bonus.
  Two Stars in one word now queue two poison doses, still capped at six ticks.

## Reading the results

The test played 24 fresh saves per scenario. Each chapter gets one **first departure** per save that
reached it. A clear can use both retries. No retry requires a win on every encounter. Mastery also
requires the detour and no redraw. Failed departures restart with the game's retained progress,
inventory and adaptive history. Runs stop after twelve failed departures in one chapter. Every reference
save finished. Some controls stalled, particularly solo (13 of 24 finished), so later samples favor survivors.

The reference player considers two weighted words each turn, favors shining tiles and looks for a lure
answer. Search preference grows from 0.65 to 0.95 over Dusk and to 1.25 by chapter 30. Gear favors Prism
and Clear Mirror as they unlock. Tansy gives way to Lantern Moth, then Lark. The bot heals at half HP,
uses the direct forecast to ring a Bell against dangerous hits, uses Salt when eligible, purifies clusters
and spends Starseed on a nonlethal word. It can miss better strategies, including stacking several heals.
These are seeded simulations, not population estimates. One chapter result moves by 4.2 points per save.

| Scenario | Act III first departure clear | Without retries |
|---|---:|---:|
| Full route | 90.4% | 61.2% |
| Skip elites throughout | 85.4% | 56.7% |
| 5×4 | 96.2% | 76.2% |
| Adaptive hits disabled | 90.8% | 68.8% |
| No companion | 55.0% | 25.5% |
| Pip, then Keeper, then Crow as unlocked | 72.3% | 37.8% |
| Drop gear and Tansy | 79.9% | 52.6% |
| Extra search for themed words | 87.1% | 61.7% |
| Refill unlocked stacks before each chapter | 84.2% | 67.5% |
| Constant casual search | 57.9% | 23.8% |
| Constant skilled search | 91.7% | 64.2% |

The extra theme search samples up to eight more candidates for one bonus word. It raises Act III
theme use from 3.9% to about 10% and damage from 30.5 to 31.4 per cast. In the full-stock stress
case, the average adaptive bonus rises from 4% to 44%. More supplies improve uninterrupted clears,
but spending freely can leave an expensive retry. The stress test grants stock without replay XP or
extra history. The companion controls change the entire journey, including drops, levels and mastery.
A detour earns XP and can grant enhancements that pay off later.

## Damage and pacing

Mean HP per encounter attempt on first departures, including retries. Direct counts actual HP lost to
hits. Ticks count Scorch, Venom, Wound and Hex. Cast cost includes reflection, Barbs, lures and
damaging letters. Word damage includes overkill and excludes lingering damage.

Act | Direct | Ticks | Cast cost | Word damage | Casts with celestial tiles | Adaptive bonus
---|---:|---:|---:|---:|---:|---:
I | 23.19 | 1.00 | 0.55 | 17.59 | 51.3% | 5.1%
II | 32.80 | 1.59 | 0.81 | 23.61 | 60.0% | 6.2%
III | 47.00 | 3.69 | 1.34 | 30.49 | 60.3% | 4.0%

The independent 16-seed chapter report starts each chapter with fresh stock and history. On the
4×4 full route without items the mean of encounter means is 4.5 turns and 35% HP lost for regulars,
7.7 and 74% for elites, 8.5 and 55% for bosses, 11.6 and 74% for finales. The early design curve
in EXPANSION §3b expected shorter regular fights and more costly bosses. Elites remain a major
mastery test. On 5×4 the same role means are 3.8/26%, 6.6/56%, 7.4/40% and 9.4/50%.

## Full route by chapter

Chapter | Departures | Clears | Mastered | Retries | Items per departure
---|---|---|---|---|---
1 | 24 | 24 | 24 | 0 | 3.3
2 | 24 | 24 | 24 | 0 | 4.9
3 | 24 | 24 | 24 | 0 | 3.4
4 | 24 | 24 | 23 | 1 | 4.8
5 | 24 | 24 | 24 | 0 | 7.3
6 | 24 | 24 | 24 | 0 | 6.7
7 | 24 | 24 | 19 | 5 | 5.7
8 | 24 | 23 | 19 | 6 | 8.2
9 | 24 | 23 | 17 | 9 | 5.6
10 | 24 | 24 | 18 | 8 | 5.5
11 | 24 | 21 | 14 | 16 | 4.8
12 | 24 | 24 | 15 | 11 | 4.8
13 | 24 | 23 | 17 | 9 | 5.1
14 | 24 | 24 | 14 | 13 | 6.9
15 | 24 | 22 | 20 | 7 | 4.6
16 | 24 | 22 | 16 | 10 | 3.8
17 | 24 | 24 | 21 | 4 | 3.9
18 | 24 | 24 | 20 | 6 | 4.9
19 | 24 | 21 | 14 | 16 | 6.2
20 | 24 | 23 | 14 | 14 | 7.1
21 | 24 | 22 | 7 | 24 | 10.2
22 | 24 | 18 | 6 | 29 | 6.1
23 | 24 | 22 | 16 | 12 | 6.7
24 | 24 | 24 | 22 | 3 | 6.5
25 | 24 | 24 | 21 | 5 | 5.5
26 | 24 | 18 | 10 | 22 | 4.5
27 | 24 | 24 | 20 | 4 | 4.7
28 | 24 | 19 | 15 | 15 | 6.7
29 | 24 | 23 | 17 | 9 | 6.7
30 | 24 | 23 | 13 | 13 | 5.6

## Reproduce

Run from the repository root using the Android build environment.

```sh
ACT3_STUDY=campaign ACT3_TRIALS=24 ./gradlew testDebugUnitTest --tests '*ActThreeStudy*' --rerun
python3 -I tools/campaign_report.py
STARWRIGHT_BALANCE=1 ./gradlew testDebugUnitTest --tests '*BalanceReport*' --rerun
STARWRIGHT_BALANCE=1 STARWRIGHT_BOARD=5x4 ./gradlew testDebugUnitTest --tests '*BalanceReport*' --rerun
```

Use CAMPAIGN_CASES=full,three,dry for a shorter run. The two CSVs in app/build/act3 include every
restart. The summary filters those out. Fights count attempts, including retries. Stars and theme
columns give shares of casts. The raw trace also records hazard exposure, frozen and hushed turns,
per-fight bonus, spent items and the starting and ending inventory.
