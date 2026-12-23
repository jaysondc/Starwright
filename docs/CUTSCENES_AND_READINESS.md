# Starwright · what's ready and which cutscenes to add

December 22, 2026. Updated after the final script pass. Based on the 30 chapter files and the game code as it is today. Nothing was built or played. Contains the ending.

## Short answer

**You have the words. You don't have the cutscenes.** All 229 fights have an entrance and a victory in the right order, and every line fits the dialogue box. None of it is in the game yet, which still tells the old story. The opening and ending are written shot by shot, but have no art, animation, sound or code.

| Piece | Status |
|---|---|
| Entrances and victories, 229 fights | **Ready.** Final pass applied |
| Chapter closes (11) | **Ready.** They play as part of the boss's victory |
| Boss lines during a fight (9 lines, 5 foes) | **Ready.** They match the code's health thresholds |
| Wick's escape | **Ready.** Uses the defeat scene |
| Losing and running away | **Written** in `STORY_PLAYBACK.md`. Needs code to pick from a shared list |
| Companion arrivals | **Written** in the chapter files. Needs a one-time scene after the first win |
| Wren's reactions in battle (231 cues) | **In the game** |
| Danger warnings, every chapter | **In the game** |
| Finishing lines | **In the game.** Dusk's 68 foes and the 20 later bosses have their own; the rest share six |
| Opening cutscene | **In the game** |
| Ending cutscene | **Script only.** The no-cutscene version plays for now |
| Boss intros and killing blows | **In the game** |
| Sound | **Missing.** The game only has a system beep, and whistles, bells and a trumpet carry jokes |

## What to build, in order

**1. Put the script in. Done, December 22.** Everything here works with today's dialogue box. Dottie and Hush can also speak now, for the text-only ending.

- Replace `Story.kt` and `StoryActTwo.kt`. Work from the chapter files, not `Revised.md`, which leaves out the battle lines.
- Replace the old mid-fight lines for the Dusk Warden, Rook Parliament, Night Mother, Fractured Saint and Hollow. They live in the chapter and route code, not in the story files.
- Remove the old one-liners, the hint text read out as narration and the old "Morning." ending.
- Strip cue labels such as "Half health ·" and the asterisks in "I need *your* signature."
- Remember what has been seen, so retries skip the entrance and arrivals play once.
- Fix the companion names: "Lantern Moth" becomes Wick. The chapter 7 card says the companion slot opens there, but Tansy already opened it in chapter 3.
- Keep the new star on screen while it talks. Today it vanishes and the speech pointer aims at empty sky.

**2. Let other people speak.** The ending needs Dottie, Hush and the third star. The box only knows Wren, the current foe and the narrator.

**3. Reactions and warnings. Done, December 22.** One bubble at a time, never blocking a tap. Warning of a knockout first, then danger, then the word being spelled, then reactions. The numbers, in `Reactions.kt` and `Warnings.kt`:

- **Dangerous turn:** its worst roll, after protection, takes 30% of Wren's max health or half of what she has left. On 30% alone, several chapter 1 and 2 warnings could never play.
- **Low health:** 30%. **Narrow escape:** a hit leaves her at 15% or less.
- **Long word:** 7 letters. **Big hit:** call-out tier 3.
- **How often:** once in an ordinary fight and half the time in rematches, twice against elites and bosses. Warnings aren't limited.

The finishing lines below are in too. The other 141 foes share six.

**4. Killing blows and boss intros. Done, December 22.** All 30 bosses have an intro, drawn from their existing portraits and new Wren poses. Rules in `BossIntros.kt` and `KillingBlow.kt`. Short of the plan below:

- The Lampless King rocks in answer to Wren's wave. He has no arm to raise.
- The Night Mother and the Falling Star get the same soft light as the Hollow. Lowered arms and the catch need the art in step 5.
- The battlefield dims behind the cut-in. Its idle motion keeps going.
- Wick gets the cut-in but isn't struck down, since he joins Wren.
- The boss's one-line description is no longer shown on the intro.
- No sound yet: no slam, "Shh" or ping to hear.

**5. Full cutscenes.** The only part that needs a lot of new art.

- **Opening: done, December 22.** 31 seconds, once, before the first fight. A tap moves on and Skip leaves. `Bedroom.kt` draws the room, bed, vine, gull and Wren in bed, ready for the ending to reuse. `Opening.kt` has the shots and timing. No sound yet.
- **The catch, the thumb and the ending:** not started.

## Cutscenes

Keep full cutscenes rare. I'd make **four**, with two more if there's time. Everything else works better as a short insert or in the dialogue box.

| | Scene | Length | Why it needs one |
|---|---|---|---|
| **1** | **Opening**, ch 1 (written) | 25–30 s | Sets up the bed, the empty sky and the blank chart |
| **2** | **The catch**, ch 25 (new) | 10–12 s | The biggest physical moment in the story, and today it happens between two text boxes |
| **3** | **The thumb**, ch 29 (new) | 12–15 s | A hand comes out of the sky and gets bitten. It introduces the Hollow. Today it's five narrator boxes |
| **4** | **Ending**, ch 30 (written) | 35–45 s | Has to match the opening shot for "Three." to work |
| 5 | The gate, ch 10 into Midnight | 6–8 s | Nice to have |
| 6 | The Night Mother lets go, ch 20 into Before Dawn | 6–8 s | Nice to have |

### 2 · The catch

Plays after the winning word, before the first victory box. It replaces the usual dissolve.

1. Low angle. The shell fills the sky, shedding apples, feathers and hail.
2. Tight on Wren. She puts her staff down and holds out her arms.
3. Everything goes white and silent.
4. Wide shot. A Wren-shaped dent in the ground, two boots sticking out.
5. The shell floats up and settles as a star. A little light is wrapped round Wren's arm.
6. One apple lands on her head.

Go straight to "Did I hit you?" / "A bit."

### 3 · The thumb

Plays inside the victory scene, after "For a while, nobody says anything."

1. Peach blinks, third from the end. Wren is flat on her back, nearly asleep.
2. The stars at the edge of the sky go out one by one. Something is in front of them.
3. An enormous hand, very gently, reaches for Peach with finger and thumb.
4. One of Wren's eyes opens. **Wren** "Get your mouth open." **Star-Eater** "What for?" **Wren** "Bite the thumb."
5. Full anime: speed lines, giant teeth, one frozen frame. **CHOMP.**
6. A yelp from very far away. The hand shoots back, shaking itself.
7. Wren is already up. **Wren** "Oh no you don't. I'm coming after you."

Make the hand gentle. The Hollow only wants the light off.

### 5 · The gate

Wren pushes the latch and nothing happens. She lifts and pushes, and falls through. The gate swings shut behind her. Pitch black. Two high notes and one low. No dialogue. It makes "Lift the latch and push" in chapter 30 land.

### 6 · The Night Mother lets go

She lowers her arms for the first time in seven years. Her cloak drops and the caught stars drift up past sleeping children. One small star falls the wrong way. Wren looks up the Cloud Stair, which has no top, and sighs. No dialogue.

### Two shots to add to the ending

- The lighthouse in the distance, with a moth asleep on the rail.
- Pip on the bedpost, eyes shut.

Both are true for every player, because those fights are required.

### Use inserts, not cutscenes, for these

One small drawing beside the narrator box is enough: Button in the pocket (12), Button by the egg (17), the rooks fetching their stars (19), the little star in the sleeve (25), Peach taking her place (29) and the names filling the chart (30). Button and Peach each need a drawing, and those two cover most of this.

## Boss intros

The old plan had these and they're still a good idea. They replace the title card bosses already have, which runs about 4.6 seconds, so fights start no later.

**The joke:** the boss gets full anime drama, played completely straight. Wren doesn't join in.

1. **0.0–0.8 s** Black. A diagonal panel slams in with the boss's eyes. Speed lines.
2. **0.8–1.8 s** Pull back to the whole boss. The name slams across the screen.
3. **1.8–2.6 s** A smaller panel slides in with Wren. The drama stops dead.
4. **2.6–3.0 s** Panels snap away to the battlefield. The entrance begins.

Build one template with six Wren drawings: **yawn, squint, biscuit, wave, counting on fingers, one eye open**. That covers every boss except the seven marked ★, which get their own version.

| Ch | Boss | Wren's panel |
|---|---|---|
| 1 ★ | Lampless King | Waves. He waves back, then remembers himself |
| 2 | Marsh Mother | Wave, muddy to the knees |
| 3 | Candlemonger | Squint |
| 4 | Millstone Giant | Counting |
| 5 | Cinder Matriarch | Wave |
| 6 | Barrowwight | Yawn |
| 7 ★ | Wick | No drama. He flies through the frame too fast for the camera |
| 8 | Moonhorn | One eye open |
| 9 | Gorge Choir | Squint. Three pairs of eyes stare back |
| 10 ★ | Dusk Warden | Both gate pillars fill the frame. Wren is a dot at the bottom |
| 11 | Antlered Hush | Silent. Wren's yawn is the only sound |
| 12 | Mycelial Crown | Squint, downwards |
| 13 | Rime Widow | One eye open |
| 14 | Bell Below | Counting |
| 15 | Briar Duke | Squint |
| 16 | Moth Abbess | Wave |
| 17 ★ | Rook Parliament | Five sets of eyes, one slam each. The fifth slam is Pip |
| 18 | Foreman of Rust | Yawn |
| 19 | The Lake | Squint. Her reflection is a beat late |
| 20 ★ | Night Mother | The slam comes in, she raises a finger to her lips, and it finishes in silence |
| 21 | Thunderhead | Counting steps |
| 22 | Astronomer Engine | Squint |
| 23 | Ash Orchardist | Biscuit goes back in the satchel. An apple rolls past |
| 24 | Comet Hound Alpha | Biscuit |
| 25 | Falling Star | Skip the joke. Eyes, shell, name, go |
| 26 | Road Warden | Counting |
| 27 ★ | Hollow Wren | Both panels are Wren. One of them is awake |
| 28 | The Unwritten | One eye open. The name slam is blank for a beat |
| 29 | Star-Eater | Biscuit, held closer |
| 30 ★ | The Hollow | Total black. The name slams in and a tired voice says "Shh." |

Elites and mid-bosses keep the ordinary card. Play each intro on the first meeting and shorten it to one second afterwards.

## Killing blows

The game knows when a word will finish a foe before it's cast, so this fits onto the attacks you have.

1. **The cut-in, 0.5 s.** The world freezes. A strip across the screen shows Wren's eyes and her finishing line.
2. **The attack plays as it does now.**
3. **The delay, 0.4 s.** Silence. The foe stands there. Wren has already turned away.
4. **The hit lands.** One white frame, then the foe goes.
5. **The star, 0.6 s.** It shoots up, stops and gives one ping. It stays there for the victory scene.

**When to use it**

- **Bosses:** the full version, every time.
- **Elites and mid-bosses:** steps 3 to 5.
- **Everyone else:** step 5 only, unless the overkill grade is Starfall or better, which earns the cut-in.
- **Skip the cut-in** on the three ultimate attacks. They already run 8 to 9 seconds.
- **If a burn or poison finishes the foe,** play only the star.
- It never adds more than 1.5 seconds, and a tap skips it. With animations turned off, show still frames.

**Three bosses need gentler ones.** The Night Mother's arms are lowered, not blasted. The Falling Star is caught (see above). The Hollow gets no white flash: the light comes up softly, because all it wanted was the dark.

### Finishing lines for the bosses who don't have one

| Ch | Boss | Wren |
|---|---|---|
| 11 | Antlered Hush | "This'll only be loud for a second." |
| 12 | Mycelial Crown | "Everybody up!" |
| 13 | Rime Widow | "Mind the thread." |
| 14 | Bell Below | "Just the edge, please." |
| 15 | Briar Duke | "Up you go, Your Grace." |
| 16 | Moth Abbess | "They'll follow you anywhere." |
| 17 | Rook Parliament | "All those in favour?" |
| 18 | Foreman of Rust | "Going up." |
| 19 | The Lake | "Spit them out." |
| 20 | Night Mother | "Arms down, love." |
| 21 | Thunderhead | "Open wide." |
| 22 | Astronomer Engine | "Look up." |
| 23 | Ash Orchardist | "Out from under there!" |
| 24 | Comet Hound Alpha | "Drop it!" |
| 25 | Falling Star | "Got you." |
| 26 | Road Warden | "Last lamp." |
| 27 | Hollow Wren | "My turn." |
| 28 | The Unwritten | "Here's one you haven't got." |
| 29 | Star-Eater | "Mind the elbows." |
| 30 | The Hollow | "Night night." |

The other 141 foes in Midnight and Before Dawn can share a few lines until someone writes theirs.

## Art and sound still to make

- **Bedroom:** drawn for the opening. The ending still needs the three stars over the sill, the names on the chart, and Pip on the bedpost.
- **Roof** at night with the glow behind it.
- **The hand**, and the Star-Eater's bite.
- **The catch:** shell close up, Wren with her arms out, the dent.
- **Six Wren panels** for the boss intros, and one strip of her eyes.
- **Button, Peach and the companions.** Tansy, the Lark and the Glass Crow all currently borrow Pip's owl as their icon.
- **Sound:** the three-note whistle first, since the plot runs on it for ten chapters. Then the slam, the ping, the chomp, the trumpet and the bell.

## Decisions

1. **Settled: the chapter 17 companion is Pip.** The game's Moss Fox is now called Pip and keeps the same powers.
2. **Open: cutscene budget.** Four full scenes is my recommendation. The game can ship with the written no-cutscene versions first.
