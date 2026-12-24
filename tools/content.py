# executed inside gen.py
COLORS = ['white','orange','magenta','light_blue','yellow','lime','pink','gray','light_gray','cyan','purple','blue','brown','green','red','black']
RGB = dict(zip(COLORS, map(hexc, ['e9ecec','f07613','bd44b3','3aafd9','f8c627','70b919','ed8dac','3e4447','8e8e86','158991','792aac','35399d','724728','546d1b','a12722','141519'])))
CNAME = lambda c: f'color.minecraft.{c}'
# ---- generic shapes
def cube(id, copy, f, n, z, tex=None, **kw):
    block(id, 'cube', copy, f, n, z, **kw); model(id, 'cube_all', {'all': tex or B(id)}); one(id); itemdef(id, mid(id)); drop(id)
def column(id, copy, f, n, z, side, end, rotate=True, **kw):
    block(id, 'pillar' if rotate else 'cube', copy, f, n, z, **kw); t = {'end': end, 'side': side}
    model(id, 'cube_column', t); itemdef(id, mid(id)); drop(id)
    if rotate:
        model(id+'_horizontal', 'cube_column_horizontal', t); clone('blockstates', 'oak_log', id, [('minecraft:block/oak_log', mid(id))])
    else: one(id)
def cratebox(id, copy, f, n, z, **kw):
    block(id, 'cube', copy, f, n, z, **kw); model(id, 'cube_bottom_top', {'top': B(id+'_top'), 'side': B(id+'_side'), 'bottom': B(id+'_side')}); one(id); itemdef(id, mid(id)); drop(id)
VS = {}
def vslab(id, slab, base, f, t):
    """vertical slab; t = slab textures"""
    block(id, 'vslab', slab, f, derive=('vertical', slab), base=base)
    rawmodel(id, {'parent': 'minecraft:block/block', 'textures': {'particle': '#side', **t}, 'elements': [{'from': [0, 0, 0], 'to': [16, 16, 8], 'faces': {
        'north': {'texture': '#side', 'cullface': 'north'}, 'south': {'texture': '#side'}, 'up': {'texture': '#top', 'cullface': 'up'}, 'down': {'texture': '#bottom', 'cullface': 'down'},
        'east': {'texture': '#side', 'cullface': 'east'}, 'west': {'texture': '#side', 'cullface': 'west'}}}]})
    m = mid(id); model(id+'_double', 'cube_bottom_top', t)
    state(id, {'variants': {'type=north': {'model': m}, 'type=east': {'model': m, 'y': 90, 'uvlock': True}, 'type=south': {'model': m, 'y': 180, 'uvlock': True}, 'type=west': {'model': m, 'y': 270, 'uvlock': True}, 'type=double': {'model': m+'_double'}}})
    itemdef(id, m); dropdouble(id)
    shaped(id, [f, 'vertical_slabs'] if f != 'vertical_slabs' else f, ['#', '#', '#'], {'#': slab}, id, 3)
    shapeless(id+'_revert', [f, 'vertical_slabs'] if f != 'vertical_slabs' else f, [P(id)], slab)
def stem(id): return re.sub(r'bricks$', 'brick', re.sub(r'shingles$', 'shingle', re.sub(r'tiles$', 'tile', re.sub(r'_block$|_planks$', '', id))))
def family(id, f, kinds, tex=None, names=None, cutfrom=(), derive=None):
    """kinds: s=slab t=stairs w=wall; texture dict or id"""
    t = tex if isinstance(tex, dict) else {k: tex or B(id) for k in ('top', 'side', 'bottom')}
    s = stem(id); b = P(id); n, z = names or (None, None)
    if 't' in kinds:
        i = s+'_stairs'; block(i, 'stairs', b, f, n and n+' Stairs', z and z+'樓梯', derive=derive and derive['t'], base=b)
        for v, p in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')): model(i+v, p, t)
        clone('blockstates', 'oak_stairs', i, [('minecraft:block/oak_stairs', mid(i))]); itemdef(i, mid(i)); drop(i); tag('block', 'stairs', P(i)); tag('item', 'stairs', P(i))
        shaped(i, f, ['#  ', '## ', '###'], {'#': b}, i, 4)
    if 's' in kinds:
        i = s+'_slab'; block(i, 'slab', b, f, n and n+' Slab', z and z+'半磚', derive=derive and derive['s'])
        model(i, 'slab', t); model(i+'_top', 'slab_top', t); state(i, {'variants': {'type=bottom': {'model': mid(i)}, 'type=top': {'model': mid(i+'_top')}, 'type=double': {'model': mid(id)}}})
        itemdef(i, mid(i)); dropdouble(i); tag('block', 'slabs', P(i)); tag('item', 'slabs', P(i)); shaped(i, f, ['###'], {'#': b}, i, 6)
        shaped(i+'_to_block', [f, 'slabs_to_blocks'], ['##'], {'#': P(i)}, id); vslab(s+'_vertical_slab', P(i), b, f, t)
    if 'w' in kinds:
        i = s+'_wall'; block(i, 'wall', b, f, n and n+' Wall', z and z+'牆')
        for v in ('post', 'side', 'side_tall'): model(f'{i}_{v}', f'template_wall_{v}', {'wall': t['side']})
        model(i+'_inventory', 'wall_inventory', {'wall': t['side']}); clone('blockstates', 'cobblestone_wall', i, [('minecraft:block/cobblestone_wall', mid(i))])
        itemdef(i, mid(i+'_inventory')); drop(i); tag('block', 'walls', P(i)); tag('item', 'walls', P(i)); shaped(i, f, ['###', '###'], {'#': b}, i, 6)
    if copyable(id):
        for src in (b, *cutfrom):
            q = '' if src == b else '_from_'+src.split(':')[1]
            for k, sfx, c in (('t', '_stairs', 1), ('s', '_slab', 2), ('w', '_wall', 1)):
                if k in kinds: cut(s+sfx+q, f, src, s+sfx, c)
def copyable(id):
    e = next(m for m in manifest if m['id'] == id); return e['copy'] in rtag('mineable/pickaxe')
def stoneset(id, f, copy, n, z, c, base=None, brick=None, kinds='stw', extra=True, tex=None):
    """bricks + chiseled + pillar out of `base`"""
    brick = brick or id+'_bricks'; src = base or P(id)
    save(brick, bricks(brick, c)); cube(brick, copy, f, n+' Bricks', z+'磚'); 
    fine = next((r for q in ('polished_', 'cut_') for r in [src.replace(':', ':'+q)] if any(m['id'] == r.split(':')[1] for m in manifest) or r.startswith('minecraft:') and os.path.exists(os.path.join(V, f'assets/minecraft/textures/block/{q}{src[10:]}.png'))), None)
    if fine: shaped(brick, f, ['#P', 'P#'], {'#': src, 'P': fine}, brick, 4)  # four of the plain stone already make the polished or cut one
    else: shaped(brick, f, ['##', '##'], {'#': src}, brick, 4)
    cut(brick, f, src, brick)
    family(brick, f, kinds, names=(n+' Brick', z+'磚'), cutfrom=(src,))
    if extra:
        ch = 'chiseled_'+brick; save(ch, chiseled(ch, c)); cube(ch, copy, f, 'Chiseled '+n+' Bricks', '雕刻'+z+'磚')
        shaped(ch, f, ['#', '#'], {'#': P(stem(brick)+'_slab')}, ch); cut(ch, f, src, ch); cut(ch+'_2', f, P(brick), ch)
        pl = id+'_pillar'; save(pl, pillar(pl, c)); save(pl+'_top', polished(pl+'t', c)); column(pl, copy, f, n+' Pillar', z+'柱', B(pl), B(pl+'_top'))
        shaped(pl, f, ['#', '#'], {'#': P(brick)}, pl, 2); cut(pl, f, src, pl); cut(pl+'_2', f, P(brick), pl)

# ================================================================ BUILDING
f = 'celebratory_lamps'
for i, n, z, t, src in (('stone_lamp', 'Stone Lamp', '石燈', polished, 'stone'), ('stone_brick_lamp', 'Stone Brick Lamp', '石磚燈', bricks, 'stone_bricks')):
    save(i, lamp(i, avg('stone'))); cube(i, src, f, n, z, light=15); shaped(i, f, [' S ', 'STS', ' G '], {'S': 'minecraft:'+src, 'T': 'minecraft:torch', 'G': 'minecraft:glass'}, i, 4)

f = 'compressed_blocks'
def nine(i, src, f=f):
    if i == 'nether_wart_sack':  # nine of them are vanilla's nether wart block; the leather comes back as the item's crafting remainder
        shaped(i, f, ['###', '#L#', '###'], {'#': src, 'L': 'minecraft:leather'}, i); shapeless(i+'_unpack', f, [P(i)], src, 8, 'misc'); return
    shaped(i, f, ['###']*3, {'#': src}, i); shapeless(i+'_unpack', f, [P(i)], src, 9, 'misc')
def flesh(name):
    a = rough(name, hexc('8f4a35'), 18, .5); r = rng(name+'s')
    for c in ('6f7a3a', '6f7a3a', '5f2a22', '5f2a22', 'b0664a', 'b0664a', '6f7a3a'):
        x, y = r.integers(0, 13, 2); a[y:y+2, x:x+4] = hexc(c); a[y+2, x+1:x+3] = hexc(c)*.85
    return a
def flints(name):
    a = np.zeros((16, 16, 3)); a[:] = hexc('2b2a2e')
    for y in range(0, 16, 4):
        for x in range(-2*(y//4 % 2), 16, 4):
            for q in range(3):
                for w_ in range(3):
                    if 0 <= x+w_ < 16: a[y+q, x+w_] = hexc('55545a')*(1.25 if q == 0 and w_ < 2 else .75 if q+w_ > 2 else 1)
    return a
for i, n, z, src, copy, tx, kw in [
    ('rotten_flesh_block', 'Block of Rotten Flesh', '腐肉塊', 'rotten_flesh', 'nether_wart_block', flesh, {}), ('flint_block', 'Block of Flint', '燧石塊', 'flint', 'andesite', flints, {}),
    ('charcoal_block', 'Block of Charcoal', '木炭方塊', 'charcoal', 'coal_block', lambda k: polished(k, hexc('2f2a24')), {'fuel': 16000}),
    ('blaze_powder_block', 'Block of Blaze Powder', '烈焰粉方塊', 'blaze_powder', 'glowstone', lambda k: rough(k, hexc('e8a21c'), 26), {'light': 15}),
    ('leather_block', 'Block of Leather', '皮革方塊', 'leather', 'brown_wool', lambda k: bricks(k, hexc('a5552e'), 16, 8), {})]:
    save(i, tx(i)); cube(i, copy, f, n, z, **kw); nine(i, 'minecraft:'+src)
for i, n, z, src, copy, c, kw in [
    ('blaze_lantern', 'Blaze Rod Bundle', '烈焰棒束', 'blaze_rod', 'glowstone', 'f2b22a', {'light': 15}), ('sugar_cane_block', 'Sugar Cane Bundle', '甘蔗捆', 'sugar_cane', 'hay_block', '8fbf62', {}),
    ('cactus_block', 'Cactus Bundle', '仙人掌捆', 'cactus', 'hay_block', '4f7d33', {}), ('chorus_fruit_block', 'Block of Chorus Fruit', '歌萊果方塊', 'chorus_fruit', 'purpur_block', '8f6a8f', {}),
    ('paper_bundle', 'Paper Bundle', '紙捆', 'paper', 'hay_block', 'e4e2d6', {}), ('stick_block', 'Stick Bundle', '木棍捆', 'stick', 'oak_planks', '896727', {'fuel': 900}), ('bamboo_bundle', 'Bamboo Bundle', '竹子捆', 'bamboo', 'bamboo_block', '7f9a3a', {'fuel': 450})]:
    save(i+'_side', bundle(i, hexc(c))); save(i+'_top', dots(i+'t', hexc(c))); column(i, copy, f, n, z, B(i+'_side'), B(i+'_top'), **kw)
    if src == 'bamboo':  # 3x3 bamboo is already vanilla's bamboo block -> four blocks of it
        shaped(i, f, ['##', '##'], {'#': 'minecraft:bamboo_block'}, i); shapeless(i+'_unpack', f, [P(i)], 'minecraft:bamboo_block', 4)
    else: nine(i, 'minecraft:'+src)
woodc = hexc('8a6a3f')
for i, n, z, src, c in [('apple_crate', 'Apple Crate', '蘋果箱', 'apple', 'd42a2a'), ('golden_apple_crate', 'Golden Apple Crate', '金蘋果箱', 'golden_apple', 'f3cf3c'), ('potato_crate', 'Potato Crate', '馬鈴薯箱', 'potato', 'c8a24b'),
    ('carrot_crate', 'Carrot Crate', '胡蘿蔔箱', 'carrot', 'f08a1d'), ('golden_carrot_crate', 'Golden Carrot Crate', '金胡蘿蔔箱', 'golden_carrot', 'f0b83c'), ('beetroot_crate', 'Beetroot Crate', '甜菜根箱', 'beetroot', '8f2430'),
    ('cocoa_bean_sack', 'Cocoa Bean Sack', '可可豆袋', 'cocoa_beans', '7a4524'), ('nether_wart_sack', 'Nether Wart Sack', '地獄疙瘩袋', 'nether_wart', '8c1f22'), ('gunpowder_sack', 'Gunpowder Sack', '火藥袋', 'gunpowder', '6d6d6d'),
    ('feather_sack', 'Feather Sack', '羽毛袋', 'feather', 'e9e9ea'), ('glow_berry_sack', 'Glow Berry Sack', '螢光莓袋', 'glow_berries', 'f0a93a'), ('sweet_berry_sack', 'Sweet Berry Sack', '甜莓袋', 'sweet_berries', 'b3202a')]:
    fr = hexc('b89a6a') if 'sack' in i else woodc
    save(i+'_top', crate(i, fr, hexc(c), 'powder' not in i)); save(i+'_side', sack(i, fr) if 'sack' in i else crateside(i, fr))
    cratebox(i, 'brown_wool' if 'sack' in i else 'oak_planks', f, n, z, **({'light': 14} if i.startswith('glow_b') else {})); nine(i, 'minecraft:'+src)
tag('block', 'beacon_base_blocks', P('golden_apple_crate'))

f = 'duskbound_blocks'; c = hexc('5a3f7d')
save('duskbound_block', bricks('duskbound_block', c, 16, 8)); cube('duskbound_block', 'obsidian', f, 'Duskbound Block', '暮縛方塊', hard=[10, 600], dragonproof=True)
shaped('duskbound_block', f, ['PPP', 'POP', 'PPP'], {'P': 'minecraft:purpur_block', 'O': 'minecraft:obsidian'}, 'duskbound_block', 16)
family('duskbound_block', f, 'stw', names=('Duskbound', '暮縛'))
save('duskbound_lantern', lamp('duskbound_lantern', c, hexc('d6a8ff'))); cube('duskbound_lantern', 'obsidian', f, 'Duskbound Lantern', '暮縛燈', light=15, hard=[10, 600]); shaped('duskbound_lantern', f, ['#', 'E', '#'], {'#': P('duskbound_block'), 'E': 'minecraft:ender_pearl'}, 'duskbound_lantern', 2)
for m in [m['id'] for m in manifest if m['id'].startswith('duskbound')]: tag('block', 'dragon_immune', P(m))

def pane(id, copy, f, tex, edge, n=None, z=None, derive=None, bars=False, **kw):
    block(id, 'pane', copy, f, n, z, derive=derive, **kw); src = 'iron_bars' if bars else 'glass_pane'
    if bars:
        for v in ('post', 'post_ends', 'cap', 'cap_alt', 'side', 'side_alt'): model(f'{id}_{v}', f'template_bars_{v}', {'bars': tex, 'edge': tex})
        tag('block', 'bars', P(id))
    else:
        for v in ('post', 'side', 'side_alt', 'noside', 'noside_alt'): model(f'{id}_{v}', f'template_glass_pane_{v}', {'pane': tex, 'edge': edge})
    clone('blockstates', src, id, [(f'minecraft:block/{src}', mid(id))]); flat(id, tex)
f = 'framed_glass'
save('framed_glass', frame_glass('framed_glass', None)); cube('framed_glass', 'glass', f, 'Framed Glass', '鐵框玻璃', hard=[3, 10], type_='glass')
manifest[-1]['type'] = 'glass'; tag('block', 'mineable/pickaxe', P('framed_glass'))
shaped('framed_glass', f, ['IGI', 'GGG', 'IGI'], {'I': 'minecraft:iron_ingot', 'G': 'minecraft:glass'}, 'framed_glass', 8)
pane('framed_glass_pane', 'glass_pane', f, B('framed_glass'), B('framed_glass'), 'Framed Glass Pane', '鐵框玻璃片', hard=[3, 10]); drop('framed_glass_pane'); tag('block', 'mineable/pickaxe', P('framed_glass_pane'))
shaped('framed_glass_pane', f, ['###', '###'], {'#': P('framed_glass')}, 'framed_glass_pane', 16)
for col in COLORS:
    i = col+'_framed_glass'; save(i, frame_glass(i, None, RGB[col])); block(i, 'stained_glass', col+'_stained_glass', f, derive=('framed_glass', CNAME(col)), color=col, hard=[3, 10], mine='pickaxe')
    model(i, 'cube_all', {'all': B(i)}); one(i); itemdef(i, mid(i)); drop(i); shaped(i, f, ['###', '#D#', '###'], {'#': P('framed_glass'), 'D': f'minecraft:{col}_dye'}, i, 8)
    pane(i+'_pane', col+'_stained_glass_pane', f, B(i), B(i), derive=('framed_glass_pane', CNAME(col)), hard=[3, 10], mine='pickaxe'); drop(i+'_pane')
    shaped(i+'_pane', f, ['###', '###'], {'#': P(i)}, i+'_pane', 16)

f = 'gold_bars'; save('gold_bars', grid_alpha('gold_bars', hexc('f0c93a'))); pane('gold_bars', 'iron_bars', f, B('gold_bars'), None, 'Gold Bars', '金柵欄', bars=True); drop('gold_bars')
shaped('gold_bars', f, ['###', '###'], {'#': 'minecraft:gold_ingot'}, 'gold_bars', 16)

# ---- wood types (own sets first so every derived family can use them)
VW = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'pale_oak', 'poplar', 'crimson', 'warped', 'bamboo']
VW = [k for k in VW if os.path.exists(os.path.join(V, f'assets/minecraft/blockstates/{k}_planks.json'))]
def logname(k): return {'crimson': 'crimson_stem', 'warped': 'warped_stem', 'bamboo': 'bamboo_block'}.get(k, k+'_log')
WOODS = {k: dict(planks=f'minecraft:{k}_planks', log='minecraft:'+logname(k), strip='minecraft:stripped_'+logname(k), c=avg(k+'_planks'), ptex=f'minecraft:block/{k}_planks', ltex='minecraft:block/'+logname(k), f=None) for k in VW}
def woodset(k, f, n, z, c, barkc):
    save(k+'_planks', planks(k+'_planks', c)); save(k+'_log', bark(k+'_log', barkc)); save(k+'_log_top', rings(k+'r', barkc, c)); save('stripped_'+k+'_log', layered('stripped_'+k, c, 3)); save('stripped_'+k+'_log_top', rings(k+'s', c*.85, c))
    for i, nn, zz, side, end in ((k+'_log', n+' Log', z+'原木', k+'_log', k+'_log_top'), (k+'_wood', n+' Wood', z+'木塊', k+'_log', k+'_log'), (f'stripped_{k}_log', f'Stripped {n} Log', f'剝皮{z}原木', f'stripped_{k}_log', f'stripped_{k}_log_top'), (f'stripped_{k}_wood', f'Stripped {n} Wood', f'剝皮{z}木塊', f'stripped_{k}_log', f'stripped_{k}_log')):
        column(i, 'oak_log', f, nn, zz, B(side), B(end), flammable=[5, 5], **({} if i.startswith('strip') else {'strip': 'stripped_'+i}))
        for kd in ('block', 'item'): tag(kd, f'{NS}:{k}_logs', P(i))
    for kd in ('block', 'item'): tag(kd, 'logs_that_burn', f'#{NS}:{k}_logs')
    tag('block', 'overworld_natural_logs', P(k+'_log'))
    for a in ('', 'stripped_'): shaped(a+k+'_wood', f, ['##', '##'], {'#': P(a+k+'_log')}, a+k+'_wood', 3)
    p = k+'_planks'; cube(p, 'oak_planks', f, n+' Planks', z+'木材', flammable=[5, 20]); shapeless(p, f, [f'#{NS}:{k}_logs'], p, 4)
    for kd in ('block', 'item'): tag(kd, 'planks', P(p))
    family(p, f, 'st', names=(n, z))
    for s in ('stairs', 'slab'):
        for kd in ('block', 'item'): tag(kd, 'wooden_'+s+('' if s == 'stairs' else 's'), P(f'{k}_{s}'))
    t = {'texture': B(p)}
    i = k+'_fence'; block(i, 'fence', 'oak_fence', f, n+' Fence', z+'柵欄', flammable=[5, 20])
    for v in ('post', 'side', 'inventory'): model(f'{i}_{v}', 'fence_'+v, t)
    clone('blockstates', 'oak_fence', i, [('minecraft:block/oak_fence', mid(i))]); itemdef(i, mid(i+'_inventory')); drop(i); shaped(i, f, ['#S#', '#S#'], {'#': P(p), 'S': 'minecraft:stick'}, i, 3)
    i = k+'_fence_gate'; block(i, 'fence_gate', 'oak_fence_gate', f, n+' Fence Gate', z+'柵欄門', wood=k, flammable=[5, 20])
    for v in ('', '_open', '_wall', '_wall_open'): model(i+v, 'template_fence_gate'+v, t)
    clone('blockstates', 'oak_fence_gate', i, [('minecraft:block/oak_fence_gate', mid(i))]); itemdef(i, mid(i)); drop(i); shaped(i, f, ['S#S', 'S#S'], {'#': P(p), 'S': 'minecraft:stick'}, i, 1, 'redstone')
    i = k+'_button'; block(i, 'button', 'oak_button', f, n+' Button', z+'按鈕', wood=k, ticks=30)
    for v, q in (('', 'button'), ('_pressed', 'button_pressed'), ('_inventory', 'button_inventory')): model(i+v, q, t)
    clone('blockstates', 'oak_button', i, [('minecraft:block/oak_button', mid(i))]); itemdef(i, mid(i+'_inventory')); drop(i); shapeless(i, f, [P(p)], i, 1, 'redstone')
    i = k+'_pressure_plate'; block(i, 'plate', 'oak_pressure_plate', f, n+' Pressure Plate', z+'壓力板', wood=k)
    model(i, 'pressure_plate_up', t); model(i+'_down', 'pressure_plate_down', t); clone('blockstates', 'oak_pressure_plate', i, [('minecraft:block/oak_pressure_plate', mid(i))]); itemdef(i, mid(i)); drop(i); shaped(i, f, ['##'], {'#': P(p)}, i, 1, 'redstone')
    i = k+'_door'; block(i, 'door', 'oak_door', f, n+' Door', z+'門', wood=k)
    for h in ('top', 'bottom'): save(f'{i}_{h}', door_tex(i, c, h))
    for v in ('bottom_left', 'bottom_left_open', 'bottom_right', 'bottom_right_open', 'top_left', 'top_left_open', 'top_right', 'top_right_open'): model(f'{i}_{v}', 'door_'+v, {'top': B(i+'_top'), 'bottom': B(i+'_bottom')})
    clone('blockstates', 'oak_door', i, [('minecraft:block/oak_door', mid(i))]); drop(i, cond={'type': 'minecraft:match_block', 'blocks': P(i), 'state': {'half': 'lower'}}); shaped(i, f, ['##']*3, {'#': P(p)}, i, 3, 'redstone')
    dt = np.zeros((16, 16, 4)); dt[1:15, 4:12] = alpha(planks(i, c), np.ones((16, 16), bool))[1:15, 4:12]; dt[1:15, [4, 11], :3] *= .6; dt[3:6, 6:10] = 0; save(i, dt, 'item'); flat(i)
    i = k+'_trapdoor'; block(i, 'trapdoor', 'oak_trapdoor', f, n+' Trapdoor', z+'地板門', wood=k); a = planks(i, c); m = np.ones((16, 16), bool); m[3:6, 3:7] = m[3:6, 9:13] = m[10:13, 3:7] = m[10:13, 9:13] = 0; a[[0, 15]] *= .7; a[:, [0, 15]] *= .7; save(i, alpha(a, m))
    for v in ('bottom', 'top', 'open'): model(f'{i}_{v}', 'template_orientable_trapdoor_'+v, {'texture': B(i)})
    clone('blockstates', 'spruce_trapdoor', i, [('minecraft:block/spruce_trapdoor', mid(i))]); itemdef(i, mid(i+'_bottom')); drop(i); shaped(i, f, ['###', '###'], {'#': P(p)}, i, 2, 'redstone')
    for i, t1 in (('fence', 'wooden_fences'), ('button', 'wooden_buttons'), ('pressure_plate', 'wooden_pressure_plates'), ('door', 'wooden_doors'), ('trapdoor', 'wooden_trapdoors')):
        for kd in ('block', 'item'): tag(kd, t1, P(f'{k}_{i}'))
    for kd in ('block', 'item'): tag(kd, 'fence_gates', P(k+'_fence_gate'))
    WOODS[k] = dict(planks=P(p), log=P(k+'_log'), strip=P(f'stripped_{k}_log'), c=c, ptex=B(p), ltex=B(k+'_log'), f=f)
LEAVES = {}
for k in ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'pale_oak', 'azalea', 'flowering_azalea', 'orange_poplar', 'red_poplar', 'yellow_poplar']:
    if not os.path.exists(os.path.join(V, f'assets/minecraft/items/{k}_leaves.json')): continue
    t = vj(f'assets/minecraft/items/{k}_leaves.json')['model'].get('tints'); LEAVES[k] = dict(id=f'minecraft:{k}_leaves', tex=f'minecraft:block/{k}_leaves', tint=t[0]['value'] if t else None, f=None,
        log='pseudoquark:azalea_log' if 'azalea' in k else 'minecraft:poplar_log' if 'poplar' in k else f'minecraft:{k}_log')
def leafset(k, f, n, z, c, log, sap=True, extra=None):
    i = k+'_leaves'; save(i, leaves(i, c)); block(i, 'leaves', 'cherry_leaves', f, n+' Leaves', z+'樹葉', flammable=[30, 60], leafcolor='%02x%02x%02x' % tuple(int(v) for v in c)); model(i, 'leaves', {'all': B(i)}); one(i); itemdef(i, mid(i)); tag('block', 'leaves', P(i)); tag('item', 'leaves', P(i))
    s = k+'_sapling'; lt = vj('data/minecraft/loot_table/blocks/oak_leaves.json'); js = json.loads(json.dumps(lt).replace('minecraft:oak_leaves', P(i)).replace('minecraft:oak_sapling', P(s)))
    js.pop('random_sequence', None); js['pools'] = js['pools'][:2]
    if extra: js['pools'].append(extra)
    w(D+f'loot_table/blocks/{i}.json', js); LEAVES[k] = dict(id=P(i), tex=B(i), tint=None, f=f, log=log)
    block(s, 'sapling', 'oak_sapling', f, n+' Sapling', z+'樹苗', tree=k); save(s, sapling_tex(s, c)); model(s, 'cross', {'cross': B(s)}); state(s, {'variants': {'': {'model': mid(s)}}}); flat(s, B(s)); drop(s); tag('block', 'saplings', P(s)); tag('item', 'saplings', P(s))
woodset('ashen', 'ashen_wood', 'Ashen', '灰燼', hexc('8f8780'), hexc('4a4644'))
fruit = {'condition': {'type': 'minecraft:all_of', 'terms': [{'type': 'minecraft:survives_explosion'}, {'type': 'minecraft:table_bonus', 'chances': [.03, .04, .05, .07], 'enchantment': 'minecraft:fortune'}]}, 'entries': [{'type': 'minecraft:item', 'name': P('enchanted_fruit')}], 'rolls': 1}
leafset('ashen', 'ashen_wood', 'Ashen', '灰燼', hexc('b7a9b8'), P('ashen_log'), extra=fruit)
item('enchanted_fruit', 'ashen_wood', 'Enchanted Fruit', '附魔果實', False, 'fruit'); itemdef('enchanted_fruit', f'{NS}:item/enchanted_fruit')
woodset('azalea', 'azalea_wood', 'Azalea', '杜鵑', hexc('9db35a'), hexc('6a5a44'))
woodset('trumpet', 'trumpet_wood', 'Trumpet', '喇叭花木', hexc('6d2f34'), hexc('4a3038'))
# ---- signs and boats of the own woods. Which kinds exist is read off the vanilla data of this version.
def has(p): return any(os.path.exists(os.path.join(V, p.replace('recipe/', r))) for r in ('recipe/', 'recipes/'))
HANG, CHESTBOAT, FLATSIGN = has('data/minecraft/recipe/oak_hanging_sign.json'), has('data/minecraft/recipe/oak_chest_boat.json'), has('assets/minecraft/models/block/template_sign_rot_0.json')
VTAG = lambda kind, name: any(os.path.exists(os.path.join(V, f'data/minecraft/tags/{k}/{name}.json')) for k in (kind, kind+'s'))
def boards(name, c, h, w_, gap=4):
    """planks of any size"""
    r = rng(name); a = c + r.normal(0, 3, (h, w_))[..., None]
    for y in range(0, h, gap):
        a[y:y+gap] += r.normal(0, 6)
        for x in range(int(r.integers(3, 16)), w_, 16): a[y:y+gap, x] *= .8
        a[min(y+gap-1, h-1)] *= .74
    return a
def solid(a): return np.dstack([a, np.full(a.shape[:2], 255.)])
def edge(a, x, y, w_, h, k=.72):
    a[y:y+h, [x, x+w_-1], :3] *= k; a[[y, y+h-1], x:x+w_, :3] *= k
IRON = hexc('5c6270')
def links(a, x, y, h, turned):
    """one strand of a chain, 3 wide"""
    for i in range(h):
        k = (i + (2 if turned else 0)) % 4
        for d in ((0, 2) if k in (0, 1) else (1,)): a[y+i, x+d] = [*(IRON * (1.25 if d == 0 or k == 2 else .85)), 255]
def signs(k, f, n, z, c, barkc):
    dark = barkc * 1.05
    def put(i, copy, wall, tex, n_, z_, burn):
        for b_, ty, cp in ((wall, wall[len(k)+1:], 'oak'+wall[len(k):]), (i, i[len(k)+1:], 'oak'+i[len(k):])):
            block(b_, ty, cp, f, n_ if b_ == i else 'Wall-Mounted '+n_, z_ if b_ == i else '牆上的'+z_, wood=k, **({'wall': wall, 'fuel': burn} if b_ == i else {'noitem': True}))
            s = json.dumps(vj(f'assets/minecraft/blockstates/{cp}.json')).replace('minecraft:block/oak_', mid(k+'_')); s = json.loads(s); state(b_, s)
            for m in {x for x in re.findall(r'"model": "([^"]+)"', json.dumps(s))}:
                src = json.dumps(vj(f"assets/minecraft/models/block/oak{m.split('/')[1][len(k):]}.json")); rawmodel(m.split('/')[1], json.loads(re.sub(r'(minecraft:)?block/(stripped_)?oak_', lambda q: mid((q[2] or '')+k+'_'), src)))
            drop(b_, i)
        t = {'sign': 'signs', 'hanging_sign': 'hanging_signs'}[tex]; tag('item', t, P(i)); flat(i)
        tag('block', 'standing_signs' if tex == 'sign' else 'ceiling_hanging_signs', P(i)); tag('block', 'wall_signs' if tex == 'sign' else 'wall_hanging_signs', P(wall))
    i = k+'_sign'; put(i, 'oak_sign', k+'_wall_sign', 'sign', n+' Sign', z+'告示牌', 200); shaped(i, f, ['###', '###', ' X '], {'#': P(k+'_planks'), 'X': 'minecraft:stick'}, i, 3, 'misc')
    e = solid(boards(i, c, 32, 64)); e[14:30, 0:8, :3] = boards(i+'post', dark, 16, 8, 16); edge(e, 2, 2, 24, 12); edge(e, 28, 2, 24, 12)  # board 24x12x2 and post 2x14x2
    if FLATSIGN:
        a = solid(boards(i, c, 32, 32)); edge(a, 0, 2, 24, 12); edge(a, 0, 16, 24, 12); a[:, 28:, :3] = boards(i+'post', dark, 32, 4, 32); save(i, a)
        g = np.zeros((26, 24, 4)); g[:12] = solid(boards(i+'gui', c, 12, 24)); edge(g, 0, 0, 24, 12); g[12:, 11:13] = solid(boards(i+'post', dark, 14, 2, 14)); save(k, g, 'gui/signs')
    else: save(k, e, 'entity/signs')
    s = np.zeros((16, 16, 4)); s[2:10, 1:15] = solid(boards(i, c, 8, 14)); edge(s, 1, 2, 14, 8); s[4:5, 4:12, :3] *= .55; s[7:8, 4:10, :3] *= .55; s[10:15, 7:9] = solid(boards(i+'post', dark, 5, 2, 5)); save(i, s, 'item')
    if HANG:
        i = k+'_hanging_sign'; ch = next(re.findall(r'minecraft:(?:iron_)?chain', open(os.path.join(V, p)).read())[0] for p in ('data/minecraft/recipe/oak_hanging_sign.json', 'data/minecraft/recipes/oak_hanging_sign.json') if os.path.exists(os.path.join(V, p)))
        put(i, 'oak_hanging_sign', k+'_wall_hanging_sign', 'hanging_sign', n+' Hanging Sign', z+'懸掛式告示牌', 800); shaped(i, f, ['X X', '###', '###'], {'#': P(f'stripped_{k}_log'), 'X': ch}, i, 6, 'misc')
        L = c * .92; o = np.zeros((32, 32 if FLATSIGN else 64, 4))
        if FLATSIGN:  # template_hanging_sign: board at (0,7)-(16,14), beam at (0,0)-(10,6.5), straight chains at 11 and 14, crossed ones at (10,0); one unit is two pixels
            o[14:28, 0:32] = solid(boards(i, L, 14, 32)); edge(o, 2, 16, 14, 10); edge(o, 18, 16, 14, 10); o[0:13, 0:20] = solid(boards(i+'beam', dark, 13, 20)); y0, ys, xs, xv, yv = 7, 6, (22, 28), 20, 0
        else:  # beam 16x2x4 at (0,0), board 14x10x2 at (0,12), chains 3x6 at (0,6) and (6,6), crossed 12x6 at (14,6)
            o[12:24, 0:32] = solid(boards(i, L, 12, 32)); edge(o, 2, 14, 14, 10); edge(o, 18, 14, 14, 10); o[0:6, 0:40] = solid(boards(i+'beam', dark, 6, 40)); y0, ys, xs, xv, yv = 6, 6, (0, 3, 6, 9), 14, 6
        for q, x in enumerate(xs): links(o, x, y0, ys, q % 2 if FLATSIGN else q // 2)
        for q in range(1 if FLATSIGN else 2):
            for d in range(4):  # an upside down V seen from the front
                for x in (xv+q*12+1+d, xv+q*12+10-d): o[yv+5-d, x] = [*(IRON * (1.2 if d % 2 else .85)), 255]; o[yv+max(4-d, 0), x] = [*IRON, 255]
        save(i if FLATSIGN else k, o, 'block' if FLATSIGN else 'entity/signs/hanging')
        s = np.zeros((16, 16, 4)); s[6:15, 1:15] = solid(boards(i, L, 9, 14)); edge(s, 1, 6, 14, 9); s[8:9, 4:12, :3] *= .55; s[11:12, 4:10, :3] *= .55
        for x in (3, 10): links(s, x, 1, 5, 0)
        save(i, s, 'item'); g = np.zeros((16, 16, 4)); g[6:16, 1:15] = solid(boards(i+'gui', L, 10, 14)); edge(g, 1, 6, 14, 10)
        for x in (2, 11): links(g, x, 0, 6, 0)
        save(k, g, 'gui/hanging_signs')
def boats(k, f, n, z, c):
    for chest in (False, True) if CHESTBOAT else (False,):
        i = k+('_chest_boat' if chest else '_boat'); h = 128 if chest else 64
        a = boards(i, c, h, 128); a[0:19] = boards(k+'floor', c * .86, 19, 128); a[0:44, 62:104] = boards(k+'oar', c * .8, 44, 42)
        if chest: a[59:100, 0:48] = boards(k+'lid', c * .72, 41, 48); a[59:64, 0:6] = hexc('b8b8b8')
        save(k, solid(a), 'entity/chest_boat' if chest else 'entity/boat'); item(i, f, n+(' Boat with Chest' if chest else ' Boat'), z+('運輸船' if chest else '船'), type='boat', fuel=1200)
        s = np.zeros((16, 16, 4)); b = boards(i+'icon', c, 16, 16, 3)
        for y in range(7, 13):
            for x in range(1+max(0, y-10), 15-max(0, y-10)): s[y, x] = [*b[y, x], 255]
        s[7, 3:13, :3] = c * .45; s[12, 3:13, :3] *= .7
        for q in range(9): s[5+q, 3+q] = [*(c * .6), 255]
        if chest: s[3:8, 5:11] = [*(c * .7), 255]; s[5, 5:11, :3] *= .6; s[5:7, 8] = [200, 200, 200, 255]
        save(i, s, 'item')
        t = 'chest_boats' if chest else 'boats'
        if VTAG('item', t): tag('item', t, P(i))
        if VTAG('entity_type', 'boat'): tag('entity_type', 'boat', P(i))
        if chest: shapeless(i, f, ['minecraft:chest', P(k+'_boat')], i, 1, 'misc')
        else: shaped(i, f, ['# #', '###'], {'#': P(k+'_planks')}, i, 1, 'misc')
for k, f, n, z, c, b_ in (('ashen', 'ashen_wood', 'Ashen', '灰燼', '8f8780', '4a4644'), ('azalea', 'azalea_wood', 'Azalea', '杜鵑', '9db35a', '6a5a44'), ('trumpet', 'trumpet_wood', 'Trumpet', '喇叭花木', '6d2f34', '4a3038')):
    signs(k, f, n, z, hexc(c), hexc(b_)); boats(k, f, n, z, hexc(c))
for k, n, z, c in (('frost_trumpet', 'Frost Trumpet', '霜藍喇叭', '6fb9e8'), ('marsh_trumpet', 'Marsh Trumpet', '沼紫喇叭', 'a585e0'), ('ember_trumpet', 'Ember Trumpet', '餘燼喇叭', 'ef8a3a'), ('sun_trumpet', 'Sun Trumpet', '日黃喇叭', 'f1d04a'), ('mesa_trumpet', 'Mesa Trumpet', '台地紅喇叭', 'd8433c')):
    leafset(k, 'trumpet_wood', n, z, hexc(c), P('trumpet_log'))

def wf(k, f): return [f] if not WOODS[k]['f'] else [f, WOODS[k]['f']]
FULL = [[0, 0, 0], [16, 16, 16]]
for k, W in WOODS.items():
    pl = W['planks']; c = W['c']; pre = k
    # vertical planks: the plank texture turned by 90 degrees
    i = f'vertical_{k}_planks'; block(i, 'cube', pl, 'vertical_planks', derive=('vertical', pl), flammable=None if k in ('crimson', 'warped') else [5, 20])
    rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': W['ptex'], 'a': W['ptex']}, 'elements': [{'from': [0]*3, 'to': [16]*3, 'faces': {d: {'texture': '#a', 'cullface': d, 'rotation': 90} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}]})
    one(i); itemdef(i, mid(i)); drop(i); shaped(i, wf(k, 'vertical_planks'), ['#', '#', '#'], {'#': pl}, i, 3); shapeless(i+'_revert', wf(k, 'vertical_planks'), [P(i)], pl)
    # bookshelves
    if k != 'oak':
        i = f'{k}_bookshelf'; save(i, (lambda a: a)(planks(i, c))); a = planks(i, c); r = rng(i)
        for y0 in (1, 9):
            a[y0:y0+6, 1:15] = c * .35; x = 1
            while x < 15:
                wd = int(r.integers(1, 3)); h = int(r.integers(4, 7)); cc = hexc(['8a2f2f', '2f5a8a', '3f7a3f', 'b08a3a', '6a3f7a', 'c9c0a8'][r.integers(0, 6)]); a[y0+6-h:y0+6, x:min(15, x+wd)] = cc; a[y0+6-h, x:min(15, x+wd)] = cc*1.25; x += wd
        save(i, a); block(i, 'cube', 'bookshelf', 'variant_bookshelves', derive=('bookshelf', pl)); model(i, 'cube_column', {'end': W['ptex'], 'side': B(i)}); one(i); itemdef(i, mid(i))
        w(D+f'loot_table/blocks/{i}.json', {'type': 'minecraft:block', 'pools': [{'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': P(i)}, {'type': 'minecraft:item', 'name': 'minecraft:book', 'modifier': [{'type': 'minecraft:set_count', 'count': 3}, {'type': 'minecraft:explosion_decay'}]}]}], 'rolls': 1}]})
        tag('block', 'enchantment_power_provider', P(i)); shaped(i, wf(k, 'variant_bookshelves'), ['###', 'XXX', '###'], {'#': pl, 'X': 'minecraft:book'}, i)
        i = f'{k}_ladder'; save(i, ladder_tex(i, c)); block(i, 'ladder', 'ladder', 'variant_ladders', derive=('ladder', pl)); clone('models/block', 'ladder', i, [('block/ladder', B(i))]); clone('blockstates', 'ladder', i, [('minecraft:block/ladder', mid(i))]); flat(i, B(i)); drop(i); tag('block', 'climbable', P(i))
        shaped(i, wf(k, 'variant_ladders'), ['S S', 'S#S', 'S S'], {'#': pl, 'S': 'minecraft:stick'}, i, 4)
    # chests
    i = f'{k}_chest'; block(i, 'chest', 'chest', 'variant_chests', derive=('chest', pl)); model(i, 'block', {'particle': W['ptex']}); one(i); drop(i); tag('item', f'{NS}:reverts_to_chest', P(i)); tag('block', f'{NS}:wooden_chests', P(i))
    for sfx, W_ in (('', 14), ('_left', 15), ('_right', 15)):
        a = np.zeros((64, 64, 4)); g = np.tile(planks(i, c), (4, 4, 1))[:64, :64]
        def box(u, v, ww, h, d, dark=1.0):
            a[v:v+d+h, u:u+2*(ww+d), :3] = g[v:v+d+h, u:u+2*(ww+d)] * dark; a[v:v+d, u+d:u+d+2*ww, 3] = 255; a[v+d:v+d+h, u:u+2*(ww+d), 3] = 255
            a[v+d, u:u+2*(ww+d), :3] *= .6; a[v+d+h-1, u:u+2*(ww+d), :3] *= .6
            for x in (u, u+d-1, u+d, u+d+ww-1, u+d+ww, u+2*d+ww-1, u+2*d+ww, u+2*(ww+d)-1): a[v+d:v+d+h, x, :3] *= .6
        box(0, 0, W_, 5, 14); box(0, 19, W_, 10, 14); lw = 2 if not sfx else 1; a[0:5, 0:2*lw+2] = [*hexc('c8c8c8'), 255]; save(i+sfx, a, 'entity/chest')
    chm = lambda t: {'model': {'type': 'minecraft:special', 'base': 'minecraft:item/chest', 'model': {'type': 'minecraft:chest', 'texture': P(t)}}}
    w(A+f'items/{i}.json', chm(i)); shaped(i, wf(k, 'variant_chests'), ['###', '# #', '###'], {'#': pl}, i)
    # posts
    for st in ('', 'stripped_'):
        l = W['strip'] if st else W['log']; i = f'{st}{k}_post'; tx = W['ltex'] if not st else (W['ltex'].replace('block/', 'block/stripped_'))
        block(i, 'post', l, 'wooden_posts', derive=('post', l)); rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': tx, 'a': tx, 'e': tx if k == 'bamboo' else tx+'_top'}, 'elements': [{'from': [6, 0, 6], 'to': [10, 16, 10], 'faces': {**{d: {'texture': '#a'} for d in ('north', 'south', 'east', 'west')}, 'up': {'texture': '#e', 'cullface': 'up'}, 'down': {'texture': '#e', 'cullface': 'down'}}}]})
        m = mid(i); mp = [{'when': {'axis': 'y'}, 'apply': {'model': m}}, {'when': {'axis': 'z'}, 'apply': {'model': m, 'x': 90}}, {'when': {'axis': 'x'}, 'apply': {'model': m, 'x': 90, 'y': 90}}]
        for d, r_ in (('north', {}), ('east', {'y': 90}), ('south', {'y': 180}), ('west', {'y': 270}), ('up', {'x': 270}), ('down', {'x': 90})): mp.append({'when': {d: 'true'}, 'apply': {'model': mid('post_link'), **r_}})
        state(i, {'multipart': mp}); itemdef(i, m); drop(i); shaped(i, wf(k, 'wooden_posts'), ['#', '#', '#'], {'#': l}, i, 8)
    # hollow logs
    if k != 'bamboo':
        l = W['log']; i = f'hollow_{k}_log'; tx = W['ltex']; sx = tx.replace('block/', 'block/stripped_'); block(i, 'hollow', l, 'hollow_logs', derive=('hollow', l))
        def wall(a, b): return {'from': a, 'to': b, 'faces': {'north': {'texture': '#s' if a[2] > 0 and b[2]-a[2] == 2 else '#a'}, 'south': {'texture': '#s' if b[2] < 16 and b[2]-a[2] == 2 else '#a'}, 'west': {'texture': '#s' if a[0] > 0 and b[0]-a[0] == 2 else '#a'}, 'east': {'texture': '#s' if b[0] < 16 and b[0]-a[0] == 2 else '#a'}, 'up': {'texture': '#e', 'cullface': 'up'}, 'down': {'texture': '#e', 'cullface': 'down'}}}
        rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': tx, 'a': tx, 's': sx, 'e': tx+'_top'}, 'elements': [wall([0, 0, 0], [16, 16, 2]), wall([0, 0, 14], [16, 16, 16]), wall([0, 0, 2], [2, 16, 14]), wall([14, 0, 2], [16, 16, 14])]})
        m = mid(i); state(i, {'variants': {'axis=y': {'model': m}, 'axis=z': {'model': m, 'x': 90}, 'axis=x': {'model': m, 'x': 90, 'y': 90}}}); itemdef(i, m); drop(i)
        shaped(i, wf(k, 'hollow_logs'), ['#', '#'], {'#': l}, i, 2)
rawmodel('post_link', {'textures': {'particle': 'minecraft:block/iron_chain', 'c': 'minecraft:block/iron_chain'}, 'elements': [{'from': [6.5, 8, 0], 'to': [9.5, 8, 6], 'faces': {'up': {'texture': '#c', 'uv': [0, 0, 3, 6]}, 'down': {'texture': '#c', 'uv': [0, 0, 3, 6]}}}, {'from': [8, 6.5, 0], 'to': [8, 9.5, 6], 'faces': {'east': {'texture': '#c', 'uv': [3, 0, 6, 6], 'rotation': 90}, 'west': {'texture': '#c', 'uv': [3, 0, 6, 6], 'rotation': 90}}}]})
recipe('chest_revert', 'variant_chests', {'type': 'minecraft:crafting_shapeless', 'ingredients': [f'#{NS}:reverts_to_chest'], 'result': {'id': 'minecraft:chest'}})

for k, L in LEAVES.items():
    fs = lambda f: [f] if not L['f'] else [f, L['f']]
    lf = [x for x in fs('')[1:]]; logf = ['azalea_wood'] if 'azalea_log' in L['log'] else []
    ti = {'tintindex': 0} if L['tint'] is not None else {}
    i = k+'_leaf_carpet'; block(i, 'leaf_carpet', L['id'], 'leaf_carpet', derive=('carpet', L['id']), tintof=L['id'] if ti else None, flammable=[30, 60])
    rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': L['tex'], 'a': L['tex']}, 'elements': [{'from': [0]*3, 'to': [16, 1, 16], 'faces': {d: {'texture': '#a', **({'uv': [0, 0, 16, 16]} if d in ('up', 'down') else {'uv': [0, 15, 16, 16]}), **({'cullface': d} if d != 'up' else {}), **ti} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}]})
    one(i); itemdef(i, mid(i), L['tint']); drop(i); shaped(i, fs('leaf_carpet'), ['##'], {'#': L['id']}, i, 3); LEAVES[k]['carpet'] = i
    i = k+'_hedge'; block(i, 'hedge', 'oak_fence', 'hedges', derive=('hedge', L['id']), tintof=L['id'] if ti else None, flammable=[5, 20])
    lt = {'a': L['tex'], 'l': (B(L['log'])), 'particle': L['tex']}
    fc = lambda t, ds, **k_: {d: {'texture': t, **(ti if t == '#a' else {})} for d in ds}
    al = ('north', 'south', 'east', 'west', 'up', 'down')
    rawmodel(i+'_post', {'parent': 'minecraft:block/block', 'textures': lt, 'elements': [{'from': [4, 3, 4], 'to': [12, 16, 12], 'faces': fc('#a', al)}, {'from': [6, 0, 6], 'to': [10, 3, 10], 'faces': fc('#l', al)}]})
    rawmodel(i+'_side', {'parent': 'minecraft:block/block', 'textures': lt, 'elements': [{'from': [4, 3, 0], 'to': [12, 16, 4], 'faces': fc('#a', al)}]})
    rawmodel(i+'_inventory', {'parent': 'minecraft:block/fence_inventory', 'textures': {**lt, 'texture': L['tex']}, 'elements': [{'from': [4, 3, 0], 'to': [12, 16, 16], 'faces': fc('#a', al)}, {'from': [6, 0, 6], 'to': [10, 3, 10], 'faces': fc('#l', al)}]})
    clone('blockstates', 'oak_fence', i, [('minecraft:block/oak_fence', mid(i))]); itemdef(i, mid(i+'_inventory'), L['tint']); drop(i)
    shaped(i, ['hedges']+lf+logf, ['L', 'W'], {'L': L['id'], 'W': L['log']}, i, 2); tag('block', f'{NS}:hedges', P(i)); tag('block', 'supports_vegetation', P(i))

f = 'industrial_palette'; ic, rc = hexc('9a9ea2'), hexc('9a5a3a')
for i, n, z, c in (('iron_plate', 'Iron Plate', '鐵板', ic), ('rusty_iron_plate', 'Rusty Iron Plate', '生鏽鐵板', rc)):
    a = polished(i, c); 
    for y in (2, 13):
        for x in (2, 13): a[y, x] = c*1.5; a[y+1 if y < 8 else y, x] = c*.6
    if 'rusty' in i: a += rough(i+'2', c*0, 12, 1.2)
    save(i, a); cube(i, 'iron_block', f, n, z); family(i, f, 'st', names=(n, z)); j = i+'_pillar'; save(j, pillar(j, c)); column(j, 'iron_block', f, n+' Pillar', z+'柱', B(j), B(i)); shaped(j, f, ['#', '#'], {'#': P(i)}, j, 2)
shaped('iron_plate', f, ['###', '# #', '###'], {'#': 'minecraft:iron_ingot'}, 'iron_plate', 24)
shaped('rusty_iron_plate', f, ['###', '#W#', '###'], {'#': P('iron_plate'), 'W': 'minecraft:water_bucket'}, 'rusty_iron_plate', 8)
i = 'iron_ladder'; save(i, ladder_tex(i, ic)); block(i, 'iron_ladder', 'iron_bars', f, 'Iron Ladder', '鐵梯'); clone('models/block', 'ladder', i, [('block/ladder', B(i))]); clone('blockstates', 'ladder', i, [('minecraft:block/ladder', mid(i))]); flat(i, B(i)); drop(i); tag('block', 'climbable', P(i)); shaped(i, f, ['I I', 'III', 'I I'], {'I': 'minecraft:iron_ingot'}, i, 16)

f = 'iron_grate'; i = 'iron_grate'; save(i, grid_alpha(i, hexc('6f7377'))); block(i, 'grate', 'iron_bars', f, 'Iron Grate', '鐵格柵')
rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': B(i), 'a': B(i)}, 'elements': [{'from': [0, 15, 0], 'to': [16, 16, 16], 'faces': {'up': {'texture': '#a', 'cullface': 'up'}, 'down': {'texture': '#a'}, **{d: {'texture': '#a', 'uv': [0, 0, 16, 1], 'cullface': d} for d in ('north', 'south', 'east', 'west')}}}]}); one(i); itemdef(i, mid(i)); drop(i); shaped(i, f, ['##', '##'], {'#': 'minecraft:iron_bars'}, i, 4)

f = 'japanese_palette'; pc, dk = hexc('efe7d2'), hexc('4a3524')
def paper(name, big=False, deco=False, glow=False):
    a = rough(name, pc if not glow else hexc('fff0c0'), 3); a[[0, 15]] = dk; 
    if not big: a[:, [0, 15]] = dk; a[7:9] = dk; a[:, 7:9] = dk
    if deco:
        r = rng(name)
        for _ in range(7): x, y = r.integers(2, 13, 2); a[y, x] = a[y+1, x] = a[y, x+1] = hexc('e88aa8')
        for t_ in range(3, 13): a[t_, 15-t_] = hexc('6b4a3a')
    return a
for i, n, z, kw, r_ in (('paper_wall', 'Paper Wall', '紙牆', {}, None), ('tall_paper_wall', 'Large Paper Wall', '大型紙牆', {'big': 1}, None), ('blossom_paper_wall', 'Blossom Paper Wall', '花枝紙牆', {'deco': 1}, None)):
    save(i, paper(i, **kw)); save(i+'_edge', planks(i, dk)); pane(i, 'oak_planks', f, B(i), B(i+'_edge'), n, z, flammable=[30, 60]); drop(i)
shaped('paper_wall', f, ['SPS', 'PPP', 'SPS'], {'S': 'minecraft:bamboo', 'P': 'minecraft:paper'}, 'paper_wall', 6); shaped('tall_paper_wall', f, ['##', '##'], {'#': P('paper_wall')}, 'tall_paper_wall', 4); shapeless('blossom_paper_wall', f, [P('tall_paper_wall')]*4+['#minecraft:saplings'], 'blossom_paper_wall', 4)
for i, n, z, kw in (('paper_lantern', 'Paper Lantern', '紙燈籠', {}), ('blossom_paper_lantern', 'Blossom Paper Lantern', '花枝紙燈籠', {'deco': 1})):
    save(i, paper(i, glow=True, **kw)); cube(i, 'oak_planks', f, n, z, light=15, flammable=[30, 60])
shaped('paper_lantern', f, ['PBP', 'BTB', 'PBP'], {'P': 'minecraft:paper', 'B': 'minecraft:bamboo', 'T': 'minecraft:torch'}, 'paper_lantern', 4); shapeless('blossom_paper_lantern', f, [P('paper_lantern')]*4+['#minecraft:saplings'], 'blossom_paper_lantern', 4)
i = 'tatami_block'; save(i, layered(i, hexc('b7b56a'), 4)); save(i+'_side', layered(i+'s', hexc('8f8a4a'), 8)); block(i, 'hpillar', 'hay_block', f, 'Woven Bamboo Block', '竹蓆塊'); model(i, 'cube_bottom_top', {'top': B(i), 'bottom': B(i), 'side': B(i+'_side')}); state(i, {'variants': {'axis=x': {'model': mid(i), 'y': 90}, 'axis=z': {'model': mid(i)}}}); itemdef(i, mid(i)); drop(i)
shaped(i, f, ['BB'], {'B': 'minecraft:bamboo_block'}, i)
i = 'tatami_carpet'; block(i, 'hcarpet', 'white_carpet', f, 'Woven Bamboo Mat', '竹蓆'); model(i, 'carpet', {'wool': B('tatami_block')}); state(i, {'variants': {'axis=x': {'model': mid(i), 'y': 90}, 'axis=z': {'model': mid(i)}}}); itemdef(i, mid(i)); drop(i); shaped(i, f, ['##'], {'#': P('tatami_block')}, i, 3)

f = 'midori'; c = hexc('4f7a35'); item('moss_paste', f, 'Moss Paste', '苔蘚糊'); smelt('moss_paste', f, 'minecraft:moss_block', 'moss_paste')
save('midori_block', bricks('midori_block', c, 16, 8)); cube('midori_block', 'purpur_block', f, 'Midori Block', '翠綠方塊'); shaped('midori_block', f, ['##', '##'], {'#': P('moss_paste')}, 'midori_block', 4); family('midori_block', f, 'stw', names=('Midori', '翠綠'))
save('midori_pillar', pillar('midori_pillar', c)); column('midori_pillar', 'purpur_block', f, 'Midori Pillar', '翠綠柱', B('midori_pillar'), B('midori_block')); shaped('midori_pillar', f, ['#', '#'], {'#': P('midori_slab')}, 'midori_pillar'); cut('midori_pillar', f, P('midori_block'), 'midori_pillar')

f = 'more_brick_types'
for i, n, z, src, t in (('sandstone', 'Sandstone', '砂岩', 'sandstone', 'sandstone_top'), ('red_sandstone', 'Red Sandstone', '紅砂岩', 'red_sandstone', 'red_sandstone_top'), ('cobblestone', 'Cobblestone', '鵝卵石', 'cobblestone', 'cobblestone'), ('mossy_cobblestone', 'Mossy Cobblestone', '青苔鵝卵石', 'mossy_cobblestone', 'mossy_cobblestone'),
    ('blackstone', 'Blackstone', '黑石', 'blackstone', 'blackstone'), ('dirt', 'Dirt', '泥土', 'dirt', 'dirt'), ('netherrack', 'Netherrack', '地獄石', 'netherrack', 'netherrack')):
    stoneset(i, f, 'bricks' if i == 'dirt' else src, n, z, avg(t), 'minecraft:'+src, extra=False)
i = 'blue_nether_bricks'; save(i, bricks(i, hexc('1f4a55'))); cube(i, 'nether_bricks', f, 'Blue Nether Bricks', '藍地獄磚'); shaped(i, f, ['NW', 'WN'], {'N': 'minecraft:nether_brick', 'W': 'minecraft:warped_fungus'}, i); family(i, f, 'stw', names=('Blue Nether Brick', '藍地獄磚'))

f = 'more_mud_blocks'; c = avg('mud_bricks')
save('carved_mud_bricks', chiseled('carved_mud_bricks', c)); cube('carved_mud_bricks', 'mud_bricks', f, 'Carved Mud Bricks', '雕刻泥磚'); shaped('carved_mud_bricks', f, ['#', '#'], {'#': 'minecraft:mud_brick_slab'}, 'carved_mud_bricks'); cut('carved_mud_bricks', f, 'minecraft:mud_bricks', 'carved_mud_bricks')
save('mud_pillar', pillar('mud_pillar', c)); save('mud_pillar_top', polished('mud_pillar_top', c)); column('mud_pillar', 'mud_bricks', f, 'Mud Pillar', '泥磚柱', B('mud_pillar'), B('mud_pillar_top')); shaped('mud_pillar', f, ['#', '#'], {'#': 'minecraft:mud_bricks'}, 'mud_pillar', 2); cut('mud_pillar', f, 'minecraft:mud_bricks', 'mud_pillar')
save('mud_brick_lattice', grid_alpha('mud_brick_lattice', c, 5, 2)); pane('mud_brick_lattice', 'mud_bricks', f, B('mud_brick_lattice'), None, 'Mud Brick Lattice', '泥磚格柵', bars=True); drop('mud_brick_lattice'); shaped('mud_brick_lattice', f, ['# #', ' # ', '# #'], {'#': 'minecraft:mud_bricks'}, 'mud_brick_lattice', 12)

f = 'more_potted_plants'
def exists(t): return os.path.exists(os.path.join(V, f'assets/minecraft/textures/block/{t}.png'))
for p, t in {'short_grass': 'short_grass', 'beetroots': 'beetroots_stage3', 'sweet_berry_bush': 'sweet_berry_bush_stage3', 'carrots': 'carrots_stage3', 'potatoes': 'potatoes_stage3', 'wheat': 'wheat_stage7', 'nether_wart': 'nether_wart_stage2', 'cocoa': None, 'sea_pickle': None, 'sugar_cane': 'sugar_cane', 'vine': 'vine', 'cave_vines': 'cave_vines', 'chorus_flower': None, 'weeping_vines': 'weeping_vines', 'twisting_vines': 'twisting_vines', 'nether_sprouts': 'nether_sprouts',
    'large_fern': 'large_fern_top', 'tall_grass': 'tall_grass_top', 'lilac': 'lilac_top', 'rose_bush': 'rose_bush_top', 'peony': 'peony_top', 'sunflower': 'sunflower_front', 'pitcher_plant': 'pitcher_crop_top_stage_4', 'small_dripleaf': None, 'hanging_roots': 'hanging_roots', 'short_dry_grass': 'short_dry_grass', 'tall_dry_grass': 'tall_dry_grass', 'bush': 'bush', 'firefly_bush': 'firefly_bush', 'cactus_flower': 'cactus_flower', 'glow_lichen': 'glow_lichen', 'pink_petals': 'pink_petals'}.items():
    if t is None or not exists(t): continue
    i = 'potted_'+p; tint = p in ('short_grass', 'large_fern', 'tall_grass', 'bush', 'vine', 'sugar_cane'); block(i, 'potted', 'flower_pot', f, derive=('potted', 'minecraft:'+p), plant='minecraft:'+p, noitem=True, tintof='minecraft:short_grass' if tint else None, light=2 if p == 'firefly_bush' else 0)
    model(i, ('tinted_' if tint else '')+'flower_pot_cross', {'plant': 'minecraft:block/'+t}); one(i); tag('block', 'flower_pots', P(i))
    w(D+f'loot_table/blocks/{i}.json', {'type': 'minecraft:block', 'pools': [{'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:flower_pot'}], 'rolls': 1}, {'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:'+{'beetroots': 'beetroot_seeds', 'sweet_berry_bush': 'sweet_berries', 'carrots': 'carrot', 'potatoes': 'potato', 'wheat': 'wheat_seeds', 'cave_vines': 'glow_berries'}.get(p, p)}], 'rolls': 1}]})
en[f'{NS}.derived.potted'] = 'Potted %s'; zh[f'{NS}.derived.potted'] = '%s盆栽'

f = 'more_stone_variants'
for k, z in (('granite', '花崗岩'), ('diorite', '閃長岩'), ('andesite', '安山岩'), ('dripstone', '鐘乳石')): stoneset(k, f, k if k != 'dripstone' else 'dripstone_block', k.title(), z, avg(k if k != 'dripstone' else 'dripstone_block'), f'minecraft:{k if k != "dripstone" else "dripstone_block"}')
stoneset('calcite', f, 'calcite', 'Calcite', '方解石', avg('calcite'), 'minecraft:calcite')
STONES = {'limestone': ('Limestone', '石灰岩', 'c9b99a', rough), 'jasper': ('Jasper', '碧玉', '9a4632', rough), 'shale': ('Shale', '頁岩', '6f8794', layered), 'myalite': ('Myalite', '糜稜岩', '8a6aa8', layered)}
for k, (n, z, c, fn) in STONES.items():
    f = 'new_stone_types'; c = hexc(c); save(k, fn(k, c)); kw = {'dragonproof': True} if k == 'myalite' else {}
    cube(k, 'andesite', f, n, z, **kw); family(k, f, 'stw', names=(n, z)); save('polished_'+k, polished('polished_'+k, c)); cube('polished_'+k, 'polished_andesite', f, 'Polished '+n, '磨製'+z, **kw)
    shaped('polished_'+k, f, ['##', '##'], {'#': P(k)}, 'polished_'+k, 4); cut('polished_'+k, f, P(k), 'polished_'+k); family('polished_'+k, f, 'st', names=('Polished '+n, '磨製'+z), cutfrom=(P(k),)); stoneset(k, f, 'andesite', n, z, c)
    for t_ in ('base_stone_overworld', 'stone_ore_replaceables'): 
        if k != 'myalite': tag('block', t_, P(k))
    if k == 'myalite':
        for m in [m['id'] for m in manifest if 'myalite' in m['id']]: tag('block', 'dragon_immune', P(m))
f = 'permafrost'; c = hexc('9fc6d8'); save(f, rough(f, c, 10)); cube(f, 'stone', f, 'Permafrost', '永凍土'); stoneset(f, f, 'stone', 'Permafrost', '永凍土', c, extra=False)

f = 'nether_brick_fence_gate'; i = f; block(i, 'fence_gate', 'nether_brick_fence', f, 'Nether Brick Fence Gate', '地獄磚柵欄門')
for v in ('', '_open', '_wall', '_wall_open'): model(i+v, 'template_fence_gate'+v, {'texture': 'minecraft:block/nether_bricks'})
clone('blockstates', 'oak_fence_gate', i, [('minecraft:block/oak_fence_gate', mid(i))]); itemdef(i, mid(i)); drop(i); tag('block', 'fence_gates', P(i)); shaped(i, f, ['S#S', 'S#S'], {'#': 'minecraft:nether_bricks', 'S': 'minecraft:nether_brick'}, i, 1, 'redstone')

f = 'corundum'; CC = {'red': 'ff3b3b', 'orange': 'ff8a2a', 'yellow': 'ffe23a', 'green': '46e052', 'blue': '3a5cff', 'indigo': '6a2ae0', 'violet': 'd23aff', 'white': 'ffffff', 'black': '35353f'}
CZ = dict(red='紅色', orange='橙色', yellow='黃色', green='綠色', blue='藍色', indigo='靛色', violet='紫色', white='白色', black='黑色')
for k, h in CC.items():
    c = hexc(h); n = k.title()
    def crystal(nm):
        a = rough(nm, c, 10); 
        for t_ in range(16): a[t_, (t_*2) % 16] = c*.6+110; a[t_, (15-t_) % 16] *= .82
        a[[0, 15]] *= .85; a[:, [0, 15]] *= .85; o = alpha(a, np.ones((16, 16), bool)); o[..., 3] = 200; return o
    i = k+'_corundum'; save(i, crystal(i)); block(i, 'corundum', 'amethyst_block', f, n+' Corundum', CZ[k]+'剛玉', light=11, rgb=h); model(i, 'cube_all', {'all': B(i)}); one(i); itemdef(i, mid(i)); drop(i); tag('item', f'{NS}:corundum', P(i)); tag('block', f'{NS}:corundum', P(i))
    j = 'waxed_'+i; block(j, 'waxed_corundum', 'amethyst_block', f, 'Waxed '+n+' Corundum', '上蠟'+CZ[k]+'剛玉', light=11, rgb=h); model(j, 'cube_all', {'all': B(i)}); one(j); itemdef(j, mid(j)); drop(j); shapeless(j, f, [P(i), 'minecraft:honeycomb'], j); tag('block', f'{NS}:corundum', P(j))
    j = i+'_cluster'; a = np.zeros((16, 16, 4)); r = rng(j)
    for x0, hh in ((7, 13), (3, 8), (11, 9), (5, 10), (9, 6)):
        for y in range(16-hh, 16):
            a[y, x0:x0+2] = [*np.clip(c*(1 if (y+x0) % 3 else .7)+30, 0, 255), 255]
    save(j, a); block(j, 'cluster', 'amethyst_cluster', f, n+' Corundum Cluster', CZ[k]+'剛玉簇', light=7, rgb=h); model(j, 'cross', {'cross': B(j)}); clone('blockstates', 'amethyst_cluster', j, [('minecraft:block/amethyst_cluster', mid(j))]); flat(j, B(j)); drop(j)
    j = i+'_pane'; pane(j, 'glass_pane', f, B(i), B(i), n+' Corundum Pane', CZ[k]+'剛玉窗格', light=11, mine='pickaxe'); drop(j); shaped(j, f, ['###', '###'], {'#': P(i)}, j, 16)
    j = k+'_rainbow_lamp'; g = 'rainbow_lamps'; block(j, 'crystal_lamp', 'redstone_lamp', g, n+' Crystal Lamp', CZ[k]+'水晶燈', rgb=h); save(j, lamp(j, hexc('4a4a50'), c*.45)); save(j+'_on', lamp(j, hexc('4a4a50'), c*.8+50))
    model(j, 'cube_all', {'all': B(j)}); model(j+'_on', 'cube_all', {'all': B(j+'_on')}); state(j, {'variants': {'lit=false': {'model': mid(j)}, 'lit=true': {'model': mid(j+'_on')}}}); itemdef(j, mid(j+'_on')); drop(j); shaped(j, [f, g], [' G ', 'GCG', ' G '], {'G': 'minecraft:glowstone_dust', 'C': P(i)}, j)

f = 'raw_ore_bricks'
for k, z in (('iron', '鐵'), ('gold', '金'), ('copper', '銅')):
    i = f'raw_{k}_bricks'; save(i, bricks(i, avg(f'raw_{k}_block'))); cube(i, f'raw_{k}_block', f, f'Raw {k.title()} Bricks', f'{z}原礦磚'); shaped(i, f, ['##', '##'], {'#': f'minecraft:raw_{k}_block'}, i, 4); shapeless(i+'_unpack', f, [P(i)], f'minecraft:raw_{k}', 9, 'misc'); family(i, f, 'stw', names=(f'Raw {k.title()} Brick', f'{z}原礦磚'))

f = 'shingles'
for col in [None]+COLORS:
    src = 'terracotta' if col is None else col+'_terracotta'; i = (col+'_' if col else '')+'shingles'; c = avg(src); a = rough(i, c, 5, .3)
    for y in range(16):
        row = y // 4
        for x in range(16):
            u = (x + (row % 2)*4) % 8
            if y % 4 == 3 or (u in (0, 7) and y % 4 >= 1): a[y, x] = c*.62
            elif y % 4 == 0: a[y, x] += 16
    save(i, a); nm = 'block.minecraft.'+src; block(i, 'cube', src, f, derive=('shingles', nm)); model(i, 'cube_all', {'all': B(i)}); one(i); itemdef(i, mid(i)); drop(i); shaped(i, f, ['##', '##'], {'#': 'minecraft:'+src}, i, 4); cut(i, f, 'minecraft:'+src, i)
    family(i, f, 'st', derive={'t': ('shingle_stairs', nm), 's': ('shingle_slab', nm)}, cutfrom=('minecraft:'+src,))

f = 'soul_sandstone'; c = avg('soul_sand')*1.05
for sfx, fn in (('_top', polished), ('_side', layered), ('_bottom', rough)): save('soul_sandstone'+sfx, fn('soul_sandstone'+sfx, c))
tt = {'top': B('soul_sandstone_top'), 'side': B('soul_sandstone_side'), 'bottom': B('soul_sandstone_bottom')}
block('soul_sandstone', 'cube', 'sandstone', f, 'Soul Sandstone', '靈魂砂岩'); model('soul_sandstone', 'cube_bottom_top', tt); one('soul_sandstone'); itemdef('soul_sandstone', mid('soul_sandstone')); drop('soul_sandstone'); shaped(f, f, ['##', '##'], {'#': 'minecraft:soul_sand'}, f); family(f, f, 'stw', tt, ('Soul Sandstone', '靈魂砂岩'))
for a_, n, z in (('chiseled', 'Chiseled', '雕刻'), ('cut', 'Cut', '切製')):
    i = a_+'_soul_sandstone'; save(i, chiseled(i, c) if a_ == 'chiseled' else polished(i, c)); block(i, 'cube', 'sandstone', f, n+' Soul Sandstone', z+'靈魂砂岩'); model(i, 'cube_column', {'end': B('soul_sandstone_top'), 'side': B(i)}); one(i); itemdef(i, mid(i)); drop(i); cut(i, f, P(f), i)
shaped('cut_soul_sandstone', f, ['##', '##'], {'#': P(f)}, 'cut_soul_sandstone', 4); shaped('chiseled_soul_sandstone', f, ['#', '#'], {'#': P('soul_sandstone_slab')}, 'chiseled_soul_sandstone'); family('cut_soul_sandstone', f, 's', names=('Cut Soul Sandstone', '切製靈魂砂岩'))
cube('smooth_soul_sandstone', 'smooth_sandstone', f, 'Smooth Soul Sandstone', '平滑靈魂砂岩', tex=B('soul_sandstone_top')); smelt('smooth_soul_sandstone', f, P(f), 'smooth_soul_sandstone'); family('smooth_soul_sandstone', f, 'st', B('soul_sandstone_top'), ('Smooth Soul Sandstone', '平滑靈魂砂岩'))
stoneset('soul_sandstone', f, 'sandstone', 'Soul Sandstone', '靈魂砂岩', c, extra=False)

f = 'stools'
for col in COLORS:
    i = col+'_stool'; block(i, 'stool', 'oak_planks', f, derive=('stool', CNAME(col)), flammable=[5, 20])
    wl = f'minecraft:block/{col}_wool'; ok = 'minecraft:block/oak_planks'; leg = lambda x, z_: {'from': [x, 0, z_], 'to': [x+3, 6, z_+3], 'faces': {d: {'texture': '#p'} for d in ('north', 'south', 'east', 'west', 'down')}}
    legs = [leg(1, 1), leg(12, 1), leg(1, 12), leg(12, 12)]
    for v, h in (('', 9), ('_flat', 8)): rawmodel(i+v, {'parent': 'minecraft:block/block', 'textures': {'particle': wl, 'w': wl, 'p': ok}, 'elements': legs+[{'from': [0, 6, 0], 'to': [16, 7, 16], 'faces': {d: {'texture': '#p'} for d in ('north', 'south', 'east', 'west', 'down', 'up')}}, {'from': [1, 7, 1], 'to': [15, h, 15], 'faces': {d: {'texture': '#w'} for d in ('north', 'south', 'east', 'west', 'up')}}]})
    state(i, {'variants': {'covered=false': {'model': mid(i)}, 'covered=true': {'model': mid(i+'_flat')}}}); itemdef(i, mid(i)); drop(i); shaped(i, f, ['#', 'S'], {'#': f'minecraft:{col}_wool', 'S': '#minecraft:wooden_slabs'}, i, 1)

i = f = 'sturdy_stone'; save(i, polished(i, avg('stone')*.95)); cube(i, 'stone', f, 'Sturdy Stone', '堅固石材', push='BLOCK' if OLD else 'IMMOVEABLE', hard=[4, 10]); shaped(i, f, ['###', '#O#', '###'], {'#': 'minecraft:cobblestone', 'O': 'minecraft:obsidian'}, i, 8)
i = f = 'thatch'; save(i, layered(i, hexc('c9a94a'), 9)); cube(i, 'hay_block', f, 'Thatch', '茅草', flammable=[60, 20]); shaped(i, f, ['##', '##'], {'#': 'minecraft:wheat'}, i); shapeless(i+'_unpack', f, [P(i)], 'minecraft:wheat', 4, 'misc'); family(i, f, 'st', names=('Thatch', '茅草'))

f = 'variant_furnaces'
for k, n, z, src in (('deepslate', 'Deepslate', '深板岩', 'cobbled_deepslate'), ('blackstone', 'Blackstone', '黑石', 'blackstone')):
    i = k+'_furnace'; c = avg(src); block(i, 'furnace', 'furnace', f, n+' Furnace', z+'熔爐'); save(i+'_side', polished(i+'s', c)); save(i+'_top', polished(i+'t', c))
    for v, g in (('', None), ('_on', 'ffb03a'), ('_soul', '4ae0e8')):
        a = polished(i, c); a[3:6, 3:13] = c*.4; a[9:14, 3:13] = c*.35
        if g: 
            for x in range(4, 12): a[14-2-(x*7 % 3):14, x] = hexc(g)
        save(i+'_front'+v, a); model(i+v, 'orientable', {'front': B(i+'_front'+v), 'side': B(i+'_side'), 'top': B(i+'_top')})
    clone('blockstates', 'furnace', i, [('minecraft:block/furnace', mid(i))]); itemdef(i, mid(i)); drop(i); shaped(i, f, ['###', '# #', '###'], {'#': 'minecraft:'+src}, i)

f = 'vertical_slabs'
for p in sorted(glob.glob(os.path.join(V, 'assets/minecraft/blockstates/*_slab.json'))):
    k = os.path.basename(p)[:-5]
    if k == 'petrified_oak_slab': continue
    s = json.load(open(p))['variants']; m = s['type=bottom']; m = (m[0] if isinstance(m, list) else m)['model'].split('/')[-1]; t = vj(f'assets/minecraft/models/block/{m}.json')['textures']
    t = {q: (v['sprite'] if isinstance(v, dict) else v) for q, v in t.items()}
    if not {'top', 'side', 'bottom'} <= set(t): t = {q: next(iter(t.values())) for q in ('top', 'side', 'bottom')}
    vslab(k[:-5]+'_vertical_slab', 'minecraft:'+k, 'minecraft:'+k, f, {q: t[q] for q in ('top', 'side', 'bottom')})
    # slabs -> block
    d = s['type=double']; dn = (d[0] if isinstance(d, list) else d)['model'].split('/')[-1]; dn = {'smooth_stone_slab_double': 'smooth_stone', 'stone_brick': 'stone_bricks'}.get(dn, dn)
    if os.path.exists(os.path.join(V, f'data/minecraft/loot_table/blocks/{dn}.json')): shaped(k+'_to_block', 'slabs_to_blocks', ['##'], {'#': 'minecraft:'+k}, 'minecraft:'+dn)

f = 'rope'; i = f; block(i, 'rope', 'white_wool', f, 'Rope', '繩索', hard=[.5, .5]); a = np.zeros((16, 16, 4)); r = rng(i)
for y in range(16): a[y, 7:9] = [*(hexc('b8935a')*(1 if (y//2) % 2 else .75)), 255]
save(i, a); rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': B(i), 'a': B(i)}, 'elements': [{'from': [7, 0, 7], 'to': [9, 16, 9], 'faces': {**{d: {'texture': '#a'} for d in ('north', 'south', 'east', 'west')}, 'up': {'texture': '#a', 'uv': [7, 0, 9, 2]}, 'down': {'texture': '#a', 'uv': [7, 0, 9, 2]}}}]}); one(i)
sprite(['', '', '     aaaaaa', '   aabbbbbbaa', '  abb aaaa bba', '  ab abbbba ba', '  ab ab  ba ba', '  ab ab  ba ba', '  ab abbbba ba', '  abb aaaa bba', '   aabbbbbbaa', '     aaaaaaba', '            ab', '             b'], {'a': 'b8935a', 'b': '8a6a3a'}, i); flat(i); drop(i); tag('block', 'climbable', P(i)); shaped(i, f, ['SS', 'SS', 'SS'], {'S': 'minecraft:string'}, i, 4)

f = 'glass_item_frames'
for i, n, z in (('glass_item_frame', 'Glass Item Frame', '玻璃物品展示框'), ('glowing_glass_item_frame', 'Glowing Glass Item Frame', '發光玻璃物品展示框')):
    g = 'glow' in i; a = np.zeros((16, 16, 4)); a[2:14, 2:14] = [*(hexc('d8f0f5') if not g else hexc('c8ffe8')), 90]; a[[2, 13], 2:14, 3] = 255; a[2:14, [2, 13], 3] = 255; save(i, a, 'item'); item(i, f, n, z, True, i)
    save(i, a); rawmodel(i, {'textures': {'particle': B(i), 'a': B(i)}, 'elements': [{'from': [2, 2, 15.5], 'to': [14, 14, 16], 'faces': {'north': {'texture': '#a', 'uv': [2, 2, 14, 14]}, 'south': {'texture': '#a', 'uv': [2, 2, 14, 14]}}}]})
shaped('glass_item_frame', f, ['#G#', 'GIG', '#G#'], {'#': 'minecraft:glass_pane', 'G': 'minecraft:glass_pane', 'I': 'minecraft:item_frame'}, 'glass_item_frame', 1, 'misc'); shapeless('glowing_glass_item_frame', f, [P('glass_item_frame'), 'minecraft:glow_ink_sac'], 'glowing_glass_item_frame', 1, 'misc')

# ================================================================ AUTOMATION
f = 'chute'; i = f; save(i, planks(i, hexc('8a6a3f'))); block(i, 'chute', 'oak_planks', f, 'Chute', '滑槽'); al = ('north', 'south', 'east', 'west', 'up', 'down')
rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': B(i), 'a': B(i)}, 'elements': [{'from': [0, 8, 0], 'to': [16, 16, 16], 'faces': {d: {'texture': '#a'} for d in al}}, {'from': [4, 0, 4], 'to': [12, 8, 12], 'faces': {d: {'texture': '#a'} for d in al}}]}); state(i, {'variants': {'': {'model': mid(i)}}}); itemdef(i, mid(i)); drop(i); shaped(i, f, ['WWW', 'S S', ' W '], {'W': '#minecraft:planks', 'S': 'minecraft:stick'}, i, 4, 'redstone')
f = 'ender_watcher'; i = f; save(i+'_side', polished(i+'s', hexc('2a1f3a'))); a = polished(i, hexc('2a1f3a')); a[5:11, 3:13] = hexc('3fd49a'); a[6:10, 7:9] = hexc('0d1a14'); save(i, a); b_ = polished(i, hexc('2a1f3a')); b_[5:11, 3:13] = hexc('ff5a5a'); b_[6:10, 7:9] = hexc('200'*2); save(i+'_on', b_)
block(i, 'ender_watcher', 'obsidian', f, 'Ender Watcher', '終界守望者', hard=[3, 10]); 
for v in ('', '_on'): model(i+v, 'cube_all', {'all': B(i+v)})
state(i, {'multipart': [{'when': {'power': '0'}, 'apply': {'model': mid(i)}}, {'when': {'power': '|'.join(map(str, range(1, 16)))}, 'apply': {'model': mid(i+'_on')}}]}); itemdef(i, mid(i)); drop(i); shaped(i, f, ['BRB', 'RER', 'BRB'], {'B': 'minecraft:obsidian', 'R': 'minecraft:redstone', 'E': 'minecraft:ender_eye'}, i, 1, 'redstone')
f = 'feeding_trough'; i = f; save(i, planks(i, hexc('9a7848'))); save(i+'_hay', layered(i+'h', hexc('c9a94a'))); block(i, 'trough', 'oak_planks', f, 'Feeding Trough', '飼料槽')
def trough(full): return {'parent': 'minecraft:block/block', 'textures': {'particle': B(i), 'a': B(i), 'h': B(i+'_hay')}, 'elements': [{'from': a_, 'to': b_, 'faces': {d: {'texture': '#a'} for d in al}} for a_, b_ in (([0, 0, 0], [16, 2, 16]), ([0, 2, 0], [16, 8, 2]), ([0, 2, 14], [16, 8, 16]), ([0, 2, 2], [2, 8, 14]), ([14, 2, 2], [16, 8, 14]))]+([{'from': [2, 2, 2], 'to': [14, 6, 14], 'faces': {'up': {'texture': '#h'}}}] if full else [])}
rawmodel(i, trough(0)); rawmodel(i+'_full', trough(1)); state(i, {'variants': {'full=false': {'model': mid(i)}, 'full=true': {'model': mid(i+'_full')}}}); itemdef(i, mid(i)); drop(i); shaped(i, f, ['#W#', '###'], {'#': '#minecraft:planks', 'W': 'minecraft:wheat'}, i, 1, 'misc'); en['container.pseudoquark.feeding_trough'] = 'Feeding Trough'; zh['container.pseudoquark.feeding_trough'] = '飼料槽'
f = 'gravisand'; i = f; save(i, rough(i, hexc('3a3560'), 12)); cube(i, 'sand', f, 'Gravisand', '重力沙'); manifest[-1]['type'] = 'gravisand'; shaped(i, f, ['SSS', 'SES', 'SSS'], {'S': 'minecraft:sand', 'E': 'minecraft:ender_pearl'}, i, 8, 'redstone')
f = 'iron_rod'; i = f; save(i, rough(i, hexc('b4b8bc'), 5)); block(i, 'iron_rod', 'iron_bars', f, 'Iron Rod', '鐵桿'); clone('blockstates', 'end_rod', i, [('minecraft:block/end_rod', mid(i))])
rawmodel(i, {'parent': 'minecraft:block/block', 'textures': {'particle': B(i), 'a': B(i)}, 'elements': [{'from': [7, 1, 7], 'to': [9, 16, 9], 'faces': {d: {'texture': '#a'} for d in al}}, {'from': [6, 0, 6], 'to': [10, 1, 10], 'faces': {d: {'texture': '#a'} for d in al}}]}); itemdef(i, mid(i)); drop(i); shaped(i, f, ['I', 'I', 'P'], {'I': 'minecraft:iron_ingot', 'P': P('iron_plate') if False else 'minecraft:iron_block'}, i, 1, 'redstone')
f = 'metal_buttons'
for k, n, z, t_ in (('iron', 'Iron', '鐵製', 100), ('gold', 'Golden', '金製', 4)):
    i = k+'_button'; block(i, 'button', 'stone_button', f, n+' Button', z+'按鈕', ticks=t_, mine='pickaxe')
    for v, q in (('', 'button'), ('_pressed', 'button_pressed'), ('_inventory', 'button_inventory')): model(i+v, q, {'texture': f'minecraft:block/{k}_block'})
    clone('blockstates', 'oak_button', i, [('minecraft:block/oak_button', mid(i))]); itemdef(i, mid(i+'_inventory')); drop(i); shapeless(i, f, ['#minecraft:stone_buttons', f'minecraft:{k}_ingot'], i, 1, 'redstone')
    for kd in ('block', 'item'): tag(kd, 'buttons', P(i))
f = 'obsidian_pressure_plate'; i = f; block(i, 'player_plate', 'stone_pressure_plate', f, 'Obsidian Pressure Plate', '黑曜石壓力板', hard=[20, 1200]); t = {'texture': 'minecraft:block/obsidian'}; model(i, 'pressure_plate_up', t); model(i+'_down', 'pressure_plate_down', t); clone('blockstates', 'oak_pressure_plate', i, [('minecraft:block/oak_pressure_plate', mid(i))]); itemdef(i, mid(i)); drop(i); shaped(i, f, ['##'], {'#': 'minecraft:obsidian'}, i, 1, 'redstone'); tag('block', 'pressure_plates', P(i))
f = 'redstone_randomizer'; i = f; block(i, 'randomizer', 'repeater', f, 'Redstone Randomizer', '紅石隨機器')
for v, lc, rc_ in (('', 0, 0), ('_left', 1, 0), ('_right', 0, 1)):
    a = polished(i, hexc('a8a8a8')); a[7:9, 2:14] = hexc('5a1010'); a[8:15, 7:9] = hexc('ff3a3a' if v else '5a1010'); a[5:11, 5:11] = hexc('e8e8f0'); a[6, 6] = a[9, 9] = a[6, 9] = a[9, 6] = 40
    if lc: a[7:9, 1:5] = hexc('ff3a3a')
    if rc_: a[7:9, 11:15] = hexc('ff3a3a')
    save(i+v, a); rawmodel(i+v, {'parent': 'minecraft:block/block', 'textures': {'particle': B(i), 't': B(i+v), 's': 'minecraft:block/smooth_stone'}, 'elements': [{'from': [0]*3, 'to': [16, 2, 16], 'faces': {'up': {'texture': '#t'}, 'down': {'texture': '#s', 'cullface': 'down'}, **{d: {'texture': '#s', 'uv': [0, 14, 16, 16], 'cullface': d} for d in al[:4]}}}]})
state(i, {'variants': {f'facing={d},output={o}': {'model': mid(i+v), 'y': y} for d, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270)) for o, v in (('none', ''), ('left', '_left'), ('right', '_right'))}}); itemdef(i, mid(i)); drop(i); shaped(i, f, [' T ', 'TPT', 'SSS'], {'T': 'minecraft:redstone_torch', 'P': 'minecraft:prismarine_crystals', 'S': 'minecraft:stone'}, i, 1, 'redstone')

# ================================================================ WORLD
f = 'glimmering_weald'; c = hexc('4fd8c8')
i = 'glow_mushroom'; sprite(['', '', '', '', '     cccc', '    cwccwc', '   ccccccwc', '   cwcccccc', '    ddssdd', '      ss', '      ss', '      ss', '      ss', '     sss', '      ss', '      ss'], {'c': '4fd8c8', 'w': 'd8fff8', 'd': '2a8a84', 's': 'a8c8c0'}, i, 'block'); block(i, 'glow_mushroom', 'brown_mushroom', f, 'Glow Mushroom', '微光蘑菇', light=10); model(i, 'cross', {'cross': B(i)}); one(i); flat(i, B(i)); drop(i)
for i, n, z, cc in (('glow_mushroom_block', 'Glow Mushroom Block', '微光蘑菇方塊', c), ('glow_mushroom_stem', 'Glow Mushroom Stem', '微光蘑菇柄', hexc('a8c8c0'))): save(i, rough(i, cc, 12)); cube(i, 'brown_mushroom_block', f, n, z, light=12 if 'block' in i else 6)
shapeless('glow_mushroom_block', f, [P('glow_mushroom')]*4, 'glow_mushroom_block'); shapeless('glow_mushroom_unpack', f, [P('glow_mushroom_block')], 'glow_mushroom', 4)
f = 'monster_boxes'; i = 'monster_box'; a = grid_alpha(i, hexc('3a4a52'), 5, 2); a[6:10, 6:10] = [*hexc('ff5a2a'), 255]; save(i, a); block(i, 'monster_box', 'spawner', f, 'Monster Box', '怪物盒', hard=[25, 1200], light=3); model(i, 'cube_all', {'all': B(i)}); one(i); itemdef(i, mid(i)); drop(i)
f = 'chorus_vegetation'
for i, n, z, cc in (('chorus_weeds', 'Chorus Weeds', '歌萊雜草', '9a6aa0'), ('chorus_twist', 'Chorus Twist', '歌萊扭枝', 'c08ad0')):
    a = np.zeros((16, 16, 4)); r = rng(i)
    for _ in range(7):
        x = r.integers(2, 14); h = r.integers(6, 15)
        for y in range(h): a[15-y, int(np.clip(x + round(np.sin(y/2+x)*(1.6 if 'twist' in i else .6)), 0, 15))] = [*np.clip(hexc(cc)+r.normal(0, 16), 0, 255), 255]
    save(i, a); block(i, 'chorus_plant', 'crimson_roots', f, n, z); model(i, 'cross', {'cross': B(i)}); one(i); flat(i, B(i)); drop(i, cond=SHEAR)
f = 'myalite_viaducts'; i = 'myalite_crystal'; a = rough(i, hexc('c98af0'), 12); a = alpha(a, np.ones((16, 16), bool)); a[..., 3] = 200; a[[0, 15], :, :3] += 40; a[:, [0, 15], :3] += 40; save(i, a); block(i, 'glass', 'amethyst_block', f, 'Myalite Crystal', '糜稜岩水晶', light=8, dragonproof=True); model(i, 'cube_all', {'all': B(i)}); one(i); itemdef(i, mid(i)); drop(i); tag('block', 'dragon_immune', P(i))

# ================================================================ ITEMS
sprite(['', '', '       gg', '      gbg', '    rrrbrr', '   rrwrrrrr', '   rwrrprrr', '   rrrpprrr', '   rprrrrrr', '   rrrrwrpr', '    rrrrrr', '     rrrr'], {'g': '5a8a4a', 'b': '6b4a2b', 'r': 'b04ad0', 'w': 'f0c8ff', 'p': '7a2a9a'}, 'enchanted_fruit')
rawi = lambda n: w(A+f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{n}'}}); rawi('enchanted_fruit')
sprite(['', '', '', '', '      gggg', '    gghggggg', '   gghgggdgg', '   ghggggggd', '   ggggdgggd', '    ggggggdd', '     ddddd'], {'g': '5f8a3a', 'h': '8fba5a', 'd': '3f5f28'}, 'moss_paste')
f = 'abacus'; item(f, f, 'Abacus', '算盤', type='abacus'); sprite(['', ' wwwwwwwwwwwwww', ' w            w', ' wrrr   sss   w', ' w            w', ' w ggg    bbb w', ' w            w', ' wyyyy     yy w', ' w            w', ' w  rr  rrr   w', ' w            w', ' wbbb  gg   g w', ' w            w', ' wwwwwwwwwwwwww'], {'w': '8a6a3f', 'r': 'c83a3a', 's': '9a9ea2', 'g': '3a9a4a', 'b': '3a5ac8', 'y': 'e8c83a'}, f); shaped(f, f, ['WSW', 'WIW', 'WSW'], {'W': 'minecraft:stick', 'S': 'minecraft:string', 'I': 'minecraft:iron_ingot'}, f, 1, 'equipment')
f = 'trowel'; item(f, f, 'Trowel', '泥刀', type='trowel'); sprite(['', '           ii', '         iiji', '        ijjii', '       ijjjii', '      ijjjii', '      iijii', '     hiiii', '     hh', '    hh', '   ww', '  www', '  ww'], {'i': 'c8ccd0', 'j': 'e8ecf0', 'h': '6a6e72', 'w': '8a5a2f'}, f); shaped(f, f, ['S  ', ' II'], {'S': 'minecraft:stick', 'I': 'minecraft:iron_ingot'}, f, 1, 'equipment')
f = 'seed_pouch'; item(f, f, 'Seed Pouch', '種子袋', type='seed_pouch'); sprite(['', '', '     b  b', '      bb', '    ssssss', '     tttt', '    hhhhhh', '   hhhlhhhh', '  hhlhhhhhhh', '  hhhhhlhhdh', '  hlhhhhhhdh', '  hhhhhlhddh', '   hhhhhddh', '    dddddd'], {'b': '6b4a2b', 's': 'c89a5a', 't': '7a2a2a', 'h': 'b8864a', 'l': 'd8a86a', 'd': '8a5f30'}, f); shaped(f, f, [' S ', 'HWH', ' H '], {'S': 'minecraft:string', 'H': 'minecraft:rabbit_hide', 'W': '#minecraft:wool'}, f, 1, 'equipment')
f = 'bottled_cloud'; item(f, f, 'Bottled Cloud', '瓶裝雲', type='bottled_cloud'); sprite(['', '      bb', '     gggg', '      gg', '     g  g', '    g    g', '   g  ww  g', '   g wwww g', '   gwwwwwwg', '   gwwswwsg', '   g wsssgg', '    g    g', '     gggg'], {'b': '8a6a3f', 'g': 'b8d8e8', 'w': 'ffffff', 's': 'd8e4ee'}, f)
i = 'cloud'; block(i, 'cloud', 'white_wool', f, 'Cloud', '雲', noitem=True); a = alpha(rough(i, hexc('f4f8fc'), 4), np.ones((16, 16), bool)); a[..., 3] = 170; save(i, a); model(i, 'cube_all', {'all': B(i)}); one(i)
f = 'slime_bucket'; item(f, f, 'Bucket of Slime', '史萊姆桶', False, 'slime_bucket')
for v in ('', '_excited'): sprite(['', '', '', '    ssssssss' if not v else '     sssss', '   sgggggggs' if not v else '    sgggggs', '  iigeggegii', '  iiiggggiii', '  ibiiiiiibi', '  ibbbbbbbbi', '   ibbbbbbi', '   ibbbbbbi', '   ibbbbbbi', '    ibbbbi', '    iiiiii'], {'s': '8fd88a', 'g': '6ab865', 'e': '1f3f1f', 'i': 'c8ccd0', 'b': '8a8e92'}, f+v); rawi(f+v)
w(A+f'items/{f}.json', {'model': {'type': 'minecraft:condition', 'property': 'minecraft:has_component', 'component': f'{NS}:excited', 'on_true': {'type': 'minecraft:model', 'model': f'{NS}:item/{f}_excited'}, 'on_false': {'type': 'minecraft:model', 'model': f'{NS}:item/{f}'}}}); tag('item', 'c:slime_balls', P(f)); shapeless('slime_bucket_sticky_piston', f, ['minecraft:piston', P(f)], 'minecraft:sticky_piston', 1, 'redstone')
f = 'torch_arrows'; item('torch_arrow', f, 'Torch Arrow', '火把箭', type='torch_arrow'); sprite(['', '             yy', '            yoy', '           woy', '          ww', '         ww', '        w', '       w', '      w', '     w', '  f w', '  ff', ' ffff', '  fff'], {'y': 'fff08a', 'o': 'ff9a2a', 'w': '8a6a3f', 'f': 'e8e8e8'}, 'torch_arrow'); shapeless('torch_arrow', f, ['minecraft:arrow', 'minecraft:torch'], 'torch_arrow', 1, 'equipment'); tag('item', 'arrows', P('torch_arrow'))
f = 'ancient_tomes'; item('ancient_tome', f, 'Ancient Tome', '遠古典籍', type='tome'); sprite(['', '', '     pppppppp', '    pttttttp', '   pttgggttpw', '   ptgtttgtpw', '   ptgtgtgtpw', '   ptgtttgtpw', '   pttgggttpw', '   pttttttttw', '   pppppppppw', '    wwwwwwwww', '    ppppppppp'], {'p': '4a1f5a', 't': '7a3a8a', 'g': 'f0c93a', 'w': 'e8dcc0'}, 'ancient_tome')
f = 'dragon_scales'; item('dragon_scale', f, 'Dragon Scale', '龍鱗'); sprite(['', '', '       kk', '      kppk', '     kpqppk', '    kpqpppk', '    kpqppppk', '    kppqpppk', '     kppqppk', '     kpppppk', '      kpppk', '       kpk', '        k'], {'k': '14101a', 'p': '3a2a4a', 'q': '7a5a9a'}, 'dragon_scale'); recipe('elytra_duplication', f, {'type': f'{NS}:elytra_duplication'})
f = 'glass_shards'
def shard(i, c): sprite(['', '', '         a', '        ab', '    a  aba', '   ab  abba', '   aba abba', '   abbaabbba', '    abbbbbba', '    abbbbba', '     abbbba', '     aabba', '       aa'], {'a': np.clip(c*.8+60, 0, 255), 'b': np.clip(c*.8, 0, 255)}, i)
item('clear_shard', f, 'Glass Shard', '玻璃碎片'); shard('clear_shard', hexc('d8f0f5')); shaped('glass_from_shards', f, ['##', '##'], {'#': P('clear_shard')}, 'minecraft:glass')
item('dirty_shard', f, 'Dirty Glass Shard', '骯髒玻璃碎片'); shard('dirty_shard', hexc('6a5030')); tag('item', f'{NS}:shards', P('dirty_shard'))
for col in COLORS:
    i = col+'_shard'; manifest.append({'id': i, 'type': 'item', 'feature': f, 'item': True, 'name': ['shard', CNAME(col)]}); shard(i, RGB[col]); flat(i); tag('item', f'{NS}:shards', P(i)); shaped(col+'_glass_from_shards', f, ['##', '##'], {'#': P(i)}, f'minecraft:{col}_stained_glass')
i = 'dirty_glass'; a = np.zeros((16, 16, 4)); a[..., :3] = hexc('6a5030'); a[..., 3] = 140; a[[0, 15], :, 3] = 255; a[:, [0, 15], 3] = 255; save(i, a); cube(i, 'glass', f, 'Dirty Glass', '骯髒玻璃'); manifest[-1]['type'] = 'glass'; shaped(i, f, ['##', '##'], {'#': f'#{NS}:shards'}, i)
w(D+f'loot_table/blocks/{i}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': P(i)}, {'type': 'minecraft:item', 'name': P('dirty_shard'), 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 4}}]}]}]}]})
pane(i+'_pane', 'glass_pane', f, B(i), B(i), 'Dirty Glass Pane', '骯髒玻璃片'); drop(i+'_pane', cond='minecraft:tool/can_silk_touch'); shaped(i+'_pane', f, ['###', '###'], {'#': P(i)}, i+'_pane', 16)
f = 'pickarang'; item(f, f, 'Pickarang', '迴旋鎬', type='pickarang'); sprite(['', '    dddddd', '   dcccccckd', '  dccddddddk', '  dcd     dkd', '  dcd      dd', '  dcd', '  dcd', '  dccd', '   dkd', '   dkkd', '    dkd', '     dd'], {'d': '2a7a78', 'c': '6af0e0', 'k': '6b4a2b'}, f); shaped(f, f, ['DWH', '  W', '  D'], {'D': 'minecraft:diamond', 'W': '#minecraft:planks', 'H': 'minecraft:diamond_pickaxe'}, f, 1, 'equipment')
for t in ('mining', 'mining_loot', 'durability', 'vanishing'): tag('item', f'enchantable/{t}', P(f))
f = 'runic_etching'; item('runic_template', f, 'Runic Etching Template', '符文蝕刻模板'); sprite(['', '    kkkkkkkk', '   kbbbbbbbbk', '   kbbgbbgbbk', '   kbbbggbbbk', '   kbgbggbgbk', '   kbbgbbgbbk', '   kbbgbbgbbk', '   kbgbggbgbk', '   kbbbggbbbk', '   kbbgbbgbbk', '   kbbbbbbbbk', '    kkkkkkkk'], {'k': '2a2a30', 'b': '5a5a66', 'g': 'b04af0'}, 'runic_template'); shaped('runic_template_copy', [f, 'corundum'], ['CTC', 'CSC', 'CCC'], {'C': f'#{NS}:corundum', 'T': P('runic_template'), 'S': 'minecraft:cobblestone'}, 'runic_template', 2, 'misc')
recipe('runic_etching', f, {'type': f'{NS}:runic_etching'})
f = 'pathfinder_maps'; item('pathfinder_quill', f, "Pathfinder's Quill", '尋路者羽毛筆', type='quill'); sprite(['', '           ww', '          wwg', '         wwwg', '        wwwg', '       wwwgg', '      wwwgg', '      wwgg', '     wggg', '     kg', '    k', '   k', '  kbbb', '   bbb'], {'w': 'f4f0e4', 'g': 'c8c0a8', 'k': '3a3a3a', 'b': '2a4a8a'}, 'pathfinder_quill')
f = 'ambience_discs'
AMB = [('drips', 'Drips', '滴水'), ('ocean', 'Ocean', '海洋'), ('rain', 'Rain', '雨聲'), ('wind', 'Wind', '風聲'), ('fire', 'Fire', '篝火'), ('clock', 'Clock', '時鐘'), ('crickets', 'Crickets', '蟲鳴'), ('packed_ice', 'Hum', '低鳴')]
for k, (i, n, z) in enumerate(AMB):
    q = 'music_disc_'+i; item(q, f, 'Ambience Disc - '+n, '環境唱片 - '+z, type='disc', song=i); c = '%02x%02x%02x' % tuple(int(v) for v in np.clip(hexc(['3a7ac8', '2a5a9a', '5a7a9a', 'b8c8d0', 'e87a2a', 'c8a03a', '4a9a3a', '8ac8e8'][k]), 0, 255))
    sprite(['', '', '', '     kkkkkk', '   kkddddddkk', '  kddddddddddk', '  kdddcccdddlk', ' kdddccwccdddlk', ' kdddccwccddllk', '  kdddcccdddlk', '  kddddddddllk', '   kkddddddkk', '     kkkkkk'], {'k': '14141a', 'd': '2f2f38', 'l': '4a4a56', 'c': c, 'w': 'f0f0f0'}, q)
    w(D+f'jukebox_song/{i}.json', {'comparator_output': k+1, 'description': {'translate': f'item.{NS}.{q}'}, 'length_in_seconds': 86400.0, 'sound_event': {'sound_id': f'{NS}:ambience.{i}'}}); tag('item', f'{NS}:ambience_discs', P(q))
exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'extra.py'), encoding='utf-8').read())

# sheared vine: a vine that no longer spreads
block('cut_vine', 'cut_vine', 'vine', 'shear_vine_tips', 'Cut Vine', '修剪過的藤蔓', noitem=True, tintof='minecraft:vine')
clone('blockstates', 'vine', 'cut_vine', []); tag('block', 'climbable', P('cut_vine')); drop('cut_vine', 'minecraft:vine', cond='minecraft:tool/can_shear')

for m in manifest + [{'id': 'torch', 'fuel': 400}]:
    if 'fuel' in m and not OLD: w(D+f"context_int_provider/fuel_{m['id']}.json", {'type': 'minecraft:div', 'left': m['fuel'], 'right': {'type': 'minecraft:conditional', 'condition': 'minecraft:block/fast_cooking', 'on_false': 'minecraft:cooking/normal_burn_time_reduction_factor', 'on_true': 'minecraft:cooking/fast_burn_time_reduction_factor'}})
w(D+'tags/block/piston_immovable_tile_entities.json', {'values': ['minecraft:'+x for x in ('spawner', 'trial_spawner', 'vault', 'creaking_heart', 'conduit', 'beacon', 'enchanting_table', 'end_gateway', 'end_portal', 'ender_chest', 'sculk_catalyst', 'sculk_shrieker', 'structure_block', 'jigsaw', 'test_block', 'test_instance_block')]+[P('monster_box')]})

# ---- data used by the tweak hooks
tag('item', f'{NS}:wide_hoes', 'minecraft:diamond_hoe'); tag('item', f'{NS}:wide_hoes', 'minecraft:netherite_hoe')
for t_ in ('pickaxe', 'axe', 'shovel', 'hoe'): tag('item', f'{NS}:fortunate_gold_tools', f'minecraft:golden_{t_}')
for t_ in ('sword', 'spear'): tag('item', f'{NS}:fortunate_gold_weapons', f'minecraft:golden_{t_}')
for t_ in ('minecraft:small_flowers',): pass
tag('entity_type', f'{NS}:pettable', 'minecraft:wolf')
for t_ in ('minecraft:warden', 'minecraft:wither', 'minecraft:ender_dragon', 'minecraft:elder_guardian', '#minecraft:raiders'): tag('entity_type', f'{NS}:ignores_skull_pikes', t_)
for t_ in ('fence', ): tag('block', f'{NS}:skull_pike_posts', '#minecraft:fences')
for t_ in ('skeleton_skull', 'wither_skeleton_skull', 'zombie_head', 'creeper_head', 'piglin_head'): tag('block', f'{NS}:skull_pikes', f'minecraft:{t_}')
for t_ in ('short_grass', 'tall_grass', 'fern', 'large_fern', 'dead_bush', 'bush', 'short_dry_grass', 'tall_dry_grass', 'nether_sprouts', 'crimson_roots', 'warped_roots', 'sugar_cane'): tag('block', f'{NS}:hoe_harvestable', f'minecraft:{t_}')
w('pseudoquark_inject/clear_shard.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:inverted', 'term': 'minecraft:tool/can_silk_touch'}, 'entries': [{'type': 'minecraft:item', 'name': P('clear_shard'), 'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 4}}, {'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count', 'parameters': {'bonusMultiplier': 1}}, {'type': 'minecraft:limit_count', 'limit': {'max': 4}}, {'type': 'minecraft:explosion_decay'}]}]}]})
for col in COLORS:
    j_ = json.load(open(os.path.join(ROOT, 'pseudoquark_inject/clear_shard.json'))); j_['pools'][0]['entries'][0]['name'] = P(col+'_shard'); w(f'pseudoquark_inject/{col}_shard.json', j_)
w(D+'recipe/dye_item_frame.json', {'fabric:load_conditions': cond('dyeable_item_frames'), 'type': 'minecraft:crafting_dye', 'dye': '#minecraft:dyes', 'target': 'minecraft:item_frame', 'result': {'id': 'minecraft:item_frame'}})

# ---- data used by the tool hooks
def inject(name, chance, entries): w(f'pseudoquark_inject/{name}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:random_chance', 'chance': chance}, 'entries': entries}]})
ench = sorted(x[:-5] for x in os.listdir(os.path.join(V, 'data/minecraft/enchantment')) if x.endswith('.json') and vj('data/minecraft/enchantment/'+x)['max_level'] > 1)
tomes = [{'type': 'minecraft:item', 'name': P('ancient_tome'), 'modifier': [{'type': 'minecraft:set_components', 'components': {'pseudoquark:tome': 'minecraft:'+e}}]} for e in ench]
inject('tome_dungeon', .2, tomes); inject('tome_library', .4, tomes)
for n_, c_ in (('dungeon', .3), ('temple', .3), ('fortress', .25)): inject('rune_'+n_, c_, [{'type': 'minecraft:item', 'name': P('runic_template')}])
for e in ench:
    if os.path.exists(os.path.join(V, 'data/minecraft/enchantment', e+'.json')): pass
for t_ in ('mining', 'mining_loot', 'durability', 'vanishing'): tag('item', f'minecraft:enchantable/{t_}', P('pickarang'))
for b_ in ('small_amethyst_bud', 'medium_amethyst_bud', 'large_amethyst_bud'): pass
tag('block', f'{NS}:beacon_redirectors', 'minecraft:amethyst_cluster')
for m in manifest:
    if m.get('type') == 'cluster': tag('block', f'{NS}:beacon_redirectors', P(m['id']))
QUILL = {'level_2': (8, ['snowy_plains', 'windswept_hills', 'dark_forest', 'desert', 'savanna']), 'level_3': (12, ['swamp', 'old_growth_pine_taiga', 'flower_forest', 'jungle', 'bamboo_jungle', 'cherry_grove']), 'level_4': (18, ['badlands', 'mushroom_fields', 'ice_spikes', 'mangrove_swamp', 'pale_garden', 'eroded_badlands'])}
for lv, (cost, bs) in QUILL.items():
    for b_ in bs:
        assert os.path.exists(os.path.join(V, 'data/minecraft/worldgen/biome', b_+'.json')), b_
        base = {'fabric:load_conditions': cond('pathfinder_maps'), 'gives': {'id': P('pathfinder_quill'), 'components': {'pseudoquark:quill': {'biome': 'minecraft:'+b_}}}}
        w(D+f'villager_trade/cartographer/{b_}_quill.json', {**base, 'max_uses': 4, 'reputation_discount': .2, 'additional_wants': {'id': 'minecraft:compass'}, 'wants': {'count': cost, 'id': 'minecraft:emerald'}, 'xp': 10})
        tag('villager_trade', 'minecraft:cartographer/'+lv, {'id': P(f'cartographer/{b_}_quill'), 'required': False})
        w(D+f'villager_trade/wandering_trader/{b_}_quill.json', {**base, 'max_uses': 1, 'wants': {'count': cost+6, 'id': 'minecraft:emerald'}})
        tag('villager_trade', 'minecraft:wandering_trader/uncommon', {'id': P(f'wandering_trader/{b_}_quill'), 'required': False})
