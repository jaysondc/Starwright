# Phase 2 decisions and questions

These are the working defaults for B1–B4. Each question can be reopened independently.

## Questions to revisit

1. **Should the four new charms replace older ones?** Keep them alongside the current roster. Old rewards, achievement unlocks, upgrade paths and saved slots stay intact. The new conditions reward choosing tiles, while Boots and Needle check word length, Lens and Quill check word type, and the Bells check spelling.
2. **Should every elite drop gear?** Each of the 17 elites earns a named Bestiary seal on the first win. Four also grant charms, listed below. Past victories count automatically. Seals use the victory record, so they survive a failed route and take no equipment slot.
3. **Should “two times” mean double damage?** Linen Thread adds one damage, then two per consecutive plain cast. Doubling a whole late-game word would compete with Feather on every turn. Spending even a suppressed celestial resets the streak. Items, Shuffle and New letters leave it alone. Each battle starts fresh.
4. **Should spending more stars scale Orbit Clasp?** Two or more shining tiles give +3 once. Fusions choreograph the attack. Meteor echoes already scale the total including this flat bonus. Frozen or shadowed stars supply no charge.
5. **Should Telescope also lower Sky Chart?** Starting at five letters, use the next length for ordinary forging and elemental redirects. The Chart still needs six actual letters. Five gives Star, six Halo, seven Moon and Star, eight or more Meteor and Star, before other gear. Damage, items, elite drops and overkill thresholds stay unchanged.
6. **Should Briar Coin pay for drained letters or ward loss?** Pay +2 once only for spent thorns or lures whose combined cost exceeds existing and newly gained ward, with Wren above 1 HP and vulnerable before healing. Gloves, purification and invincibility prevent payment. Barbs and unspent lure bursts do not qualify. This keeps the reward tied to risking health.
7. **Should enhancements change play style?** Keep most as small improvements to existing triggers. Defensive and utility exceptions are listed below. The cord order decides which effects improve. Wick and Pip still have their own optional slot after the Lighthouse.
8. **Should Glow stack, include diagonals or count as celestial?** One point maximum from orthogonal neighbors. Glow is independent of stars. It moves with its source tile and works through Shadow. A drained recipient stays at zero. Score before spending or gravity, even when using the source. Shuffle shows real contacts. Redraw replaces ordinary Glow tiles.
9. **Where should Glow and resistant hazards enter the campaign?** Keep them in Debug for playtesting until chapter placement. A gold disk marks Glow, gold dots show beneficiaries and a pink slash marks a sealed hazard. D1 can replace these markers.
10. **Should sealed hazards resist New letters?** Oil and Wick skip them and spend nothing when no eligible target exists. Normal use, replacement, natural thaw, expiry, New letters and battle cleanup still work. Sealed roots expire. Shadow can be spent. Blight spreads ordinary copies.
11. **How long should results remain visible?** Wait for player input, including acknowledgement of level rewards. Pan for 3.1 seconds within a 3.4-second skippable walk. Keep words, XP and loot visible. Hold a row on the victory screen for the breakdown. Wrap after nine plates. Older saves with no faces show text.
12. **Should repeated attacks have separate names?** Identical moves by one enemy share a name. Mechanical variants have distinct names across phases. Keep mechanical text with the name in the intent and Bestiary. The audit covers 371 distinct attacks across 93 enemies.
13. **Should battle effects play sequentially?** Stagger them in separate columns so simultaneous effects stay visible together. Reserve 1.25 seconds after enemy impact, with up to 160 ms of stagger. Story dialogue follows the speaker below the stage, including bosses. Narration has no pointer.

## Charm awards and enhancements

| First elite win | Charm | Enhanced slot |
|---|---|---|
| Old Snapjaw, chapter 2 | Linen Thread | +2 then +3 |
| The Fair's Pickpocket, chapter 3 | Orbit Clasp | +4 once |
| Millrace Golem, chapter 4 | Telescope | +1 damage when forging |
| The Barrow Brock, chapter 6 | Briar Coin | +3 once |

| Other charm or family | Enhanced effect |
|---|---|
| Feather and Wing, Lens and Loupe, both Quills, both Bells, Boots, Lodestone, Echo Shell, Glass Needle | +1 flat damage once on a qualifying cast, including an active S bonus |
| Sky Chart | +1 damage at six actual letters |
| Hearth Ring, Frost Pin, Dew Locket | +2 damage when forging the corresponding element |
| Dew Cup, Painter's Prism | Heal 4 and 2 more respectively |
| Iron and Silver Thimble | Reduce each hit by one more, minimum one |
| Moon Shell | Open with 15% max HP as ward |
| Gloves, Hourglass, Lucky Pebble | Open with 3 extra ward apiece |
| Tinder Box | Burn for 40% on ignition |
| Navigator's Compass | Skip three moves per Moon when skips apply |
| Last Light | Survive at 5 HP, capped at maximum |

## Balance check

Run `STARWRIGHT_CHARMS=1 ./gradlew testDebugUnitTest --tests '*BalanceReport.charmComparison' --rerun` to regenerate `app/build/charms.txt`.
For each skill and board, the bot chooses on 96 seeded boards with one Star, one Meteor and two thorned tiles. Compare the same selections across gear, alternating fresh and continuing plain streaks. The three damage columns show mean gains over the unmodified attack. The last column counts average tiles forged per word.

| Board | Search weight | Base damage | Thread | Clasp | Coin | HP at risk | Forged base / Telescope / Chart |
|---|---:|---:|---:|---:|---:|---:|---|
| 4×4 | 0.65 | 20.06 | +0.39 | +1.14 | +1.00 | 0.88 | 0.43 / 0.84 / 0.82 |
| 4×4 | 0.95 | 28.16 | +0.25 | +0.91 | +1.07 | 1.04 | 0.79 / 1.25 / 1.39 |
| 4×4 | 1.25 | 37.01 | +0.12 | +1.78 | +1.53 | 1.31 | 1.14 / 1.50 / 1.96 |
| 5×4 | 0.65 | 21.85 | +0.44 | +0.75 | +0.49 | 0.42 | 0.57 / 0.98 / 1.05 |
| 5×4 | 0.95 | 32.93 | +0.22 | +1.45 | +0.83 | 0.71 | 1.03 / 1.40 / 1.81 |
| 5×4 | 1.25 | 40.46 | +0.26 | +1.12 | +1.22 | 1.04 | 1.39 / 1.67 / 2.28 |

Gloves eliminate all thorn cost on these boards. Coin trades a small attack gain for accepting that cost. Thread has fewer triggers here because the bot preferentially uses stars. Telescope changes the quality of forged stars and generally adds fewer than Chart. These are single-cast comparisons with deliberately seeded modifiers. They do not predict campaign win rates or model deliberate hazard farming.

The separate campaign report ran 16 seeds per enemy on both boards. Average HP lost for regulars, elites, bosses and finales was 29%, 50%, 70% and 81% on 4×4 against targets of 30%, 50%, 70% and 85%. The 5×4 means were 20%, 37%, 52% and 66%. The campaign bot uses its existing synthetic damage allowance. No enemy stats or move patterns changed.
