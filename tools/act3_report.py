"""Build a portable Act III report from the three opt-in JVM studies (stdlib only)."""
import csv
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path
from statistics import mean

ROOT = Path(__file__).resolve().parents[1]
INPUT = ROOT / 'app/build/act3'
OUTPUT = Path(sys.argv[1]) if len(sys.argv) > 1 else INPUT / 'report.html'
HAZARDS = 'HOLLOWED ROOTED DRIFTING THORNED BLIGHTED SHADOWED LURING RIMED SMOULDERING FROZEN'.split()


def read(name):
    with (INPUT / (name + '.csv')).open() as f:
        yield from csv.DictReader(f)


def grouped(rows, key):
    groups = defaultdict(list)
    for r in rows:
        groups[r[key]].append(r)
    return groups


def summary(rows):
    wins = [r for r in rows if r['clear'] == 'true']
    return [len(rows), len(wins), sum(r['retries'] == '0' for r in wins),
            sum(r['mastery'] == 'true' for r in wins),
            round(mean(int(r['turns']) for r in wins), 1) if wins else None,
            round(mean(int(r['used']) for r in rows), 1)]


def routes(mode):
    result = {}
    for case, rows in grouped(read(mode), 'case').items():
        attempts = [r for r in rows if r['restart'] == '0']
        result[case] = {area: summary(group) for area, group in grouped(attempts, 'area').items()}
        result[case]['all'] = summary(attempts)
    return result


def encounters(mode):
    result = {}
    for case, rows in grouped(read(mode+'-fights'), 'case').items():
        result[case] = []
        for enemy, group in grouped(rows, 'enemy').items():
            def total(k):
                return sum(int(r[k]) for r in group)
            moves = Counter()
            for r in group:
                for item in filter(None, r['moves'].split('|')):
                    name, count = item.split(':')
                    moves[name] += int(count)
            values = {k: total(k) for k in ('turns casts letters strikeDamage taken unsafe afflicted shifts '
                      'larkBoosts hushed frozenTurns resisted absorbed cleansed protected armor starCasts '
                      'requested placed surviving skipped connects light direct hitCount smallHits windups maxHp ward').split()}
            result[case].append(dict(area=group[0]['area'], enemy=enemy, role=group[0]['role'],
                                     n=len(group), defeats=sum(r['win'] == 'false' for r in group),
                                     moves=moves, tiles={h: total(h) for h in HAZARDS if total(h)}, **values))
    assert len(result['mirror']) == (9 if mode=='focus' else 83)
    return result


def matrix():
    # A trial must contain the Cartesian product of all legal sets exactly once.
    result = {}
    for area, group in grouped(read('matrix'), 'area').items():
        axes = [sorted({r[k] for r in group}) for k in ('charms', 'companion', 'belt')]
        index = [{value: i for i, value in enumerate(axis)} for axis in axes]
        assert len(axes[2]) == 15
        for trial in grouped(group, 'trial').values():
            unique = {(r['charms'], r['companion'], r['belt']) for r in trial}
            assert len(trial) == len(unique) == len(axes[0]) * len(axes[1]) * len(axes[2])
            assert len({(r['xp'], r['stock'], r['seed']) for r in trial}) == 1
        rows = [[index[i][r[k]] for i, k in enumerate(('charms', 'companion', 'belt'))] +
                [int(r['clear'] == 'true'), int(r['retries']), int(r['turns']), int(r['peakLoss']),
                 int(r['used']), int(r['placed']), int(r['surviving'])] for r in group]
        result[area] = dict(axes=axes, rows=rows, stock=group[0]['stock'], level=group[0]['level'])
    assert len(result) == 10
    return result


source = ROOT / 'app/src/main/java/com/starwright/game/logic/LateRoutes.kt'
titles = dict(re.findall(r'Route\((\d+)\).chapter\("([^"]+)"', source.read_text()))
data = dict(titles=titles, journeys=routes('journeys'), controls=routes('controls'),
            focus=routes('focus'), personal=encounters('focus'), enemies=encounters('controls'), matrix=matrix())
html = Path(__file__).with_suffix('.html').read_text()
OUTPUT.write_text(html.replace('/*STUDY*/', json.dumps(data, separators=(',', ':')).replace('</', '<\\/')))
print(OUTPUT, sum(len(x['rows']) for x in data['matrix'].values()), 'equipment trials')
