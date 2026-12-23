"""Summarize the opt-in campaign study. Run from the repository root."""
import csv
from collections import defaultdict
from pathlib import Path
from statistics import mean

ROOT = Path(__file__).resolve().parents[1] / 'app/build/act3'


def rows(suffix):
    with (ROOT / f'campaign{suffix}.csv').open() as source:
        for row in csv.DictReader(source):
            if row['restart'] == '0':
                yield row


def pct(part, total):
    return f'{100 * part / total:.1f}'


def rate(group, predicate):
    return pct(sum(map(predicate, group)), len(group))


def report():
    routes = defaultdict(list)
    fights = defaultdict(list)
    chapters = defaultdict(list)
    for row in rows(''):
        routes[row['case'], (int(row['area']) + 9) // 10].append(row)
        if row['case'] == 'full':
            chapters[int(row['area'])].append(row)
    for row in rows('-fights'):
        fights[row['case'], (int(row['area']) + 9) // 10].append(row)

    print('Case | Act | Departures | Clear % | No retry % | Fights | Win % | Turns | Direct | Ticks | Cast cost | Word | Stars % | Theme % | Adaptive %')
    print('---|' * 14 + '---')
    for key, group in routes.items():
        encounters = fights[key]

        def total(field):
            return sum(int(r[field]) for r in encounters)

        def avg(field):
            return f'{total(field) / len(encounters):.2f}'

        print(*key, len(group), rate(group, lambda r: r['clear'] == 'true'),
              rate(group, lambda r: r['clear'] == 'true' and r['retries'] == '0'),
              len(encounters), rate(encounters, lambda r: r['win'] == 'true'),
              avg('turns'), avg('direct'), avg('ticks'),
              f"{(total('taken') - total('direct') - total('ticks')) / len(encounters):.2f}",
              f"{total('strikeDamage') / total('casts'):.2f}",
              pct(total('starCasts'), total('casts')), pct(total('themes'), total('casts')),
              f"{mean(float(r['bonusPct']) for r in encounters):.2f}", sep=' | ')

    print('\nChapter | Departures | Clears | Mastered | Retries | Items per departure')
    print('---|---|---|---|---|---')
    for area, group in sorted(chapters.items()):
        print(area, len(group), sum(r['clear'] == 'true' for r in group),
              sum(r['mastery'] == 'true' for r in group), sum(int(r['retries']) for r in group),
              f"{mean(int(r['used']) for r in group):.1f}", sep=' | ')


if __name__ == '__main__':
    report()
