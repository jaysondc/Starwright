#!/usr/bin/env python3
"""Builds the game's dialogue from the chapter scripts in docs/ACT_*_CHAPTER_*.md.

    python3 tools/story_script.py          write logic/StoryDusk.kt, StoryMidnight.kt, StoryDawn.kt and ReactionLines.kt
    python3 tools/story_script.py --check  fail if those files don't match the scripts

ReactionLines.kt holds the "Wren in battle" tables, with each written cue matched to one the game can see (logic/Reactions.kt).
Every line must be spoken by Wren, the narrator or the foe in the heading, and every heading must be a foe in the game.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOGIC = ROOT / "app/src/main/java/com/starwright/game/logic"
ACTS = [("Dusk", "Act I, Dusk", 1), ("Midnight", "Act II, Midnight", 11), ("Dawn", "Act III, Before Dawn", 21)]
GUESTS = {"Dottie": "DOTTIE", "Hush": "HUSH"}
# Cues that need more than the name of a move. The rest take the first move named in the script.
SPECIAL = {
    ("gloomwisp", "A bite lands"): "STRIKE", ("cinder_jackal", "Two hits land"): "FLURRY",
    ("wickless_knight", "A hit of 15 or more triggers his guard"): "GUARD_RAISED", ("lampless_king", "Root follows Hollow"): "ROOT",
    ("mire_toad", "Hollow dulls letters"): "HOLLOW_AN_O", ("old_snapjaw", "Thick Hide halves a short word"): "SHORT_WORD",
    ("grandmother_mire", "A Lure bursts and heals her"): "LURE_BURST", ("mask_collector", "Theft strengthens guard"): "STRONGER_BRACE",
    ("grist_golem", "First heavy strike lands"): "HEAVY_STRIKE", ("iron_miller", "Powered blow interrupted"): "WIND_UP_BROKEN",
    ("tomb_beetle", "Harden reduces a short word"): "SHORT_WORD", ("gorge_echo", "Reflected damage lands"): "ECHO_LANDS",
    ("gate_sentinel", "Harden halves a word"): "SHORT_WORD", ("last_whisper", "Stored echo hits"): "ECHO_LANDS",
    ("spore_queen", "Brace gains strength from Blight"): "STRONGER_BRACE", ("glass_mammoth", "Armor absorbs damage"): "ARMOR_HOLDS",
    ("mirror_carp", "Reflect returns damage"): "PANE_BREAKS", ("silver_double", "Reflect triggers"): "PANE_BREAKS",
    ("gilded_burrower", "Brace grows"): "STRONGER_BRACE", ("reflection_below", "Echo from shining tiles"): "ECHO_STORED",
    ("deep_wight", "Pilfer takes a star"): "PILFER_STAR", ("fallen_astrologer", "Pilfer takes a star"): "PILFER_STAR",
    ("toll_raven", "Pilfer takes a star"): "PILFER_STAR",
    ("starling_swarm", "Three hits land"): "FLURRY", ("squall_kite", "Wind scatters three tiles"): "DRIFT",
    ("thunder_roc", "A double hit connects"): "FLURRY", ("storm_shepherd", "Shining tile drains charge"): "CHARGE_DRAINED",
    ("orrery_guard", "Mute ends"): "MUTE_ENDS", ("brass_finch", "Both hits land"): "FLURRY",
    ("dial_knight", "Ward absorbs Stun"): "STUN_BLOCKED", ("thirteenth_hour", "Repeated Root lands"): "ROOT_AGAIN",
    ("astronomer_engine", "Named letter pierces armor"): "ARMOR_PIERCED", ("white_pursuer", "Second strike"): "SECOND_STRIKE",
    ("fractured_saint", "Volley"): "FLURRY", ("falling_star", "Shell opens after three casts"): "SHELL_OPENS",
    ("hollow_wren", "After a six-letter cast primes the volley"): "VOLLEY_PRIMED", ("index_golem", "Short word blocked"): "SHORT_WORD",
    ("unwritten", "A repeated spelling loses power"): "WORD_REPEATED", ("hollow", "Last volley"): "FLURRY",
}
MOVES = {"drifting": "DRIFT", "thorns": "THORN", "roots": "ROOT", "muted": "MUTE"} | {m: m.upper() for m in (
    "flurry hollow root drift shadow lure rime smoulder freeze thorn brace siphon scorch daze mend harden pilfer snuff mute blight barbs "
    "babble venom wound hex wilt wildfire stasis rest regrowth").split()}
CUE = re.compile(r"^(?:Half health|\d+%) · ")


def key(name):
    return re.sub(r"^The ", "", name.strip()).replace("’", "'").lower()


def foes():
    ids = {}
    for f in sorted(LOGIC.glob("*.kt")):
        s = f.read_text()
        for i, n in re.findall(r'id = "([\w-]+)", name = "([^"]+)"', s) + re.findall(r'foe\("([\w-]+)", "([^"]+)"', s):
            assert ids.setdefault(key(n), i) == i, f"two foes are called {n}"
    return ids


def quote(text):
    return '"' + text.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def says(raw, foe, where):
    """One script line as Kotlin. Cue labels and emphasis marks are for the writer, not the player."""
    m = re.fullmatch(r"> \*\*(.+?)\*\*\s+(.+?)\s*", raw)
    assert m, f"{where}: can't read {raw!r}"
    who, text = m[1], CUE.sub("", m[2]).replace("*", "")
    if who == "Wren":
        return f"w({quote(text)})"
    if who in ("Narrator", "Third Star"):
        return f"n({quote(text)})"
    if who in GUESTS:
        return f"guest(Guest.{GUESTS[who]}, {quote(text)})"
    assert foe and key(who) == key(foe), f"{where}: {who} speaks in {foe}'s scene"
    return f"e({quote(text)})"


def chapter(number, ids):
    path = next((ROOT / "docs").glob(f"ACT_*_CHAPTER_{number:02}.md"))
    story = re.split(r"^## (?:Wren in battle|Battle lines)", path.read_text(), flags=re.M)[0]
    title = re.match(r"# .*? · (.+)", story)[1]
    scenes, foe, part, opening = {}, None, None, []
    for raw in story.splitlines():
        if raw.startswith("## Game opening"):
            foe, part = None, "opening"
        elif raw.startswith("### Battlefield fallback"):
            part = None  # words for a game without the drawn opening
        elif m := re.match(r"## \d+ · ([^·]+)", raw):
            foe, part = m[1].strip(), None
            scenes[ids[key(foe)]] = {}
        elif raw.startswith("## Ending"):
            part = "ending"
        elif raw.startswith("**"):
            label = raw.strip("*")
            starts = {"Entrance": "intro", "Victory": "victory", "Chapter close": "victory", "During battle": "phases",
                      "Escape": "escape", "Companion arrival": "arrival"}
            found = next((v for k, v in starts.items() if label.startswith(k)), None)
            if found:
                part = found
            elif raw.startswith("**Battlefield-only ending**"):
                # The words that stand in for the pictures: "Later, at home…" and "Wren is fast asleep…".
                home, asleep = [t for t in re.findall("“(.+?)”", raw) if t.endswith(".")]
                lines = scenes[ids[key(foe)]].pop("ending")
                scenes[ids[key(foe)]]["victory"] += [f"n({quote(home)})"] + lines[:-1] + [f"n({quote(asleep)})", lines[-1]]
                part = None
        elif raw.startswith(">"):
            if part is None:
                continue
            if part == "opening":
                opening.append(says(raw, None, path.name))
            else:
                scenes[ids[key(foe)]].setdefault(part, []).append(says(raw, foe, path.name))
    if opening:
        next(iter(scenes.values()))["opening"] = opening
    for i, s in scenes.items():
        assert s.get("intro") and s.get("victory") and "ending" not in s, f"{path.name}: {i} is missing a scene"
    return title, scenes


def kotlin(name, label, first, ids):
    out = ["package com.starwright.game.logic", "",
           f"/** {label}: the dialogue of chapters {first}–{first + 9}. Generated from docs/ACT_*_CHAPTER_*.md by tools/story_script.py: edit those. */",
           f"internal object Story{name} {{", "",
           "    private fun n(t: String) = Line(Speaker.NARRATOR, t)",
           "    private fun w(t: String) = Line(Speaker.WREN, t)",
           "    private fun e(t: String) = Line(Speaker.ENEMY, t)",
           *(["    private fun guest(who: Guest, t: String) = Line(Speaker.GUEST, t, who)"] if first == 21 else []), "",
           "    val stories: Map<String, EnemyStory> = " + " + ".join(f"chapter{n}()" for n in range(first, first + 10))]
    seen = set()
    for n in range(first, first + 10):
        title, scenes = chapter(n, ids)
        out += ["", f"    /** {title} */", f"    private fun chapter{n}() = mapOf("]
        for foe, parts in scenes.items():
            seen.add(foe)
            out.append(f'        "{foe}" to EnemyStory(')
            for part in ("opening", "intro", "phases", "victory", "escape", "arrival"):
                if part in parts:
                    out += [f"            {part} = listOf("] + [f"                {l}," for l in parts[part]] + ["            ),"]
            out.append("        ),")
        out.append("    )")
    return "\n".join(out + ["}", ""]), seen


def reactions(ids):
    """The chapter tables of what Wren says when a foe does something."""
    out = ["package com.starwright.game.logic", "", "/** Wren's battle reactions. Generated from docs/ACT_*_CHAPTER_*.md by tools/story_script.py: edit those. */",
           "internal object ReactionLines {", "    fun of(foe: String): List<Pair<Cue, String>> = lines[foe].orEmpty()", "",
           "    val lines: Map<String, List<Pair<Cue, String>>> = mapOf("]
    used, found = set(), {}
    for n in range(1, 31):
        path = next((ROOT / "docs").glob(f"ACT_*_CHAPTER_{n:02}.md"))
        table = re.split(r"^## (?:Wren in battle|Battle lines).*$", path.read_text(), flags=re.M)[1]
        for name, cue, line in re.findall(r"^\| ([^|]+) \| ([^|]+) \| “(.+?)”[^|]*\|$", table, flags=re.M):
            foe = ids[key(name)]
            which = SPECIAL.get((foe, cue))
            if which:
                used.add((foe, cue))
            else:
                which = next((MOVES[w] for w in re.findall(r"[a-z]+", cue.lower()) if w in MOVES), None)
            assert which, f"{path.name}: the game can't tell when {name}'s {cue!r} happens"
            found.setdefault(foe, []).append(f"Cue.{which} to {quote(line)}")
    assert used == set(SPECIAL), f"cues no longer in the scripts: {set(SPECIAL) - used}"
    assert set(found) == set(ids.values()), f"no reaction for {sorted(set(ids.values()) - set(found))}"
    out += [f'        "{foe}" to listOf({", ".join(pairs)}),' for foe, pairs in found.items()]
    return "\n".join(out + ["    )", "}", ""])


def main():
    ids, seen, stale, files = foes(), set(), [], {}
    for name, label, first in ACTS:
        text, found = kotlin(name, label, first, ids)
        seen |= found
        files[f"Story{name}.kt"] = text
    files["ReactionLines.kt"] = reactions(ids)
    for name, text in files.items():
        path = LOGIC / name
        if "--check" in sys.argv:
            if not path.exists() or path.read_text() != text:
                stale.append(path.name)
        else:
            path.write_text(text)
    assert seen == set(ids.values()), f"no script for {sorted(set(ids.values()) - seen)}"
    if stale:
        sys.exit("Out of date: " + ", ".join(stale) + ". Run python3 tools/story_script.py")
    print(f"{len(seen)} foes")


if __name__ == "__main__":
    main()
