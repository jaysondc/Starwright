# Animation audit: the design canvases against the game

Checked on 2026-12-13 against the two design canvases: the **UI polish mockup** (battle, world map, battle-to-battle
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

| Tier | Battle | Alternates on the board |
|---|---|---|
| Plain | Flick | Scoop, Bat: not built |
| Bright | **Orbit** (was a fixed arc) | Volley: in the rig (tester only); Ribbon: not built |
| Brilliant | **Constellation** (was a fixed arc) | Drill, Starwing: not built |
| Radiant | **Halo barrage** (was an orbit) | Star forge, Chart cut: not built |
| Stellar | **Twin orbits** (was an orbit) | Meteor shower: in the rig (tester only); Quickdraw: not built |
| Supernova | Supernova, now with the crater, smoke and scorched earth | Name the sky, Galaxy: not built |

- Letter plates now fly at the canvas's size (about 1.6× the old ones); impact bursts scale with the foe's size.
- Rare letters: the Z crackles with lightning on impact (**added**).
- Star tile signatures, all seven **added** (they play over the foe after the hit): Lit (light pours in, a second
  sun), Moonlit (a crescent flies back and closes into a ward), Tidal (a wave crashes over the foe), Comet (a glint in
  the sky, then the second strike streaks down), Kindled (embers spiral in, the foe goes up in flames), Frostlit (ice
  spikes, a block of ice, then shards), Dewlit (a drop forms, arcs back and heals Wren).
- **Not built:** the 21 two-star fusions (Eclipse, Glittering tide, Sunfall, Solar flare, Prism, Rainbow, Spring
  tide, Moonshot, Harvest moon, Winter moon, Night dew, Splashdown, Steam burst, Frozen wave, Spring rain, Fireball,
  Hailstorm, Wishing star, Frostfire, Phoenix, Frost bloom) and the all-seven finale. A word with two star kinds plays
  both signatures at once.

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
