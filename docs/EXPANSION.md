# Starwright — expansion design (proposal)

The plan for growing Starwright from one chapter to a full campaign with roughly the original genre benchmark's
amount of content: three acts, 30 chapters, about 135 battles, 31 equipment rewards, 4 campaign items, 8 celestial tiles, and
XP with 40 levels. It also covers a roguelike Run mode and extra playable characters for later.

**Status:** design only, except where marked **(built)**. [DESIGN.md](DESIGN.md) describes what is in the game
now. Numbers here are starting points: [tools/balance_sim.py](../tools/balance_sim.py) re-derives the damage
model, and every table should be retuned in playtests.

**Ground rules** (from the research folder): the research on *Bookworm Adventures Vol. 2* feeds genre-level
mechanics and scale. Starwright uses its own names, characters, assets, word lists, and campaign.
Where an idea has a counterpart in the research, the section says so in one line so the reasoning is
traceable; nothing is copied.

---

## 1. Pillars: tough but fair

Tough means the later fights demand long words, item timing and a loadout chosen for the enemy. Fair means a
loss is always the player's to learn from. Every system below follows these rules:

1. **Shown before it happens.** Intent shows the enemy's next move. Moves that change the fight (Wind Up,
   Spellbind, phase changes) show a *gathering* warning one turn earlier. A hazard's intent says how many tiles
   it hits, not which: showing the tiles let players spend them and cancel the hazard (§3b).
2. **No one-shots.** After Guard, no single enemy hit can take more than 50% of Wren's max HP. (The original
   caps a hit at half max health plus armor.)
3. **Every hazard has counters.** Hazards fade on their own (§6). Each one can also be answered by at least two
   of: spelling it, an item, a charm, a celestial tile or New letters.
4. **Fair dice.** Drops, procs and hazard targeting use the fair dice in `logic/Luck.kt`. Hazards prefer plain
   tiles, as now.
5. **Playable boards.** A board is redrawn if it holds fewer than 8 spellable words or no word of 5+ letters.
   (It's cheap: the simulator finds every spellable word in about 10 ms per board.)
6. **Losing is cheap.** Retry at full health. Items used in a lost battle come back, so a hard boss can't drain
   the satchel.
7. **Open information.** The map shows each chapter's bonus-word theme and a one-line prep hint ("Expect
   thorns and scorch"), so the loadout choice is made before the fight.
8. **Several ways to be strong.** Skill (longer words), levels (from replays) and gear all raise damage, so a
   wall can be climbed in more than one way. Story difficulty exists for players who just want the tale.

---

## 2. Scale

| | Benchmark (research) | Starwright now | Starwright planned |
|---|---|---|---|
| Worlds | 3 books | 1 chapter | 3 acts: **Dusk, Midnight, Before Dawn** |
| Chapters | 30 | 1 | 30 (10 per act) |
| Battles | ~134 | 6 | ~135 |
| Enemy kinds | 137 definitions (many re-ranked) | 6 | 46 species, ~110 ranked variants |
| Boss formats | big bar, sequence, rhythm, glass cannon, phases, companion trial | big bar | all of those, in Starwright's own forms |
| Equipment | 31 (12 upgrades, 6 companions), 3 slots | 10 charms, 3 slots | 40 charms (13 upgrades, 4 familiars), 3 slots |
| Consumables | 3 potions | 3 items | 7 items, one per turn |
| Bonus tiles | 7 gems + wildcard | 4 celestial tiles | 9 celestial tiles (incl. wildcard), plus overkill forging |
| Hostile tile states | 6 | 5 hazards | 8 hazards + 3 one-off board tricks |
| Status effects | ~40 scripts | ward, brace | 5 hero ailments, 4 enemy statuses, 9 enemy traits |
| Levels | 42 with rank titles | — | 40 with rank titles |
| Achievements | 8 × 4 tiers | 17 (13 ladders) | 25 (21 ladders) |
| Modes | adventure, replay, boss rush, mini-games | adventure | + Replay, Trials, Daily board, **Run mode** |

---

## 3. Balance model

### 3a. What players can actually deal

**The board is 4 × 4** (16 tiles), and every number below is for it. `tools/balance_sim.py` rolls boards with the
real letter weights and board rules, finds every word the tiles can spell in the game's word list, and scores
them with the real damage formula (no stars, items or charms). It models players two ways:

- **Reach:** a player reliably spots words up to some length and picks a good one. It only looks at the best words,
  so it barely notices how many words a board holds.
- **Search** (the planning model): each turn the player finds a few words, favoring short ones, and casts the best.
  Its five profiles are fitted so they deal what the reach profiles deal on 5 × 4; on a smaller board they find
  fewer long words, as people do.

| Profile | Damage per turn, 4 × 4 | On 5 × 4 | 4 × 4 ÷ 5 × 4 | Avg length (4 × 4) | Reach model, 4 × 4 |
|---|---|---|---|---|---|
| Novice | 8.5 | 9.0 | 94% | 4.3 | 8.6 |
| Beginner | 12.2 | 14.1 | 87% | 5.2 | 14.1 |
| Casual | 16.7 | 20.2 | 83% | 6.1 | 20.3 |
| Skilled | 22.1 | 27.9 | 79% | 7.0 | 27.2 |
| Expert | 35.2 | 46.2 | 76% | 8.6 | 44.2 |
| Best on the board | | | | 11.1 | 65.5 (5 × 4: 87) |

(400 boards, seed 11: `python3 -I tools/balance_sim.py 400 11 [--board 5x4]`.)

What the smaller board changes:
- **Fewer long words.** A 4 × 4 board spells about 40% as many words as 5 × 4, and the long ones go first (a
  median of 30 nine-letter words against 200). A searching player deals 13–21% less per turn, the stronger the
  player the more, because long words are what disappear. Each extra letter a player can spot is still worth
  about +35% damage, so long words stay the main skill expression.
- **The ceiling is still far above the norm**, about 4× the Casual mean. Overkill (§7) and star forging turn
  that spare damage into rewards instead of waste.
- **Celestial tiles come less often.** For a Casual searcher: Star on 64% of turns (76% on 5 × 4), Halo 37% (52%),
  Moon 16% (28%), Meteor 5% (12%). The thresholds stay where they are, so a Moon or a Meteor is a real prize.
- **Hazards bite harder.** With 2 tiles out of play a Casual searcher loses 14% (11% on 5 × 4); with 3, 21%
  (16%). Hazard moves therefore cover a fifth fewer tiles than they would on 5 × 4 (3 → 2, 4 → 3, rounded), so
  2 hazard tiles of 16 cost what 3 of 20 did.
- **Letter rules for 16 tiles.** 5–6 vowels and at most two of any letter: on 16 tiles, a spread of different
  vowels spells about a quarter more words than allowing three of one. At most two rare letters, as on 5 × 4.
- **Qu stays the only combined tile.** The benchmark combines only Q and U too (research: core logic §3). It
  spells two letters of length from one tile, which is worth more on a small board.
- **Bonus-word themes** are still spellable on 98–100% of boards.

### 3b. The reference player and the curves

Chapters are numbered 1–30 across the acts (Act II's first chapter is chapter 11). The **reference player**
starts as a Beginner and ends as Casual/Skilled, with the level and gear the campaign hands out:

- Level at chapter *c*: about `1 + 1.3 (c − 1)` (L13 at chapter 10, L26 at chapter 20, L39–40 at chapter 30;
  matches the XP table in §10).
- Damage growth: Focus from levels (+4% each, +52% at L40) × charms (+15% Act I, +30% Act II, +45% Act III)
  × celestial tiles (about +10%).

**Reference damage per turn** on the 4 × 4 board: `Dref(c) = 12.5 + 1.25 c` → 13.75 (ch1), 25 (ch10), 37.5 (ch20),
50 (ch30). That is the 5 × 4 curve (`15 + 1.6 c`) times 83% at chapter 1, 81% at chapter 10 and 80% at chapter 20:
the search model's ratio as the reference player grows from Beginner to Casual/Skilled. Every enemy's HP was
scaled by that ratio for its chapter when the board went to 4 × 4.

| Role | Enemy HP | Turns for the ref player | What it costs the ref player |
|---|---|---|---|
| Regular | 2.75 × Dref | ~3 | ~35% HP |
| Elite | 4.5 × Dref | ~5 | ~55% HP; an item helps |
| Boss | 7 × Dref | ~7 | ~75% HP; items expected |
| Act finale / final boss | 9 × Dref, in phases | ~9 | ~100%: items, ward and a good loadout |

Chapter 1 uses ×0.7 HP and chapter 2 ×0.85 as on-ramps. At ×0.7 the formula gives regulars of about 26 HP and a
boss of about 67, which is what chapter 1 has (20–36 and 66). The current numbers sit on the curve.

**Heals and braces shrink with the words.** An enemy's Mend, Regrowth and Brace answer Wren's words, so they are
×0.8 of their 5 × 4 values (Mend 8–11, Regrowth 2–3, Brace 4–6) and cost the same share of a turn. Siphon stays: it
is mostly a hit.

**The 5 × 4 option** keeps every enemy exactly as balanced for 4 × 4, so it is the relaxed choice: about 20–25%
more damage per turn, and the same hazards on more tiles. Story difficulty (§3c) stacks on top.

**Wren's HP** `H = 50 + 5 per Vigor level` → 50, 70 (L13), 90 (L26), 115 (L40).

**Enemy damage**, averaged over its pattern per enemy turn:

| Role | Per turn, after Guard | Notes |
|---|---|---|
| Regular | 0.13 H | ch1 ≈ 4.5 (current: 3–6, matches) · ch10 ≈ 9 · ch20 ≈ 12 · ch30 ≈ 15 |
| Elite | 0.12 H | spikier patterns: one big move, softer filler |
| Boss | 0.11 H | plus hazards and ailments |

Raw hits add Wren's expected Guard back (0 / 2 / 4 / 6 at ch1 / 10 / 20 / 30) for each hit. **Flurries**
lose a lot to Guard, so later flurries get fewer, bigger hits.

**Measured, not guessed (built with the 4 × 4 board).** `BalanceReport` (a unit test that runs only with
`STARWRIGHT_BALANCE=1`) has a bot play every battle through the real engine as the reference player: the search
model's skill, growing from Beginner at chapter 1 to Casual at chapter 10 and past it after, the campaign's level,
charms as a flat +15% / +30%, and **no items**. Before the 4 × 4 pass, hits were far softer than the table above
and very uneven (a regular cost the bot anywhere from 3% to 41% of its HP; the Gorge Choir beat it 88% of the
time). Every enemy's hits (strikes, flurries, a hazard's hit, Daze, Siphon, Scorch, Barbs, Pilfer, and Echo) were
then scaled toward a cost per role, chapters 1 and 2 at ×0.7 and ×0.85 as on-ramps, and the Gloomwisp left gentle
as the first fight. Where it stands now, after the board redesign (§16; 256 runs a battle, set pieces left out):

| Role | Bot's HP lost (no items) | Bot wins without items | Turns | Target |
|---|---|---|---|---|
| Regular | 28% (8–41%) | 99% | 3.6 | ~30% |
| Elite | 50% (40–55%) | 96% | 5.9 | ~50% |
| Boss | 69% (54–78%) | 86% | 8.2 | ~70%; an item or two makes it safe |
| Act finale | 84% (80–87%) | 54–69% | 10.5–12.7 | ~85%; items, ward and loadout expected |

The bot is a little weaker than `Dref` in Act II (traits like deafness and Thick Hide cost it more than the curve
assumes), so fights run about a turn longer than the turn counts above, and real players also have defensive
charms, Lantern Oil and Dewdrops. On the 5 × 4 board the same bot loses about a quarter less (Act II bosses 50%,
finales won 95% of the time without items). Rerun the report after changing any enemy.

**Hazards aren't telegraphed (built; marks tried and removed).** The redesign marked a hazard move's tiles a turn
ahead (Hollow, Root, Drift, Shroud, Thorn, Blight, Tether), and a marked tile used in the word dodged the hazard. In
play that was too easy: a player who spent the marked tiles cancelled most hazards, and the move shrank to its hit.
Now the intent names the move and how many tiles it hits ("Root 2 tiles"), and the tiles are picked when the enemy
acts, from the board the word leaves behind (clean non-celestial tiles only). Hazards are planned around
(Lantern Oil, spending Blight's neighbours, saving the big word) rather than dodged.

The eight hazard hits raised to pay for dodging went back to their old values. The bot no longer scores dodges.
With 64 runs a battle:

| Enemy | Hazard hits now | HP lost: marks, raised hits (old report) · hidden, raised hits · hidden, now |
|---|---|---|
| The Rime Widow (ch13 boss) | Tether 2 (+5), Tether 1 (+6) | 64% · 72% · 63% |
| Hoarfang (ch13 elite) | Tether 2 (+5) | 41% · 46% · 41% |
| The Briar Duke (ch15 boss) | Thorn 2 (+8), Root 2 (+6) | 74% · 77% · 73% |
| The Cinder Matriarch (ch5 boss) | Thorn 2 (+3) | 69% · 74% · 71% |
| The Ore Wight (ch18 elite) | Hollow 2 (+8) | 53% · 58% · 53% |
| Hedgerow Badger (ch8) | Thorn 2 (+5) | 35% · 40% · 36% |
| The Antlered Hush (ch11 boss) | Root 2 (+6), Shroud 2 (+6) | 71% · 73% · 69% |
| Sir Thistle (ch15 elite) | Thorn 2 (+10) | 45% · 48% · 45% |

(This table predates the board redesign: the Rime Widow and Hoarfang use Rime and Freeze now, and the Antlered Hush uses Shadow.)

Keeping the raised hits with hidden hazards would have made these fights 3–9 points harder than intended; reverted,
they cost the bot what they cost it with marks. Roles overall: regulars 28%, elites 50%, bosses 69%, finales 80%
(on target). The bot only dodged when a marked tile happened to fit its best word, so it understates how much a human
gained from marks; for players, hazards are now harder than they were with marks.

**The board redesign's retune (§16, built).** The bot now reads the board: it picks between copies of a letter by what
they touch, looks for a word that uses a lure, and weighs HP spent, stars lost, tiles hollowed and stars thawed against
damage. Most fights kept their cost with their old hits. The exceptions, with 256 runs each:

| Enemy | HP lost before retuning | After | Change |
|---|---|---|---|
| The Rime Widow (ch13 boss) | 47% | 76% | harder hits: Rime and Freeze get in the way less than Tether did |
| Hoarfang (ch13 elite) | 32% | 52% | harder hits |
| Rimeling, Silt Rimeling | 21%, 21% | 31%, 31% | harder hits |
| Moonhorn (ch8 boss) | 80% | 74% | softer hits |
| Old Hoot (ch8 elite) | 62% | 53% | softer hits |
| The Night Mother (finale) | 77% | 80% | slightly harder hits |

**The combat gaps pass (built).** Venom, Wound, Hex, Wilt, Wildfire, Mirror, Stasis, Stun, Petrify and shifting
weaknesses replaced beats in existing patterns. Bot results at 16 runs a battle on 4 × 4, wins and mean HP lost
(small samples, so treat a change of a few points as noise):

| Enemy | Before | After |
|---|---|---|
| Spire Widow (ch20) | 16/16, 38% | 15/16, 47% |
| Ink Rook (ch17) | 14/16, 74% | 16/16, 45% |
| Black Magistrate (ch17 elite) | 61% | 55% |
| Dial Knight (ch22) | 15/16, 40% | 13/16, 55% |
| The Ash Orchardist (ch23 boss) | 8/13, 79% | 7/10, 71% |
| The Burning Page (ch25 mid-boss) | 10/16, 74% | 14/16, 62% |
| Bookbinder (ch28) | 16/16, 34% | 14/16, 50% |
| The Blank Librarian (ch28 mid-boss) | 42% | 55% |
| Hollow Sentinel (ch30) | 33% | 45% |
| The Hollow (ch30 boss) | 10/15, 81% | 14/16, 73% |

The Thirteenth Hour (ch22 elite) wasn't edited but moved from 13/16 to 6/15, since the bot reaches it after the Dial
Knight. Playtest that pair first. The 5 × 4 board hasn't been rerun.

**Novice check** (chapter 5, novice dealing about 10 with early levels): regulars take about 5 turns and cost
about 65% HP, which is survivable. Bosses are out of reach without replays (XP), items or Story difficulty.
That matches the benchmark's design, where levels carry weaker spellers.

**Strike call-out tiers** (Bright → Supernova) are absolute through Act I (8/15/25/40/60 damage). From Act II they
scale with `Dref(c)`, or every late word would read "Supernova". **(built)** `logic/Callouts` multiplies the
thresholds by `Dref(c) / Dref(10)` from chapter 11 (×1.05 there, ×1.5 at chapter 20). The thresholds themselves are
unchanged since the 4 × 4 board, so the top call-outs are rarer than on 5 × 4.

### 3c. Difficulty settings

| Setting | Enemy HP | Enemy damage | Other |
|---|---|---|---|
| Story | ×0.75 | ×0.7 | hazards fade after 2 turns instead of 3 |
| Standard | ×1 | ×1 | — |
| Heroic | ×1.15 | ×1.2 | no Guard from levels; bosses get one extra trait |

---

## 4. The world and its levels

### 4a. Structure

- **Acts:** I **Dusk** (the coast and lowlands, as the first stars go out), II **Midnight** (woods, caves and a
  drowned town, where the Hollow is strongest), III **Before Dawn** (the high places: the sky road, the
  observatory and the Hollow's heart). The night deepens and then breaks.
- **A chapter** is one region with one constellation to relight: **3 fights → elite → boss**. The elite is
  shown as a shadowed side node. Skipping it is allowed, but it guards a celestial tile and better drops (a
  difficulty valve for players who are struggling).
- **Chapter 1** keeps its six fights and per-enemy charms; it's the tutorial.
- **Chapter 7 of each act is a set piece:** one special battle with its own format (§5c).
- **Chapter 10 of each act** ends with a finale boss in phases. Chapter 30 is a single three-phase battle.
- **Count:** Act I 6 + 8 × 5 + 1 = 47 · Act II 9 × 5 + 1 = 46 · Act III 8 × 5 + 1 + 1 = 42 → **135 battles**.

### 4b. Region bonus words

Each chapter has a word theme. Theme words deal **+25% damage** to every enemy in that chapter, and a few enemies have
a personal weakness at **+50% damage**. Themes come from **WordNet 3.1 lexicographer files** (`noun.plant`,
`verb.motion`, …), the same source as Starwright's word types. That means thousands of words per theme, no
hand-made lists, and nothing borrowed. **(built)** `tools/wordnet_themes.py` writes
`assets/themes.txt` (each category's words, counting a word when one of its two most common senses is in it), and
a pink tab on the word bar shows when the word counts. The bonus adds to other percentage boosts. (Benchmark
counterpart: per-chapter ×2 word lists.)

### 4c. Act I — Dusk

| Ch | Region | Bonus words | Introduces | Fights | Elite | Boss → reward |
|---|---|---|---|---|---|---|
| 1 | The Dimming Shore | Sky and shore (noun.object) **(built)** | the basics, all five hazards, charms, bonus words | Gloomwisp, Murk Moth, Brine Lurker, Rust Owl, Cinder Jackal | — | **The Lampless King** → Brass Spurs |
| 2 | Saltmarsh Reach | Growing things (noun.plant) | elites, Regrowth | Reedling, Bog Lantern, Mire Toad | Old Snapjaw (Mire Toad, Thick Hide 4) | **The Marsh Mother** → Painter’s Ledger |
| 3 | Lanternfair | Food and drink (noun.food) | Pilfer (item theft), hazards fading | Pocket Imp, Wax Wraith, Fair Lantern | The Fair's Pickpocket (Pocket Imp, Pilfer ×2) | **The Candlemonger** → Tansy |
| 4 | Old Mill Road | Made things (noun.artifact) | Wind Up (telegraphed big hit) | Grist Golem, Scarecrow Husk, Mill Wisp | Millrace Golem (Grist Golem, Steadfast) | **The Millstone Giant** → Vesper Chime |
| 5 | Ember Heath | Weather and fire (noun.phenomenon) | Scorch (hero ailment) | Ember Hare, Smoldering Husk, Heath Jackal | Heath Blaze (Ember Hare, Flurry 3) | **The Cinder Matriarch** → Steady Brooch |
| 6 | Barrow Downs | The body (noun.body) | Daze, Harden | Barrow Shade, Tomb Beetle, Thornback Badger | The Barrow Brock (Thornback, Enrage 6) | **The Barrowwight** → Prism Chain |
| 7 | The Lighthouse | set piece | Snuff and escape timer | — | — | **Wick, the Lamplighter Moth** (trial) → Lantern Moth |
| 8 | Owlery Wood | Creatures (noun.animal) | Shadow and Flurry | Night Owlet, Hedgerow Badger, Mossling | Old Hoot (Night Owlet, Shadow 3) | **Moonhorn** → Cloud Cap |
| 9 | Whispering Gorge | Speaking words (verb.communication) | Echo (hits back a share of your word) | Gorge Echo, Gorge Shade, Gate Sentinel | The Long Echo (Gorge Echo, Regrowth) | **The Gorge Choir** → Clear Mirror |
| 10 | The Dusk Gate | Time (noun.time) | two-phase finale | Gate Warder, Dusk Wraith, Iron Beetle | Gatekeeper (Gate Sentinel, Thick Hide 5) | **The Dusk Warden** (2 phases) → Bottle Rack |

### 4d. Act II — Midnight **(built)**

Built as planned, with these differences: the chapter 12 fights are a Spore Bat (a re-ranked Hush Bat) and the Mine
Wight; re-ranked creatures take new names (Fen Heron, Silt Rimeling, Briar Knight, Belfry Bat, Deep Wight, Mine Rook,
Pit Eel, Lake Eel, Lake Heron, Tower Gargoyle, Spire Acolyte, Spire Knight); the Rookery uses Speaking words; and
Sir Thistle and the Spire Warden take the "Barbs 4" and "Harden + Regrowth" kits. Stats and patterns are in
[DESIGN.md](DESIGN.md) and `logic/ActTwo.kt`.

| Ch | Region | Bonus words | Introduces | Fights | Elite | Boss → reward |
|---|---|---|---|---|---|---|
| 11 | The Deepwood | Moving words (verb.motion) | Mute (no items) | Hush Bat, Night Heron, Bramble Knight | Hush Matron (Hush Bat, Mute 3) | **The Antlered Hush** → Briar Fang |
| 12 | Glowcap Hollows | Matter (noun.substance) | Blight (spreading hazard) | Glowcap Shambler, Hush Bat, Mine Wight | The Glowcap Herald (Shambler, Blight 3) | **The Mycelial Crown** → Stone Script |
| 13 | The Frost Fen | Change words (verb.change) | Rime and Freeze, Chill | Frost Lynx, Rimeling, Night Heron | Hoarfang (Frost Lynx, Steadfast) | **The Rime Widow** → Lark Mentor |
| 14 | Sunken Bellhall | Sense words (verb.perception) | tide rhythm boss | Drowned Bellringer, Lamp-eater Eel, Rimeling | The Deep Ringer (Bellringer, Mute + Brace) | **The Bell Below** → Wayfarer’s Ledger |
| 15 | Thicket of Thorns | Touch words (verb.contact) | Barbs (reflect) | Bramble Knight, Thorn Sow, Glowcap Shambler | Sir Thistle (Bramble Knight, Barbs 4) | **The Briar Duke** → Spring Scroll |
| 16 | Moth Cathedral | Feelings (noun.feeling) | Deaf to (a word type) | Moth Acolyte, Hush Bat, Spire Gargoyle | The Censer Moth (Acolyte, Mend 10) | **The Moth Abbess** → Prism Staff |
| 17 | The Rookery | set piece | sequence boss | — | — | **The Rook Parliament** (5 rooks in a row) → Moss Fox |
| 18 | The Weeping Mines | Making words (verb.creation) | Pilfer (star theft) | Mine Wight, Rook, Lamp-eater Eel | The Ore Wight (Mine Wight, Thick Hide 5) | **The Foreman of Rust** → Well Atlas |
| 19 | The Starless Lake | Places (noun.location) | Babble (vowel swap) | Still Water, Lamp-eater Eel, Night Heron | The Undertow (Still Water, Siphon ×2) | **The Lake That Drinks Stars** → Twin Key |
| 20 | Midnight Spire | Shapes (noun.shape) | Deaf-to that switches by phase, Blank Page drop | Spire Gargoyle, Moth Acolyte, Bramble Knight | The Spire Warden (Gargoyle, Harden + Regrowth) | **The Night Mother** (2 phases) → Anchor Script |

### 4e. Act III — Before Dawn (planned)

| Ch | Region | Bonus words | Introduces | Fights | Elite | Boss → reward |
|---|---|---|---|---|---|---|
| 21 | The Cloud Stair | Weather (verb.weather + noun.phenomenon) | Enrage | Stormkite, Starling Swarm, Brass Seraph | Squall Kite (Stormkite, Enrage 5) | **The Thunderhead** → Clock Engine |
| 22 | Clockwork Observatory | Measures (noun.quantity) | Still (charms off) | Brass Seraph, Gearmite, Page Golem | The Orrery Guard (Seraph, Still 3) | **The Astronomer Engine** (only feels words with the letter it names each turn) → Thorn Relic |
| 23 | The Ashen Orchard | Eating words (verb.consumption) | Smolder (burning column) | Ash Dryad, Cinder Owl, Gearmite | The Charcoal Elder (Ash Dryad, 2 smolders) | **The Ash Orchardist** → Lantern Keeper |
| 24 | Comet's Wake | Contest words (verb.competition) | Spellbind (telegraphed lost turn) | Comet Hound, Stormkite, Starling Swarm | Tailfire (Comet Hound, Flurry 3) | **The Comet Hound Alpha** → Sky Helm |
| 25 | The Falling Star | Events (noun.event) | glass-cannon boss | Ink Phantom, Brass Seraph, Comet Hound | The Burning Page (Ink Phantom, Scorch) | **The Falling Star** (20 HP, Thick Hide 6, huge hits) → Lexicon Seal |
| 26 | The Sky Road | Owning words (verb.possession) | item and star theft together | Gearmite, Void Moth, Page Golem | The Toll Keeper (Gearmite, Pilfer + Barbs) | **The Road Warden** → Lexicon Case |
| 27 | The Mirror Sky | set piece | mirror boss | — | — | **The Hollow Wren** → Glass Crow |
| 28 | The Unwritten Archive | Thinking words (noun/verb.cognition) | no word twice | Ink Phantom, Page Golem, Void Moth | The Blank Librarian (Page Golem, Babble) | **The Unwritten** (a word you've cast against it does nothing) → Twin Crown |
| 29 | The Last Constellation | People (noun.person) | star-eating | Eclipse Serpent, Dawnless Herald, Void Moth | The Herald of Ends (Herald, Spellbind) | **The Star-Eater** → Supply Case |
| 30 | The Hollow | — | three-phase finale | — | — | **The Hollow** (§5c) → Trail Trophy |

---

## 5. Enemies

### 5a. Moves (patterns repeat, as now; intent shows the next one)

Existing: Strike, Flurry, Hollow, Root, Drift, Shadow, Lure, Thorn, Brace, Siphon. New:

| Move | Effect | Intent text |
|---|---|---|
| Wind Up | nothing now; its next attack deals ×2 (shown as "Gathering…" a turn ahead) | Wind Up |
| Scorch N | Wren is Scorched (§6b) | Scorch 6 |
| Daze | Wren's next word −40% | Daze |
| Mute N | Wren can't use items for N turns | Mute 2 |
| Still N | Wren's charms (and familiar) do nothing for N turns (Act III) | Still 2 |
| Mend N | heals itself N | Mend 8 |
| Harden N | Thick Hide 5 for N turns | Harden 2 |
| Barbs N | for 2 turns, each word Wren casts costs her N HP | Barbs 3 |
| Pilfer | takes one item (the most plentiful), or a celestial tile in Act II+ (it becomes plain) | Pilfer |
| Blight / Rime / Freeze / Smolder | places those hazards (§6a) | Blight 2 tiles |
| Babble N | turns N vowels into consonants, or the reverse when vowels are scarce | Babble 3 |
| Spellbind | bosses only; Wren skips her next turn. Shown one turn ahead; Clarity Salt or a Quiet Bell stops it | Spellbind |

### 5b. Traits (passives, listed on the enemy's info card)

| Trait | Effect |
|---|---|
| Thick Hide N | words shorter than N letters deal half |
| Regrowth N | heals N at the end of its turn |
| Weak to *theme* | that theme's words deal ×2 (on top of none for the region: the larger applies) |
| Fears *letter* | words containing that letter deal +50% (a puzzle hint) |
| Deaf to *nouns / verbs / adjectives* | those words deal half |
| Steadfast | Hush halves its next hit. Comet still freezes it |
| Enrage N | from turn N its hits deal +50% |
| Echo | after each word, its next attack adds 25% of that word's damage |

### 5c. Boss formats

| Format | Where | How it plays |
|---|---|---|
| Big bar | most bosses | patterns of 5–7 moves, 1–2 traits |
| Companion trial | Wick (ch7) | Wick never hurts Wren. It snuffs celestial tiles and lays hazards, and escapes after 8 turns. Win the race to earn Lantern Moth |
| Tide rhythm **(built)** | The Bell Below (ch14) | High and low tide alternate each turn, starting high. At high tide it has Thick Hide 6; at low tide it's exposed (+25%). A Moon tile cast at high tide pulls the tide out for that word (it only ebbs, never floods, so it never punishes) |
| Sequence **(built)** | The Rook Parliament (ch17) | five rooks back to back with no heal. Built as one health bar in five equal parts (320 HP, about ten reference turns, softer hits than regulars): damage past a rook carries on to the next, which can skip a rook. Each is Deaf to a different word type; with only three types, the fourth has Thick Hide 5, and the last (the Speaker) is deaf to nouns with Regrowth 3 |
| Phases **(built)** | ch10, ch20 | at 50% HP the boss changes pattern and gains a trait (shown with a short scene). Generalized to any number of stages, which the Parliament uses |
| Puzzle | The Astronomer Engine (ch22) | each turn it names a letter; only words containing it hurt. A drawn constellation shows which letters are coming |
| Glass cannon | The Falling Star (ch25) | 20 HP, Thick Hide 6, hits for 35% HP each turn. A race to land one long word |
| Mirror | The Hollow Wren (ch27) | wears copies of Wren's charms. Each turn it casts the word Wren cast last turn back at her (at 50%). Short words are safe and long ones are punished, so alternate |
| No repeats | The Unwritten (ch28) | a word you've already cast against it does nothing, so vocabulary is the resource |
| Finale | The Hollow (ch30) | three phases: (1) Thick Hide 4; (2) Thick Hide 5 and Still; (3) "the last names": it eats a celestial tile each turn, and words made only of letters from the board's celestial tiles deal ×2 |

### 5d. Species

Stats come from the curves in §3b: `HP = role HP × kind factor` (grunt 0.85, skirmisher 0.8, bruiser 1.2,
caster 1.0). The same species reappears in later chapters re-ranked (bigger numbers, one more trait), the way
the benchmark re-ranks its creatures. Each new species needs a drawing in `ui/art/Art.kt` style.

| Act | Species (kind) | Pattern (repeats) |
|---|---|---|
| I | Reedling (grunt) | Strike · Root 2 for 2 · Strike |
| I | Bog Lantern (caster) | Lure · Siphon · Strike |
| I | Mire Toad (bruiser) | Strike · Hollow 2 · Strike · Brace |
| I | Pocket Imp (skirmisher) | Flurry 2 · Pilfer · Flurry 2 |
| I | Wax Wraith (caster) | Drift 3 · Strike · Siphon; Weak to fire (noun.phenomenon) |
| I | Grist Golem (bruiser) | Wind Up · Strike · Brace |
| I | Scarecrow Husk (grunt) | Strike · Brace · Strike; Weak to fire |
| I | Ember Hare (skirmisher) | Flurry 3 · Scorch · Strike |
| I | Barrow Shade (caster) | Thorn 2 · Siphon · Daze |
| I | Tomb Beetle (bruiser) | Harden · Strike · Strike |
| I | Night Owlet (skirmisher) | Shadow 2 · Flurry 2 |
| I | Thornback Badger (bruiser) | Thorn 2 · Strike · Strike |
| I | Gorge Echo (caster) | Strike · Daze · Strike; Echo |
| I | Gate Sentinel (bruiser) | Harden · Wind Up · Strike |
| II | Hush Bat, Night Heron, Bramble Knight, Glowcap Shambler, Mine Wight, Frost Lynx, Rimeling, Drowned Bellringer, Lamp-eater Eel, Thorn Sow, Moth Acolyte, Rook, Still Water, Spire Gargoyle | built from Act II's moves: Mute, Blight, Rime, Freeze, Barbs, Babble, Pilfer (stars) and the Deaf-to and Steadfast traits **(built: 14 species and 10 bosses, 24 drawings)** |
| III | Stormkite, Starling Swarm, Brass Seraph, Gearmite, Page Golem, Ash Dryad, Cinder Owl, Comet Hound, Ink Phantom, Void Moth, Eclipse Serpent, Dawnless Herald | Act III's moves: Still, Smolder, Spellbind, Enrage, plus re-ranked earlier kits |

Acts II and III get full pattern tables when each act is built. Writing them now would fix numbers before
Act I has been playtested.

---

## 6. Hazards and ailments

### 6a. Hazards (tile states)

**Built.** Tile hazards generally last three player turns. Root has a move-specific timer.
Freeze lasts six turns unless thawed. Direct hazards target only clean plain tiles.

| Hazard | Effect | Campaign placement |
|---|---|---|
| Hollowed | No power, celestial effect, or forging length | Act I fundamentals |
| Rooted | Cannot be selected | Act I fundamentals |
| Drifting | No power or celestial effect. Warps to a less common letter each turn. Counts as one for forging. | Act I fundamentals |
| Thorned | Costs 4% max HP when spent | Act I introduces the HP trade |
| Shadowed | Source and adjacent tiles give zero power, attack length, forging length, and celestial effects | Single-source introduction at the Lighthouse, then broader use in later fights |
| Luring | Costs 4%, 8%, or 16% max HP. Bursts for the last price if it expires unused. | Act I introduces the deadline |
| Blighted | Costs 4% max HP when spent. Each surviving source can infect one plain neighbor each turn. Copies start spreading next turn and share the source’s expiry. | Single-source casts teach it in Glowcap Hollows, while the Night Mother can start two sources |
| Rimed | Spending it replaces all adjacent letters outside the word, including hazards and unspent celestial tiles | Frost Fen teaches the trade-off |
| Frozen | Locks a plain tile for six turns. Using a neighbor or Lantern Oil thaws it. | Fen Heron introduces it before the Rime Widow |
| Smouldering | Moving column threat. Hollow the tile below, including celestials, and Scorch Wren on reaching the bottom. See the rules in DESIGN.md. | Available in Debug, planned for Act III |

HP costs use max HP, round up, and go through ward. The tile costs cannot finish Wren.
The enemy hit attached to a hazard move still deals its own listed damage. See
[gear interactions](GEAR_REWORK.md#hazard-follow-up) for resistance and purification.

One-off board tricks (not states): **Babble** (vowel ↔ consonant), **Pilfer** (celestial tile → plain) and
**Snuff** (Wick's trial: a celestial tile loses its star).

### 6b. Hero ailments (new; shown as chips in the top bar, like Ward)

| Ailment | Effect | Ends |
|---|---|---|
| Scorched N | at the start of your turn, take N, then N halves (stops below 1) | runs out, Lantern Oil |
| Dazed | your next word deals −40% | the next word, Lantern Oil |
| Muted N **(built)** | no items for N turns | count, Lantern Oil (usable while Muted) |
| Stasis N **(built)** | charms and the companion do nothing for N turns | count, or purification |
| Stunned **(built)** | lose one turn, then Steady for two | the lost turn. Ward, Clarity Salt, Halo or Steady prevents it |
| Petrified **(built)** | lose two turns at half damage, then Steady | the lost turns. Same prevention |
| Venom N **(built)** | N damage every turn. Repeats add turns, up to six | count, or purification |
| Wounded N **(built)** | N damage, +2 each turn | spending a shining tile, or purification |
| Hexed **(built)** | 12% max HP, due three turns after a hexed letter is used | purification before it comes due |

### 6c. Enemy statuses Wren can cause

| Status | From | Effect |
|---|---|---|
| Burn | Flare | Damage before each of the next three enemy turns |
| Poison | Star | 1 damage before each of the next two enemy turns |
| Bleed | Briar Fang, Thorn Relic | Damage before the next two enemy turns |
| Moon veil **(built)** | Moon tiles | its damage is halved for two turns |
| Frozen **(built)** | Comet tiles | loses one turn and any wind-up |
| Hushed **(built)** | Lark Mentor | it skips its next move (Steadfast: −50% instead) |

---

## 7. Celestial tiles and overkill

### 7a. Celestial tiles **(built)**

A word with an effective length of 6 or more forges one celestial tile on a random replacement
letter. B/C/F/H/M/P add ¼, V/W/Y add ½, J/K add ¾, X/Z add 1, and Qu adds 1¾
to the tile count. The total rounds up. Equipped
charms never change which tile is forged. Celestial tiles survive New letters and carry into the next battle.
Enemy hazards target plain tiles first.

| Tile | Effective length | Damage bonus | Effect |
|---|---:|---:|---|
| Star | 6 | +15% | Deals 1 lingering damage on each of the next two enemy turns |
| Nebula | 7 | +20% | Heals 12% of Wren's max HP |
| Moon | 8 | +30% | Halves enemy damage for two turns |
| Comet | 9 | +25% | Freezes the enemy for one turn, cancelling its shown move and wind-up |
| Flare | 10 | +35% | Burns the enemy over its next three turns |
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

### 7b. Overkill **(built)**

A word that deals at least 8 HP beyond the enemy's remaining HP awards a second celestial tile.
| Grade | Excess HP | Forges |
|---|---:|---|
| Overkill | 8 | Star |
| Outshine | 13 | Nebula |
| Eclipse | 21 | Moon |
| Starfall | 33 | Comet |
| Solar Flare | 45 | Flare |
| Corona | 61 | Halo |
| Supernova | 81 | Meteor |

The result and Cast inspection show the current grade and the next threshold.

### 7c. Pre-cast feedback **(built)**

While a valid word is being spelled:
- The **damage badge** adds the tier's call-out word from Brilliant up and pulses faster with each tier. The
  word bar glows in the tier's color, with a haptic tick when a tier is crossed.
- **Wren charges**: her staff rises, the star swells and brightens in the tier's color, and motes orbit it
  (more per tier).
- **The enemy's health bar previews the hit**: the part the word would take blinks.
- **Lethal** (the word would finish it): the enemy trembles, shrinks back and sweats. A **Finish** tag sits on
  its bar, and the Cast button reads "Finish: WORD".
- **Overkill**: the tag names the grade and the star it will forge ("Eclipse ✦ Moon"). The enemy cowers
  harder, and the Cast button reads "Overkill: WORD".

---

## 8. Campaign supplies **(built)**

Supplies are available whenever stocked and do not end the turn. Several potions can be
used on a turn. Ember Vial cannot stack with itself.

| Item | Effect | Carry | Source |
|---|---|---:|---|
| Dewdrop | Heals 8 HP before charm bonuses | 10 | Starting stock, drops, Tansy, Meteor |
| Ember Vial | Next word deals +25% damage | 10 | Starting stock, drops, Meteor |
| Lantern Oil | Clears Wren’s ailments and all unsealed hazards. Works while Muted. | 10 | Starting stock, drops, Meteor |
| Blank Page | Turns a plain tile you choose into an Aurora | 2 | Night Mother drop in Chapter 20 |

Enemy-specific drop weights and fair dice govern supplies. Former utility drops convert
into the core supplies on new expeditions. Suspended expeditions keep their previous supply rules.

---

## 9. Charms and progression **(built through Act II)**

Wren starts with Trail Ration and two charm slots. Each chapter guardian awards one piece
of equipment after the first win. Companions have a separate slot, first opened by
recruiting Tansy in Chapter 3. Upgrades replace their predecessors. Equipment earned
in a chapter is available at the next departure. Existing clears are credited toward the
new catalog. Achievements and elite seals remain records.

| Chapters | Guardian rewards in order |
|---|---|
| 1–10 | Brass Spurs, Painter’s Ledger, Tansy, Vesper Chime, Steady Brooch, Prism Chain, Lantern Moth, Cloud Cap, Clear Mirror, Bottle Rack |
| 11–20 | Briar Fang, Stone Script, Lark Mentor, Wayfarer’s Ledger, Spring Scroll, Prism Staff, Moss Fox, Well Atlas, Twin Key, Anchor Script |
| 21–30 (planned chapters) | Clock Engine, Thorn Relic, Lantern Keeper, Sky Helm, Lexicon Seal, Lexicon Case, Glass Crow, Twin Crown, Supply Case, Trail Trophy |

Act III's entries are in the catalog. The final reward, Trail Trophy, still needs a scored
replay mode. See the [equipment baseline](GEAR_REWORK.md) for upgrade and migration details
and the [hazard follow-up](GEAR_REWORK.md#hazard-follow-up) for purification, ailments,
and Hollow and Root resistance.

---

## 10. Progression: XP, levels, ranks

- **XP per first win** at chapter *c*: regular `10 + 3 (c − 1)`, elite ×2, boss ×4, finale ×6. Replays give 50%.
- **XP to reach level L**: `42 × (L − 1)^1.6`, rounded to 10: L2 40 · L5 390 · L10 1,410 · L13 2,240 · L20 4,670 ·
  L26 7,240 · L30 9,190 · L35 11,850 · L40 14,760. First clears alone reach about L13 by chapter 10, L26 by
  chapter 20 and L40 at the finale; replays get there sooner.
- **Level-up rewards** repeat every three levels:
  - L ≡ 1 (mod 3), **Vigor**: +5 max HP and a full heal (50 → 115).
  - L ≡ 2 (mod 3), **Focus**: +4% word damage (+52% at L40).
  - L ≡ 0 (mod 3): **Guard +1** on even multiples of 3 (L6, 12, …, 36; max 6); **Moonlight +2** (starting
    ward) on the odd ones (L3, 9, …, 39).

  (Benchmark counterpart: a heart / offense / defense cycle.)
- **Ranks**, 40 levels in 10 titles. Nine titles of four grades (I–IV) cover levels 1–36: Errand-runner,
  Wick-trimmer, Lamplighter, Ink-mixer, Chart-copier, Apprentice Cartographer, Journeyman Cartographer,
  Cartographer, Sky-reader. Master Cartographer I–III covers 37–39, and level 40 is **Starwright**.
- Wren is still fully healed after every win in the campaign. The challenge is per fight; attrition belongs to
  Run mode.

---

## 11. Achievements to add

The reward column records older proposals. The current equipment roster only unlocks through guardian victories (§9).

Existing ladders stay. Additions, each with four tiers unless noted:

| Achievement | Measure | Tiers | Reward |
|---|---|---|---|
| Outshine | best overkill grade reached | Overkill / Outshine / Eclipse / Starfall / Solar Flare / Corona / Supernova | — |
| One Fell Word | wins in a single word | 1 / 5 / 15 / 40 | — |
| Echoes | words in a row starting with the same letter | 3 / 5 / 8 / 12 | — |
| Theme Reader | bonus-theme words cast | 10 / 50 / 150 / 400 | — |
| Slow Burn | enemies finished by Scorch | 1 / 10 / 25 / 60 | Ember Fox Kit (Gold) |
| Grammarian | noun, verb, adjective on three turns in a row | 1 / 5 / 15 / 40 | — |
| Constellations | chapters relit | 10 / 20 / 30 + every elite | — |
| Familiar Friend | familiar actions | 25 / 100 / 300 / 800 | — |

---

## 12. Modes

| Mode | What | When |
|---|---|---|
| Campaign | the 30 chapters | — |
| Replay | cleared battles for XP (50%), items and a score | after a chapter is cleared |
| Trials | the act's bosses back to back, no healing between, items limited | after each act |
| Daily board | one seeded board and enemy for everyone; best single word and fewest turns | any time |
| **Run mode** | the roguelike (§13) | after Act I |

---

## 13. Run mode (roguelike, later)

**Inspirations.** From *Slay the Spire*: the act map with branching paths, health that carries between fights,
and a reward pick after each fight. From *Word Play* (Mark Brown's spelling roguelike): the tile bag is your
deck, and you add letters and special tiles to it while modifiers stack into a build. Word Play is score-attack;
Starwright keeps its battles and enemies, and borrows the run structure and the bag.

**Shape of a run** (35–50 minutes):
- **3 acts** (Dusk, Midnight, Before Dawn), each a branching star chart of about 15 nodes ending in one of three
  act bosses. The boss is shown from the start so the route can prepare for it.
- **Nodes:**
  - **Battle**
  - **Elite** (marked)
  - **Lamp Post**: rest for 30% HP, or upgrade a tile or charm
  - **Peddler**: buy items, charms and bag services for Glimmer
  - **Omen**: a short story choice with a trade-off
  - **Fallen Star**: a free charm
  - **Observatory**: a Word-Play-style score round. Three words on a fixed board against a target; the reward
    scales with the score
- **Health carries over** between fights and only Lamp Posts, some Omens and act ends restore it. This is the big
  difference from the campaign and where run tension comes from.
- **Glimmer** (currency) comes from fights. Overkill grades pay extra, so the overkill mechanic becomes economy.

**The letter bag (the deck).**
- The board draws from a **bag of about 40 tiles** instead of from letter weights. Drawn tiles go to a discard
  pile, and the bag reshuffles when empty. The top bar shows "Bag 23 / 40".
- **Rewards and services change the bag:**
  - add a letter (pick 1 of 3, sometimes pre-starred)
  - remove a letter (thin out the Qs, or the spare Es)
  - **upgrade** a letter: it becomes a permanent celestial tile, for example a Star S, or a Meteor E
  - **engrave** a letter with a small rule, for example "this R counts as two letters for length"
- Because only the letter *source* changes, every turn is still played the normal way. In code,
  `Board.refill` takes a `LetterSource`: weights in the campaign, the bag in runs.

**Other run rules:**
- **Charms** are relics: 5 slots in runs; when full, a new one replaces one you pick. The campaign's charms
  plus run-only charms that hook the bag ("the first tile drawn each turn is Star").
- **Items** are potions: a 3-slot satchel, same items, one per turn.
- **Rewards after a fight:** choose one of a letter, an item or Glimmer. Elites add a charm choice and bosses a
  rare charm.
- **Eclipse levels 1–15** (the ascension ladder), each adding one rule: elites gain a trait, less healing, more
  hazards, a starting curse tile in the bag, bosses with an extra phase, and so on.
- **Meta-progression unlocks variety, not power:** new charms, letters, Omens and characters join the pools.
- **Daily Run:** one seed for everyone, with a fixed character.

**Code reuse:** `BattleEngine`, enemies, items and charms are shared. New: `RunState` (map, HP, bag, charms,
satchel, Glimmer, seed), the map screen, reward screens and the Peddler.

---

## 14. Playable characters

**How different can they be without changing the turn?** Quite different. The turn is "spell one word, cast
it, the enemy answers", and that can stay fixed while characters differ in what makes a word *good* and in what
carries between turns. There are six levers, roughly from cheapest to dearest:

1. **What scores:** length, rare letters, word types or letter patterns.
2. **A meter that carries across turns:** momentum, charge, stacks.
3. **The letter source:** each character's starting bag (runs) or letter weights (campaign).
4. **Defense style:** ward, healing, thorns, dodging.
5. **One signature action:** a second button with a clear cost (HP, the turn, a meter).
6. **Own pools** (the *Slay the Spire* model): a starter charm plus a character-only set of charms and
   letters, on top of the shared ones.

Four characters, all using the same battle screen:

| | **Wren**, star-cartographer | **Bram**, lettersmith | **Mira**, tidecaller | **Pell**, archivist |
|---|---|---|---|---|
| Fantasy | long words forge stars | heavy, rare letters | rhythm and momentum | grammar and knowledge |
| HP | 50 | 65 | 45 | 50 |
| What scores | length (as now) | power-3+ letters +1 power each; short heavy words (QUIZ, JINX) are strong | any word keeps the rhythm going | each word type does something different |
| Meter | — | **Heat** +1 per rare letter used; at 5, the next word's letters all count as power 5 | **Tide**: +1 per word cast (max 5), +8% damage per Tide; using New letters or being hit for 25%+ HP drains it. At 5 the next word strikes twice | **Sentence**: a noun, then a verb, then an adjective in a row → the third word +100% and a 10% heal |
| Signature action | **Temper** (costs the turn): two tiles you pick gain +1 power for good | — | **Ebb** (free, once per battle): reset Tide to gain ward = 4 × Tide | **Annotate** (free, once per turn, costs 3 HP): reveal the enemy's next 3 moves and mark one of its weak letters |
| Defense | ward from Halo | Guard 2 from the start | Moon tiles twice as common | nouns ward 5 |
| Own star | — (has all four) | **Forged** (+3 power, no effect) | **Riptide** (a Moon that also Chills) | **Marginal** (+1; the word counts as every type) |
| Bag | balanced | more J, K, X, Z, Qu; fewer vowels | many vowels and S, T, R | balanced, plus 2 Auroras |

**Recommendation:** introduce characters **in Run mode first**. There they only need a bag, a starter charm, a
meter, about 10 own charms and a portrait. Campaign support would mean a story and dialogue for 135 battles per
character. Once a character proves fun in runs, it could get a campaign side story of a few chapters.

---

## 15. Build order

Completed rows describe their original releases. The current supply, equipment, and celestial rules are in §§7–9.

| Phase | Contents | Notes |
|---|---|---|
| 0 | Overkill grades, pre-cast feedback, charge and dread animations | **built** |
| 1 | Rules groundwork: hazard fading, one item per turn, targeted items, drop chances, XP/levels/ranks, Guard, act/chapter/elite data, playable-board check | **built**, plus items refunded on a loss and XP backfilled for old saves. Elite map nodes wait for the first elite (phase 3); Story difficulty is still to do |
| 2 | Bonus-word themes | **built**: `assets/themes.txt` from `tools/wordnet_themes.py` (WordNet 3.1, two most common senses), 26 themes defined in `logic/Themes.kt`, chapter 1 uses Sky and shore; word-bar tab, map line, hints |
| 3 | Act I chapters 2–10: 14 species, new moves, Scorch/Daze, Clarity Salt, Starseed, 8 charms, familiars (Wick) | **built: Act I is complete (10 chapters, 47 battles, 31 enemy looks).** Chapters 8–10 add owls, Echo enemies, the two-phase Dusk Warden, Echo Shell, Glass Needle and the first upgrade (Starling Wing). Earlier notes: Built: multi-chapter campaign (progress, map tabs, optional elites), every Act I move and trait, Scorch and Daze, Clarity Salt, Starseed, the 40% hit cap, and chapters 2–6 complete (16 drawings, stories, Twin Bell, Gardener's Gloves, Moon Shell, Tinder Box with enemy burns, Hourglass). The ch6 elite is the Barrow Brock (badger art) rather than a hound. Chapter 7 built too: Wick's companion trial (Snuff, an 8-turn escape timer, recruit-not-dissolve), the familiar system and Wick. Next: chapters 8–10 and the two-phase finale |
| 4 | Act II | **built: Act II is complete (10 chapters, 46 battles, 24 new drawings).** Mute, Blight, Tether (since replaced, §16b), Barbs, Babble, star theft, Deaf-to; the tide-rhythm Bell Below, the Rook Parliament sequence (stages generalized from phases), the two-phase Night Mother; Flare/Comet/Nebula stars, the Quiet Bell, Pip, 6 base charms and 4 upgrades; call-outs scaled by chapter; per-act map tabs; the stage-aware dialogue portrait |
| 4b | 4 × 4 board | **built**: 4 × 4 is the standard board, 5 × 4 an option for new battles (Debug screen until there's a settings screen). Enemy HP rescaled to the 4 × 4 reference curve (§3b), hazards a fifth smaller, Mend/Regrowth/Brace ×0.8, letter rules for 16 tiles, `tools/balance_sim.py` gained the search model and `--board` |
| 4c | Redesign, chapter 1 slice | **built** on `redesign-ch1`: the UI polish canvas's battle screen (letter plates, word bar, the painted strip as the stage), Wren's animation rig (idles by health, six cast choreographies, reactions, ailments, battle beats), the chapter 1 strip and creature portraits as SVG assets, the battle-to-battle walk and the relight, the Star Chart map, and the Charms / Bestiary / Logbook codex. Telegraphed hazards (since removed, §3b) and the rebalance above. Fredoka and Nunito |
| 4d | Board redesign (§16) | static board and shuffle preview, four new hazards, celestial tile names. **Built**, enemies retuned (§3b). Done before phase 5, because Act III's hazards build on fixed positions |
| Equipment and celestial rework | Effective length, overkill, Aurora, and guardian rewards | **Built** for Acts I–II. Act III reward entries are defined. See §§7–9. |
| 5 | Act III | Still, Smolder, Spellbind, Enrage; puzzle, glass-cannon, mirror and finale bosses |
| 6 | Run mode MVP: one act, map, persistent HP, letter bag, rewards | `LetterSource` refactor first |
| 7 | Characters in Run mode; Eclipse levels; Daily Run | |

**Save format.** Every phase adds fields. `BattleSave`, `Board.encode` (new star kinds), `Stats` and the
loadout need version tags and tolerant decoding, as they have now.

---

## 16. Board redesign: static tiles, new hazards, celestial tiles (built)

Decided on 2026-12-14, after hazards stopped being telegraphed (§3b). The aim is hazards that put pressure on the
board and on Wren, and get in the way of spelling less. The details that were still open were settled the same day, so
everything in 16a–16d is **decided** except the list of ideas at the end of 16d. 16a–16c are **built**, and
[DESIGN.md](DESIGN.md) describes them as they play. The targeting aid in §16d remains a separate idea.

### Tile display rework (built)

[Celestial immunity](DESIGN.md#celestial-immunity-and-plate-display)
supersedes the earlier targeting and adjacency rules in this plan. Celestial tiles block direct placement,
Freeze and Blight infection. Shadow drain, Rime shattering and Smouldering from above still affect them.
Frozen normally lasts much longer than Rooted, with early thaw available by spending a neighbor. Snuff and theft remain available to
enemies. Smouldering is available in Debug ahead of Act III.

### 16a. Static board

**Decided**
- Tiles stay where they are. The free Shuffle, which really moves them, goes away.
- Spelling stays any-order: a word can use any tiles, wherever they sit. Position matters only for tile effects,
  never for which words can be spelled.
- A **shuffle preview** replaces Shuffle. It rearranges the board temporarily, to help spot words, and has to be
  undone before a word can be cast.
- It must be obvious that the real board hasn't moved, and how the word will affect it.
- Every tile keeps its own modifiers and rules in the preview. A rooted tile can't be selected there either. Each
  preview tile *is* one real tile, so with two copies of a letter it's always clear which one is in the word.

**Why:** with any-order spelling and a free, unlimited shuffle, players can reroll positions until they suit them.
Effects that depend on position would be meaningless, or would reward pressing Shuffle over and over.

**How the preview works (decided)**
- **Look:** the preview is a sketch of the board (dashed outlines, darker backdrop, a "Preview" label), so it never
  depends on color alone. A small map of the real board lights up the squares the word uses.
- **Going back:** Cast reads "Back to board" during the preview. Tiles fly back to their squares and the word stays
  selected, so the player sees where it really sits before casting.
- **Cost:** free and unlimited. Pressing again rearranges the preview again.
- **Position effects** (what a tile will hit or clear around it) are outlined only on the real board.
- Using an item that targets tiles returns to the real board first.
- First use shows a one-line tip: "Preview only. Your tiles stay where they are."
- New letters is unchanged: it costs the turn and replaces plain tiles in their squares.

"Touching" below means up, down, left or right, as Blight already works.

**Forge placement.** A cast forges onto random replacement letters (§7a).
Overkill uses an available tile on the resulting board (§7b).

### 16b. Hazards after the board redesign

The current rules and campaign introductions are in §6a. The board preview highlights
Shadow’s reach, letters Rime would replace, and tiles the current word would thaw.
Shrouded and Tethered are retired.

### 16c. Celestial tile names

The current effects and forging rules are in §7. Nova belonged to an earlier proposal.

| Earlier name | Current name |
|---|---|
| Lit | Star |
| Moonlit | Halo |
| Tidal | Moon |
| Comet | Meteor |
| Kindled | Flare |
| Frostlit | Comet |
| Dewlit | Nebula |
| Aurora | Aurora |

New glyphs remain separate work.

### 16d. Owl's Eye Monocle, and ideas for later

**Owl's Eye Monocle** is a deferred concept outside the guardian reward roster. The proposal is to mark the tiles
a hazard will hit and reveal the next letter on Drifting tiles. Revisit both ideas in the hazard pass.

**Ideas a static board makes possible (not decided):** a bonus for using a whole row or column in one word; a tile that
clears its row; a long word that clears hazards touching it; fixed bonus squares; enemy moves with shapes ("Root a
column"); and a turn's immunity to Blight for fresh tiles, so that spending Blight's neighbors stops the spread.

### 16e. Building it **(built)**

- **Saves (done):** battles saved with shrouded (`S`) or tethered (`K`) tiles must still load, with those tiles as plain ones.
  Use new codes for the new hazards.
- **Balance bot (done):** it weighs Shadowed, Rimed and Frozen neighbors and Luring's clock.
- **Retune (done):** results in §3b.
- **Text:** the codex, bestiary, keywords, intents, charms and items, plus DESIGN.md **(done)**.

---

## Sources

- Research in this repository: [BWA2_core_logic.md](../../research/BWA2_core_logic.md),
  [BWA2_inventory.md](../../research/BWA2_inventory.md), [levels.csv](../../research/levels.csv),
  [treasures.csv](../../research/treasures.csv), [bestiary.csv](../../research/bestiary.csv).
- Word Play: [How I Made Word Play (GMTK)](https://gmtk.substack.com/p/how-i-made-word-play),
  [Steam page](https://store.steampowered.com/app/3586660),
  [GamesRadar](https://www.gamesradar.com/games/roguelike/word-play-is-a-spelling-roguelike-that-feels-like-the-final-boss-of-wordle-and-it-made-me-feel-like-an-angry-genius).
