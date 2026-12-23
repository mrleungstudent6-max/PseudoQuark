# Converts the generator's loot tables and world generation JSON to the shapes Minecraft 26.2 reads.
PRED = {'minecraft:tool/can_shear': {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}},
        'minecraft:tool/can_silk_touch': {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}}
def loot_cond(c):
    if isinstance(c, str): return PRED[c]
    if 'type' not in c: return c
    c = dict(c); t = c.pop('type')
    if t == 'minecraft:match_block': return {'condition': 'minecraft:block_state_property', 'block': c['blocks'], 'properties': c['state']}
    if 'terms' in c: c['terms'] = [loot_cond(x) for x in c['terms']]
    if 'term' in c: c['term'] = loot_cond(c['term'])
    return {'condition': t, **c}
def loot(o):
    """Pools, entries and functions; objects that are already in the older shape pass through unchanged."""
    if isinstance(o, list): return [loot(x) for x in o]
    if not isinstance(o, dict): return o
    o = dict(o)
    c = o.get('condition')
    if isinstance(c, dict) or c in PRED: del o['condition']; o['conditions'] = [loot_cond(c)]
    if 'modifier' in o: o['functions'] = [{'function': m['type'], **{k: v for k, v in loot(m).items() if k != 'type'}} for m in o.pop('modifier')]
    for k in ('pools', 'entries', 'children'):
        if k in o: o[k] = loot(o[k])
    return o
def bstate(s): return {'Name': s} if isinstance(s, str) else {'Name': s['id'], **({'Properties': s['properties']} if 'properties' in s else {})} if 'id' in s else s
def provider(p): return {'type': 'minecraft:simple_state_provider', 'state': bstate(p)} if 'id' in p else p
SOIL = {'type': 'minecraft:rule_based_state_provider', 'rules': [{'if_true': {'type': 'minecraft:not', 'predicate': {'type': 'minecraft:matching_block_tag', 'tag': 'minecraft:cannot_replace_below_tree_trunk'}}, 'then': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'minecraft:dirt'}}}]}
def configured(o):
    if 'config' in o: return o
    o = dict(o); t = o.pop('type')
    for k in ('foliage_provider', 'trunk_provider'):
        if k in o: o[k] = provider(o[k])
    if o.get('below_trunk_provider') == 'minecraft:soil_beneath_tree': o['below_trunk_provider'] = SOIL
    if 'targets' in o: o['targets'] = [{**x, 'state': bstate(x['state'])} for x in o['targets']]
    return {'type': t, 'config': o}
def placement(o):
    for p in o['placement']:
        q = p.get('predicate')
        if q and 'state' in q: q['state'] = bstate(q['state'])
    return o
def shape(path, o):
    if '/loot_table/' in path or path.startswith('pseudoquark_inject/'): return loot(o)
    if '/worldgen/configured_feature/' in path: return configured(o)
    if '/worldgen/placed_feature/' in path: return placement(o)
    return o
