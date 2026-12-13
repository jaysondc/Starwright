# Animation audit: the design canvases against the game

Checked on 2026-12-13 against the two design canvases (fusions and alternates added the same day): the **UI polish mockup** (battle, world map, battle-to-battle
transition, tiles/UI kit and enemy rig, Wren's attacks) and **Wren's animation sheet** (casts, health and gathering,
reactions, ailments, battle beats, rig and expressions, triggers). Everything listed as built can be played in the
debug **Animation tester**.

## Wren's animation sheet

| Item | Game |
|---|---|
| Composed, Strained, Fading idles; 0.5 s crossfade between bands | Built |
| Gather by tier (staff lifts, star swells, glyph circle from Brilliant, eyes close at Stellar, glow at Supernova) | Built |
| Casts: Glance, Bearing, Meridian, Solstice, Ecliptic, Zenith, with the sheet's phase timings | Built |
| Flinch (under 15%), Stagger (15% and up) | Built |
| Moonshawl then ward (Moonlit tile), Dewfall (Dewlit tile) | Built |
| Barbs: each cast pricks her hand once | **Added** (`prick`, played as the word leaves) |
| Scorched, Dazed, Muted, Barbs overlays, stacking | Built |
| Still (charms and familiar do nothing) | Built in the rig and the tester; **no game state triggers it** (no move stills charms yet) |
| Arrival, Quiet victory, Defeat (holds), Run away | Built |
| Travel (walks while the map pans between battles) | **Added** (`walkOn`, played during the walk to the next fight) |
| Expressions: calm, focus, closed, open, glow, chant, breathing, wince, startled, daze, smile | Built. The resting face is now open-eyed with a level mouth (the sheet's half-lidded rest read as tired) |

## Wren's attacks (UI polish mockup)

The sheet times each cast to one choreography per tier; the battle plays those six.

| Tier | Battle | Alternates on the board (animation tester only) |
|---|---|---|
| Plain | Flick | Scoop, Bat: **added** |
| Bright | **Orbit** (was a fixed arc) | Volley: in the rig (the tester now really plays it; it fell back to the old orbit); Ribbon: **added** |
| Brilliant | **Constellation** (was a fixed arc) | Drill, Starwing: **added** |
| Radiant | **Halo barrage** (was an orbit) | Star forge, Chart cut: **added** |
| Stellar | **Twin orbits** (was an orbit) | Meteor shower: in the rig; Quickdraw: **added** |
| Supernova | Supernova, now with the crater, smoke and scorched earth | Name the sky, Galaxy: **added** |

The alternates play over the tier's own sheet-timed cast, so their beats are fitted to that tier's phases: the
impact still lands when the game deals the damage. Quickdraw moves Wren herself (she dashes past the foe and blinks
back after the cut). What the rig can't do: the foe's sprite isn't cut in two (Quickdraw) or stretched into the hole
(Galaxy), since the enemy is drawn outside the rig; and the staff isn't hidden or levelled (Quickdraw, Star forge,
which fires from a barrel of light at Wren's side instead).

- Letter plates now fly at the canvas's size (about 1.6× the old ones); impact bursts scale with the foe's size.
- Rare letters: the Z crackles with lightning on impact (**added**).
- Star tile signatures, all seven **added** (they play over the foe after the hit): Lit (light pours in, a second
  sun), Moonlit (a crescent flies back and closes into a ward), Tidal (a wave crashes over the foe), Comet (a glint in
  the sky, then the second strike streaks down), Kindled (embers spiral in, the foe goes up in flames), Frostlit (ice
  spikes, a block of ice, then shards), Dewlit (a drop forms, arcs back and heals Wren).
- Star fusions, all 21 and Seven skies **added** (`ui/battle/fx/Fusions.kt`): a word with two kinds of star plays
  their fusion after the impact, with the board's own timing (a 240 ms collision of the two signs, then the fusion;
  each beat starts three quarters of the way through the one before). Kinds pair up in the stars' own order, as the
  board does; a leftover kind plays its signature in its turn. The fusion's name shows in a pill along the bottom of
  the scene ("Fusion · chain 1 of 2" when there are more). The darkened sky and anything that rises behind the foe
  (Spring tide's moon and sea, Harvest moon, Seven skies' aurora, ground scorch) are drawn under the combatants; the
  rest over them; flashes, the frost vignette and shake go with them. Sky effects stay under the health bars.
- Tidal's "knocks its next move off the intent" **added**: spelling a word with a Tidal tile previews the wash on the
  intent (the shown move struck through, an arrow to the one after), and when the word lands a wave sweeps the old
  move off and the new one comes in behind it.
- Not carried over from the board: the star letters showing their element while they fly, the persistent status
  look a fusion leaves (sun-white or frost-blue burning, a gold or teal ward; the game shows burn and ward its own
  way), and the foe being shoved by a fusion.

## Tiles, UI kit and enemy rig

| Item | Game |
|---|---|
| Plate states: idle, in the word, dropping in, marked for a hazard | Built |
| Plate state: hinted | Not built (there's no hint feature) |
| Rim metal by letter power | **Removed on request**: one brass rim for every plain plate, the pips alone show power |
| Star tile glyphs, hazard plates, word bar tiers, buttons and chips | Built |
| Enemy rig moves: idle, attack (impact cue), hit, death ending in the rising star | Built |

## Battle-to-battle transition

| Step | Game |
|---|---|
| 1 Finish: the word lands, the foe dissolves into a rising star, the board dims | Built |
| 2 Name the star: XP and drops float up as chips, no card; Wren's victory beat | Built. The star arcing into a chart icon is not built (the battle has no chart icon) |
| 3 Walk on: the strip pans while Wren walks, the board stays | **Fixed**: no title card or curtain any more, Wren walks in place, the foe pans in with the scenery |
| 4 Next foe: intro line and first intent; tapping skips to here | **Added** the tap to skip |

Chapters 2 onward have no painted strip yet, so there the foe slides in from the right while Wren walks.
