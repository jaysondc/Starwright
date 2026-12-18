#!/usr/bin/env python3
"""
Balance simulator for Starwright word damage (stdlib only).

Rolls boards with the same letter weights and board rules as `logic/Board.kt` and `logic/Letters.kt`, finds every
word in `app/src/main/assets/words.txt` the tiles can spell, and reports the damage players of different skill can
expect per turn (no stars, items or charms).

    python3 -I tools/balance_sim.py [boards] [seed] [--board 4x4|5x4]

Two models of a player:

- **Reach** (the original model): a player reliably spots words up to some length and picks a good word up to
  it. It only depends on what the best words are, so it barely notices how many words the board holds.
- **Search** (the planning model since the 4 x 4 board): each turn the player finds K words, each drawn from the
  board's words with weight g^(length - 3) (obscure words, the ones WordNet doesn't tag, count 0.15), and casts the
  best of them. K and g are fitted so each profile deals what the reach model says on the 5 x 4 board; on a smaller
  board they find fewer long words, as people do.

Numbers feed docs/EXPANSION.md §3. Keep the tables in sync with the Kotlin rules.
"""
import collections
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
MAX_SAME_CONSONANT, MAX_RARE = 2, 2

# BoardShape in Board.kt: tiles, min vowels, max vowels, copies of one vowel.
SHAPES = {"4x4": (16, 5, 6, 2), "5x4": (20, 6, 9, 3)}

# Wren's star tiles by effective length (Stars.forgedBy).
STARS = [("Star", 6), ("Nebula", 7), ("Moon", 8), ("Comet", 9), ("Flare", 10), ("Halo", 11), ("Meteor", 12)]
FORGE = {c: n for letters, n in (("BCFHMP", 1), ("VWY", 2), ("JK", 3), ("XZ", 4), ("Q", 7)) for c in letters}

# Reach profiles: (name, longest word reliably spotted, how many of the best words they choose among).
# top = 0 means "any word of that length or one shorter": a player who takes the first word they see.
REACH = [
    ("Novice", 5, 0),
    ("Beginner", 5, 8),
    ("Casual", 6, 5),
    ("Skilled", 7, 3),
    ("Expert", 9, 2),
    ("Best possible", 20, 1),
]

# Search profiles: (name, words found per turn K, length preference g). Fitted to REACH on 5 x 4.
SEARCH = [
    ("Novice", 5, 0.20),
    ("Beginner", 2, 0.65),
    ("Casual", 2, 0.95),
    ("Skilled", 2, 1.30),
    ("Expert", 3, 1.90),
]
OBSCURE = 0.15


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


def draw_balanced(existing, rng, shape):
    size, min_v, max_v, same_v = shape
    vowels = sum(1 for c in existing if c in VOWELS)
    remaining = size - len(existing)
    force = True if min_v - vowels >= remaining else (False if vowels >= max_v else None)
    rare = sum(1 for c in existing if c in RARE)
    letter = draw(rng, force)
    for _ in range(12):
        same = existing.count(letter)
        cap = same_v if letter in VOWELS else MAX_SAME_CONSONANT
        if same < cap and not (letter in RARE and (rare >= MAX_RARE or same >= 1)):
            return letter
        letter = draw(rng, force)
    return letter


def board(rng, shape):
    tiles = []
    for _ in range(shape[0]):
        tiles.append(draw_balanced(tiles, rng, shape))
    return tiles


def load_words():
    out = []
    for line in WORDS.read_text().splitlines():
        head = line.split(":", 1)
        w = head[0].strip().upper()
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
        if not ok or len(tiles) > 20:
            continue
        counts = collections.Counter(tiles)
        mask = 0
        for t in counts:
            mask |= 1 << (ord(t) - 65)
        power = sum(POWER[t] for t in tiles)
        dmg = math.ceil(power * length_pct(len(w)) / 100)
        effective = len(tiles) + (sum(FORGE.get(t, 0) for t in tiles) + 3) // 4
        out.append((w, mask, counts, len(w), dmg, len(head) > 1, min(12, effective)))
    return out


def playable(words, tiles):
    have = collections.Counter(tiles)
    mask = 0
    for t in have:
        mask |= 1 << (ord(t) - 65)
    return [w for w in words if w[1] & ~mask == 0 and all(have[k] >= v for k, v in w[2].items())]


def search_pick(found, k, g):
    """The search model's chosen-word distribution: {(damage, length, forge tier): probability}."""
    weights = collections.Counter()
    for w in found:
        weights[(w[4], w[3], w[6])] += g ** (w[3] - 3) * (1.0 if w[5] else OBSCURE)
    total = sum(weights.values())
    out, cdf = {}, 0.0
    for key in sorted(weights):
        nxt = cdf + weights[key] / total
        out[key] = nxt ** k - cdf ** k
        cdf = nxt
    return out


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    name = "4x4"
    if "--board" in sys.argv:
        name = sys.argv[sys.argv.index("--board") + 1]
        args = [a for a in args if a != name]
    shape = SHAPES[name]
    n = int(args[0]) if args else 200
    rng = random.Random(int(args[1]) if len(args) > 1 else 7)
    words = load_words()

    reach = {p[0]: [] for p in REACH}
    reach_len = {p[0]: [] for p in REACH}
    search = {p[0]: [0.0, 0.0, [0.0] * len(STARS)] for p in SEARCH}
    hazard = {k: [] for k in (0, 2, 3)}
    longest = []
    for _ in range(n):
        tiles = board(rng, shape)
        found = playable(words, tiles)
        longest.append(max((w[3] for w in found), default=0))
        for prof, cap, top in REACH:
            if top == 0:
                pool = [w for w in found if cap - 1 <= w[3] <= cap]
            else:
                pool = sorted((w for w in found if w[3] <= cap), key=lambda w: -w[4])[:top]
            pick = rng.choice(pool) if pool else None
            reach[prof].append(pick[4] if pick else 0)
            reach_len[prof].append(pick[3] if pick else 0)
        for prof, k, g in SEARCH:
            acc = search[prof]
            for (dmg, length, tier), p in search_pick(found, k, g).items():
                acc[0] += p * dmg / n
                acc[1] += p * length / n
                for i, (_, at) in enumerate(STARS):
                    if tier == at:
                        acc[2][i] += p / n
        # Hazards: a Casual searcher with 2 or 3 tiles out of play (rooted).
        for out in hazard:
            left = tiles[:]
            rng.shuffle(left)
            left = left[out:]
            dist = search_pick(playable(words, left), 2, 0.95) if out else search_pick(found, 2, 0.95)
            hazard[out].append(sum(p * d for (d, _, _), p in dist.items()))

    print(f"{name} board: {n} boards, {len(words)} spellable words in the list")
    print(f"longest word on a board: median {statistics.median(longest)}, 10th pct {sorted(longest)[n // 10]}")
    print()
    print("Reach model (spots words up to a length)")
    print(f"{'profile':<14}{'mean':>7}{'p25':>6}{'median':>8}{'p75':>6}{'avg len':>9}")
    for prof, _, _ in REACH:
        d = sorted(reach[prof])
        print(f"{prof:<14}{statistics.mean(d):>7.1f}{d[n // 4]:>6}{statistics.median(d):>8}{d[3 * n // 4]:>6}{statistics.mean(reach_len[prof]):>9.1f}")
    print()
    print("Search model (finds K words a turn, casts the best); star columns: share of turns that forge it")
    print(f"{'profile':<14}{'mean':>7}{'avg len':>9}" + "".join(f"{s:>8}" for s, _ in STARS))
    for prof, _, _ in SEARCH:
        dmg, length, stars = search[prof]
        print(f"{prof:<14}{dmg:>7.1f}{length:>9.2f}" + "".join(f"{s * 100:>7.0f}%" for s in stars))
    print()
    base = statistics.mean(hazard[0])
    print("Hazards (Casual searcher): " + ", ".join(
        f"{k} tiles out {statistics.mean(v):.1f} ({statistics.mean(v) / base * 100:.0f}%)" for k, v in hazard.items() if k))


if __name__ == "__main__":
    main()
