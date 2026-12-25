#!/usr/bin/env python3
"""Expands tools/modern_words.txt into app/src/main/assets/modern.txt.

    python3 -I tools/modern_words.py            # write the asset and print a summary
    python3 -I tools/modern_words.py --review   # also print the list by section, for reading through

Adds plurals and verb forms, drops anything words.txt already accepts, and drops words no board can spell
(a q without its u). Output lines are `word:nva` with the bonus-word categories after a tab. Standard library only.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "tools/modern_words.txt"
WORDS = ROOT / "app/src/main/assets/words.txt"
OUT = ROOT / "app/src/main/assets/modern.txt"

TOKEN = re.compile(r"^([a-z]+)/([nNvVaAi]+)(?:=([a-z,]+))?(?:@([a-z.]+))?$")
MIN, MAX = 3, 16


def plural(w):
    if re.search(r"(s|x|z|ch|sh)$", w):
        return w + "es"
    if re.search(r"[^aeiou]y$", w):
        return w[:-1] + "ies"
    return w + "s"


def verb_forms(w, double):
    if double:
        stem = w + w[-1]
        return [plural(w), stem + "ed", stem + "ing"]
    if re.search(r"[^aeiou]y$", w):
        return [w[:-1] + "ies", w[:-1] + "ied", w + "ing"]
    if w.endswith("ee"):
        return [w + "s", w + "d", w + "ing"]
    if w.endswith("e"):
        return [w + "s", w + "d", w[:-1] + "ing"]
    return [plural(w), w + "ed", w + "ing"]


def compare_forms(w):
    if w.endswith("y"):
        return [w[:-1] + "ier", w[:-1] + "iest"]
    if w.endswith("e"):
        return [w + "r", w + "st"]
    return [w + "er", w + "est"]


def entries(token, section_category):
    """(form, flags, categories) for one source token."""
    m = TOKEN.match(token)
    if not m:
        raise SystemExit(f"Can't read {token!r}")
    word, marks, given, own = m.groups()
    category = own or section_category
    out = {}

    def add(form, flag):
        flags, cats = out.setdefault(form, (set(), set()))
        if flag:
            flags.add(flag)
        if category and flag == category[0] and category.split(".")[0] in ("noun", "verb"):
            cats.add(category)

    for mark in marks:
        flag = {"n": "n", "N": "n", "v": "v", "V": "v", "a": "a", "A": "a", "i": ""}[mark]
        add(word, flag)
        if given:
            continue
        for form in {"n": lambda: [plural(word)], "v": lambda: verb_forms(word, False), "V": lambda: verb_forms(word, True),
                     "A": lambda: compare_forms(word)}.get(mark, lambda: [])():
            add(form, flag)
    if given:
        noun, verb = "n" in marks, "v" in marks.lower()
        for form in given.split(","):
            if verb:
                add(form, "v")
            if noun and (not verb or form == plural(word)):
                add(form, "n")
    return word, out


def main():
    known = {line.split(":")[0].strip().lower() for line in WORDS.read_text().splitlines()}
    section, category, sections, merged = "", None, {}, {}
    for line in SOURCE.read_text().splitlines():
        if line.startswith("## "):
            name, _, cat = line[3:].partition("|")
            section, category = name.strip(), cat.strip() or None
            sections[section] = []
            continue
        if line.startswith("#"):
            continue
        for token in line.split():
            word, forms = entries(token, category)
            kept = []
            for form, (flags, cats) in forms.items():
                if form in known or not MIN <= len(form) <= MAX or re.search(r"q(?!u)", form):
                    continue
                have = merged.setdefault(form, (set(), set()))
                if not have[0] and not have[1]:
                    kept.append(form)
                have[0].update(flags)
                have[1].update(cats)
            if kept:
                sections[section].append((word, word in known, kept))
    lines = ["# Modern words. Written by tools/modern_words.py from tools/modern_words.txt; don't edit."]
    for form in sorted(merged):
        flags, cats = merged[form]
        text = form + (":" + "".join(f for f in "nva" if f in flags) if flags else "")
        lines.append(text + ("\t" + " ".join(sorted(cats)) if cats else ""))
    OUT.write_text("\n".join(lines) + "\n")
    bases = sum(1 for s in sections.values() for _, old, _ in s if not old)
    extra = sum(1 for s in sections.values() for _, old, _ in s if old)
    print(f"{len(merged)} words: {bases} new base words, new forms of {extra} words the game already had")
    if "--review" in sys.argv:
        for name, items in sections.items():
            print(f"\n## {name} ({sum(1 for _, old, _ in items if not old)})\n")
            print(", ".join(w for w, old, _ in items if not old))
            olds = [f for _, old, k in items if old for f in k]
            if olds:
                print(f"\nNew forms of words already in the game: {', '.join(olds)}")


if __name__ == "__main__":
    main()
