#!/usr/bin/env python3
"""
Balance simulator for Starwright word damage (stdlib only).

Rolls boards with the same letter weights and board rules as `logic/Board.kt` and `logic/Letters.kt`,
finds every word in `app/src/main/assets/words.txt` that the 20 tiles can spell, and reports the damage
that players of different skill can expect per turn. "Skill" is modelled as the longest word a player
reliably spots, picking a good (not always the best) word up to that length.

    python3 -I tools/balance_sim.py [boards] [seed]

Numbers feed docs/EXPANSION.md (balance section). Keep the tables in sync with the Kotlin rules.
"""
import math
import random
import statistics
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORDS = ROOT / "app/src/main/assets/words.txt"

POWER = {}
for letters, p in (("AEIOUNRSTL", 1), ("DGHCMPB", 2), ("FWYVK", 3), ("XJ", 4), ("QZ", 5)):
    for c in letters:
        POWER[c] = p

WEIGHTS = [
    ("E", 12.0), ("A", 9.0), ("I", 8.0), ("O", 8.0), ("N", 7.0), ("R", 7.0), ("T", 7.0),
    ("S", 6.0), ("L", 5.0), ("U", 4.0), ("D", 4.0), ("G", 3.0), ("H", 3.0), ("C", 3.0),
    ("M", 3.0), ("P", 3.0), ("B", 2.0), ("F", 2.0), ("W", 2.0), ("Y", 2.0), ("V", 1.5),
    ("K", 1.2), ("X", 0.6), ("J", 0.5), ("Q", 0.5), ("Z", 0.5),
]
VOWELS = set("AEIOU")
RARE = set("QZXJ")
SIZE, MIN_VOWELS, MAX_VOWELS = 20, 6, 9


def length_pct(n):
    return {3: 100, 4: 125, 5: 150, 6: 185, 7: 225, 8: 270}.get(n, 100 if n < 3 else 270 + 50 * (n - 8))


def draw(rng, vowel):
    pool = [w for w in WEIGHTS if vowel is None or (w[0] in VOWELS) == vowel]
    total = sum(w for _, w in pool)
    r = rng.random() * total
    for c, w in pool:
        r -= w
        if r < 0:
            return c
    return pool[-1][0]


def draw_balanced(existing, rng):
    vowels = sum(1 for c in existing if c in VOWELS)
    remaining = SIZE - len(existing)
    force = True if MIN_VOWELS - vowels >= remaining else (False if vowels >= MAX_VOWELS else None)
    rare = sum(1 for c in existing if c in RARE)
    letter = draw(rng, force)
    for _ in range(12):
        same = existing.count(letter)
        cap = 3 if letter in VOWELS else 2
        if same < cap and not (letter in RARE and (rare >= 2 or same >= 1)):
            return letter
        letter = draw(rng, force)
    return letter


def board(rng):
    tiles = []
    for _ in range(SIZE):
        tiles.append(draw_balanced(tiles, rng))
    return tiles


def load_words():
    out = []
    for line in WORDS.read_text().splitlines():
        w = line.split(":", 1)[0].strip().upper()
        if len(w) < 3 or not w.isalpha():
            continue
        # Spell with tiles: "QU" is one Q tile; a Q without U can't be spelled.
        tiles, i, ok = [], 0, True
        while i < len(w):
            if w[i] == "Q":
                if w[i + 1:i + 2] != "U":
                    ok = False
                    break
                tiles.append("Q")
                i += 2
            else:
                tiles.append(w[i])
                i += 1
        if not ok or len(tiles) > SIZE:
            continue
        counts = {}
        for t in tiles:
            counts[t] = counts.get(t, 0) + 1
        mask = 0
        for t in counts:
            mask |= 1 << (ord(t) - 65)
        power = sum(POWER[t] for t in tiles)
        dmg = math.ceil(power * length_pct(len(w)) / 100)
        out.append((w, mask, counts, len(w), dmg))
    return out


def playable(words, tiles):
    have = {}
    for t in tiles:
        have[t] = have.get(t, 0) + 1
    mask = 0
    for t in have:
        mask |= 1 << (ord(t) - 65)
    return [w for w in words if w[1] & ~mask == 0 and all(have.get(k, 0) >= v for k, v in w[2].items())]


# A profile: (name, longest word the player reliably spots, how many of the best words they choose among).
# top = 0 means "any word of that length or one shorter": a player who takes the first word they see.
PROFILES = [
    ("Novice", 5, 0),
    ("Beginner", 5, 8),
    ("Casual", 6, 5),
    ("Skilled", 7, 3),
    ("Expert", 9, 2),
    ("Best possible", 20, 1),
]


def main():
    n = int(sys.argv[1]) if len(sys.argv) > 1 else 200
    rng = random.Random(int(sys.argv[2]) if len(sys.argv) > 2 else 7)
    words = load_words()
    results = {p[0]: [] for p in PROFILES}
    lengths = {p[0]: [] for p in PROFILES}
    longest = []
    for _ in range(n):
        found = playable(words, board(rng))
        longest.append(max((w[3] for w in found), default=0))
        for name, cap, top in PROFILES:
            if top == 0:
                pool = [w for w in found if cap - 1 <= w[3] <= cap]
            else:
                pool = sorted((w for w in found if w[3] <= cap), key=lambda w: -w[4])[:top]
            if not pool:
                results[name].append(0)
                lengths[name].append(0)
                continue
            pick = rng.choice(pool)
            results[name].append(pick[4])
            lengths[name].append(pick[3])
    print(f"{n} boards, {len(words)} spellable words in the list")
    print(f"longest word on a board: median {statistics.median(longest)}, 10th pct {sorted(longest)[n // 10]}")
    print(f"{'profile':<14}{'mean':>7}{'p25':>6}{'median':>8}{'p75':>6}{'avg len':>9}")
    for name, _, _ in PROFILES:
        d = sorted(results[name])
        print(f"{name:<14}{statistics.mean(d):>7.1f}{d[n // 4]:>6}{statistics.median(d):>8}{d[3 * n // 4]:>6}{statistics.mean(lengths[name]):>9.1f}")


if __name__ == "__main__":
    main()
