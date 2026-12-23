# World generation data. Placement is data-driven; whether a feature is used at all is decided in WorldHooks.
WG = D+'worldgen/'
def feature(name, body): w(WG+f'configured_feature/{name}.json', {'type': body.pop('type'), 'config': body})
def state_(b, **p): return {'type': 'minecraft:simple_state_provider', 'state': {'Name': b, **({'Properties': p} if p else {})}}
# placement is a chain of decorators around the feature here, the outermost one comes first
def placed(name, feat, *pl):
    f_ = P(feat)
    for d in reversed(pl): f_ = {'type': 'minecraft:decorated', 'config': {'decorator': d, 'feature': f_}}
    w(WG+f'configured_feature/{name}.json', f_)
def special(name, kind=None, block=None): feature(name, {'type': f'{NS}:special', 'kind': kind or name, **({'block': P(block)} if block else {})})
def deco(t, **c): return {'type': 'minecraft:'+t, 'config': c}
RARE = lambda n: deco('chance', chance=n)
COUNT = lambda n: deco('count', count=n)
SQ = deco('square')
SURF = deco('heightmap_world_surface')
MB = deco('heightmap')
def Y(a, b): return deco('range', bottom_offset=a, top_offset=a, maximum=b+1)
def tree(k, trunk, foliage, log, leaf=None):
    feature(k+'_tree', {'type': 'minecraft:tree', 'decorators': [], 'foliage_placer': foliage, 'leaves_provider': state_(P(leaf or k+'_leaves'), distance='7', persistent='false'), 'ignore_vines': True, 'max_water_depth': 0, 'heightmap': 'OCEAN_FLOOR',
        'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'upper_size': 2}, 'trunk_placer': trunk, 'trunk_provider': state_(P(log), axis='y')})
tree('ashen', {'type': 'minecraft:straight_trunk_placer', 'base_height': 5, 'height_rand_a': 2, 'height_rand_b': 1}, {'type': 'minecraft:blob_foliage_placer', 'height': 4, 'offset': 0, 'radius': 2}, 'ashen_log')
for k, n in (('frost_trumpet', 9), ('marsh_trumpet', 7), ('ember_trumpet', 9), ('sun_trumpet', 22), ('mesa_trumpet', 9)):
    tree(k, {'type': 'minecraft:forking_trunk_placer', 'base_height': 6, 'height_rand_a': 2, 'height_rand_b': 2}, {'type': 'minecraft:acacia_foliage_placer', 'offset': 0, 'radius': 3}, 'trumpet_log')
    placed(k+'_trees', k+'_tree', RARE(n), SQ)
# this version has no azaleas; their wood stands about as a rare tree of its own under oak leaves
tree('azalea', {'type': 'minecraft:forking_trunk_placer', 'base_height': 3, 'height_rand_a': 1, 'height_rand_b': 1}, {'type': 'minecraft:blob_foliage_placer', 'height': 2, 'offset': 0, 'radius': 2}, 'azalea_log', 'minecraft:oak_leaves')
placed('azalea_trees', 'azalea_tree', RARE(6), SQ)
# own features and what places them need two names
def spread(name, kind, block, *pl): special(name+'_one', kind, block); placed(name, name+'_one', *pl)
for k, lo, hi in (('limestone', 5, 60), ('jasper', 5, 70), ('shale', 5, 60), ('myalite', 30, 62)): spread('cluster_'+k, 'cluster', k, SQ, Y(lo, hi))
for k, *pl in (('permafrost_peaks', COUNT(3), SQ, Y(65, 130)), ('permafrost_sea', COUNT(3), SQ, Y(20, 55))):
    feature(k+'_one', {'type': 'minecraft:ore', 'size': 64, 'state': {'Name': P('permafrost')}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:base_stone_overworld'}}); placed(k, k+'_one', *pl)
spread('corundum_growth', 'corundum_growth', None, COUNT(4), SQ, Y(8, 30))
spread('monster_box', 'monster_box', None, COUNT(4), SQ, Y(5, 40))
special('fairy_ring'); placed('fairy_ring_forest', 'fairy_ring', RARE(60), SQ, SURF); placed('fairy_ring_plains', 'fairy_ring', RARE(180), SQ, SURF)
for k in ('oak', 'birch', 'spruce', 'jungle', 'dark_oak', 'acacia'): spread('fallen_'+k, 'fallen_log', f'minecraft:{k}_log', RARE(14), SQ, SURF)
spread('chorus_vegetation', 'chorus_vegetation', None, RARE(2), SQ, MB)
spread('spiral_spire', 'spiral_spire', None, RARE(90), SQ, MB)
spread('obsidian_spike', 'obsidian_spike', None, RARE(5), SQ, Y(31, 31))
w(D+'loot_tables/gameplay/monster_box.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:random_chance', 'chance': .35}, 'entries': [
    {'type': 'minecraft:item', 'name': n_, 'weight': w_, **({'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': m_}}]} if m_ > 1 else {})}
    for n_, w_, m_ in (('minecraft:infested_stone', 12, 3), ('minecraft:coal', 12, 4), ('minecraft:iron_ore', 10, 3), ('minecraft:gold_ore', 6, 2), ('minecraft:lapis_lazuli', 6, 4), ('minecraft:redstone', 8, 4), ('minecraft:emerald', 2, 1), ('minecraft:diamond', 1, 1), (P('monster_box'), 2, 1))]}]})
