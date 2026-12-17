# Act I production checklist

Each row follows the painted strip from left to right. Parentheses mark the optional detour. All eight elites grant a permanent seal and light a hidden star on the first win. Four also grant the listed gear. Boss charms arrive on first meeting, Wick joins on victory, and changes to equipment take effect at the next departure. See [combat patterns](DESIGN.md#chapter-1-the-dimming-shore).

| Done | Landmark and art coverage | Encounter order | Named move and lesson | Tent choice | Dialogue cue | Reward |
|---|---|---|---|---|---|---|
| ✓ 1 | Dimming Shore · six boats and lighthouse, original strip retained | Gloomwisp → Murk Moth → Brine Lurker → Rust Owl → Cinder Jackal → Lampless King | Crown Bait · pick any three letters, then weigh lure costs | Start bare. Save the Dewdrop for danger | “Every boat can find its way home.” | Feather, Lens, Dew Cup, Thimble and Quill on wins, Sky Chart on arrival |
| ✓ 2 | Saltmarsh Reach · lilies and fireflies | Reedling → Bog Lantern → Mire Toad → (Old Snapjaw) → Marsh Mother | Marsh Snare · plant words outpace Regrowth | Lens for nouns or Thimble for safety | “Even a little SEED.” | Twin Bell, elite Linen Thread |
| ✓ 3 | Lanternfair · strings of lamps and turning wheel | Pocket Imp → Wax Wraith → Fair Lantern → (Fair’s Pickpocket) → Candlemonger | Tallow Theft · stolen items return after combat | Twin Bell for doubles or Feather for an early hit | “Hands off!” | Gardener’s Gloves, elite Orbit Clasp |
| ✓ 4 | Old Mill Road · golden wheat and millrace | Grist Golem → Scarecrow Husk → Mill Wisp → (Millrace Golem) → Millstone Giant | Granite Surge · make use of the wind-up turn | Sky Chart for long words or Thimble for hits | “Water on the old wheel again.” | Moon Shell, elite Telescope |
| ✓ 5 | Ember Heath · purple heather replaces ash | Ember Hare → Smoldering Husk → Heath Jackal → (Heath Blaze) → Cinder Matriarch | Ash Pyre · cast before Scorch | Pack Clarity Salt or healing | “Before I get scorched.” | Tinder Box |
| ✓ 6 | Barrow Downs · warm doorways under the crown | Barrow Shade → Tomb Beetle → Thornback Badger → (Barrow Brock) → Barrowwight | Grave Flash · keep a short word for Daze | Thimble for Daze or Gloves for thorns | “Eyes open, Wren.” | Hourglass, elite Briar Coin |
| ✓ 7 | Lighthouse · one beam, five stars together | Wick | Lantern Dousing · catch Wick in eight turns | Trade defense for first-word damage and forging | “Roots first!” | Wick and companion slot |
| ✓ 8 | Owlery Wood · sleeping owls and glowing hollows | Night Owlet → Hedgerow Badger → Mossling → (Old Hoot) → Moonhorn | Moon Eclipse · Moon tiles cannot cancel this attack | Hourglass for hazards or Shell for a ward | “Every last eye closed.” | Echo Shell |
| ✓ 9 | Whispering Gorge · smiling cliff faces | Gorge Echo → Gorge Shade → Gate Sentinel → (Long Echo) → Gorge Choir | Choir Flash · plan around Daze and reflected damage | Echo Shell for chains or Moon Shell for protection | “The harder I hit, the louder the echo.” | Glass Needle |
| ✓ 10 | Dusk Gate · candles and moving gate leaves | Gate Warder → Dusk Wraith → Iron Beetle → (Gatekeeper) → Dusk Warden | Twilight Flash · anticipate the pattern change at half HP | Glass Needle for four letters or Thimble for flurries | “I can see the road into Midnight.” | Starling Wing replaces Feather, clear opens Midnight |

## Coverage and balance

All ten landscapes are present. Checked dark and relit views in the Android renderer. Automated checks cover camera bounds and distinct stops at three widths. The campaign test leaves the shore after the first walk, starts again, reloads checkpoints, wins every detour and departs for chapter 11 on both boards. A separate migration test covers a returning player. Scripted wins check progression independently of the balance bot.

BalanceReport ran 32 seeds per encounter and per expedition on each board. Individual targets are about 30% HP lost for ordinary fights, 50% for elites, 70% for bosses and 85% for the finale. The Wick target is an 85% catch rate with no damage. The opening chapter eases into the curve.

Whole runs take the elite route with two retries, no items and no prior mastery bonuses. Start bare, then lock Feather and Thimble, add Moon Shell when a third slot opens, and take Wick from chapter 8. Each result gives **clears / masteries** out of 32. Individual columns show average guardian HP cost to Wren, except for Wick’s catch rate.

| Chapter | 4×4 individual | 5×4 individual | 4×4 run | 5×4 run |
|---|---|---|---|---|
| 1 | 55% | 42% | 32 / 30 | 32 / 32 |
| 2 | 64% | 48% | 32 / 31 | 32 / 32 |
| 3 | 70% | 52% | 32 / 32 | 32 / 32 |
| 4 | 73% | 58% | 32 / 27 | 32 / 32 |
| 5 | 71% | 56% | 32 / 32 | 32 / 32 |
| 6 | 73% | 55% | 32 / 31 | 32 / 32 |
| 7 | 84% caught | 96% caught | 32 / 25 | 32 / 32 |
| 8 | 76% | 58% | 32 / 32 | 32 / 32 |
| 9 | 78% | 70% | 32 / 32 | 32 / 32 |
| 10 | 92% | 70% | 29 / 20 | 32 / 26 |

On 4×4 the isolated Warden won half the fights, while equipped expeditions cleared 29 times. The two scenarios use different progression and gear assumptions. The sample is small, so keep the current enemy values pending player feedback.

## Questions to revisit

1. Should a replay begin dark? Keep permanent lights and show temporary progress only on uncleared routes.
2. How much should forks reveal? Show the opening attack and any outstanding first-win prize.
3. Should every elite drop gear? Keep eight seals and four unique equipment drops.
4. Should Wick get a gentler retry? Keep eight turns and the usual revival cost.
5. Should we soften phase two of the Warden? Keep its current strength and review player clear rates.
6. Should a newly earned upgrade change the current loadout? Keep the lock and substitute it in the same slot at the next tent.
7. Where should Glow and sealed hazards debut? Keep them in Debug until a separate progression pass.
