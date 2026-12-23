#!/usr/bin/env python3
"""Builds the game's dialogue from the chapter scripts in docs/ACT_*_CHAPTER_*.md.

    python3 tools/story_script.py          write logic/StoryDusk.kt, StoryMidnight.kt and StoryDawn.kt
    python3 tools/story_script.py --check  fail if those files don't match the scripts

Every line must be spoken by Wren, the narrator or the foe in the heading, and every heading must be a foe in the game.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOGIC = ROOT / "app/src/main/java/com/starwright/game/logic"
ACTS = [("Dusk", "Act I, Dusk", 1), ("Midnight", "Act II, Midnight", 11), ("Dawn", "Act III, Before Dawn", 21)]
GUESTS = {"Dottie": "DOTTIE", "Hush": "HUSH"}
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
            foe, part = None, None
        elif raw.startswith("### Battlefield fallback"):
            part = "opening"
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
                continue  # the drawn opening's own lines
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


def main():
    ids, seen, stale = foes(), set(), []
    for name, label, first in ACTS:
        text, found = kotlin(name, label, first, ids)
        seen |= found
        path = LOGIC / f"Story{name}.kt"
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
