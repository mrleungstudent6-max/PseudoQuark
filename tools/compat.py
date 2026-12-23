# executed inside gen.py. The generators write the 26.3 JSON dialect; versions before 26.3 (they keep features in
# worldgen/configured_feature) spell loot tables, block states and features differently, so files are translated on the way out.
OLD = os.path.isdir(os.path.join(V, 'data/minecraft/worldgen/configured_feature'))
_named = {'minecraft:tool/can_silk_touch': {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}},
          'minecraft:tool/can_shear': {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}}
def _cond(c):
    if isinstance(c, str): return _named[c]
    c = dict(c); t = c.pop('type')
    if t == 'minecraft:match_block': return {'condition': 'minecraft:block_state_property', 'block': c['blocks'], 'properties': c['state']}
    if 'terms' in c: c['terms'] = [_cond(x) for x in c['terms']]
    if 'term' in c: c['term'] = _cond(c['term'])
    return {'condition': t, **c}
def _loot(o):
    """pools, entries and functions: condition -> conditions, modifier -> functions"""
    if isinstance(o, list): return [_loot(x) for x in o]
    if not isinstance(o, dict): return o
    o = {k: _loot(v) if k in ('pools', 'entries', 'children') else v for k, v in o.items()}
    if 'condition' in o:
        c = o.pop('condition'); o['conditions'] = [_cond(x) for x in c['terms']] if isinstance(c, dict) and c['type'] == 'minecraft:all_of' else [_cond(c)]
    if 'modifier' in o: o['functions'] = [{'function': m.pop('type'), **m} for m in (_loot(dict(m)) for m in o.pop('modifier'))]
    return o
def _state(s): return {'Name': s} if isinstance(s, str) else {'Name': s['id'], **({'Properties': s['properties']} if 'properties' in s else {})}
def _simple(s): return {'type': 'minecraft:simple_state_provider', 'state': _state(s)}
_SOIL = {'type': 'minecraft:rule_based_state_provider', 'rules': [{'if_true': {'type': 'minecraft:not', 'predicate': {'type': 'minecraft:matching_block_tag', 'tag': 'minecraft:cannot_replace_below_tree_trunk'}}, 'then': _simple('minecraft:dirt')}]}
def _feat(o):
    if 'config' in o: return o  # taken from an old vanilla file
    o = dict(o); t = o.pop('type')
    for k in list(o):
        if k.endswith('_provider') and (isinstance(o[k], str) or 'id' in o[k]): o[k] = _SOIL if o[k] == 'minecraft:soil_beneath_tree' else _simple(o[k])
    if 'targets' in o: o['targets'] = [{**x, 'state': _state(x['state'])} for x in o['targets']]
    return {'type': t, 'config': o}
def _place(o):
    if isinstance(o, list): return [_place(x) for x in o]
    if not isinstance(o, dict): return o
    return {k: _state(v) if k == 'state' and (isinstance(v, str) or 'id' in v) else _place(v) for k, v in o.items()}
def old(path, o):
    if not OLD: return path, o
    if '/loot_table/' in path or path.startswith('pseudoquark_inject/'): return path, _loot(o)
    if '/worldgen/feature/' in path: return path.replace('/worldgen/feature/', '/worldgen/configured_feature/'), _feat(o)
    if '/worldgen/placed_feature/' in path: return path, _place(o)
    return path, o
