# Astra UX polish checklist

## Implementation and checks

Branch `astra-ux-polish` started at `d614be9`. The checklist below is the design brief. A check marks an implemented item with direct evidence. Open items include partial work and verification still needed.

- The HUD now has measured owner groups, separate HP and intent controls, and no horizontal scrolling. Dense groups share an inspection target. Tap a group to pin the details, hold and slide to compare, or choose Inspect from battle help. On very small screens the scene shares a row with the status area. Content in the smallest groups can be quite small.
- The selection wraps in place. Tap the word to open a 48 dp letter grid, then tap a letter to remove it and the suffix. Cast shows projected damage. The hint supplies the breakdown. Short landscape windows move the word and inventory into the scene pane.
- Strike, Flurry and supported fixed hits use the combat resolver’s mitigation calculation. The HP forecast is for direct hits. Scorch, later healing and revival are separate. Conditional moves can retain their base description. Compass and inspection retain their different lookahead limits.
- Title, accessibility, chart, tent, dialogue, results, achievement banners, Charms, Bestiary and Logbook received layout or feedback changes. Long pages and detailed help can still scroll vertically. A single status group never has its own scroll container.

### Android checks

Tested on an isolated API 37 emulator at 320 dpi. A temporary debug fixture equipped Compass, Thimble and a companion, selected 12 plates including Qu, and forced simultaneous hero and enemy effects on the finale. The 8 hero and 10 enemy readouts intentionally stress the layout beyond a typical turn. The fixture and diagnostic logging were removed before the final build.

| Window in dp | Configuration | 4 × 4 | 5 × 4 |
| --- | --- | --- | --- |
| 320 × 568 and 568 × 320 | Gesture navigation at 1.3× and three-button navigation at 2× | Pass | Pass |
| 360 × 800, 640 × 360, 800 × 360 | Gesture navigation at 1.3× | Pass | Pass |
| 600 × 900 and 840 × 700 | Gesture navigation at 1.3× | Pass | Pass |
| 840 × 700 book and 720 × 800 tabletop | Simulated 12 dp hinge at 1.3× | Pass | Pass |

Pass means the sampled battle rendered both sets of statuses without a scroll container, the fitted-label probe reported no overflow, and the measured letter plates were at least 48 dp. This is a sample of the implementation during development. The probes did not check every string, visibility under modal overlays or every legal combination of effects. The smallest measured plate was 48 dp.

On a normal 360 × 800 campaign, RAIN previewed 5 damage and took Gloomwisp from 20 to 15 HP. BITE previewed 7 and took it from 15 to 8. Wisp Fang Reprise showed 4–6 incoming damage, landed for 6, and advanced to Wisp Fang. MOUSE previewed a finishing hit of 9 against 8 HP. The victory recap showed all three words and the reward chips. Checked pinned status dismissal with Back, inspection without selecting a letter, the word editor and Clear.

The debug APK built successfully. The unit suite passed 323 tests with two opt-in balance reports skipped.

Remaining verification includes player comprehension sessions, a physical foldable, accessibility services, full color and contrast testing, more simultaneous effect combinations, and live resizing during combat. The complete matrix was not repeated after the final cosmetic adjustments.

**Release test** — Before committing a word, a player can tell what it will do, who acts next, what threatens them and how long each effect lasts. After impact they can reconcile both HP bars without catching a floating label.

## P0 · Keep the whole fight readable

- [x] **Remove both status scrollers.** In `battle/Stage.kt` replace the horizontal rows around `StatusChips` with measured wrapping groups. Give Wren and the enemy a name, numeric HP and aligned bar each. Keep effects under their owner. Move static equipment to its own visible strip and the escape clock to the enemy. Within each group use a stable order — next-hit modifiers, ongoing harm, protection, then traits. Never sort by changing duration.
- [ ] **Budget for the busiest reachable turn.** In `battle/BattleScreen.kt` give every effect a distinct icon, short label, current magnitude where relevant, remaining unit and full spoken label. Keep “1 hit” distinct from “1 turn”. Distinguish stolen items from stolen stars. Replace last-word charm abbreviations with reviewed short names. No ellipsis, carousels, overflow counts or hidden effects.
- [ ] **Reserve space before drawing.** Measure headers, status groups, intent, board and controls at current font scale in `adaptive/Adaptive.kt`. Try full labels, then short labels, then full-width stacked owner groups instead of half-width columns. Reclaim decorative gaps and unused scene space. Try a side rail on wide windows. Reserve the maximum rows needed for the encounter where possible so Cast and tiles stay put. Never shrink targets to force a fit.
- [ ] **Set a measurable lower bound.** Five 48 dp columns with four 4 dp gaps and two 12 dp margins require 280 dp of usable width. Four rows need 204 dp before controls. If a pane fails, move controls to the other pane or reflow the split. If neither arrangement fits, flag the window as a failed layout case and document the minimum supported size. Do not silently clip or change board mode.
- [ ] **Audit every hit region.** Use at least 48 × 48 dp per action or inspectable object, with 8 dp separation where practical. Center small graphics inside real nonoverlapping cells. Check scaled 42 dp item rows in `BoardPanel.kt`, 44 dp nodes and 40 dp fight dots in `map/StarChart.kt`, tiny intent text, status pills, equipment slots, close icons and dialogue controls. Verify corners and shared boundaries with taps and holds. Use the same bounds for hint lookup, ripple and accessibility focus.
- [x] **Remove the other hidden rows.** Wrap Charms filters, Bestiary act selectors and Logbook satchel in `codex/`. Keep each group visible together. Fit strongest and longest words in reading order across lines. Replace the auto-scrolling selection in `BoardPanel.kt` with a reserved second line when needed. Test 12 letters, Qu and pending Aurora. Preserve selection order and keep the damage total stationary.

## P0 · Make the next action predictable

- [ ] **Build one turn readout** for `Stage.IntentLine`, `InfoText.intent`, `BattleFeedback` and the Bestiary. Use the same canonical attack name, effect icon, amount, target, timing and conditional wording. The Bestiary shows base rules, live views show current modifiers. Eliminate the current 3–4 line ellipsis risk by putting intent across the available width when needed.
- [ ] **Separate name from consequence.** Use a steady two-line layout like the illustrative example below. Keep the acting side explicit. Use the actual move name in play. Give the effect the strongest weight. Drop repeated verbs and decorative punctuation before shortening a name.

  | State | First line | Second line |
  | --- | --- | --- |
  | Choosing | Your turn · Cast **12** | Next · **Strike** → Wren **−6 HP** |
  | Moon preview | Your turn · Cast **12** | Next · **Strike** → Wren **−3 HP** · ½ |
  | Comet preview | Your turn · Cast **12** | Next · **Frozen** · skips action |
  | Conditional guard | Your turn | Next · **Brace** · depends on remaining tiles |

- [x] **Respect information limits.** Keep the next move visible. With Compass show a separate, quieter “Then” slot. Keep the longer ordered sequence in inspection. For Hollow Wren use “Depends on your cast” for the unresolved response. Show hazard counts only until targets are chosen. Never imply a precise outcome when a choice, phase change or random effect can alter it.
- [ ] **Derive preview and result from the rules.** Distinguish raw attack, Ward absorbed and HP lost. Show Wind Up ×2 once, beside the affected hit. Recompute for Moon, freeze, Hush, Echo, resist, lethal damage and stage transitions. Clear provisional effects immediately on deselection. Check the first protected turn when Frozen and Moon overlap.
- [ ] **Advance the display once per resolved action.** Keep the active attack name through impact. Update HP, consumed protection and durations together, then promote the next move. Keep Cast in place while input is locked. Free actions leave the turn indicator unchanged. Label New letters with its turn cost before confirmation. Keep Shuffle visibly marked “Preview” until the real positions return.

## P1 · Use one visual language

Extend `theme/Theme.kt` and `info/Keywords.kt` with shared semantic styles. Apply them to every battle label, floating number, hint, button, glossary entry and result. Preserve individual celestial hues on their icons. Use Night for the page, NightHigh for panels, Dusk for raised controls and an opaque backing for text over scenery.

| Meaning | Existing color | Required second cue |
| --- | --- | --- |
| Primary action or projected power | Gold with Ink on filled buttons | Action verb or sword and unsigned number |
| HP lost | Rose | Heart and **−6 HP** on the affected side |
| HP restored | Mint | Heart and **+4 HP** |
| Ward, Brace or absorption | KeyColors.Guard | Shield and **+3 Ward**, **2 blocked** or **0 HP lost** |
| Harmful status or board hazard | KeyColors.Hazard | Specific icon and **Mute · 2 turns** or **×3 tiles** |
| Free action | Teal | **Free** or a consistent free-action symbol |
| Consumes turn | KeyColors.Cost | Turn arrow and **Ends turn** |
| Name, explanation, later action | GoldPale, Body, Mist | Position and explicit Next or Then |

- [x] **Fix color drift first.** Ward gain is Lilac in `Feedback.kt`, absorption Mint and the chip Guard. Use Guard throughout, including enemy Brace. Reserve Mint for actual healing. Use a shield and “Resisted” for prevention. Separate harmful status text from celestial source color.
- [ ] **Limit emphasis.** Fredoka semibold for titles and major totals, Nunito for controls and copy. Start with 22 sp titles, 16 sp body, 14 sp labels and 24 sp impact totals. Bold the changing value and its unit together. Use medium weight for names and regular weight for explanation. Avoid all caps and fully bold intent paragraphs. Reserve digit width for counters to prevent jumping.
- [ ] **Standardize surfaces.** Use a 4 dp spacing grid, 12–16 dp panel padding, 16 dp panel corners and pill shapes for compact states. Use one filled primary action per decision, outlined secondary actions and a separately spaced destructive action. Mark selection with a check and outline. Verify light text contrast on every actual fill, including disabled controls and bright scenes. Test grayscale and color vision simulations.

## P1 · Feedback players see every turn

- [ ] **Give numbers stable lanes.** Extend the existing per-side lanes in `battle/Feedback.kt` to all damage readouts. Anchor to the affected HP bar, clear of chips, intent, dialogue and the center seam. Put the net HP change first and smaller causes beneath. For a 6-point hit with 2 absorbed plus 1 Scorch, show **−5 HP** with “4 hit · 1 Scorch · 2 blocked”. Never add the breakdown to the total again.
- [ ] **Keep outcomes recoverable.** Show full block, resist, miss if supported, skipped turn and zero damage distinctly. Keep a compact last-result line available in HP inspection after bursts fade. Repeated equal values should appear once per event, including after resizing or resuming.
- [ ] **Use one hint template.** In `info/Info.kt` and `InfoText.kt` put name and current amount first, one consequence next, then expiry or turn cost. Example — **Ward 3** / Blocks up to **3 damage**. Show the relevant live value for Tansy. Put extended definitions behind a pinned detail action. The essential answer must fit without scrolling.
- [x] **Make inspection discoverable.** Teach hold once near the first actionable target. Preserve hold and slide between targets. Highlight only the current target. Place the card above or below the finger within the safe pane, avoiding the hinge and target. Offer an explicit inspect mode for tap and screen-reader access. Release after inspection must never cast, consume, buy or dismiss the underlying screen. Back closes the top layer and restores focus.
- [ ] **Share interaction timing.** Start with immediate press tint, 80 ms depression, 120 ms release, 150 ms hint fade, 80 ms between related number lines and at least 900 ms readable time for totals. Use these as tuning targets. Keep hit bounds fixed. Cancel cleanly on drag-out. Coalesce rapid selection feedback, prevent duplicate submissions and avoid delaying the next legal input.
- [ ] **Support reduced motion and quiet play.** Replace UI travel, bounce and pulse with immediate state changes or short fades. Keep outcome, focus and turn changes readable with sound and vibration off. Announce one combined result per action, then the next threat.

## P2 · Finish every route

| Route | Cleanup and acceptance check |
| --- | --- |
| Title, resume, ending and settings | Lead with Resume when available. Show chapter and fight. Keep help and settings in consistent positions. Preview plate settings on both board sizes. Verify first launch, completed campaign and paused save. |
| Star chart, chapter sheet and area details | Reuse current, cleared, available and locked markers with shape cues. Fit nine-fight paths and elite forks. Keep labels off adjacent nodes. Restore focus to the next available expedition after a clear. |
| Expedition setup, equipment, tent and campfire | Separate two charm slots, companion and supplies. Show quantities and current versus proposed effects in matching positions. Explain unavailable actions inline. Keep confirmation reachable with large text. |
| Intro, dialogue, walking and stage changes | Keep dialogue below characters and items visible. Separate advance from skip. Clear titles before input resumes. Do not repeat best words during travel. |
| Battle help, item targeting, pause and leave | Keep selected item, required targets and Cancel visible. Distinguish resume, save and leave, and abandon by consequence. Give destructive choices room away from the default. |
| Victory, defeat, rewards and achievements | Align earned values and best words. Make retry or continue unambiguous. Queue banners outside controls and defer them while a modal is open. Test empty rewards and multiple simultaneous unlocks. |
| Codex, Charms, Bestiary and Logbook | Reuse battle icons, names and hint formatting. Preserve filters and focus on return. Explain empty and undiscovered states without revealing locked content. |
| Debug, animation lab and tile workshop | Inherit shared buttons, hints and safe insets. Clearly distinguish test progress from personal progress. Keep restore and reset controls separate. |

## Verification before sign-off

- [ ] Capture compact 320 × 568 dp, typical 360 × 800 dp, short landscape, 600 and 840 dp widths, Fold cover and inner displays, book and tabletop hinges, split-screen and live resize. Include cutouts, gesture and three-button navigation. Repeat at 1×, 1.3× and 2× text with both boards.
- [ ] Build fixtures for the largest legal combinations of equipment, timed effects, boss traits, longest attack names, Compass and active item selection. Assert each expected chip exists, is fully within its pane, never overlaps another target and needs no scrolling. Check text overflow separately from container bounds.
- [ ] Compare preview, impact and next intent against resolved turn data for ordinary, absorbed, doubled, canceled, conditional and phase-changing moves. Verify rapid double taps, held hints at all edges, interrupted presses, rotation during feedback and resume.
- [ ] Ask a new player to identify the next threat and choose a free action without coaching. Ask a returning player to predict HP loss, remaining protection and the following move with Compass. Record wrong predictions and revise the specific cue that failed.
