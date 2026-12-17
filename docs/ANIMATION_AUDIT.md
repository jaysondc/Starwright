# Animation audit: the design canvases against the game

Checked on 2026-12-13 against the two design canvases (fusions and alternates added the same day): the **UI polish mockup** (battle, world map, battle-to-battle
transition, tiles/UI kit and enemy rig, Wren's attacks) and **Wren's animation sheet** (casts, health and gathering,
reactions, ailments, battle beats, rig and expressions, triggers). Everything listed as built can be played in the
debug **Animation tester**.

## Wren's animation sheet

| Item | Game |
|---|---|
| Composed, Strained, Fading idles; 0.5 s crossfade between bands | Built. After a win she crossfades to a pleased idle (`content`) whatever her health (**added**) |
| Gather by tier (staff lifts, star swells, glyph circle from Brilliant, eyes close at Stellar, glow at Supernova) | Built |
| Casts: Glance, Bearing, Meridian, Solstice, Ecliptic, Zenith, with extended charge | Built |
| Flinch (under 15%), Stagger (15% and up) | Built |
| Moonshawl then ward (Halo tile), Dewfall (Nebula tile) | Built |
| Barbs: each cast pricks her hand once | **Added** (`prick`, played as the word leaves) |
| Scorched, Dazed, Muted, Barbs overlays, stacking | Built |
| Still (charms and familiar do nothing) | Built in the rig and the tester; **no game state triggers it** (no move stills charms yet) |
| Arrival, Quiet victory, Defeat (holds), Run away | Built |
| Travel (walks while the map pans between battles) | **Added** (`walkOn`, played during the walk to the next fight) |
| Expressions: calm, focus, closed, open, glow, chant, breathing, wince, startled, daze, smile | Built. The resting face is now open-eyed with a level mouth (the sheet's half-lidded rest read as tired). Supernova's glow is lidded and gold, not a wide oval, and the casts' follow-throughs stand tall with a small smile instead of kneeling with closed eyes (the sheet's spent finish read as tired) |

## Wren's attacks (UI polish mockup)

All 18 of the board's choreographies are in the game, three per tier, and a battle picks one per strike (from the
strike's id, so a replay looks the same). Charge now lasts 200 ms longer in all 18 forms. Wren’s keyframes,
damage and fusion cues follow the same timing. The tester's **Letter choreography** buttons force one;
**Random** goes back to the battle's pick. Reworked on 2026-12-13 to match the board:

| Tier | Choreographies |
|---|---|
| Plain | Flick, Scoop, Bat |
| Bright | Orbit, Volley, Ribbon |
| Brilliant | Constellation, Drill, Starwing |
| Radiant | Halo barrage, Star forge, Chart cut |
| Stellar | Twin orbits, Meteor shower, Quickdraw |
| Supernova | Supernova, Name the sky, Galaxy |

- Ported from the board (`ui/art/wren/WrenCasts.kt`): Flick, Orbit, Volley, Constellation, Halo barrage, Twin orbits,
  Meteor shower and Supernova, with the board's letter spins (a flick turns most of a full turn in flight, a volley a
  full turn). The rest (`WrenForms.kt`) kept their drawing and got the board's hits.
- Hits (`StageFx.kt`): every hit on the board is a hit here, one per letter where the letters land one by one. Each
  puts a ring, a white star and sparks on the foe, flashes it and shakes the stage harder by tier. The foe reels back,
  and the bigger casts squash it, char it, dim and veil the sky, and white out the screen. The old generic burst, the
  tier shake and the knock-back in the battle screen are gone, so nothing doubles up.
- Supernova: the sun swells over Wren with letters wheeling round it and folding in, rocks lift off the ground, and
  then it's hurled into the foe: a white-out, two shock rings, smoke, embers, a scorched foe and a glowing crater with
  cracks running across the ground.
- Quickdraw cuts the foe in two along the slash; Galaxy stretches and twists the foe into the hole and swallows it
  before the burst.
- The board's stage has more sky than a phone's: heights above Wren's head are squeezed to fit under the health bars.
  Supernova's sun still rises past the stage's top, as on the board.
- Not carried over: the staff's own turn per choreography, Quickdraw's camera pan, Name the sky's hole punched through
  the foe, and Galaxy's lightning core for a Z. The staff isn't hidden or levelled (Quickdraw, Star forge fires from a
  barrel of light at Wren's side instead).
- Star forge fires like a railgun (**changed** from the board's slug that stops in the foe): the barrel spools up with
  lightning and a targeting ring. At launch the trail appears, the slug goes clean through the foe and off the stage, and its beam spirals and throws shock rings as it
  fades, with a burst going in, a cone of sparks out the far side and a glowing hole that closes.
- A killing blow leaves the foe standing, reeling, until its dissolve starts (it used to vanish at the hit and
  reappear for the dissolve).
- Repeated letters and Qu use one plate per selected tile, with the corresponding celestial effect.
  Readable rows follow spelling order. Constellation wraps into rows and longer formations tighten
  their spacing and scale. Orbiting and scattered formations retain their motion.
- Rare letters: the Z crackles with lightning on impact (**added**).
- Celestial tile signatures, all seven **added** (they play over the foe after the hit): Star (light pours in, a second
  sun), Halo (a crescent flies back and closes into a ward), Moon (a wave crashes over the foe), Meteor (a glint in
  the sky, then the second strike streaks down), Flare (embers spiral in, the foe goes up in flames), Comet (ice
  spikes, a block of ice, then shards), Nebula (a drop forms, arcs back and heals Wren).
- Star fusions, all 21 and Seven skies **added** (`ui/battle/fx/Fusions.kt`): a word with two kinds of star plays
  their fusion after the impact, with the board's own timing (a 240 ms collision of the two signs, then the fusion;
  each beat starts three quarters of the way through the one before). Kinds pair up in the stars' own order, as the
  board does; a leftover kind plays its signature in its turn. The fusion's name shows in a pill along the bottom of
  the scene ("Fusion · chain 1 of 2" when there are more). The darkened sky and anything that rises behind the foe
  (Spring tide's moon and sea, Harvest halo, Seven skies' aurora, ground scorch) are drawn under the combatants; the
  rest over them; flashes, the frost vignette and shake go with them. Sky effects stay under the health bars.
- Moon's "knocks its next move off the intent" **added**: spelling a word with a Moon tile previews the wash on the
  intent (the shown move struck through, an arrow to the one after), and when the word lands a wave sweeps the old
  move off and the new one comes in behind it.
- The remaining differences are the persistent status
  look a fusion leaves (sun-white or frost-blue burning, a gold or teal ward; the game shows burn and ward its own
  way), and the foe being shoved by a fusion.

## Tiles, UI kit and enemy rig

| Item | Game |
|---|---|
| Plate states: idle, in the word, dropping in | Built |
| Plate state: marked for a hazard | **Removed**: hazards no longer show their tiles a turn ahead (EXPANSION.md §3b) |
| Plate state: hinted | Not built (there's no hint feature) |
| Rim metal by letter power | **Removed on request**: one brass rim for every plain plate, the pips alone show power |
| Celestial tile glyphs, hazard plates, word bar tiers, buttons and chips | Built |
| Enemy rig moves: idle, attack (impact cue), hit, death ending in the rising star | Built |

## Battle-to-battle transition

| Step | Game |
|---|---|
| 1 Finish: the word lands, the foe dissolves into a rising star, the board dims | Built |
| 2 Name the star: XP and drops float up as chips, no card; Wren's victory beat | Built. The star arcing into a chart icon is not built (the battle has no chart icon) |
| 3 Walk on: the strip pans while Wren walks, the board stays | **Fixed**: no title card or curtain any more, Wren walks in place, the foe pans in with the scenery |
| 4 Next foe: intro line and first intent; tapping skips to here | **Added** the tap to skip |

Chapters 2 onward have no painted strip yet, so there the foe slides in from the right while Wren walks.
