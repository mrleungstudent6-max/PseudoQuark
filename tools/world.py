# World generation data. Placement is data-driven; whether a feature is used at all is decided in WorldHooks.
WG = D+'worldgen/'
def feature(name, body): w(WG+f'configured_feature/{name}.json', {'type': body.pop('type'), 'config': body})
def state_(b, **p): return {'type': 'minecraft:simple_state_provider', 'state': {'Name': b, **({'Properties': p} if p else {})}}
def placed(name, feat, *pl): w(WG+f'placed_feature/{name}.json', {'feature': P(feat), 'placement': [*pl, {'type': 'minecraft:biome'}]})
def special(name, kind=None, block=None): feature(name, {'type': f'{NS}:special', 'kind': kind or name, **({'block': P(block)} if block else {})})
RARE = lambda n: {'type': 'minecraft:rarity_filter', 'chance': n}
COUNT = lambda n: {'type': 'minecraft:count', 'count': n}
SQ = {'type': 'minecraft:in_square'}
SURF = {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}
FLOOR = {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR_WG'}
MB = {'type': 'minecraft:heightmap', 'heightmap': 'MOTION_BLOCKING'}
def Y(a, b): return {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': a}, 'max_inclusive': {'absolute': b}}}
def tree(k, trunk, foliage, log):
    feature(k+'_tree', {'type': 'minecraft:tree', 'dirt_provider': state_('minecraft:dirt'), 'force_dirt': False, 'decorators': [], 'foliage_placer': foliage,
        'foliage_provider': state_(P(k+'_leaves'), distance='7', persistent='false', waterlogged='false'), 'ignore_vines': True,
        'minimum_size': {'type': 'minecraft:two_layers_feature_size', 'upper_size': 2}, 'trunk_placer': trunk, 'trunk_provider': state_(P(log), axis='y')})
tree('ashen', {'type': 'minecraft:straight_trunk_placer', 'base_height': 5, 'height_rand_a': 2, 'height_rand_b': 1}, {'type': 'minecraft:blob_foliage_placer', 'height': 4, 'offset': 0, 'radius': 2}, 'ashen_log')
for k, n in (('frost_trumpet', 9), ('marsh_trumpet', 7), ('ember_trumpet', 9), ('sun_trumpet', 22), ('mesa_trumpet', 9)):
    tree(k, {'type': 'minecraft:forking_trunk_placer', 'base_height': 6, 'height_rand_a': 2, 'height_rand_b': 2}, {'type': 'minecraft:acacia_foliage_placer', 'offset': 0, 'radius': 3}, 'trumpet_log')
    placed(k+'_trees', k+'_tree', RARE(n), SQ, {'type': 'minecraft:surface_water_depth_filter', 'max_water_depth': 0}, {'type': 'minecraft:heightmap', 'heightmap': 'OCEAN_FLOOR'}, {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:would_survive', 'state': {'Name': P(k+'_sapling')}}})
# azalea trees keep their shape; the trunk follows the setting
az = vj('data/minecraft/worldgen/configured_feature/azalea_tree.json'); az['config']['trunk_provider'] = {'type': f'{NS}:azalea_log'}; w('data/minecraft/worldgen/configured_feature/azalea_tree.json', az)
for k, lo, hi in (('limestone', -20, 60), ('jasper', -20, 70), ('shale', -20, 60), ('calcite', 20, 120)):
    special('cluster_'+k, 'cluster', k if k != 'calcite' else 'minecraft:calcite'); placed('cluster_'+k, 'cluster_'+k, RARE(1), SQ, Y(lo, hi))
special('cluster_myalite', 'cluster', 'myalite'); placed('cluster_myalite', 'cluster_myalite', RARE(1), SQ, Y(30, 62))
def ore(name, block, size, *pl): feature(name, {'type': 'minecraft:ore', 'discard_chance_on_air_exposure': 0.0, 'size': size, 'targets': [{'state': {'Name': P(block)}, 'target': {'predicate_type': 'minecraft:tag_match', 'tag': 'minecraft:base_stone_overworld'}}]}); placed(name, name, *pl)
ore('permafrost_peaks', 'permafrost', 64, COUNT(4), SQ, Y(70, 170)); w(WG+'configured_feature/permafrost_sea.json', json.load(open(os.path.join(ROOT, WG, 'configured_feature/permafrost_peaks.json')))); placed('permafrost_sea', 'permafrost_sea', COUNT(3), SQ, Y(20, 55))
special('corundum_growth'); placed('corundum_growth', 'corundum_growth', COUNT(3), SQ, Y(-58, 0))
special('monster_box'); placed('monster_box', 'monster_box', COUNT(4), SQ, Y(-58, 10))
special('fairy_ring'); placed('fairy_ring_forest', 'fairy_ring', RARE(60), SQ, SURF); placed('fairy_ring_plains', 'fairy_ring', RARE(180), SQ, SURF)
for k in ('oak', 'birch', 'spruce', 'jungle', 'dark_oak', 'acacia', 'cherry'): special('fallen_'+k, 'fallen_log', f'minecraft:{k}_log'); placed('fallen_'+k, 'fallen_'+k, RARE(14), SQ, SURF)
special('water_petals'); placed('water_petals', 'water_petals', RARE(3), SQ, SURF)
special('chorus_vegetation'); placed('chorus_vegetation', 'chorus_vegetation', RARE(2), SQ, MB)
special('spiral_spire'); placed('spiral_spire', 'spiral_spire', RARE(90), SQ, MB)
special('obsidian_spike'); placed('obsidian_spike', 'obsidian_spike', RARE(5), SQ, {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:constant', 'value': {'absolute': 31}}} if False else Y(31, 31))
special('weald_floor'); placed('weald_floor', 'weald_floor', COUNT(30), SQ, Y(-60, 20))
special('weald_giant'); placed('weald_giant', 'weald_giant', COUNT(14), SQ, Y(-60, 10))
w(WG+'configured_feature/weald_lapis.json', vj('data/minecraft/worldgen/configured_feature/ore_lapis.json')); placed('weald_lapis', 'weald_lapis', COUNT(8), SQ, Y(-60, 0))
b = vj('data/minecraft/worldgen/biome/lush_caves.json'); b['attributes'].pop('minecraft:audio/background_music', None)
sp = b['spawners']; sp['axolotls'] = []; sp['water_ambient'] = []
for e_ in sp['underground_water_creature']: e_['weight'] = 30
b['features'][9] = ['minecraft:glow_lichen', P('weald_floor'), P('weald_giant')]; b['features'][6].append(P('weald_lapis')); b['effects'] = {'water_color': '#2f9f9a'}
w(WG+'biome/glimmering_weald.json', b)
for t in ('is_overworld',): tag('worldgen/biome', f'minecraft:{t}', P('glimmering_weald'))
w(D+'loot_table/gameplay/monster_box.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'condition': {'type': 'minecraft:random_chance', 'chance': .35}, 'entries': [
    {'type': 'minecraft:item', 'name': n_, 'weight': w_, **({'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': m_}}]} if m_ > 1 else {})}
    for n_, w_, m_ in (('minecraft:infested_deepslate', 6, 3), ('minecraft:infested_stone', 6, 3), ('minecraft:coal', 12, 4), ('minecraft:raw_iron', 10, 3), ('minecraft:raw_copper', 10, 5), ('minecraft:raw_gold', 6, 2), ('minecraft:lapis_lazuli', 6, 4), ('minecraft:redstone', 8, 4), ('minecraft:emerald', 2, 1), ('minecraft:diamond', 1, 1), (P('monster_box'), 2, 1))]}]})
