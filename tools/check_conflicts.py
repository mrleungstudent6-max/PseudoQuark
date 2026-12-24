"""Finds crafting recipes of ours that the same items in the same places also make a vanilla thing with.
Usage: python3 tools/check_conflicts.py <unpacked vanilla jar>"""
import json, pathlib, sys

def dirs(root, kind): return [d for d in pathlib.Path(root).glob('data/*') for d in (d / kind, d / (kind + 's')) if d.is_dir()]
TAGS = {}
for root in (sys.argv[1], 'src/main/generated', 'src/main/resources', 'fabric/src/main/resources'):
    for d in dirs(root, 'tags'):
        for sub in ('item', 'items'):
            for f in (d / sub).rglob('*.json'):
                TAGS.setdefault(f'{d.parent.name}:{f.relative_to(d / sub).with_suffix("").as_posix()}', []).extend(json.loads(f.read_text()).get('values', []))
def tag(t, seen=()):
    out = set()
    for v in TAGS.get(t, []):
        v = v if isinstance(v, str) else v['id']
        out |= (tag(v[1:], (*seen, t)) if v[1:] not in seen else set()) if v[0] == '#' else {v}
    return out
def items(i):
    if isinstance(i, list): return frozenset().union(*map(items, i))
    if isinstance(i, dict): i = i['item'] if 'item' in i else '#' + i['tag'] if 'tag' in i else i.get('items', [])
    if isinstance(i, list): return items(i)
    return frozenset(tag(i[1:]) if i[0] == '#' else {i})
def load(root):
    for d in dirs(root, 'recipe'):
        for f in d.rglob('*.json'):
            j = json.loads(f.read_text()); t = j.get('type', '').split(':')[-1]
            r = j.get('result'); r = r.get('id', r.get('item')) if isinstance(r, dict) else r
            if t == 'crafting_shaped': yield f.stem, r, [[items(j['key'][c]) if c != ' ' else None for c in row] for row in j['pattern']]
            elif t == 'crafting_shapeless': yield f.stem, r, [items(i) for i in j['ingredients']]
def flat(p): return [c for row in p for c in row if c] if isinstance(p[0], list) else p
def match(a, b):
    """can every one of a be given its own of b"""
    if len(a) != len(b): return False
    got = {}
    def put(i, seen):
        for k, y in enumerate(b):
            if k not in seen and a[i] & y:
                seen.add(k)
                if k not in got or put(got[k], seen): got[k] = i; return True
        return False
    return all(put(i, set()) for i in range(len(a)))
def clash(a, b):
    if isinstance(a[0], list) and isinstance(b[0], list):
        if len(a) != len(b) or len(a[0]) != len(b[0]): return False
        same = lambda q: all((x is None) == (y is None) and (x is None or x & y) for r, s in zip(a, q) for x, y in zip(r, s))
        return same(b) or same([r[::-1] for r in b])
    return match(flat(a), flat(b))
own, van = list(load('src/main/generated')) + list(load('src/main/resources')), list(load(sys.argv[1]))
GENERAL = {'chest', 'bookshelf', 'furnace', 'dirty_glass'}  # hooks/Recipes.java lets the specific one go first
bad = [(n, r, m, q) for n, r, p in own for m, q, o in van if r != q and clash(p, o)]
bad += [(n, r, m, q) for i, (n, r, p) in enumerate(own) for m, q, o in own[:i] if r != q and clash(p, o)]
bad = [b for b in bad if not {b[0], b[2]} & GENERAL]
for b in bad: print('%s (%s) = %s (%s)' % b)
print(len(own), 'own,', len(van), 'vanilla,', len(bad), 'conflicts')
sys.exit(bool(bad))
