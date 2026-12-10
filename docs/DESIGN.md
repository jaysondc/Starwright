# Starwright — design notes (v0.5)

Working title. An original word-battle RPG for Android phones and foldables.
All names, characters, art, enemies, items, charms, star tiles, achievements, dialogue, levels and numbers here are
designed for this game. Nothing is taken from any other game's files, data or content. The turn flow and feature
types (items, equipment, achievements, a codex) follow the conventions of the word-battle genre.

## Premise

The Hollow, a creeping dark, has been eating the names of the stars. You play **Wren**, an apprentice
star-cartographer. Every word Wren spells strikes the Hollow-touched creatures guarding each dark patch of sky.

## Battle

- **Board:** 20 letter tiles in a 5 × 4 grid, used in any order (no adjacency rule). `Qu` is one tile. Every board
  (new, refilled or redrawn) must spell at least 8 words, one of 5+ letters, from its selectable tiles; otherwise
  the new letters are drawn again (up to 6 draws).
- **Words:** 3+ letters from the ENABLE list (public domain). Word types (noun, verb, adjective) come from WordNet 3.1.
- **Turn:** Cast → the word's letters fly at the enemy → used tiles refill → the enemy takes its move.
- **Enemy intent:** the next move is shown above the enemy; enemies repeat their moves in order.
- **Hold for info:** hold (¼ second) or hover over any tile, item, button, enemy, health bar or the damage badge. Hints are
  short, one idea per line, with key terms color-coded by kind (star tiles in their tile colors, hazards in rose, ward and
  brace in pale blue, healing in mint, free actions in teal, turn-ending actions in coral) and numbers in bold. Terms
  that need explaining get a one-line glossary box under the card (beside it on wide screens). Obvious controls aren't
  explained. **?** shows how to play.
- **Tutorial prompt:** the empty word bar says "Tap letters to spell. Hold anything for info." until the first win.
- **Pause and resume:** in the background the battle waits, and it is saved after every step. Reopening the app, even
  after it was closed, continues exactly there: board, hazards, the half-spelled word, items, the line of dialogue, or
  the result card.
- **Leaving a battle:** **‹ Map** (or Back) mid-fight asks first. **Pause** keeps the battle exactly as it stands; the
  map shows it on a "Battle paused" card, and Resume (or the enemy's own card) picks it up again. The enemy's next
  turn waits while the question is open. **Run away** gives the fight up: Wren turns and sprints off, the enemy gets
  a parting line, Wren shouts one back, and the screen fades to the map. The board carries on to the next battle and
  items used stay used; nothing else is lost. Starting a different battle while one is paused asks before giving
  the paused one up. Once the battle is won or lost, ‹ Map just leaves.

| Button | Cost | Effect |
|---|---|---|
| Shuffle | Free | Rearranges the same tiles; the word being spelled is kept. Bottom row, beside New letters |
| Clear ✕ | Free | Puts the word's letters back |
| New letters | Your turn | Replaces every plain tile; star and rooted tiles stay |

### Letter power and damage

| Power | Letters |
|---|---|
| 1 | A E I O U N R S T L |
| 2 | D G H C M P B |
| 3 | F W Y V K |
| 4 | X J |
| 5 | Qu Z |

`damage = ceil(power sum × length multiplier × (1 + % boosts)) + flat bonuses − enemy brace` (never below 1).

| Length | 3 | 4 | 5 | 6 | 7 | 8 | 9+ |
|---|---|---|---|---|---|---|---|
| Multiplier | 1.0 | 1.25 | 1.5 | 1.85 | 2.25 | 2.7 | 2.7 + 0.5 per extra letter |

### Star tiles

Forged on random replacement tiles by long words. They survive Shuffle and New letters and carry into the next battle.
Enemy hazards target plain tiles first.

| Star | Forged by | Effect when used |
|---|---|---|
| Lit | 6 letters (and as the second star on 8+) | +2 power |
| Moonlit | 7 letters | +1 power; wards Wren against the next 6 damage |
| Tidal | 8 letters | +1 power; the enemy's upcoming move is washed away (it uses the next one) |
| Comet | 9+ letters | +2 power; the word strikes again for half its damage |

### Overkill

A finishing word that goes well past the enemy's last HP is graded against the enemy's **max HP** (and must be at
least 5 past). Each grade forges a star tile on the board, which carries into the next battle.

| Grade | Excess | Forges |
|---|---|---|
| Overkill | 25%+ of max HP | Lit |
| Outshine | 50%+ | Moonlit |
| Eclipse | 100%+ | Tidal |
| Starfall | 150%+ | Comet |

The grade is stamped under the damage call-out, named on the result card and counted in Records. Holding Cast
on a finishing word shows the grade and how much more the next one needs.

### Hazards

Every hazard fades after a countdown of your turns, shown on the tile: 3 unless the move says otherwise (roots set
their own). Using or replacing the tile, or Lantern Oil, ends it sooner (rooted tiles can only be cleansed).

| Hazard | Effect |
|---|---|
| Hollowed | Worth 0 power |
| Rooted | Can't be selected |
| Drifting | Letter changes each of your turns |
| Shrouded | Letter hidden until selected |
| Thorned | Using it costs Wren 2 HP (can't drop her below 1) |

### Items

Kept between battles. Using one doesn't end the turn, but only **one item per turn**. Defeated enemies drop items by
role: regulars 40% of the time (one item), bosses always (two). The chance is on its own fair die. Items used in a
battle you lose are given back.

| Item | Effect | Carry |
|---|---|---|
| Dewdrop | Restores 30% of max HP (15 at 50) | 5 |
| Ember Vial | Next word +40% damage | 4 |
| Lantern Oil | Cleanses up to 3 hazard tiles you pick, rooted ones too. With 3 or fewer hazards it takes them all at once; with more, the board enters a pick mode (hazards glow, the rest dim; picking the third cleanses at once, or tap Cleanse) | 4 |

### Charms (equipment, 3 slots, managed in the Codex)

| Charm | Effect | Earned by |
|---|---|---|
| Starling Feather | First word each battle +100% | First win vs Gloomwisp |
| Namer's Lens | Nouns +2 damage | First win vs Murk Moth |
| Dew Cup | Dewdrops heal 8 more | First win vs Brine Lurker |
| Iron Thimble | Each enemy hit −1 (min 1) | First win vs Rust Owl |
| Wayfarer's Quill | Verbs +30% damage | First win vs Cinder Jackal |
| Sky Chart | 6+ letter words forge an extra lit tile | First win vs the Lampless King |
| Painter's Prism | Adjectives heal 3 HP | Achievement: Wordsmith |
| Long-Road Boots | 7+ letter words +30% | Achievement: Long Haul |
| Lodestone | Words using a power-4/5 letter +3 damage | Achievement: Rare Air |
| Lucky Pebble | One time in three, enemies drop an extra item | Achievement: Collector |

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
Ranks run Errand-runner I → Sky-reader IV, Master Cartographer I–III, and Starwright at 40. The map shows level,
rank and XP (hold for what the next level gives); the result card shows XP gained and any level-ups. Saves from
before levels are given XP for the wins they already have.

### Between battles

Wren is fully healed after every win (and on a retry). The board and items carry over.

## Chapter 1: The Dimming Shore

| # | Enemy | HP | Pattern (repeats) |
|---|---|---|---|
| 1 | Gloomwisp | 24 | Strike 3–4 · Strike 3–5 |
| 2 | Murk Moth | 30 | Strike 3–5 · Hollow 2 (+2) · Strike 4–5 |
| 3 | Brine Lurker | 36 | Strike 4–6 · Drift 3 (+2) · Strike 4–6 |
| 4 | Rust Owl | 40 | Root 2 for 2 turns (+3) · Strike 5–7 · Brace 5 |
| 5 | Cinder Jackal | 44 | Flurry 2 × 3–4 · Thorn 2 (+2) · Strike 5–6 · Flurry 3 × 2–3 |
| 6 | **The Lampless King** (boss) | 80 | Strike 6–8 · Shroud 3 (+3) · Siphon 6 · Hollow 3 (+2) · Root 2 for 2 (+2) · Strike 7–9 |

Enemies have a role (regular, elite, boss, finale) that sets their XP and drop chance. Chapters belong to an act
(chapter 1 is in Act I, Dusk).

Each battle opens with a title card and a short dialogue scene, and closes with a victory or defeat scene.

## Progress

- **Stats and records:** words cast, damage, wins and losses, word types, star tiles forged and more, plus the 10
  longest and 10 strongest words.
- **Achievements:** 20, some rewarding charms. They're announced with a banner and listed in the Codex with progress bars.
- **Codex:** Records, Achievements, Charms, Items, Star tiles, Hazards and Bestiary (enemies you've met).

## Feel

- Tiles: spring pop, ring of light and a haptic tick on select; slide when shuffled; drop in when refilled.
- Before casting, a real word shows its strength. The word bar, the damage badge (which names the call-out from
  Brilliant up) and the Cast button glow and pulse in the damage tier's color, faster for stronger words, with a
  haptic tick at each new tier. Wren raises her staff, and its star swells and gathers orbiting motes. The enemy's
  health bar blinks the part the word would take. A finishing word makes the enemy tremble, shrink back and sweat
  under a **Finish** tag (or the overkill grade and its star), and Cast reads "Finish:" or "Overkill:".
- Attacks: each letter flies as a glyph. Rarer letters fly longer with signature effects (Z lightning, X crossing
  slashes, Qu vortex, J hook, K spike burst, V twin beams, W wave, F flame, Y split). Star tiles add their own aura.
  Impact particles, shockwaves, camera shake, screen flash and call-outs (Bright → Supernova) scale with damage.
  Comet tiles bring a second strike from the sky.
- Enemies wind up and lunge for strikes, send hazard motes to the tiles they target, shield up to brace, and
  drain Wren with a stream for siphons.
- Health states: Wren slumps and her star dims below 60%, with a heartbeat vignette below 30%. Enemies crack and leak
  light below 60%, and flicker and shed motes below 30%. Defeated enemies dissolve into a rising star.

## Debug (debug builds only)

The title's **Debug** screen starts any enemy with custom health and boards, toggles story scenes, and edits progress.
In battle, the 🐞 panel sets health, wins or loses, applies star tiles or hazards (to selected tiles), sets the
board, fills items, grants charms, forces enemy moves, and plays any attack or enemy animation without affecting the battle.

## Later

More chapters, sound and music, an offensive-word filter, settings. The full plan (three acts, 135
battles, items rework, 40 charms, levels, Run mode and more characters) is in [EXPANSION.md](EXPANSION.md);
`python3 -I tools/balance_sim.py` re-derives its damage model from the real board rules and word list.
