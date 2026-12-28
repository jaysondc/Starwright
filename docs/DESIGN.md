# Starwright — design notes (v0.16)

Working title. An original word-battle RPG for Android phones and foldables.
All names, characters, art, enemies, items, charms, celestial tiles, achievements, dialogue, levels and numbers here are
designed for this game. Nothing is taken from any other game's files, data or content. The turn flow and feature
types (items, equipment, achievements, a codex) follow the conventions of the word-battle genre.

The [guardian equipment baseline](GEAR_REWORK.md) applies to new departures. Older
equipment examples below describe suspended legacy expeditions and historical design.

## Premise

The Hollow, a creeping dark, has been eating the names of the stars. You play **Wren**, an apprentice
star-cartographer. Every word Wren spells strikes the Hollow-touched creatures guarding each dark patch of sky.

## Battle

- **Board:** 16 letter tiles in a 4 × 4 grid, used in any order (no adjacency rule). `Qu` is one tile, spelling two
  letters (it's the only combined tile). Every enemy is balanced for this board. **5 × 4** (20 tiles) is an option
  for new battles: the same enemies with four more letters, so it plays about a fifth easier. A board carried into
  a battle of the other size brings its celestial tiles and fresh letters. Every board (new, refilled or redrawn) must
  spell at least 8 words, one of 5+ letters, from its selectable tiles; otherwise the new letters are drawn again
  (up to 6 draws).
- **Letters:** drawn by weight (roughly English frequency). A 4 × 4 board holds 5–6 vowels and at most two of any
  one letter; 5 × 4 holds 6–9 vowels, up to three of a vowel. Either size has at most two rare letters (Qu, Z, X,
  J), never two of the same.
- **Words:** 3+ letters from the ENABLE list (public domain). Word types (noun, verb, adjective) come from WordNet 3.1.
- **Turn:** Cast → the word's letters lift off the board and become Wren's attack → contact effects resolve, survivors fall in column order, and new tiles fill from above → the enemy takes
  its move.
- **Enemy intent:** a one-line pill under the enemy's health bar: a 26 dp move badge (a unique icon per move kind,
  filled in its family colour), the attack name, and a number chip (rose when it hits Wren; the
  damage as it would land now, Wind Up, Moon and Guard included, Ward aside; Frozen replaces the move). Selecting a valid word
  previews its defense and phase change. The Compass adds a small badge for the move after next. Enemies repeat
  their moves in order. A hazard move names how many tiles it will hit, not which ones (see Hazards).
- **Statuses** are round badges in six families, one hue each: hurts over time (rose: Scorched, Barbs, Blighted,
  burning), holds back (lilac: Muted, Dazed, Hushed, Pilfered, Babble), cold (ice: Chilled, Frozen, Rimed), guard
  (sky: Ward, Brace, Thick Hide, Deaf, the tide), power up (ember: Wind Up, Echo, Ember Vial, escape) and mends
  (mint). A count sits in a bubble at the bottom right. Charms are brass medallions (teal rim when upgraded; a familiar
  shows its charge as a teal arc), set apart from statuses by a divider. Wren's row sits under her bar and the
  enemy's under its intent; each fits what it can and folds the rest into "+N". New badges pop in. Hold or tap a
  badge for its card.
- **Spelling:** tap tiles, or drag across them (back over the last one takes it off). A dotted gold line follows the
  word. Tap a selected tile or word letter to return it and everything after it.
- **Hold for info:** hold (¼ second) or hover over any tile, item, button, badge, enemy or health bar. Every hint has
  the same four parts: a header (the badge, the name in Fredoka, at most one tag such as "Elite", "3 turns" or
  "Lv 2"); the rule, one idea per line; an optional THEN line in mist for what happens next; and up to two linked
  terms, each a chip with its one-line definition. On a pinned card, tapping a chip swaps the card in place, so cards
  never stack. Numbers you gain or deal are gold, numbers you take are rose, and keywords carry their family colour
  and badge. Bold is only for keywords and numbers. Hints never restate the type, HP already on screen, or the name.
  **?** shows how to play.
- Board controls, preparation slots and choices, victory words and item or charm rewards share the same
  inspection card. Hold for 250 ms. The card stays at least 48 dp above or below the pointer and inside
  safe edges. If the full text needs more room, lift to keep the card open, scroll and tap to close.
  Slide between targets to compare hints without lifting. A hold consumes the gesture without selecting, equipping or casting. Tile hints show the numeric value
  and any celestial bonus directly.
- **Prompt:** the empty word bar says "Tap or drag across letters to spell."
- **Pause and resume:** in the background the battle waits, and it is saved after every step. Reopening the app, even
  after it was closed, continues exactly there: board, hazards, the half-spelled word, items, the line of dialogue, or
  the result card.
- **Leaving a battle** opens a choice between pausing and running away. The enemy waits for the decision.
  Resume from the title or map to return directly to the suspended encounter. Running away ends the
  expedition and leaves consumed items spent. A replacement run needs confirmation. Canceling either
  the warning or preparation preserves the original expedition until Wren actually sets out.

| Button | Cost | Effect |
|---|---|---|
| Shuffle | Free | A **preview** only: shows the tiles in a new order to help spot words, and the board itself never moves. Press again for another order; letters can be picked there. Cast reads "Back to board" until the preview ends, with a small map of the real board lighting the word's squares. Picking tiles for an item, or an item that changes tiles, ends it too. Bottom row, beside New letters |
| Clear ✕ | Free | Puts the word's letters back |
| New letters | Your turn | Clears all standard hazards, including roots. Keeps celestial tiles in place and replaces every other letter. |

### Bonus words

Each chapter has a word theme drawn from WordNet 3.1's categories: chapter 1's is **Sky and shore** (natural
objects: star, moon, shore, stone, sea, island…). Its words deal **+25%** to that chapter's enemies; an enemy can
also have a personal weakness worth **+50%** (the larger applies). The bonus adds to other percentage boosts. A word
counts when one of the two most common senses of its base form is in the category, so plurals and verb forms count
too. The map shows the theme with examples; a pink tab on the word bar lights up when the word being spelled counts;
the enemy's hint and the damage breakdown list it. `assets/themes.txt` is generated by `tools/wordnet_themes.py`
from the WordNet 3.1 database (27 categories; every theme is spellable on 98–100% of boards).

### Modern words

`assets/modern.txt` adds slang, memes, tech, food and other recent words to the main list, with word types and themes.
Source: `tools/modern_words.txt`, built by `tools/modern_words.py` (`--review` prints the list to read through). House rules: no
slurs, sexual terms, brands or names. Settings has a "Modern words" switch, on by default. Casting one shows a "Modern" tag on the
word bar. In the balance report they move the win rate by about half a point (`STARWRIGHT_MODERN=0` plays without them).

### Letter power and damage

| Power | Letters |
|---|---|
| 1 | A E I O U N R S T L |
| 2 | D G H C M P B |
| 3 | F W Y V K |
| 4 | X J |
| 5 | Qu Z |

`damage = ceil(power sum × length multiplier × (1 + % boosts)) + flat bonuses − enemy brace` (never below 1).
Percentage boosts include Ember Vial, charms, Focus and bonus words.

| Length | 3 | 4 | 5 | 6 | 7 | 8 | 9+ |
|---|---|---|---|---|---|---|---|
| Multiplier | 1.0 | 1.25 | 1.5 | 1.85 | 2.25 | 2.7 | 2.7 + 0.5 per extra letter |

### Celestial tiles

A word with an effective length of 6 or more forges one celestial tile on a random replacement
letter. Valuable letters contribute fractions of an extra letter, and the total rounds up. Equipped
charms never change which tile is forged. Celestial tiles survive New letters and carry into the next battle.
Direct enemy hazards can only target plain tiles.

Each ordinary tile counts once. B, C, F, H, M and P add ¼ each, V, W and Y add ½,
J and K add ¾, and X and Z add 1. Qu counts as 2¾ in total. Aurora uses its chosen letter.
The rounded total caps at 12. Drifting counts as 1. Hollowed, Smouldering and shadow-drained tiles count as zero.
For example, CHARTS totals 6½ and rounds up to 7 for Nebula. Hold Cast to see the calculation.
The debug workshop awards the same length and Aurora rewards for valid words on Tick.
Overkill and elite rewards require a battle.

| Tile | Effective length | Damage bonus | Effect |
|---|---:|---:|---|
| Star | 6 | +15% | Poison deals 2% of enemy max HP (nearest integer, 2–5) before each of the next two enemy moves |
| Nebula | 7 | +20% | Heals 12% of Wren's max HP |
| Moon | 8 | +30% | Halves enemy damage for two turns |
| Comet | 9 | +25% | Freezes the enemy for one turn, cancelling its shown move and wind-up |
| Flare | 10 | +35% | Burn starts at the greater of 7% of enemy max HP and 15% of word damage (round down, 4–16), then halves over three ticks |
| Halo | 11 | +50% | Clears hazards and ailments and prevents damage through the enemy turn |
| Meteor | 12+ | +100% | Fully heals Wren and gives a Dewdrop, Ember Vial and Lantern Oil |

A Moon and Comet together play Frozen Wave. The frozen turn counts as the first of the two protected turns. Multiple Comets in one word freeze only once.

**Aurora** is a zero-power wildcard. It automatically fills in the highest-damage valid word
in the selected tile order, including Qu. Ties favor more forge weight, then alphabetical order.
It shows ? until a word matches. If Shadow or
Freeze suppresses it, it reads as its underlying letter until it shines again. Spell a valid word
using three different shining celestial kinds to forge one Aurora in addition to any length reward.
Aurora itself does not count toward the three. **Blank Page** also turns a plain tile you select
into an Aurora. It can drop from the Night Mother in chapter 20, and Wren can carry two.

### Overkill

A word that deals at least 8 HP beyond the enemy's remaining HP awards a second celestial tile.
The seven reward thresholds are 8, 13, 21, 33, 45, 61 and 81 excess HP in the order above.
The result and Cast inspection show the current grade and the next threshold.

### Glow and sealed hazards

In Debug, Glow grants +1 to orthogonal neighbors once, using real pre-cast positions even in Shuffle.
It follows gravity, counts separately from celestial effects and never restores drained power. Sealed hazards
ignore Oil and Wick. Natural expiry, thaw, spending and New letters still work. See [Phase 2](PHASE_2.md).

### Celestial immunity and plate display

Celestial tiles, including Aurora, block direct hazard placement, including Freeze and Blight infection.
If fewer eligible targets remain, affect fewer tiles. Enemies can still **snuff** or **steal** celestials.
Neighbor effects still apply. Shadow suppresses power, length and celestial effects until the drain ends.
Keep any existing hazard and timer during drain. Rime shatters unused neighbors, including celestials.
Smouldering can burn through a celestial in its column.

Frozen lasts six turns by default. Rooted typically lasts two. Spending an adjacent tile thaws Frozen early.

**Smouldering** (Debug and future Act III encounters). A zero-power coal moves one square down on
each enemy turn, hollowing the letter it reaches and replacing any celestial or hazard there.
It leaves a three-turn Hollowed tile behind. Spending the coal stops the fire. On reaching the
bottom it leaves that letter hollowed and triggers Scorch. A coal placed on the bottom triggers
on the next enemy turn. Each arrival applies 8 Scorch before defenses. The warning accounts for column gravity.

Use black letters throughout. Plain plates retain their ivory finish. Each celestial gets a distinct
shimmering face. Use a letter circle at 84% opacity and 58% of tile width.
Expose both settings under Accessibility. Only lock effects cross the
letter (Root vines and Frozen cracks). Show only the timer at top left for a direct hazard.
Hollowed leaves the face empty. Shadow drain adds no timer of its own and leaves a crescent
opposite the source. Pulse the facing edge in time with Shadow and draw Rime’s spikes from the circle
toward all four edges, even at board boundaries. Small snowflakes form and fade on neighbors
that would shatter. Smoke rises across the next tile below a coal. Both warnings use a slow,
continuous tremor. Lure’s flame grows in equal steps behind the letter as its price doubles.
Corner pips show usable power. Place them opposite the flame on Luring.
Hide them on locked or drained letters and zero-power Aurora. Keep damage percentages in inspection only.

Open **Settings** on the title screen to adjust opacity (50–100%), diameter (50–72%) and motion.
Full animates the whole plate. Calm keeps hazard warnings. Still pauses ambient tile motion.
Selection, casts and refills remain visible in every mode.

### Adaptive damage

Expeditions track battle outcomes across chapters, independently for each campaign save. Chapter 1 is exempt.
Chapter 2 can build history. Damage changes begin in chapter 3. Existing campaigns and Act-ready seeds
start at zero with no invented outcomes. Attack hints show one number, the hit as it would land before Ward, with the bonus already in it;
they never mention scaling. Only the battle debug panel shows the rate. The chip uses the same hit calculation as combat.
Settings → Adaptive difficulty turns it off: hits go back to their base numbers at once, and new results stop counting until it is on again.

- Each win records remaining HP as a whole percentage, rounded down. If Wren used Dewdrops, use the
  lower of the finishing HP and the lowest HP immediately before drinking one. A defeat records zero,
  including escape. Abandoning a live fight records nothing.
- Fill six results. Starting with result seven, replace the oldest, discard one highest score from the
  calculation and average the other five. Keep all six for the next update.
- Above 75%, add the whole part of the average minus 70 in percentage points. At or below 50%, subtract
  twice the shortfall from 50. Otherwise leave the bonus unchanged. The floor is zero. Act I caps the
  bonus at 100%, Act II at 150% and Act III at 175%. The next attempt, including a retry, gets the updated bonus.
- Ordinary direct hits gain the bonus after Guard and before Ward. Wind Up and Enrage instead add one third
  of the rate on the original hit before defense, once even when combined. A weakened hit gains nothing.
  Round down added HP. Each hit has a 50% max-HP ceiling. Echo, tile costs, ongoing damage,
  enemy healing, move timing, hazard counts and durations keep their own rules.

See [campaign balance](CAMPAIGN_BALANCE.md) for the full route and [the Act III study](ACT3_STUDY.md) for the paired playthrough test.

### Hazards

Enemy intent shows the move and tile count. Targets are chosen after Wren casts, from clean
non-celestial tiles. Adjacent means up, down, left, or right. The standard timer is three
player turns, with move-specific timers for Root and a six-turn timer for Freeze.

| Hazard | Effect |
|---|---|
| Hollowed | Zero power, celestial effect, and forging length. Still spells normally. |
| Rooted | Cannot be selected until cleared or expired. |
| Drifting | Zero power and celestial effect. Changes to a less common letter each turn without changing vowel/consonant class. Counts as one tile for forging. |
| Thorned | Costs 4% of Wren’s max HP when spent. |
| Shadowed | Its own tile and adjacent tiles contribute no power, attack length, forging length, or celestial effects. They still spell normally. The drain follows the source, and ends when the source moves away, expires, or is cleared. |
| Blighted | Retains power but costs 4% max HP when spent. Every surviving source can infect one clean plain neighbor after a cast. New copies spread starting next turn and inherit the source timer. |
| Luring | Costs 4%, 8%, or 16% max HP when spent. An unused Lure bursts at its final cost, unless the cast wins or replaces it. |
| Rimed | Spending it replaces every adjacent tile outside the word, including hazards and unspent celestial tiles. Neighbors in the word resolve normally. |
| Smouldering | Zero power and forging length. Spend the coal or cleanse it before it reaches the bottom. |
| Frozen | Cannot be selected. Lasts up to six turns, or thaws when an adjacent letter is spent or Lantern Oil clears it. Targets plain tiles only. |
| Hexed | Full power. Using one hexes Wren: 12% of max HP comes due three turns later unless she is purified first. |
| Wilted | Zero power. After one turn's grace, each unspent tile can wilt a plain neighbor every turn. |
| Wildfire | Burns down its column. Lantern Oil can't clear it. A celestial tile below holds it for a turn and goes out. Spend the burning letter to stop it. If it lands, it hollows the bottom row's plain letters and Scorches Wren for 8. |

Tile damage rounds up, goes through ward, and cannot take Wren below 1 HP. Lantern Oil
and Wick clear unsealed hazards, including Frozen. Halo can clear sealed hazards.
New letters clears all hazards at the cost of a turn. Rime can replace a sealed neighbor.
Stone Script prevents direct Hollow. Anchor Script also prevents Root. Clear Mirror
shortens timed hazards other than Lure, whose countdown tracks its price.

### Late encounter rules

- Chapter 22 introduces Jumble. Page Golem alternates Babble with a one-time reroll
  of three random plain letters. Celestial tiles and hazards are safe.
- Chapter 25's Fractured Saint clears all lingering damage when a cast triggers its second
  phase, including effects from that cast. Control effects still resolve.
- Chapter 28's Index Golem blocks direct damage from words under five letters on turns 1–3.
  Short words still cycle tiles and trigger celestial effects. Qu counts as two letters.

**Lasting damage queues.** Each Star in a cast queues its own dose. Star poison and bleed add turns when repeated (up to six) instead of refreshing.
Wren has two ailments of her own. **Venom** deals the same damage every turn and queues the same way.
A **Wound** grows by 2 each turn until she spends a shining tile. Ward soaks both, Lantern Oil cures both,
and neither can knock her out.

**Mirror** raises panes around a foe. Each word that deals damage breaks one pane and returns its listed
damage. The finishing word is free.

**Stasis** puts equipped charms and the companion to sleep for a few turns. They stay equipped, and their
badges show an hourglass.

**Lost turns.** Stun costs one turn. Petrify costs two, but stone halves the hits she takes. Both leave Wren
**Steady** for two turns, when neither can land. A ward that absorbs the whole hit, Clarity Salt or a Halo
also prevents them.

**Shifting weakness.** A phase change can swap the foe's weakness. A badge shows the health where the next
shift comes, the callout names the new category, and the tab on the word bar follows it.

| Mechanic | Where |
|---|---|
| Venom | 12 Cave Slug, 20 Spire Widow |
| Wound | 15 Needle Finch and Rose Knight, 25 Ash Hound |
| Hex | 17 Ink Rook and Black Magistrate, 26 Toll Keeper |
| Wilt | 23 Ember Sapling, 28 Ink Serpent |
| Wildfire | 23 Furnace Boar and The Ash Orchardist, 25 The Burning Page |
| Mirror | 19 Mirror Carp, 27 The Silver Double |
| Stasis | 28 The Blank Librarian, 30 Hollow Sentinel |
| Stun | 22 Dial Knight, 28 Bookbinder |
| Petrify | 26 Milestone Golem |
| Shifting weakness | 20 The Night Mother (at 50%), 30 The Hollow (at 66% and 33%) |

The battle debug panel shows the active adaptive damage percentage for this encounter,
including zero. Powered hits use a third of that rate.

### Items

All seven campaign supplies travel automatically, including on resumed guardian expeditions.
The tent shows stock and discovery state. Hold a supply for details. The battle bar shows
the three potions and any stocked specials. Multiple potions can be used per turn.
A second Ember Vial cannot stack with an active one. The four specials share one use per turn.

| Item | Effect | Carry |
|---|---|---|
| Dewdrop | Restores 8 HP before healing bonuses | 10 |
| Ember Vial | Next word +25% damage | 10 |
| Lantern Oil | Clears Wren's ailments and all unsealed tile hazards | 10 |
| Starseed | Forges a Star on an unlit tile. First drops in chapter 4 | 10 |
| Clarity Salt | Clears ailments and prevents new ones this turn, even during Mute. Chapter 5 | 10 |
| Quiet Bell | Skips the next move or halves a Steadfast foe’s first hit. Chapter 13 | 10 |
| Blank Page | Forges an Aurora on an unlit tile. Chapter 20 | 2 |

In Dawn, regulars can drop Starseed, veterans and mid-bosses Salt, elites Bell, and guardians Bell or Page.
Drops enter inventory on victory, so skipping
the walk never loses loot. On the trail the items fall from the foe and move to Wren as she walks.

### Charms (up to three positions, managed during preparation)

| Charm | Effect | Earned by |
|---|---|---|
| Linen Thread | Consecutive words spending no celestial tiles gain +1 then +2 damage | Old Snapjaw |
| Orbit Clasp | Spend at least two shining tiles for +3 damage once | The Fair’s Pickpocket |
| Telescope | +1 damage on a word that forges a celestial tile | Millrace Golem |
| Briar Coin | +2 once for spending thorns or lures that cost HP | The Barrow Brock |
| Starling Feather | First word each battle +100% | First win vs Gloomwisp |
| Namer's Lens | Nouns +2 damage and each undrained S +1 | First win vs Murk Moth |
| Dew Cup | Dewdrops heal 8 more | First win vs Brine Lurker |
| Iron Thimble | Each enemy hit −1 (min 1), 50% chance to resist Daze | First win vs Rust Owl |
| Wayfarer's Quill | Verbs +30% damage | First win vs Cinder Jackal |
| Sky Chart | +2 damage when spending two or more shining celestial tiles | First encounter with the Lampless King |
| Painter's Prism | Adjectives heal 3 HP | Achievement: Wordsmith |
| Long-Road Boots | 7+ letter words +30% | Achievement: Long Haul |
| Lodestone | Words using a power-4/5 letter +3 damage | Achievement: Rare Air |
| Lucky Pebble | One time in three, enemies drop an extra item | Achievement: Collector |
| Twin Bell | Words with a double letter +25% | First encounter with the Marsh Mother |
| Gardener's Gloves | Thorned tiles don't hurt | First encounter with the Candlemonger |
| Moon Shell | Start each battle with ward = 10% of max HP | First encounter with the Millstone Giant |
| Tinder Box | About one word in four sets the enemy burning for 30% of the word's damage (fair dice) | First encounter with the Cinder Matriarch |
| Hourglass | Timed hazards on Wren's board last one turn less (never under one). Luring tiles keep their countdown and cost half | First encounter with the Barrowwight |
| Wick (familiar) | Every 4 of Wren's turns, cleanses 2 hazard tiles (rooted first) | Catch Wick at the Lighthouse |
| Echo Shell | A word starting with the last letter of your previous word +30% | First encounter with Moonhorn |
| Glass Needle | Words of exactly 4 letters +5 | First encounter with the Gorge Choir |
| Starling Wing (upgrade) | Replaces the Starling Feather: first word +100%, second +50% | First encounter with the Dusk Warden |
| Hearth Ring | +2 damage once per word when spending a shining Flare | First encounter with the Antlered Hush |
| Silver Thimble (upgrade) | Replaces the Iron Thimble: each enemy hit −2 (min 1), always resists Daze | First encounter with the Mycelial Crown |
| Frost Pin | +2 damage once per word when spending a shining Comet | First encounter with the Rime Widow |
| Dew Locket | +2 damage once per word when spending a shining Nebula | First encounter with the Bell Below |
| Pilgrim's Quill (upgrade) | Replaces the Wayfarer's Quill: verbs +50% | First encounter with the Briar Duke |
| Navigator's Compass | Moon protection lasts three turns and intent shows the move after next | First encounter with the Moth Abbess |
| Pip (familiar) | Every 4 of Wren's turns, hushes the enemy (a Steadfast one's next hit deals half) | Win the Rookery |
| Namer's Loupe (upgrade) | Replaces the Namer's Lens: nouns +6 and each undrained S +1 | First encounter with the Foreman of Rust |
| Wedding Bells (upgrade) | Replaces the Twin Bell: words with a double letter +50% | First encounter with the Lake That Drinks Stars |
| Last Light | Once per battle, a hit that would knock Wren out leaves her at 1 HP | First encounter with the Night Mother |

Briar Fang bleed deals 1 damage per 60 enemy max HP (round down, 2–4) for two turns.
Heavy bleed uses 1 per 40 HP (4–7). Bleed, poison and Flare tick together before the enemy moves.
Reapplying poison or bleed refreshes its duration. Flare keeps the stronger burn and longer duration.

A **burning** enemy (Tinder Box) takes its burn before its next move, then the burn halves; burning out wins the
battle. It shows as a "Burning" chip in the top bar.

### Fair dice

Item drops and the Lucky Pebble use fair dice (`logic/Luck.kt`): each outcome's weight is scaled by how
overdue it is (0.4×–2.5×), so long droughts and repeat streaks are rare while long-run rates stay close to
the drop weights. The history is saved between sessions.

### Achievements

Most achievements are ladders with four tiers (Bronze, Silver, Gold, Platinum) on one measure; a few are
one-goal milestones. Some tiers award a charm. Saves from before tiers load as the matching tier.

### Levels

Wins give XP: 10 + 3 per chapter after the first, × 1 for regulars, 2 elites, 4 bosses, 6 finales; replays give half.
Level L needs 42 × (L − 1)^1.6 XP in total (40 levels, 14,760 XP). Level-ups repeat every three levels: **Vigor**
+5 max HP (4, 7, 10, …), **Focus** +4% word damage (2, 5, 8, …), and on multiples of 3 either **Guard** +1 (every
enemy hit deals 1 less, never below 1; at 6, 12, …) or **Moonlight** +2 ward at the start of every battle (3, 9, …).
Ranks run Pocket Comet I → Sky-reader IV, Master Cartographer I–III, and Starwright at 40. The map shows level,
rank and XP (hold for what the next level gives); the result card shows XP gained and any level-ups. Saves from
before levels are given XP for the wins they already have.

### Between battles

Wren starts each battle at full health. The board carries over with hazards cleared. Victory shows the top
three distinct words as played tiles with final totals (hold for modifiers), counts up XP, and shows stat gains on
the level chip (hold it for the level's rewards). The victory recap stays open until the player taps Walk on,
Choose your path, or Back to the chart. No dialog sits between ordinary fights: the only one is the guardian fork. Walk on
pans along the chapter strip for 3.1 seconds with the recap still visible. Bosses and elites have a special entrance and dialogue screen. A boss treasure
is awarded after locking the battle loadout, so it becomes usable at the next preparation screen.
Winning a chapter's last fight relights the region on the stage and names its constellation; the final recap returns
to the Star Chart. The next chapter starts only after a new departure.

See the [Act I coverage checklist](ACT_I.md) for staging, first-win rewards and locked-loadout results.

### Learning the game

**The practice fight** (`logic/Tutorial.kt`, `ui/battle/Lesson.kt`) plays once, between the opening and Gloomwisp, against a Restless
Sheep. Six lessons: spell, hold for info and Shuffle; health and damage; the three potions; New letters; forging and spending a
celestial tile; forging and using an Aurora. Controls appear with their lesson. Any word that meets the goal counts; after 12
seconds a suggested word is named and its letters light up. Wren can't lose, and nothing in it counts toward XP, items, stats or
mastery. It can be skipped, and replayed from Settings. Saves that had already relit chapter 1 never get it.

**One-time tips** (`ui/battle/Tips.kt`): the first time a hazard, ailment, celestial tile, chapter theme, companion or fork turns up,
its card opens by itself, at most one a turn. A finished practice marks what it taught as known. Players from before the practice
only get tips for threats from chapters they haven't relit. Markers live in `ExpeditionHistory.heard`.

**The tent** stays closed until chapter 1 is relit: Wren sets out with what she owns. Its first opening has a four-part guide.

**Holding anything** shows its info card, in battle, at the tent and throughout the Codex (`ui/codex/Holds.kt`). Foes not met and charms
not found stay unnamed.

## Chapter 1: The Dimming Shore

| # | Enemy | HP | Pattern (repeats) |
|---|---|---|---|
| 1 | Gloomwisp | 20 | Strike 4–5 · Strike 4–6 |
| 2 | Murk Moth | 25 | Strike 6–10 · Hollow 2 (+4) · Strike 8–10 |
| 3 | Brine Lurker | 30 | Strike 6–10 · Drift 2 (+3) · Strike 6–10 |
| 4 | Rust Owl | 33 | Root 2 for 2 turns (+5) · Strike 8–11 · Brace 4 |
| 5 | Cinder Jackal | 36 | Flurry 2 × 4–5 · Thorn 2 (+2) · Strike 6–7 · Flurry 3 × 2–4 |
| 6 | **The Lampless King** (boss) | 66 | Strike 8–11 · Lure (+4) · Siphon 8 · Hollow 2 (+2) · Root 2 for 2 (+2) · Strike 9–12 |

## Chapter 2: Saltmarsh Reach (bonus words: Growing things)

| # | Enemy | HP | Pattern (repeats) | Traits |
|---|---|---|---|---|
| 1 | Reedling | 30 | Strike 8–13 · Root 2 for 2 (+6) · Strike 10–14 | |
| 2 | Bog Lantern | 35 | Lure (+5) · Siphon 10 · Strike 8–11 | |
| 3 | Mire Toad | 41 | Strike 8–11 · Hollow 2 (+5) · Strike 9–12 · Brace 4 | |
| 4 | *Old Snapjaw* (elite, optional) | 58 | Strike 10–13 · Hollow 2 (+5) · Wind Up · Strike 10–11 | Thick Hide 4 |
| 5 | **The Marsh Mother** (boss) | 79 | Root 2 for 2 (+4) · Strike 6–9 · Lure (+4) · Strike 7–10 · Drift 2 (+4) | Regrowth 3 |

First meeting with the Marsh Mother gives **Twin Bell** (words with a double letter +25%).

## Chapters 3–6

Chapters 3–6 each have three fights, an optional elite and a boss, with stats from the balance curve in
[EXPANSION.md](EXPANSION.md) §3b (a test keeps every enemy inside its band). Each boss grants a charm on first encounter.

| Ch | Region (bonus words) | Fights | Elite | Boss → charm |
|---|---|---|---|---|
| 3 | Lanternfair (Food and drink) | Pocket Imp 36 (Flurry · Pilfer), Wax Wraith 44 (weak to Weather and fire), Fair Lantern 44 | The Fair's Pickpocket 73 (Pilfer twice) | **The Candlemonger** 114 (Pilfer, Mend 8, Thorn; weak to Weather and fire) → Gardener's Gloves |
| 4 | Old Mill Road (Made things) | Grist Golem 58 (Wind Up), Scarecrow Husk 41 (weak to Weather and fire), Mill Wisp 38 | Millrace Golem 79 (Steadfast, Wind Up) | **The Millstone Giant** 123 (two Wind Ups, Root, Brace, Hollow) → Moon Shell |
| 5 | Ember Heath (Weather and fire) | Ember Hare 42 (Scorch 7), Smoldering Husk 44 (Scorch 5), Heath Jackal 42 (Scorch 6) | Heath Blaze 85 (Scorch 5, flurries) | **The Cinder Matriarch** 131 (Scorch 5 and 4, flurries, Thorn) → Tinder Box |
| 6 | Barrow Downs (The body) | Barrow Shade 55 (Daze 9, Siphon), Tomb Beetle 66 (Harden 2), Thornback Badger 66 (Thorn) | The Barrow Brock 90 (Enrage 6, Daze) | **The Barrowwight** 140 (Daze, Harden, Siphon 10, Thorn, Lure) → Hourglass |

## Chapter 7: The Lighthouse (set piece)

A single **companion trial** against **Wick**, the Lamplighter Moth (115 HP; bonus words: Sky and shore). Wick never
hurts Wren. Its moves snuff celestial tiles and lay hazards (Snuff 2 · Shadow 2 · Hollow 2 · Snuff 1 · Drift 2 · Root 2 ·
Snuff 2 · Shadow 2), and it **escapes after 8 turns**, which loses the battle ("Wick got away", using the usual defeat flow).
The top bar counts down "Escapes in N". Its health is about two-thirds of what the reference player deals in eight turns (the balance bot catches it 85% of the time).
Winning recruits it: it drifts over to Wren instead of dissolving, and the card says "Wick joins you" with
**New familiar: Wick**. The Lighthouse is a single encounter.

## Chapters 8–10: the end of Act I

| Ch | Region (bonus words) | Fights | Elite | Boss → charm |
|---|---|---|---|---|
| 8 | Owlery Wood (Creatures) | Night Owlet 49, Hedgerow Badger 74, Mossling 53 | Old Hoot 101 (Daze) | **Moonhorn** 158 → Echo Shell |
| 9 | Whispering Gorge (Speaking words) | Gorge Echo 65 (Echo 19%), Gorge Shade 65, Gate Sentinel 78 (Harden, Wind Up) | The Long Echo 107 (Echo 25%, Regrowth 2) | **The Gorge Choir** 166 (Echo 20%) → Glass Needle |
| 10 | The Dusk Gate (Time) | Gate Warder 82, Dusk Wraith 69 (weak to Weather and fire), Iron Beetle 82 | The Gatekeeper 113 (Thick Hide 5) | **The Dusk Warden** 225, the act's **finale** → Starling Wing |

**Two phases.** The Dusk Warden fights in two phases. When a word takes it to 50% health or below, it passes into its
second phase once: its moves change to a new pattern (Daze · Flurry · Harden · Strike · Scorch · Root, starting from
the first), it gains Thick Hide 4, its portrait takes on a blue night tint, and it says a line before its next move. The hint lists both phases. Saves keep the phase.

**Upgrades.** An upgrade charm replaces its base in the same slot, keeping it worn. The Codex and the tent's satchel
show one cell per charm family, holding the best version found, tagged with a level badge once upgraded. Mastery positions add a
level, never a slot.
**Starling Wing** upgrades the Starling Feather: first word +100%, second +50%.

### Staff skins

Wren's staff is a look only: a skin never changes a number. It is chosen from the tent's Staff tile and shows
everywhere Wren is drawn. Rarity is read three ways: the frame colour, a row of 1–4 gems, and how much the staff moves.

| Rarity | Frame | Motion | Skins (how they're earned) |
|---|---|---|---|
| Common | mist | still | Willow (start), Driftwood (relight the Dimming Shore), Lantern (relight 10 chapters) |
| Rare | sky | soft glow | Halo (◆5), Tidebell (relight 20 chapters) |
| Epic | lilac | orbiting motes | Crescent (◆15), Comet (beat 10 elites) |
| Legendary | gold | turning rays | Dawn (◆30), Starwright's Staff (relight all 30) |

A saved skin that is no longer owned falls back to the Willow Staff.

### Familiars

A familiar travels in a separate companion slot, opened by Tansy in chapter 3. It charges one step for each of Wren's turns (a word or New
letters) and acts at the start of her turn once it has charged **4**, if it has something to do; otherwise it waits,
full. Its chip in the top bar shows a ring filling a quarter per turn and pulses when full. **Wick** cleanses 2 hazard
tiles, rooted ones first. **Pip** hushes the enemy, so it lets its next move pass.

Starseed drops from chapter 4 on and Clarity Salt from chapter 5. Each enemy has its own portrait, including re-ranked creatures and elites.

## Act II: Midnight (chapters 11–20)

Act II opens once the Dusk Warden falls. Same shape as Act I: three fights, an optional elite and a boss per chapter,
a set piece at chapter 17 and a two-phase finale at chapter 20, with stats on the EXPANSION.md §3b curve (the test
holds every enemy to it). Hits run a little softer than the curve, as in Act I, because the new moves carry the threat.

| Ch | Region (bonus words) | Introduces | Fights | Elite | Boss → charm |
|---|---|---|---|---|---|
| 11 | The Deepwood (Moving words) | Mute | Hush Bat 58, Night Heron 72, Bramble Knight 87 | The Hush Matron 118 (Mute 3) | **The Antlered Hush** 184 → Hearth Ring |
| 12 | Glowcap Hollows (Matter) | Blight | Glowcap Shambler 64, Spore Bat 60, Mine Wight 76 | The Glowcap Herald 124 (Blight 2, Mend) | **The Mycelial Crown** 187 (Regrowth 3) → Silver Thimble |
| 13 | The Frost Fen (Change words) | Rime and Freeze, Quiet Bell | Frost Lynx 63, Rimeling 67, Fen Heron 79 | Hoarfang 129 (Steadfast) | **The Rime Widow** 202 → Frost Pin |
| 14 | Sunken Bellhall (Sense words) | tide rhythm | Drowned Bellringer 83, Lamp-eater Eel 66 (Snuff), Silt Rimeling 70 | The Deep Ringer 135 (Mute 3, Brace) | **The Bell Below** 193 (tide rhythm) → Dew Locket |
| 15 | Thicket of Thorns (Touch words) | Barbs | Briar Knight 103, Thorn Sow 100, Briar Shambler 73 | Sir Thistle 141 (Barbs 6) | **The Briar Duke** 219 → Pilgrim's Quill |
| 16 | Moth Cathedral (Feelings) | Deaf | Moth Acolyte 90 (deaf to verbs), Belfry Bat 71, Spire Gargoyle 107 (deaf to nouns) | The Censer Moth 146 (deaf to verbs, Mend) | **The Moth Abbess** 227 (deaf to verbs) → Navigator's Compass |
| 17 | The Rookery (Speaking words) | sequence boss | — | — | **The Rook Parliament** 320 → Pip |
| 18 | The Weeping Mines (Making words) | star theft | Deep Wight 96, Mine Rook 77, Pit Eel 78 | The Ore Wight 157 (Thick Hide 5, steals 2 stars) | **The Foreman of Rust** 245 → Namer's Loupe |
| 19 | The Starless Lake (Places) | Babble | Still Water 100, Lake Eel 80, Lake Heron 100 | The Undertow 163 (two Siphons) | **The Lake That Drinks Stars** 254 → Wedding Bells |
| 20 | Midnight Spire (Shapes) | deafness that changes by phase | Tower Gargoyle 124, Spire Acolyte 103, Spire Knight 124 | The Spire Warden 169 (Regrowth 3) | **The Night Mother** 338, the act's **finale** → Last Light |

**New moves.**

| Move | Effect |
|---|---|
| Mute N (+dmg) | Wren can't use items for N of her turns. Clarity Salt still works and cures it |
| Blight N (+dmg) | Blights N tiles (see Hazards) |
| Rime N (+dmg) | Rimes N tiles (see Hazards) |
| Freeze N (+dmg) | Freezes up to N plain tiles (see Hazards) |
| Barbs N (+dmg) | For 2 of Wren's turns, every word she casts costs her N HP. Ward soaks it; it can't knock her out |
| Babble N (+dmg) | N plain tiles swap vowels for consonants (when the board has 7+ vowels), or consonants for vowels (fewer). Never draws a rare letter |
| Pilfer N stars (+dmg) | Takes the N best celestial tiles (they become plain); with none on the board it takes an item. Beating it forges the stars back onto the board |
| Snuff N (+dmg) | As before, now with an optional hit (the eels) |

**New traits.** **Deaf to nouns / verbs / adjectives**: words that are *only* that type deal half (a word that is
also another type, or has no type, gets through). The word bar shows "Deaf to nouns: ½" when it applies. **Tide
rhythm** (the Bell Below): the fight starts at high tide, when words under 6 letters deal half; the tide turns after
every enemy turn, and at low tide words deal +25%. A Moon tile in a word cast at high tide pulls the tide out first
(the word lands at low tide and Moon still halves damage).

**Sequence boss.** The Rook Parliament is five rooks sharing one health bar in five equal parts (notches on the bar,
"Stage 1/5" in the top bar). Each rook that takes the floor has its own short pattern and rule: deaf to nouns, then
verbs, then adjectives, then Thick Hide 5, and last the Speaker, deaf to nouns with Regrowth 2. Damage past one rook
carries on to the next, so a big word can skip a rook. Each new rook says a line, and the drawing loses a rook. Winning
frees **Pip**, the clockwork owlet they use as a gavel.

**Stages.** Bosses can now have several later stages (the Dusk Warden and the Night Mother have one, the Parliament
four). A word that takes the enemy to a stage's threshold moves it on, only forward. The dialogue portrait now matches
the battle drawing in later stages. **The Night Mother** is deaf to verbs; at half health she stops hearing nouns
instead and fights with Babble, Barbs, star theft and Daze.

**Call-outs** (Bright → Supernova) keep Act I's thresholds (8/15/25/40/60) through chapter 10, then scale with the
chapter's reference damage (×1.05 at chapter 11, ×1.51 at chapter 20), so a late word still has to earn "Supernova".

**Map.** The Star Chart runs from the shore to the Hollow. Dusk, Midnight and Dawn show the
number of areas relit in each act. Tap a reached act to jump to its latest open area. Lilac diamonds
mark permanent mastery. The battle diamond shows eligibility for the current expedition.

Open **Records** on a chapter sheet to see all mastery conditions together, including the elite
only where one exists. The six records show completed runs and personal bests. A chapter relit
by migration can have zero recorded clears. A missing word or turn count reads “No record”.
Milestones show the next charm, item and enhanced position thresholds, plus the Lighthouse
requirement until the companion position opens.

## The campaign

- **Acts and chapters:** chapters are numbered across three acts (Act I, Dusk, holds chapters 1–10; Act II, Midnight, 11–20). Battles have one
  index across the whole campaign; chapter 1 keeps 0–5, so old saves still point at the right battle.
- **Roles:** regular, elite, boss or finale. A role sets XP and drop chance. A chapter is relit by its regulars and its
  boss; the **elite** is optional, opens with the boss, and leaves a Halo tile when space permits.
- **Unlocking** follows whole chapter clears. The Star Chart lets players inspect encounters by holding
  their markers. Prepare or Replay starts at fight one. Only Resume returns to a later encounter.

### Expedition progression

A guardian or trial victory relights the area and opens the next chapter. Mastery requires a single clear
without a retry or voluntary New letters, including the elite wherever present. Items are allowed.
Each area counts once per mark. A later replay can add mastery and never removes an earned mark.

Shuffle only changes the preview. Automatic correction of an unplayable board costs no turn and keeps
mastery available. Choosing New letters forfeits mastery immediately for the entire attempt, including
after a retry or battle resume. It spends the turn and the enemy acts next. Steady Hand still counts
each battle separately. Skipping an available elite also ends mastery eligibility for that attempt.

Wren’s health bar shows the two revival stars and a diamond for this run. Tap the bar for
the remaining count and the reason a diamond went hollow. While the diamond is filled, New letters
asks for confirmation. Cancel keeps the selection, board and turn. Shuffle and automatic correction
never trigger the warning.

Ordinary recaps offer Walk on (named only for a foe Wren has met) or a return to the chart that pauses the run. Before a guardian with
an optional elite, Choose your path explains the rewards and remaining stars. Committing to the elite
locks that route through retries. Dismissing the choice pauses at the fork. Tapping during a walk
ends the pan at the chosen encounter. Results, including XP and drops, settle before the walk.
A revival card offers Try again or Pause, even when the last star has just been spent. The next
defeat offers Prepare Again in this area or Return to Map. Final recaps show this run’s mastery
outcome independently of permanent marks.

Campaign expeditions have two charm positions and an optional companion unlocked after chapter 3.
Mastering 3 and 10 areas enhances the first and second positions. The tent shows the cord,
automatic supplies, staff and satchel. Tap a charm and then a slot to replace its occupant.
Tapping the original slot takes the charm off. Cancel or Back drops the selection.
In portrait the slots also appear at the foot while holding a charm. Hold anything for details.
Above Set out,
the chapter's bonus words and a "Be ready for" row: a chip (with its battle badge) for each hazard or ailment the
chapter's foes use, named by type only, so no unmet foe is given away. Hold a chip to read it.

Level badges read by shape and colour: level 1 a mist disc, level 2 a mint diamond, level 3 a larger gold star.
An enhanced cord slot has a mint hook tagged "+1"; empty, it shows a dashed mint ring with "+1"; filled, the charm's
badge shows its level including the bonus. Companions are chosen in the satchel (one travels with Wren, or Alone)
and read like charms.

Nothing unmet is named. Unfound charms show only an outline and where to find them; unfound supplies read "Unknown
supply"; a foe Wren hasn't faced is "Unknown foe" (or guardian) on the chart, in the tent's departure line and at the
fork; the chart hides all but the next locked stop, and the Bestiary calls locked chapters "Uncharted".
The inventory remembers discoveries after the last dose is spent. Earlier checkpoints can identify
the three starting items and current stock. An exhausted nonstarter from an older save becomes known
again on the next pickup.

The expedition tent preselects valid choices from the previous setup in order. Empty slots are allowed.
Departure locks charm order, enhancements and one optional companion. All campaign drops
are usable from the next fight. Fleeing or retrying keeps items spent.

A fresh departure generates a new board. After victory, the next encounter carries forward the rewarded
board with hazards cleared, including the elite Halo even on a burn finish when space permits. Wren starts
at her current maximum health without ailments. The area shares two retries. Each retry restores the same
encounter opening, including tile identities, enemy script, timers and companion charge, while retaining
spent supplies and fair dice history. A third faint ends the attempt. Preparing again starts at the first
enemy with the remaining inventory. Returning to the map mid-route suspends progress.

#### Expedition rewards and area records

Entry records the encounter and grants ordinary boss treasures after the loadout locks.
Wick and Pip join on victory. Fleeing or losing their fights grants neither companion.
Finishing a battle settles it before animation. Each enemy's first victory pays full XP. Later wins pay
half rounded up, even after abandoning the previous expedition. Drops already in the battle inventory
carry forward once. An expedition elite always rolls its drop table and awards a Halo when space permits.
Every elite awards a named Bestiary seal on its first defeat. Four also grant charms. Older saves
receive the matching grants on load without changing the locked equipment of an ongoing expedition.

Only a guardian or trial victory publishes area records. Each completion counts once. Fewest turns,
strongest word by total attack, longest word, zero-damage clears and consumable-free clears include the
elite if fought and every failed attempt within that expedition. Redraws count as turns and a temporary
Dewdrop counts as an item. Lifetime word history and achievements survive an abandoned run.

See [expedition balance results](EXPEDITION_BALANCE.md) for the two board sizes.

#### Campaign checkpoints

The expedition store writes a single versioned preference containing the map profile, active expedition
or last legacy fight. An active fight keeps the current battle separate from its retry snapshot. Walking
and fork checkpoints keep the rewarded board. A terminal battle can resume before settlement. The next
write includes permanent rewards, result details and the settled stage together. Reopening that result
does not award it again.

On first load the store imports old wins, XP, inventory, achievements, equipment and lifetime records.
Completed chapters unlock capacity. Old wins do not establish mastery or area records. A paused legacy
battle keeps its original equipment for one final encounter, then returns to the map. New attempts
always start in preparation. The title, map and battle screens share this checkpoint.

## Enemy moves and traits

The intent, action and Bestiary share an attack name for each enemy and distinct move, including later phases.
Damage, healing, absorption and status effects appear in staggered groups on their respective sides.
Dialogue points to the current speaker, including during major encounters.

| Move | Effect |
|---|---|
| Wind Up | Nothing now; its next attack deals double (the intent shows the doubled damage) |
| Scorch N (+dmg) | Wren is Scorched: N at the start of her turn, then it halves. Ward soaks it; it can't knock her out |
| Daze · dmg | Hits, and Wren's next word deals 40% less |
| Mend N | Heals itself N |
| Snuff N | Puts out up to N celestial tiles (they become plain) |
| Harden N | Thick Hide 5 for N of Wren's turns |
| Pilfer (+dmg) | Takes Wren's most plentiful item; she gets it back when the battle ends, won, lost or fled |

| Trait | Effect |
|---|---|
| Thick Hide N | Words shorter than N letters deal half |
| Regrowth N | Heals N after each of its turns |
| Steadfast | Hush halves its next hit. Comet still freezes it |
| Enrage N | From turn N, its hits deal +50% |
| Echo N% | Its next attack adds N% of Wren's last word's damage |
| Escape N | Flies off after N of its turns; the battle is lost (no harm to Wren) |

No single enemy hit can take more than 50% of Wren's max HP (after Guard). Hits are shaped in this order: wind-up ×2,
enrage +50%, echo added, a shrugged-off skip halves the first hit, then Thimble and Guard, then the cap. Wren's
ailments (Scorch, Daze, Mute), Barbs, the enemy's stage, tide, deafness, Thick Hide, Echo, a hush or chill on its
next move, and anything it has stolen show as chips in the top bar, which scrolls sideways when they don't all fit.

Each battle opens with a title card (an elite's stays until it's tapped away; a boss gets an intro instead, which stays too; or, walking on along the same strip, the walk) and a short dialogue scene, and
closes with a victory or defeat scene. The top bar stays live under the dialogue, so Map, debug and help work mid-scene.

**Story box** (`ui/battle/StoryBox.kt`). A scrap of Wren's star chart, hung from the foot of the stage. On a phone on its
side it opens over the dimmed board so the characters stay in view. It keeps one size for a whole scene, measured from
the scene's longest line at the player's text size.

- The speaker looks out of a brass medallion on their own side: Wren on the left in teal, everyone else on the right.
  Their nameplate points up at them. Narration has no medallion and is centered under a star.
- A foe is rose until it's beaten. In its victory scene it's a new star: pale gold, with light behind the medallion.
  Guests (Dottie, Hush) always speak as stars. A foe who joins Wren is mint.
- Each line read lights the next star of a small constellation in the foot of the box. The current star pulses once its
  line is out. Tap anywhere to finish a line, then to go on.
- Skip sits alone at the bottom right. On the last line it becomes a gold button that says what's next ("To battle",
  "Fight on", "Go on", "Get up", "Slip away").
- The typewriter pauses at commas and sentence ends. With tile motion on Still, lines appear whole.

The title card shows elites and required fights inside turning orbits. Wren's bubble in battle is a small tag in the
same style: teal for what she says, rose for a warning.

**Chart cards** (`ui/ChartCard.kt`). Everything that stops to ask or tell the player something shares the story box's
look: settings, chapter records, the fork, leaving a battle, giving up mastery, starting a run over, resetting progress,
a treasure found, defeat. The win recap, the loot strip on the walk and the achievement banner use the same ground.

- A brass medallion over the top edge says what the card is about (a foe, Wren, a charm). On a short screen it sits
  beside the title.
- Only the middle scrolls. The title and the buttons always show, with the way on at the bottom right.
- One gold button, and never for the choice that costs something: "Keep this run" is gold, "Start over" is outlined.
- The win recap opens under the characters, or over the board when the board is beside them. The defeat card always says
  what was spent, how many revival stars are left and whether mastery is still possible.
- On the title screen the camp gives up its space before the logo or the buttons do.

**Story.** The scripts in `docs/ACT_*_CHAPTER_*.md` are the source. After editing one, run `python3 tools/story_script.py`
to rebuild `StoryDusk.kt`, `StoryMidnight.kt` and `StoryDawn.kt` (`--check` only compares; `StoryTest` also fails on a
mismatch). Lines shared by every foe are in `Story.kt`, from `STORY_PLAYBACK.md`: one line on a loss or a retreat, never
the same twice running, and a short box in place of the entrance on a retry. The opening and each companion's arrival
play once and are saved as `heard`; replays keep the regular scenes and the ending. The new star stays overhead while it
talks. A boss's `cutscene` lines are
shown only by its drawn cutscene; skipping the dialogue never skips the cutscene.

**Two switches in Settings.** *Story dialogue* (off by default) covers everything told by tapping or captions: entrances, victories, arrivals,
losses, retreats, retries, a finale's phase lines, the practice sheep's chat and the words over all four cutscenes. Off, title cards and cutscenes
still play, silently, and one-time scenes still count as seen. `GameViewModel.told` is the gate; Debug's scene viewer ignores it, except for
cutscene captions. *Battle barks* (on by default) covers Wren's bubble in a fight and her line over a killing blow, whose cut-in then shows only
her eyes. Move names, intents, tips and lessons are information, so neither switch hides them.

**Wren in battle.** One bubble: a warning, then her thought about the word being spelled, then a reaction. The same tool turns each
chapter's "Wren in battle" table into `ReactionLines.kt`; a cue it can't match stops it. `Warnings.kt` plays the foe's next turn on a copy
with the highest rolls to judge danger, and warnings show even when story scenes are skipped. Debug → Story scenes plays any scene without
a fight and saves nothing.

**The opening.** `ui/cutscene/Opening.kt` holds the shots, camera and captions on one 31-second timeline; the words come from chapter 1's script, in order.
`Bedroom.kt` draws the room in code around a 360-wide stage, so any screen shape is filled. A tap goes to the next moment, Skip ends it, and it is saved as
heard only at the end: closing the app partway starts it again. With animations off each moment is a still. Debug → Story scenes plays it too.

**The other cutscenes.** `Player.kt` plays all four: one clock, captions that name the speaker, taps, Skip, vibration cues and stills. `Cutscene` in
`logic/Story.kt` says which boss each follows. `Catch.kt` (chapter 25, 13 s) comes before the victory lines; `Thumb.kt` (29, 16 s) and `Ending.kt`
(30, 38 s) come after them. Every shot keeps what matters inside a 360 × 520 middle, so it fits any screen. They play on every win.

**Boss intros and killing blows.** `BossIntros.kt` has a row for each of the 30 bosses: where its eyes are, Wren's pose, the colour and any twist.
An intro comes in over 3 seconds at most, or 1 second once the boss has been met (saved as `met:<id>` in `heard`), then stays until it is tapped away. Test battles always play it in full.
`KillingBlows.plan` in `KillingBlow.kt` decides what a finishing word gets: a three-second cut-in with Wren's eyes and her line (bosses, and anyone beaten by a Starfall overkill or bigger), then a finisher
(those, elites and required fights; never a companion). A Supernova gets no cut-in. The cut-in rotates three lines (`WrenCallouts.killing`),
never the same twice running; the Hollow keeps its own. Each foe's own finishing line shows in her bubble while the word is spelled.

**Finishers.** One for each attack level, in `ui/battle/finisher/`, played over the whole screen in place of the word's ordinary attack. Plain (6 s) flips the
last letter over her shoulder; Bright (7 s) bats a ball of light straight through the foe; Brilliant (8 s) drops her staff as lightning; Radiant (10 s) fires a
sky of lanterns; Stellar (11 s) catches a meteor in space and throws it back; Supernova (20 s) wakes every star she has relit, in a white robe and with blue eyes. A tap skips any but the Supernova.
`Kit.kt` is what they share: the clock (`Hit` freezes it, then runs it slowly), camera, foe, Wren and the impact frame. `Pen.kt` draws in canvas terms.
Each starts and ends lined up with the battle beneath, uses the word's real tiles, and leaves the new star where the battle keeps it (`FxAnchors.spot`).
The Night Mother, Falling Star and Hollow get soft light: no freeze, impact frame or shake. An overkill's name is stamped near the end.
With animations off, the impact frame stands still for 1.5 seconds. Debug → Finisher tester plays all of them, both ways, against any foe.

Landmarks on the roads stand well over the fighters, who are drawn about 110 strip units tall.
All 30 chapters use individual painted roads with smoke ahead of the current stop. The shore is one long painted strip (sunset sea, dunes, a driftwood throne and an unlit lighthouse); each fight is a
stop along it. Every win lights a fishing boat's lamp on the horizon, and beating the Lampless King wakes the
lighthouse, its beam sweeping the shore. The strip and enemy portraits use the native SVG renderer in `ui/art/svg/SvgArt.kt`.

The 229 handoff portraits in `assets/creatures/` use encounter IDs across both routes. Their shared
`assets/enemies.css` holds the idle loops, moving parts, six strike styles and 25 moves. Keep one rule or
keyframe block per line for `CreatureMotion`. Rank scaling is built into the art. The stage aligns feet at
y = 186 and maps release to the battle's impact clock. The four background rooks carry numbered
`data-rook` attributes so one leaves at each phase change. Android's disabled animator setting freezes
the loops and shows the current move's effect without tweening.

## Progress

- **Stats and records:** words cast, damage, wins and losses, word types, celestial tiles forged and more, plus the 10
  longest and 10 strongest words.
- **Achievements:** 20, some rewarding charms. They're announced with a banner and listed in the Codex with progress bars.
- **Title screen.** Wren rests with a mug, toasts supper or polishes her staff by the campfire.
  Returning to the title cycles through the poses. The last locked companion joins her if selected. The sky behind it runs from sunset (Act I) through midnight (Act II)
  toward dawn as chapters are relit; the Hollow's dark at the screen's edges recedes as stars are named; and a lantern
  lights on the shore under Wren for each relit chapter. Over the title, an arc holds every chapter as a point: gold and
  joined once relit, the current one ringed in teal. The line under the name gives the current chapter and its subtitle
  (or the premise before the first win, or the end of the night once everything is relit), with chips for the act,
  chapters relit and level. One gold card does the next thing: **Begin**, **Continue** (the current chapter; opens the
  Star Chart there) or **Resume** (the paused fight, with its foe's portrait). Only Resume shows a foe, since only then
  is an expedition under way. Below it, three round buttons:
  **Chart**, **Codex** and **Settings** (tile accessibility). In debug builds a long press on the name opens Debug.
  Wide screens put the scene on the left and the rest on the right.
- **Star Chart (the map)** scrolls vertically through 30 regions. Fog recedes as Wren moves to
  the next region. Relighting the Hollow brings morning. Find Wren returns to her when she is
  more than 420 map units offscreen. Only the next locked marker appears, as a question mark.
  Wide screens put the header and preview in a right panel. On phones tap a marker to open
  the sheet. Each open area shows a landscape, chapter number, relit/mastered marks, title,
  description, "x of y" with Records, the bonus words,
  the "Be ready for" row (as in the tent), then a progress strip of its fights (done stops checked and joined by a mint line, the current one ringed gold, the
  elite a lilac diamond, the guardian a larger crowned stop; hold any stop to inspect), and the action button.
- **Codex:** three pages on a tab bar. **Charms**: Wren's cord with three slots, what she's wearing, filters (Words,
  Guard, Stars, Helpers), every charm as a medallion whose rim says where it came from, a page for each (what it does,
  where it's found, what it grows into), and a reminder to change gear in the tent. **Bestiary**: an act at a time, each
  chapter's creatures (met or not), and a page for each with its moves in order and Wren's note. **Logbook**: Wren's
  level, rank and stats, her strongest and longest words, the night's totals, what she spells, how she wins, her top
  10 words, achievements, the satchel and Reset progress. The **?** opens the guide: items, celestial tiles and hazards.

**Wide screens.** From 740 dp (an open Fold, a tablet) the tent puts the cord and supplies beside the satchel, and the
Bestiary shows four to seven creatures a row. The gloom at the edge of a battle always hangs past the foe, even where
the painted strip runs out and the foe no longer stands at its stop.

## Feel

- Tile art uses brass-edged squares with a material wash and inset celestial emblem. Gold rays mark
  Glow and a tiny gold star marks each recipient. Violet bands and a crossed emblem show suppression.
  Sealed hazards carry a red lock beside the timer. Motion stops on the victory rows. Shuffle shows translucent copies of the tiles.
- Tiles: spring pop, ring of light and a haptic tick on select; slide to their places in a shuffle preview and home again (the preview is a sketch:
  dashed tiles on a darker sheet, a little smaller, labelled "Preview"); only new tile identities drop in when refilled.
  Reopening a settled grid places each tile at its saved position, including selected letters.
- A valid word triggers a firm vibration (a double one from Brilliant up), its highlight and a line from Wren. HP changes only on impact.
- **Haptics** (`ui/battle/Haptics.kt`): every cast is felt, timed from the same phases it is drawn by. Letters that land one by one each
  tap, the last hardest; a single hit is one long push; the drill, the beam, the falling sun and the black hole rumble until their blow.
  Enemy hits push harder the more of Wren's health they take, and a fully blocked one is a dull knock. Hazards crackle as they land and sting
  when they cost health. The killing blow's flash has its own. They play as media vibration, so the phone's touch feedback setting doesn't
  silence them; Settings → Vibration does, along with every tap.
- **Attack variety**: `rollForm` picks one of a tier's three attacks at random; the one that tier played last is half as likely.
- **Companions take their own turn** (`BattleEngine.enemyTurnSteps`, `fx/AidFx.kt`): the enemy's move lands and is read out first, then the
  companion appears, marks the tiles it will change, and changes them. Lantern Oil plays the same way, lighting each tile in turn.
- **Battle pacing** (`ui/battle/Pacing.kt`): the enemy's turn is a queue. Announce (its badge and attack name, held
  1.2 s) → the move plays → hits (what was blocked or prevented first, then the HP lost, then each ailment by name) → statuses (one word and badge at a
  time, 600 ms apart) → settle (the companion's turn if it has one, then the next intent fades in only once the queue is empty). Each line holds for
  max(0.9 s, 350 ms + 45 ms per character). Wren's numbers read on the left, the enemy's on the right. Settings →
  Battle pace scales every hold: Relaxed ×1.4 (the default), Standard, Brisk ×0.6. A tap on the stage during the enemy's turn skips
  to the settled board.
  Graded finishes slow the impact and display VANQUISHED or DECIMATED.
- **Wren** is drawn by a rig (`ui/art/wren/`, ported from the Wren animation sheet): composed at rest (open, bright
  eyes and a level mouth; the real smile is saved for victory), she dances when she casts strong words. Her idle
  follows her health (Composed, Strained under 35%, then Fading under 25%, crossfading) until the fight is won, when
  she settles into a pleased idle however low she got, and a word being spelled gathers light by its tier. Casts end
  with her standing tall and smiling, never sinking to a knee. Each tier has its own cast, in gather, charge, release and impact phases the game waits
  on: Glance (Plain), Bearing (Bright), Meridian (Brilliant), Solstice (Radiant), Ecliptic (Stellar) and Zenith
  (Supernova, 8.9 s). Hits make her flinch or stagger; Halo and Nebula tiles play Moonshawl and Dewfall; under
  Barbs each cast pricks her hand once; Scorch, Daze, Mute and Barbs lay their own effects over her; battles open with
  her arrival, she walks between fights, and they end with a quiet victory, her defeat or her running away.
- Attacks: the word's letters rise from the board and play one of the attack board's three choreographies for the
  tier, picked per strike, each with its own timing (Wren's cast is fitted to it and the damage lands on its main hit):
  - Plain: **Flick** (a short line, flicked one at a time, spinning), **Scoop**, **Bat**
  - Bright: **Orbit** (a ring around her that flies at the foe whole, shrinking as it spins), **Volley** (lobbed one
    by one, each turning a full turn), **Ribbon**
  - Brilliant: **Constellation** (the letters become stars, the lines light one by one, then a beam), **Drill**,
    **Starwing**
  - Radiant: **Halo barrage** (a spinning halo drops around the foe, widens and crushes shut in a flash), **Star
    forge** (the letters are forged into a slug and fired like a railgun, clean through the foe and off the stage,
    leaving a spiralling beam), **Chart cut**
  - Stellar: **Twin orbits** (two tilted rings close over the foe and burst), **Meteor shower** (the letters fall as
    meteors, scorching the ground), **Quickdraw** (Wren dashes through and the foe is cut in two)
  - Supernova: **Supernova** (the letters fold into a sun over Wren that's hurled into the foe, leaving a crater,
    cracks, smoke and a scorched foe), **Name the sky**, **Galaxy** (a black hole stretches the foe in and bursts)

  Every hit on the board lands here: a ring, a star and sparks on the foe, which flashes and reels back, and a stage
  shake that grows with the tier; the big casts also squash or char the foe, dim the sky and white out the screen.
  Each attack charges for 200 ms longer than the original timing. Star forge shows the reticle while
  charging and connects the shot to the foe only after launch. Readable formations follow selection order.
  Qu uses one plate. Long formations reduce plate size to fit. A Z crackles with lightning as it lands. Call-outs name the strength
  (Bright → Supernova).
- Celestial tiles each play a signature over the foe after the hit: **Star** pours light in and flares into a second sun,
  **Halo** sends a crescent back to close into a ward around Wren, **Moon** rolls a wave over the foe in spray,
  **Meteor** glints in the sky and streaks down for its second strike, **Flare** spirals embers in and sets the foe
  alight, **Comet** bursts ice spikes up, locks the foe in a block and shatters it, and **Nebula** forms a drop on
  the foe that arcs back to heal Wren.
- Two kinds of star in one word **fuse**: their signs fly in and collide over the foe, a banner names the fusion, and
  one effect plays that is both stars at once, after the impact. Kinds pair up in the stars' own order (Star, Halo,
  Moon, Meteor, Flare, Comet, Nebula); each pair plays in turn, a kind left over plays its signature in its turn,
  and all seven play **Seven skies** (an aurora, the seven signs circling the foe and firing one by one, then one
  prismatic star). The 21 fusions: Eclipse (Star + Halo), Glittering tide (Star + Moon), Sunfall (Star + Meteor),
  Solar flare (Star + Flare), Prism (Star + Comet), Rainbow (Star + Nebula), Spring tide (Halo + Moon), Haloshot
  (Halo + Meteor), Harvest halo (Halo + Flare), Winter halo (Halo + Comet), Night dew (Halo + Nebula),
  Splashdown (Moon + Meteor), Steam burst (Moon + Flare), Frozen wave (Moon + Comet), Spring rain (Moon +
  Nebula), Fireball (Meteor + Flare), Hailstorm (Meteor + Comet), Wishing star (Meteor + Nebula), Frostfire (Flare
  + Comet), Phoenix (Flare + Nebula) and Frost bloom (Comet + Nebula). A fused Meteor strikes inside its fusion,
  and its number shows when it lands. Each pair takes 1.4 to 2.2 s by strength (Seven skies 4.3 s); the enemy waits
  for it. The rules don't change: every star still does exactly what its card says.
- **Plates** use [a common letter circle](#celestial-immunity-and-plate-display), distinct celestial light
  effects, and a single timer on hazards. Selected letters lift with a gold outline and a dashed inner ring.
- **Board controls:** the items share one row that always fills the width and never scrolls (names, first words or
  just counts, whichever fits all of them). On tablets and unfolded foldables the word bar, items and turn buttons
  scale up (to 1.45×) and take the width the square grid leaves. The scene sits beside the board only on screens much
  wider than tall (landscape phones and tablets); a near-square unfolded foldable keeps the scene on top either way up,
  with the grid in the middle of the board, items stacked in the left margin and Cast, Shuffle and New letters in the
  right. A long word on Cast shrinks a little rather than being cut off. Holding anything shows its card right beside it,
  above it when there's room.
- Enemies wind up and lunge for strikes, send hazard motes to the tiles they target, shield up to brace, and
  drain Wren with a stream for siphons.
- Health states: Wren slumps and her star dims below 35%, with a heartbeat vignette below 30%. Enemies crack and leak
  light below 60%, and flicker and shed motes below 30%. Defeated enemies dissolve into a rising star.

## Debug (debug builds only)

The title's **Debug** screen is in sections that fold away: **Test battle** (any enemy, picked by act and chapter,
custom health and boards of 16 or 20 letters, the board size for new battles, story scenes on or off), the
**Animation tester**, **Progress** and **Reset** (which asks first). Leaving a test battle comes back to it.
**Cutscenes & vibration** plays each cutscene and each vibration by itself.

Test battles always have the 🐞 button. Campaign battles have it only after turning on its switch on the Debug screen (off at first).

The 🐞 panel starts each battle folded away. **Finisher tester** on the Debug screen skips straight to a foe with the finishers up, and the panel comes back after each one.
The 🐞 panel has Win, Lose and Invincible up top, then folding sections: **Words by strength** (finds a
word on the board for each attack tier, Plain to Supernova, and spells it for you), health, the enemy's next move,
celestial tiles and hazards (on selected tiles), the board, the adaptive damage rate, finishing blows (each moment, or the whole sequence at any strength), each vibration, animations (attacks by tier and celestial tile, enemy moves and
Wren's clips, none affecting the battle), and scenes, cutscenes, boss title cards, companion turns, items and charms.

The **Animation tester** runs on a throwaway battle against any enemy: every attack strength, any of the three
choreographies for each strength (or the battle's random pick), every celestial tile, every star
fusion and Seven skies (by name, or pick any star kinds and cast, at any strength), every enemy move at a small board,
Wren's clips, her charge by tier, her health moods, the ward and each ailment, the title card, the walk to the next
fight, and the win and loss. Nothing in it is saved.

## Later

Sound and music, an offensive-word filter. The full plan (three acts, 135
battles, items rework, 40 charms, levels, Run mode and more characters) is in [EXPANSION.md](EXPANSION.md);
`python3 -I tools/balance_sim.py` re-derives its damage model from the real board rules and word list.
