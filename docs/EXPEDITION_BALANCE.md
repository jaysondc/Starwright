# Expedition balance

The reference bot ran 128 seeds per setup on each board size. These are simulation results, not
player success rates. No enemy stats changed.

## Whole expeditions

Each cell shows **clears / masteries** out of 128 departures. The bot fights every available
elite, uses no consumables and takes both retries if needed. Mastery requires a single successful
run without a defeat or voluntary redraw. A trial escape follows the current defeat rule.

| Area | Loadout | 4 × 4 | 5 × 4 |
|---|---|---:|---:|
| 1 | Empty | 128 / 123 | 128 / 125 |
| 2 | Feather | 128 / 114 | 128 / 125 |
| 2 | Feather, Thimble | 128 / 126 | 128 / 126 |
| 3 | Feather | 128 / 128 | 128 / 128 |
| 3 | Feather, Thimble | 128 / 128 | 128 / 128 |
| 5 | Feather, Thimble | 128 / 126 | 128 / 128 |
| 7 | Feather, Thimble, Moon Shell | 128 / 105 | 128 / 121 |
| 10 | Feather, Thimble, Moon Shell, Wick | 121 / 82 | 128 / 108 |
| 11 | Wing, Thimble, Moon Shell, Wick | 128 / 121 | 128 / 128 |

The chapter 1 bot starts with no gear. Other rows start with the XP from winning every preceding
fight once, including optional elites. Each departure locks a legal selection through the normal
equipment rules. The bot carries its board, XP gains and retry budget through the chapter. It uses
real charm effects and the reference word search. The one-charm rows deliberately leave a slot
empty to measure the cost of a smaller loadout. This comparison does not measure item-slot value.

**Recommendation.** Keep current enemy values. On 4 × 4, adding the Thimble in chapter 2 raised
masteries by 12 without changing the number of clears. Chapter 3 had no failures in either setup,
so test the jump between those two chapters with players before making early fights harder.
The chapter 10 finale is the main pressure point. Seven attempts exhausted their stars and 39 more
cleared without mastery. Check how often players use items there before reducing its difficulty.
The wider board eased both the Lighthouse trial and the finale.

## Individual battles

The existing report starts each fight independently, approximates gear with a flat focus bonus
and estimates level from chapter number. Set pieces are excluded from role averages. A loss costs
100% in the report. The table shows mean share of maximum HP lost, rounded to whole percentages.

| Role | Target | 4 × 4 | 5 × 4 |
|---|---:|---:|---:|
| Regular | 30% | 28% | 21% |
| Elite | 50% | 50% | 37% |
| Boss | 70% | 69% | 52% |
| Finale | 85% | 82% | 66% |

## Reproduce

Run from the repository root with the Android SDK and JDK 21 configured.

```sh
for board in 4x4 5x4; do
  STARWRIGHT_BALANCE=1 STARWRIGHT_TRIALS=128 STARWRIGHT_BOARD="$board" \
    ./gradlew testDebugUnitTest --tests '*BalanceReport*' --rerun
done
```

The per-battle tables are in `app/build/balance.txt` and `app/build/balance-5x4.txt`.
Whole-run totals, including retries spent, are in `app/build/expeditions-SQUARE.txt`
and `app/build/expeditions-WIDE.txt`.
