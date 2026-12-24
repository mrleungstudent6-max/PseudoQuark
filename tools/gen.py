#!/usr/bin/env python3
"""Generates every data-driven asset (block manifest, models, loot, recipes, tags, textures).
usage: gen.py <dir holding extracted vanilla assets/ and data/>
Vanilla JSON is only used as a template; vanilla textures are referenced by id, never copied."""
import json, os, sys, shutil, glob, re, zlib
import numpy as np
from PIL import Image
V = sys.argv[1]
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'generated')
NS = 'pseudoquark'
shutil.rmtree(ROOT, ignore_errors=True)
def P(i): return i if ':' in i else f'{NS}:{i}'
def B(i):  # block texture/model id
    n, p = P(i).split(':'); return f'{n}:block/{p}'
# loot is described in the short form of newer versions; this spells it out the way this version reads it
PREDICATES = {'can_shear': {'item': 'minecraft:shears'}, 'can_silk_touch': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
def predicate(c):
    if isinstance(c, str): return {'condition': 'minecraft:match_tool', 'predicate': PREDICATES[c.split('/')[1]]}
    if 'type' not in c: return c
    c = dict(c); t = c.pop('type')
    if t == 'minecraft:any_of': t = 'minecraft:alternative'
    if t == 'minecraft:match_block': return {'condition': 'minecraft:block_state_property', 'block': c['blocks'], 'properties': c['state']}
    if 'term' in c: c['term'] = predicate(c['term'])
    if 'terms' in c: c['terms'] = [predicate(x) for x in c['terms']]
    return {'condition': t, **c}
def loot(o):
    if isinstance(o, list): return [loot(x) for x in o]
    if not isinstance(o, dict): return o
    if 'modifier' in o:
        o = dict(o); o['functions'] = [{'function': m['type'], **{k: v for k, v in m.items() if k != 'type'}} for m in o.pop('modifier')]
    c = o.get('condition') if 'type' in o or 'function' in o or 'rolls' in o else None
    if c is not None:
        o = dict(o); c = o.pop('condition')
        o['conditions'] = [predicate(x) for x in (c['terms'] if isinstance(c, dict) and c.get('type') == 'minecraft:all_of' else [c])]
    return {k: v if k in ('conditions', 'components') else loot(v) for k, v in o.items()}
def w(path, obj):
    if 'loot_tables/' in path or 'pseudoquark_inject/' in path: obj = loot(obj)
    f = os.path.join(ROOT, path); os.makedirs(os.path.dirname(f), exist_ok=True)
    json.dump(obj, open(f, 'w'), ensure_ascii=False, indent=1)
# whatever this version does not have yet is left out of tags
def known(kind, i):
    if not i.startswith('minecraft:') or kind not in ('block', 'item'): return True
    return any(os.path.exists(os.path.join(V, f'assets/minecraft/{d}/{i[10:]}.json')) for d in ('blockstates', 'models/item'))
def vj(path): return json.load(open(os.path.join(V, path)))
A = f'assets/{NS}/'; D = f'data/{NS}/'
manifest, en, zh, tags = [], {}, {}, {}
def tag(kind, name, val):
    n, p = name.split(':') if ':' in name else ('minecraft', name)
    tags.setdefault((n, kind, p), []).append(val)
def model(name, parent, tex): w(A+f'models/block/{name}.json', {'parent': parent if ':' in parent else 'minecraft:block/'+parent, 'textures': tex})
def rawmodel(name, m): w(A+f'models/block/{name}.json', m)
def state(name, s): w(A+f'blockstates/{name}.json', s)
tints = {}  # item colours, applied by the client code
def itemdef(name, m, tint=None):
    if tint is not None: tints[name] = tint
    if m != f'{NS}:item/{name}': w(A+f'models/item/{name}.json', {'parent': m})
def flat(name, tex=None):
    w(A+f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': tex or f'{NS}:item/{name}'}})
    itemdef(name, f'{NS}:item/{name}')
def mid(n): return f'{NS}:block/{n}'
def one(name): state(name, {'variants': {'': {'model': mid(name)}}})
def clone(kind, src, dst, sub):
    s = json.dumps(vj(f'assets/minecraft/{kind}/{src}.json'))
    for a, b in sub: s = s.replace(a, b)
    w(A+f'{kind}/{dst}.json', json.loads(s))
def drop(name, item=None, count=None, cond=None):
    e = {'type': 'minecraft:item', 'name': P(item or name)}
    if count: e['modifier'] = [{'type': 'minecraft:set_count', 'count': count}, {'type': 'minecraft:explosion_decay'}]
    w(D+f'loot_tables/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'condition': cond or {'type': 'minecraft:survives_explosion'}, 'entries': [e], 'rolls': 1}]})
def dropdouble(name, prop='type', val='double'):
    w(D+f'loot_tables/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'entries': [{'type': 'minecraft:item', 'name': P(name), 'modifier': [
        {'type': 'minecraft:set_count', 'condition': {'type': 'minecraft:match_block', 'blocks': P(name), 'state': {prop: val}}, 'count': 2}, {'type': 'minecraft:explosion_decay'}]}], 'rolls': 1}]})
SHEAR = {'type': 'minecraft:any_of', 'terms': ['minecraft:tool/can_shear', 'minecraft:tool/can_silk_touch']}
def cond(*f): return [{'condition': f'{NS}:feature', 'feature': x} for x in f]
rcount = 0
def ingredient(i):
    if isinstance(i, list): return [ingredient(x) for x in i]
    return {'tag': i[1:]} if i[0] == '#' else {'item': i}
def recipe(name, feature, body):
    global rcount; rcount += 1
    body = {k: {c: ingredient(i) for c, i in v.items()} if k == 'key' else ingredient(v) if k in ('ingredient', 'ingredients') else v for k, v in body.items()}
    out = body.get('result') # this version names what comes out with "item", cooking and stonecutting with a plain string
    if isinstance(out, dict):
        if 'crafting' in body['type']: body['result'] = {'item': out['id'], **{k: v for k, v in out.items() if k != 'id'}}
        else: body['result'] = out['id']; body.update({'count': out.get('count', 1)} if 'stonecutting' in body['type'] else {})
    fs = [feature] if isinstance(feature, str) else feature
    w(D+f'recipes/{name}.json', {'fabric:load_conditions': cond(*fs), **body})
def res(i, n): return {'id': P(i), **({'count': n} if n > 1 else {})}
def shaped(name, f, pat, key, out, n=1, cat='building'):
    recipe(name, f, {'type': 'minecraft:crafting_shaped', 'key': key, 'pattern': pat, 'result': res(out, n)})
def shapeless(name, f, ing, out, n=1, cat='building'):
    recipe(name, f, {'type': 'minecraft:crafting_shapeless', 'ingredients': ing, 'result': res(out, n)})
def cut(name, f, i, out, n=1): recipe(name+'_stonecutting', f, {'type': 'minecraft:stonecutting', 'ingredient': i, 'result': res(out, n)})
def smelt(name, f, i, out, xp=0.1, t=200, ty='smelting'): recipe(name, f, {'type': 'minecraft:'+ty, 'cookingtime': t, 'experience': xp, 'ingredient': i, 'result': res(out, 1)})

# ---------------------------------------------------------------- tags inherited from the copied block
_vt = {}
def rtag(p):
    if p not in _vt:
        out = set()
        for v in vj(f'data/minecraft/tags/blocks/{p}.json')['values']:
            v = v if isinstance(v, str) else v['id']
            out |= rtag(v[11:]) if v.startswith('#') else {v}
        _vt[p] = out
    return _vt[p]
INHERIT = ['dragon_immune']
# there are no tags for tools yet: (tool, level) by the name of the copied block, own copies pass theirs on
TOOLS = [(r'glass|_wool|carpet|glowstone|_lamp|sea_lantern|repeater|flower_pot|roots', None, 0), (r'leaves|hay_block', 'hoe', 0), (r'^(sand|dirt)$', 'shovel', 0), (r'^obsidian$', 'pickaxe', 3), (r'^iron_block$', 'pickaxe', 1),
    (r'^(oak|spruce|birch|jungle|acacia|dark_oak|crimson|warped|stripped)_|bookshelf|mushroom|^chest$|ladder|^vine$', 'axe', 0), (r'', 'pickaxe', 0)]
own_tools = {}
def tooling(c):
    n, p = c.split(':')
    return own_tools[p] if n == NS else next((t, l) for r, t, l in TOOLS if re.search(r, p))
def block(id, type, copy, feature, name=None, zhname=None, derive=None, mine=None, **kw):
    """derive=(key, translation key of the source thing) -> composed runtime name"""
    e = {'id': id, 'type': type, 'copy': copy if ':' in copy else 'minecraft:'+copy, 'feature': feature, **kw}
    if derive: e['name'] = list(derive)
    else: en[f'block.{NS}.{id}'] = name; zh[f'block.{NS}.{id}'] = zhname
    manifest.append(e)
    c = e['copy']
    for t in INHERIT:
        if c in rtag(t): tag('block', t, P(id))
    t, l = (mine, 0) if mine else tooling(c); own_tools[id] = t, l
    if t: e['tool'] = t
    if l: e['level'] = l
def item(id, feature, name, zhname, tex=True, type='item', **kw):
    manifest.append({'id': id, 'type': type, 'feature': feature, 'item': True, **kw})
    en[f'item.{NS}.{id}'] = name; zh[f'item.{NS}.{id}'] = zhname
    if tex: flat(id)
DERIVED = {'vertical': ('Vertical %s', '直立%s'), 'hedge': ('%s Hedge', '%s樹籬'), 'hollow': ('Hollow %s', '中空%s'), 'post': ('%s Post', '%s細柱'),
           'carpet': ('%s Carpet', '%s地毯'), 'stool': ('%s Stool', '%s凳子'), 'shingles': ('%s Shingles', '%s屋瓦'), 'shingle_slab': ('%s Shingle Slab', '%s屋瓦半磚'),
           'shingle_stairs': ('%s Shingle Stairs', '%s屋瓦樓梯'), 'framed_glass': ('%s Framed Glass', '%s鐵框玻璃'), 'framed_glass_pane': ('%s Framed Glass Pane', '%s鐵框玻璃片'),
           'bookshelf': ('%s Bookshelf', '%s書架'), 'ladder': ('%s Ladder', '%s梯子'), 'chest': ('%s Chest', '%s箱子'), 'shard': ('%s Glass Shard', '%s玻璃碎片')}
for k, (a, b) in DERIVED.items(): en[f'{NS}.derived.{k}'] = a; zh[f'{NS}.derived.{k}'] = b

# ---------------------------------------------------------------- textures (all procedural)
def rng(s): return np.random.default_rng(zlib.crc32(s.encode()))
def hexc(h): return np.array([int(h[i:i+2], 16) for i in (0, 2, 4)], float)
def save(name, a, kind='block'):
    a = np.clip(a, 0, 255).astype(np.uint8)
    f = os.path.join(ROOT, A, 'textures', kind, name+'.png'); os.makedirs(os.path.dirname(f), exist_ok=True)
    Image.fromarray(a, 'RGBA' if a.shape[2] == 4 else 'RGB').save(f)
def avg(tex):
    im = np.array(Image.open(os.path.join(V, f'assets/minecraft/textures/block/{tex}.png')).convert('RGBA'), float)[:16]
    m = im[..., 3] > 128; return im[m][:, :3].mean(0)
def rough(name, c, amp=10, blobs=1.0):
    r = rng(name); n = r.normal(0, 1, (16, 16)); s = n.copy()
    for ax in (0, 1): s = s + np.roll(s, 1, ax) * .6 * blobs
    s = s / s.std(); s = np.round(s * 1.5) / 1.5
    return c + (s * amp)[..., None]
def layered(name, c, amp=9):
    r = rng(name); rows = r.normal(0, 1, 16); rows = np.round(rows * 1.5) / 1.5
    return c + (rows * amp)[:, None, None] + r.normal(0, amp / 3, (16, 16))[..., None]
def bricks(name, c, bw=8, bh=4, amp=6, mortar=.68):
    a = rough(name, c, amp, .4); r = rng(name+'b')
    for y in range(16):
        row = y // bh; off = (row % 2) * (bw // 2)
        for x in range(16):
            u = (x + off) % 16; col = u // bw
            a[y, x] += np.random.default_rng(zlib.crc32(f'{name}{row}{col}'.encode())).normal(0, 6)
            if y % bh == bh - 1 or u % bw == bw - 1: a[y, x] = c * mortar
            elif y % bh == 0 or u % bw == 0: a[y, x] += 14
    return a
def polished(name, c):
    a = rough(name, c, 5, .6); a[0, :] += 22; a[:, 0] += 16; a[15, :] -= 30; a[:, 15] -= 24; return a
def chiseled(name, c):
    a = polished(name, c)
    for k, d in ((3, -34), (4, 18)): a[k, k:16-k] += d; a[15-k, k:16-k] += d; a[k:16-k, k] += d; a[k:16-k, 15-k] += d
    a[7:9, 6:10] -= 34; a[6:10, 7:9] -= 20; return a
def pillar(name, c):
    a = rough(name, c, 4, .4)
    for x in range(16): a[:, x] += {0: 16, 15: -28}.get(x, (-26 if x % 4 == 3 else 10 if x % 4 == 0 else 0))
    a[0] = c * 1.14; a[1] = c * .75; a[15] = c * .7; a[14] = c * 1.08; return a
def planks(name, c):
    a = rough(name, c, 3, .2); r = rng(name)
    for y in range(16): a[y] += r.normal(0, 5)
    for y in range(3, 16, 4): a[y] = c * .7
    for i, y in enumerate(range(0, 16, 4)): a[y:y+3, (i * 7 + 3) % 16] = c * .74
    return a
def bark(name, c):
    r = rng(name); a = c + (r.normal(0, 9, 16))[None, :, None] + r.normal(0, 6, (16, 16))[..., None]
    for _ in range(9):
        x, y, l = r.integers(0, 16), r.integers(0, 16), r.integers(3, 8)
        for k in range(l): a[(y+k) % 16, x] = c * .72
    return a
def rings(name, barkc, c):
    a = rough(name, c, 3, .2); yy, xx = np.mgrid[0:16, 0:16]; d = np.maximum(abs(xx-7.5), abs(yy-7.5)).astype(int)
    a[d % 2 == 1] -= 20; a[d == 7] = barkc; return a
def alpha(a, m): return np.dstack([a, np.where(m, 255, 0)])
def leaves(name, c):
    r = rng(name); a = rough(name, c, 20, .5); m = r.random((16, 16)) > .22; return alpha(a, m)
def lamp(name, c, glow=hexc('ffd98a')):
    a = polished(name, c); yy, xx = np.mgrid[0:16, 0:16]; d = np.hypot(xx-7.5, yy-7.5)
    k = np.clip(1.35 - d / 6, 0, 1)[..., None]; k = np.round(k * 5) / 5; return a * (1-k) + glow * 1.05 * k
def crate(name, frame, c, spots=True):
    a = rough(name, c, 16, .7); r = rng(name)
    if spots:
        for _ in range(9):
            x, y = r.integers(2, 13, 2); a[y:y+3, x:x+3] = c * r.uniform(.8, 1.2); a[y, x] = c * 1.35; a[y+2, x+2] = c * .6
    p = planks(name+'p', frame); e = np.zeros((16, 16), bool); e[[0, 1, 14, 15]] = 1; e[:, [0, 1, 14, 15]] = 1; a[e] = p[e]; a[2, 2:14] *= .7; a[2:14, 2] *= .75; return a
def crateside(name, frame):
    a = planks(name, frame); a[:, :2] = frame * .8; a[:, 14:] = frame * .7; a[0] = frame*1.15; a[15] = frame*.6; return a
def sack(name, c):
    r = rng(name); a = c + (((np.add.outer(np.arange(16), np.arange(16)) % 2) * 2 - 1) * 5)[..., None] + r.normal(0, 4, (16, 16))[..., None]
    a[0] *= .8; a[15] *= .7; a[:, 0] *= .88; a[:, 15] *= .8; return a
def bundle(name, c, tie=hexc('6b4a2b')):
    a = rough(name, c, 3, .2)
    for x in range(16): a[:, x] += (-30 if x % 4 == 3 else 16 if x % 4 == 1 else 0)
    for y in (3, 12): a[y] = tie; a[y+1] = tie * .75
    return a
def dots(name, c):
    a = rough(name, c * .8, 4, .2)
    for y in range(0, 16, 4):
        for x in range(0, 16, 4): a[y+0:y+3, x:x+3] = c * 1.1; a[y+1, x+1] = c * 1.3
    return a
def grid_alpha(name, c, step=4, th=1):
    yy, xx = np.mgrid[0:16, 0:16]; m = ((xx % step) < th) | ((yy % step) < th) | (xx == 15) | (yy == 15); return alpha(rough(name, c, 7, .3), m)
def frame_glass(name, c, tint=None):
    a = np.zeros((16, 16, 4)); f = rough(name, hexc('b9bcc0'), 5, .2)
    if tint is not None: a[..., :3] = tint; a[..., 3] = 110
    e = np.zeros((16, 16), bool); e[[0, 15]] = 1; e[:, [0, 15]] = 1; e[7:9] = 1; e[:, 7:9] = 1
    a[e, :3] = f[e] if tint is None else f[e] * .55 + tint * .45; a[e, 3] = 255; return a
def ladder_tex(name, c):
    a = rough(name, c, 5, .2); m = np.zeros((16, 16), bool); m[:, 2:4] = 1; m[:, 12:14] = 1
    for y in (1, 5, 9, 13): m[y:y+2, 1:15] = 1; a[y+1] *= .72
    a[:, 3] *= .75; a[:, 13] *= .75; return alpha(a, m)
def sapling_tex(name, c, stem=hexc('6b4a2b')):
    r = rng(name); a = np.zeros((16, 16, 4)); a[9:16, 7:9, :3] = stem; a[9:16, 7:9, 3] = 255
    for y in range(1, 11):
        half = 1 + 5 * np.sin((y) / 11 * np.pi)
        for x in range(16):
            if abs(x-7.5) < half and r.random() > .15: a[y, x] = [*np.clip(c + r.normal(0, 18), 0, 255), 255]
    return a
def door_tex(name, c, half):
    a = planks(name, c); a[:, [0, 15]] = c*.65; a[0 if half == 'top' else 15] = c*.6; m = np.ones((16, 16), bool)
    if half == 'top': m[3:8, 3:7] = 0; m[3:8, 9:13] = 0
    else: a[2:4, 12:14] = hexc('444444')
    a[10:14, 3:13] *= .85; return alpha(a, m)
def sprite(rows, pal, name, kind='item'):
    a = np.zeros((16, 16, 4))
    for y, r_ in enumerate(rows):
        for x, ch in enumerate(r_):
            if ch in pal: a[y, x] = [*(hexc(pal[ch]) if isinstance(pal[ch], str) else np.clip(pal[ch], 0, 255)), 255]
    save(name, a, kind)
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'content.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'world.py'), encoding='utf-8').read())
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'client.py'), encoding='utf-8').read())

# ---- wooden things burn as long as those of the game; not every version reads that off the tags
def tagged(p, n='minecraft'):
    for x in tags.get((n, 'item', p), []):
        if isinstance(x, str): yield from tagged(*x[1:].split(':')[::-1]) if x[0] == '#' else [x.split(':')[1]]
BURN = {i: t for p, t in {'logs_that_burn': 300, 'planks': 300, 'wooden_stairs': 300, 'wooden_slabs': 150, 'wooden_fences': 300, 'fence_gates': 300, 'wooden_doors': 200, 'wooden_trapdoors': 300, 'wooden_pressure_plates': 300, 'wooden_buttons': 100, 'saplings': 100}.items() for i in tagged(p)}
for m in manifest:
    if m['id'] in BURN: m.setdefault('fuel', BURN[m['id']])

# ---------------------------------------------------------------- write
FOLDER = {'block': 'blocks', 'item': 'items', 'entity_type': 'entity_types'}
for (n, k, p), v in tags.items():
    if n == 'minecraft' and not os.path.exists(os.path.join(V, f'data/minecraft/tags/{FOLDER.get(k, k)}/{p}.json')): print('no vanilla tag', k, p); continue
    for x in [x for x in v if isinstance(x, str) and not known(k, x)]: print('not in this version:', k, p, x); v.remove(x)
    w(f'data/{n}/tags/{FOLDER.get(k, k)}/{p}.json', {'values': sorted({json.dumps(x): x for x in v}.values(), key=json.dumps)})
# this version draws every block solid unless it is told otherwise: read it off the textures
def textures(m):
    out, at = {}, m
    while at:
        k, _, n = at.partition(':') if ':' in at else ('minecraft', ':', at)
        f = next((f for f in (os.path.join(ROOT, f'assets/{k}/models/{n}.json'), os.path.join(V, f'assets/{k}/models/{n}.json')) if os.path.exists(f)), None)
        if not f: break
        j = json.load(open(f)); out = {**j.get('textures', {}), **out}; at = j.get('parent')
    return {t for t in out.values() if not t.startswith('#')}
def opacity(t):
    k, _, n = t.partition(':') if ':' in t else ('minecraft', ':', t)
    f = next((f for f in (os.path.join(ROOT, f'assets/{k}/textures/{n}.png'), os.path.join(V, f'assets/{k}/textures/{n}.png')) if os.path.exists(f)), None)
    if not f: print('no texture', t); return set()
    return set(np.unique(np.array(Image.open(f).convert('RGBA'))[..., 3]).tolist())
def models(o): return [o['model']] if isinstance(o, dict) and isinstance(o.get('model'), str) else [m for x in (o.values() if isinstance(o, dict) else o if isinstance(o, list) else []) for m in models(x)]
layers = {'cutout': [], 'translucent': []}
for f in sorted(os.listdir(os.path.join(ROOT, A+'blockstates'))):
    a = {x for m in set(models(json.load(open(os.path.join(ROOT, A+'blockstates', f))))) for t in textures(m) for x in opacity(t)}
    if f.endswith('_leaves.json'): continue # the game picks their layer by the graphics setting
    if a - {0, 255}: layers['translucent'].append(f[:-5])
    elif 0 in a: layers['cutout'].append(f[:-5])
w('pseudoquark_layers.json', [layers]); print({k: len(v) for k, v in layers.items()})
w('pseudoquark_manifest.json', manifest); w('pseudoquark_tints.json', [tints])
for l in ('zh_tw', 'zh_hk'): w(A+f'lang/{l}.json', zh)
w(A+'lang/en_us.json', en)
print(len(manifest), 'entries', rcount, 'recipes'); assert len({m['id'] for m in manifest}) == len(manifest)
