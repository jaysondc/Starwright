#!/usr/bin/env python3
"""
Builds app/src/main/assets/themes.txt: which accepted words belong to which WordNet category ("lexicographer
file", e.g. noun.plant), for chapter bonus words. Stdlib only.

    python3 -I tools/wordnet_themes.py <wordnet dict dir> [--report]

<wordnet dict dir> is the `dict/` folder of WordNet 3.1 (wn3.1.dict.tar.gz from wordnetcode.princeton.edu).
Inflected forms in the word list (plurals, -ed, -ing, -er/-est) are reduced to WordNet base forms with WordNet's
own exception lists and suffix rules, like its `morphy`.

A word joins a category through its most common senses only (the first SENSES synsets WordNet lists for the base
form, which are ordered by frequency), so "star" is a sky word but not a shape word. See --report for coverage.

Output format: one line per category used by the game, `name<TAB>word word word ...` (lowercase, sorted).
"""
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORDS = ROOT / "app/src/main/assets/words.txt"
OUT = ROOT / "app/src/main/assets/themes.txt"

# WordNet's standard lexicographer file numbers (lexnames(5WN)); the 3.1 dict archive doesn't ship the list.
LEXNAMES = [
    "adj.all", "adj.pert", "adv.all", "noun.Tops", "noun.act", "noun.animal", "noun.artifact", "noun.attribute",
    "noun.body", "noun.cognition", "noun.communication", "noun.event", "noun.feeling", "noun.food", "noun.group",
    "noun.location", "noun.motive", "noun.object", "noun.person", "noun.phenomenon", "noun.plant", "noun.possession",
    "noun.process", "noun.quantity", "noun.relation", "noun.shape", "noun.state", "noun.substance", "noun.time",
    "verb.body", "verb.change", "verb.cognition", "verb.communication", "verb.competition", "verb.consumption",
    "verb.contact", "verb.creation", "verb.emotion", "verb.motion", "verb.perception", "verb.possession",
    "verb.social", "verb.stative", "verb.weather", "adj.ppl",
]

# The categories the game uses (keep in sync with logic/Themes.kt).
USED = [
    "noun.object", "noun.plant", "noun.food", "noun.artifact", "noun.phenomenon", "noun.body", "noun.animal",
    "noun.time", "noun.substance", "noun.feeling", "noun.location", "noun.shape", "noun.quantity", "noun.event",
    "noun.person", "noun.cognition", "verb.communication", "verb.motion", "verb.change", "verb.perception",
    "verb.contact", "verb.creation", "verb.weather", "verb.consumption", "verb.competition", "verb.possession",
    "verb.cognition",
]

SENSES = 2

POS = {"n": "noun", "v": "verb", "a": "adj"}
RULES = {
    "n": [("s", ""), ("ses", "s"), ("xes", "x"), ("zes", "z"), ("ches", "ch"), ("shes", "sh"), ("men", "man"), ("ies", "y")],
    "v": [("s", ""), ("ies", "y"), ("es", "e"), ("es", ""), ("ed", "e"), ("ed", ""), ("ing", "e"), ("ing", "")],
    "a": [("er", ""), ("est", ""), ("er", "e"), ("est", "e")],
}


def load_lexfiles(d):
    """synset offset → lexicographer file number, per part of speech."""
    out = {}
    for p, name in POS.items():
        table = {}
        for line in (d / f"data.{name}").open(encoding="latin-1"):
            if line.startswith("  "):
                continue
            f = line.split(" ", 3)
            table[f[0]] = int(f[1])
        out[p] = table
    return out


def load_index(d):
    """lemma → synset offsets in frequency order, per part of speech."""
    out = {}
    for p, name in POS.items():
        table = {}
        for line in (d / f"index.{name}").open(encoding="latin-1"):
            if line.startswith("  "):
                continue
            f = line.split()
            lemma, synset_cnt, p_cnt = f[0], int(f[2]), int(f[3])
            offsets = f[4 + p_cnt + 2:]
            table[lemma] = offsets[:synset_cnt]
        out[p] = table
    return out


def load_exceptions(d):
    out = {}
    for p, name in POS.items():
        table = {}
        for line in (d / f"{name}.exc").open(encoding="latin-1"):
            f = line.split()
            if len(f) >= 2:
                table.setdefault(f[0], []).extend(f[1:])
        out[p] = table
    return out


def base_forms(word, p, index, exc):
    """The WordNet lemmas a surface form can come from in one part of speech."""
    forms = []
    if word in index[p]:
        forms.append(word)
    forms += [b for b in exc[p].get(word, []) if b in index[p]]
    for suffix, ending in RULES[p]:
        if word.endswith(suffix) and len(word) > len(suffix):
            b = word[: -len(suffix)] + ending
            if b in index[p]:
                forms.append(b)
    seen, out = set(), []
    for f in forms:
        if f not in seen:
            seen.add(f)
            out.append(f)
    return out


def categories(word, index, exc, lexfiles, senses):
    cats = set()
    for p in POS:
        for lemma in base_forms(word, p, index, exc):
            offsets = index[p][lemma] if senses is None else index[p][lemma][:senses]
            cats.update(LEXNAMES[lexfiles[p][o]] for o in offsets)
    return cats


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    d = Path(sys.argv[1])
    report = "--report" in sys.argv
    words = [line.split(":", 1)[0].strip().lower() for line in WORDS.read_text().splitlines() if line.strip()]
    lexfiles, index, exc = load_lexfiles(d), load_index(d), load_exceptions(d)

    # Sanity: the numbering matches the data (dog is an animal, run a motion verb, apple a food).
    assert "noun.animal" in categories("dog", index, exc, lexfiles, 1)
    assert "verb.motion" in categories("run", index, exc, lexfiles, 1)
    assert "noun.food" in categories("apple", index, exc, lexfiles, 1)

    if report:
        print(f"{len(words)} words")
        print(f"{'category':<22}{'all senses':>11}{'first 2':>9}{'first':>7}")
        for name in USED:
            counts = []
            for senses in (None, 2, 1):
                counts.append(sum(1 for w in words if name in categories(w, index, exc, lexfiles, senses)))
            print(f"{name:<22}" + "".join(f"{c:>{w}}" for c, w in zip(counts, (11, 9, 7))))
        return

    members = {name: [] for name in USED}
    for w in words:
        for c in categories(w, index, exc, lexfiles, SENSES):
            if c in members:
                members[c].append(w)
    with OUT.open("w") as f:
        f.write("# WordNet 3.1 categories for chapter bonus words. Generated by tools/wordnet_themes.py; don't edit.\n")
        for name in USED:
            f.write(name + "\t" + " ".join(sorted(members[name])) + "\n")
    print(f"wrote {OUT} ({OUT.stat().st_size // 1024} KB)")
    for name in USED:
        print(f"  {name:<22}{len(members[name]):>7}")


if __name__ == "__main__":
    main()
