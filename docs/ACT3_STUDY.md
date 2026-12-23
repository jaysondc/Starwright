# Before Dawn difficulty study

This opt-in JVM study starts at Playtest.ready(3). It drives the same battle, item, ability, board, loot, XP, retry and expedition transitions as the game. Everything runs in test memory. No emulator or app data is used.

From the project root with the Android SDK and JDK 21 configured, run the following commands. The rerun flag matters because trial counts come from the environment.

```sh
ACT3_STUDY=focus ACT3_TRIALS=512 ./gradlew testDebugUnitTest --rerun
ACT3_STUDY=controls ACT3_TRIALS=64 ./gradlew testDebugUnitTest --rerun
ACT3_STUDY=journeys ACT3_TRIALS=32 ./gradlew testDebugUnitTest --rerun
ACT3_STUDY=matrix ACT3_TRIALS=1 ./gradlew testDebugUnitTest --rerun
python3 -I tools/act3_report.py
```

Open `app/build/act3/report.html`. The report includes the data needed for offline use. The optional first Python argument changes the output path. Keep one matrix trial for the default report or adjust the sampling note in the template for multiple trials.

## Experiments

- **Focus** plays chapter 21 on the 4×4 board. The Mirror setup equips Prism Staff and Clear Mirror in enhanced positions with Lark Mentor and packs Dewdrop, Ember Vial and Lantern Oil. Item use is off unless specified. Hush removal leaves the boost and charge in place. The five- and six-turn variants delay both effects. Only test states change.
- **Controls** use the same ten map checkpoints for all variants. These come from trial zero of a packed full route. A failed departure can earn XP before a later checkpoint. The no-enhancement control clears mastery marks for that departure but preserves XP. The original seed has an empty belt despite owning supplies.
- **Journeys** keep the inventory, XP, discoveries, luck, guardian upgrades and previous results. Attempts stop after twelve failed departures at a chapter. Repeated losses can leave a weak profile with fewer later observations. The report counts only the initial departure in each chapter reached. Raw rows include all restarts.
- **Matrix** locks every available unordered charm set of size zero to two, every companion or none, and all 15 supply subsets of size zero to three. Both charm slots are enhanced. Belt order follows the catalog and can break theft ties. The sweep uses a full route and the same starting snapshot and seed within each chapter. The game decides whether an item can be used. Increasing the trial count samples additional seeds. Individual rows are screening observations.

## Reading the results

The player samples two words with replacement and may consider an additional lure word. It evaluates real damage previews, tile costs and opportunities to clear threats. The reference preference grows from 1.115 in chapter 21 to 1.25 in chapter 30. Casual uses 0.95 and Skilled uses 1.30. These values weight search by word length. Untagged words receive 15% weight. The bot can miss opportunities and knows unusual words. It is a model of play, not a prediction for a particular person.

The same starting seed allows comparison, though different decisions change later random draws. Trials in the focus and controls experiments share their first 64 seeds. Never add them together. A departure can include two retries. A retry restores the opening board but keeps current supplies. Mastery also requires the elite when available and no voluntary redraw.

Each mode writes a CSV with one row per departure. Companion, charm and belt names are identifiers. Stock counts follow Dewdrop, Ember Vial, Lantern Oil and Blank Page. Peak loss is the largest percentage drop below full HP observed in a fight. Fight logs exclude the large matrix and count repeated encounters. A connection is an enemy response dealing positive direct HP damage after Ward. Light responses deal 1–9 HP across the whole move. Individual hit counts use post-Guard values before Ward and protection. Ongoing damage and tile costs are separate. Hazard columns count tiles visible at the start of player turns, so a persistent tile can appear repeatedly. The hushAttack field is specific to the chapter 21 attack patterns. Strike totals include echoes and overkill.

The study checks indexed word candidates against the game dictionary for ordinary, rooted, Qu and Aurora boards. Report generation checks coverage of all 83 encounters and every equipment cross-product. For a quick smoke test use one trial in each mode.

## Adaptive damage comparison

Run `ACT3_STUDY=scaling ACT3_TRIALS=64 ./gradlew --offline testDebugUnitTest --rerun` to write
`app/build/act3/scaling.csv` and `scaling-fights.csv`. This standalone experiment leaves the other
report files intact. For each seed it plays all ten chapters from Act III Ready with the live rules
and with the applied damage bonus held at zero (case suffix `Fixed`). Both keep real inventory and XP,
so the paths can diverge. In the fight log, `bonusPct` is the ordinary direct-hit bonus at the
start of that attempt. Powered hits use their separate formula.

The table shows the first 64 seeds per chapter in the initial implementation. The first three rows
use the two enhanced Mirror setup charms and Lark without items. Expert samples two candidates with
a 1.90 length preference. Packed uses the standard enhanced damage build and potions. Each setup has
640 first departures per condition. Every chapter gets up to two in-expedition retries. Restarts are
excluded from the clear percentages and included in the mean bonus.

| Setup | Fixed clear | Adaptive clear | Fixed no retry | Adaptive no retry | Average bonus |
|---|---:|---:|---:|---:|---:|
| Mirror, reference | 81.4% | 80.3% | 43.0% | 40.8% | 1.30% |
| Mirror, skilled | 92.7% | 89.5% | 58.0% | 50.8% | 4.65% |
| Mirror, expert | 100% | 97.5% | 96.6% | 64.5% | 44.65% |
| Packed, reference | 90.3% | 89.7% | 58.4% | 55.6% | 1.66% |

Only seven of 5,728 expert encounters reached the Act III ceiling. No other profile reached it.
On chapter 21's first departure, 4 of 64 reference runs and 60 of 64 expert runs with Mirror
encountered any bonus. The first seven completed battles provide calibration. The elite and guardian
can be the only affected fights on a fresh nine-fight route. Percentage differences are descriptive,
especially for small differences between runs. These are simulated strategies, not observed win rates.
