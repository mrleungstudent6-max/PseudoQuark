# utility recipes, feature table, UI strings
feats = []
for line in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'features.txt'), encoding='utf-8'):
    line = line.strip()
    if not line or line[0] == '#': continue
    cat, i, side, d, rl, n, z, *o = line.split('|'); feats.append({'id': i, 'category': cat, 'side': side, 'default': d == '1', 'reload': rl, 'options': {k: v[1:-1] if v[0] == '"' else int(v) for k, v in (x.split('=') for x in (o[0].split(';') if o else []))}})
    en[f'feature.{NS}.{i}'] = n; zh[f'feature.{NS}.{i}'] = z
for k_, n, z in (('weapon_only', 'Only with a weapon (0/1)', '只限手持武器（0／1）'), ('sword', 'Swords count (0/1)', '劍算武器（0／1）'), ('axe', 'Axes count (0/1)', '斧算武器（0／1）'), ('trident', 'Tridents count (0/1)', '三叉戟算武器（0／1）'), ('mace', 'Maces count (0/1)', '重錘算武器（0／1）'), ('hostile_only', 'Hostile mobs only (0/1)', '只攻擊敵對生物（0／1）'), ('ignore_passive', 'Ignore passive mobs (0/1)', '忽略被動生物（0／1）'), ('ignore', 'Never attack (ids)', '忽略指定生物'), ('allow', 'Always allow (ids)', '允許攻擊指定生物')):
    if k_ in next(x for x in feats if x['id'] == 'attack_through_plants')['options']: en[f'option.{NS}.attack_through_plants.{k_}'] = n; zh[f'option.{NS}.attack_through_plants.{k_}'] = z
w('pseudoquark_features.json', feats); ids = {x['id'] for x in feats}
missing = {m['feature'] for m in manifest} - ids; assert not missing, missing
for f_ in glob.glob(os.path.join(ROOT, D, 'recipes', '*.json')):
    for c_ in json.load(open(f_))['fabric:load_conditions']: assert c_['feature'] in ids, (f_, c_)
for c_, n, z in (('automation', 'Automation', '自動化'), ('building', 'Building', '建築'), ('client', 'Client', '客戶端'), ('management', 'Management', '管理'), ('tools', 'Tools', '工具'), ('tweaks', 'Tweaks', '調整'), ('world', 'World', '世界')): en[f'category.{NS}.{c_}'] = n; zh[f'category.{NS}.{c_}'] = z

f = 'utility_recipes'
_r0 = set(glob.glob(os.path.join(ROOT, D, 'recipes', '*.json')))
for k in VW: shaped(f'util_{k}_chest_from_logs', f, ['###', '# #', '###'], {'#': WOODS[k]['log']}, 'minecraft:chest', 4)
for col in COLORS: shapeless(f'util_{col}_wool_redye', f, ['#minecraft:wool', f'minecraft:{col}_dye'], f'minecraft:{col}_wool')
shaped('util_bread', f, ['##', '# '], {'#': 'minecraft:wheat'}, 'minecraft:bread', 1, 'misc'); shaped('util_paper', f, ['##', '# '], {'#': 'minecraft:sugar_cane'}, 'minecraft:paper', 3, 'misc'); shaped('util_cookie', f, ['W ', 'CW'], {'W': 'minecraft:wheat', 'C': 'minecraft:cocoa_beans'}, 'minecraft:cookie', 8, 'misc')
shapeless('util_black_dye_charcoal', f, ['minecraft:charcoal'], 'minecraft:black_dye', 1, 'misc')
for k, d in (('tube', 'blue'), ('brain', 'pink'), ('bubble', 'purple'), ('fire', 'red'), ('horn', 'yellow')): shapeless(f'util_{k}_coral_dye', f, [[f'minecraft:{k}_coral', f'minecraft:{k}_coral_fan']], f'minecraft:{d}_dye', 1, 'misc')
for k in ('iron', 'gold', 'copper'):
    smelt(f'util_raw_{k}_block', f, f'minecraft:raw_{k}_block', f'minecraft:{k}_block', 6, 1800); smelt(f'util_raw_{k}_block_blasting', f, f'minecraft:raw_{k}_block', f'minecraft:{k}_block', 6, 900, 'blasting')
shaped('util_hopper_logs', f, ['ILI', 'ILI', ' I '], {'I': 'minecraft:iron_ingot', 'L': '#minecraft:logs'}, 'minecraft:hopper', 1, 'redstone'); shaped('util_repeater', f, ['R R', 'SRS', '###'], {'R': 'minecraft:redstone', 'S': 'minecraft:stick', '#': 'minecraft:stone'}, 'minecraft:repeater', 1, 'redstone')
shaped('util_dispenser_from_dropper', f, [' SI', 'SDI', ' SI'], {'S': 'minecraft:stick', 'I': 'minecraft:string', 'D': 'minecraft:dropper'}, 'minecraft:dispenser', 1, 'redstone')
for k in ('chest', 'hopper', 'furnace', 'tnt'): 
    if k == 'chest': shaped('util_chest_minecart', f, ['ICI', 'III'], {'I': 'minecraft:iron_ingot', 'C': ['minecraft:chest', 'minecraft:trapped_chest']}, 'minecraft:chest_minecart', 1, 'equipment')
# every utility recipe group has its own switch
GROUPS = [('chest_from_logs', '_chest_from_logs'), ('redye', '_redye'), ('coral_dye', '_coral_dye'), ('raw_blocks', 'util_raw_'), ('compact_food', ('util_bread', 'util_paper', 'util_cookie')), ('charcoal_dye', 'charcoal'), ('shortcuts', '')]
for f_ in set(glob.glob(os.path.join(ROOT, D, 'recipes', '*.json'))) - _r0:
    b = os.path.basename(f_)[:-5]; j = json.load(open(f_))
    g = next(g for g, m in GROUPS if any(x in b for x in ((m,) if isinstance(m, str) else m)))
    j['fabric:load_conditions'][0]['option'] = g; json.dump(j, open(f_, 'w'), indent=1)
UI = {'key.pseudoquark.config': ('Open Settings', '開啟設定'), 'key.category.pseudoquark.main': ('PseudoQuark', 'PseudoQuark'), 'key.pseudoquark.auto_walk': ('Auto Walk', '自動前進'), 'key.pseudoquark.camera': ('Camera Mode', '拍照模式'), 'key.pseudoquark.back': ('Back', '返回'), 'key.pseudoquark.hotbar': ('Hotbar Changer', '切換快捷列'), 'key.pseudoquark.lock_rotation': ('Lock Rotation', '鎖定方向'), 'key.pseudoquark.share': ('Share Item', '分享物品'),
 'itemGroup.pseudoquark.building': ('PseudoQuark Building', 'PseudoQuark 建築'), 'itemGroup.pseudoquark.items': ('PseudoQuark Items', 'PseudoQuark 物品'), 'pseudoquark.config.title': ('PseudoQuark Settings', 'PseudoQuark 設定'), 'pseudoquark.config.live': ('Applies immediately', '即時生效'), 'pseudoquark.config.data': ('Requires world reload or /reload', '需重新載入世界或 /reload'), 'pseudoquark.config.world': ('Requires world reload', '需重新載入世界'), 'pseudoquark.config.restart': ('World reload required; affects newly generated chunks only', '需重新載入世界；只影響新生成區塊'),
 'pseudoquark.config.side.C': ('Client', '客戶端'), 'pseudoquark.config.side.S': ('Server', '伺服器'), 'pseudoquark.config.side.B': ('Client & Server', '客戶端與伺服器'), 'pseudoquark.config.remote': ('Gameplay settings follow the server you are connected to', '遊戲性設定以所連線的伺服器為準'), 'pseudoquark.config.on': ('ON', '開'), 'pseudoquark.config.off': ('OFF', '關'), 'pseudoquark.config.options': ('Options', '細項'),
 'pseudoquark.sort': ('Sort', '排序'), 'pseudoquark.sort.unsafe': ('Some slots here are restricted and were left untouched', '此處部分槽位受限制，已保持不變'), 'pseudoquark.insert': ('Insert (Shift: matching only)', '存入（Shift：只移動同類）'), 'pseudoquark.extract': ('Extract (Shift: matching only)', '取出（Shift：只移動同類）'), 'pseudoquark.lockshift': ('Lock Shift behaviour', '鎖定 Shift 狀態'), 'pseudoquark.search': ('Search…', '搜尋…'),
 'pseudoquark.autowalk': ('Auto walking', '自動前進中'), 'pseudoquark.rotation_locked': ('Rotation locked: %s', '已鎖定方向：%s'), 'pseudoquark.rotation_unlocked': ('Rotation unlocked', '已解除方向鎖定'), 'pseudoquark.camera.hint': ('[1] Filter  [2] Frame  [3] Grid  [Enter] Capture  [Esc] Exit', '[1] 濾鏡  [2] 相框  [3] 格線  [Enter] 拍照  [Esc] 離開'),
 'pseudoquark.fuel': ('Fuel: %s items', '燃料：可燒 %s 個物品'), 'pseudoquark.food': ('Food %s · Saturation %s', '飽食 %s · 飽和 %s'), 'pseudoquark.shared': ('%s shared %s', '%s 分享了 %s'), 'pseudoquark.abacus': ('%s blocks', '%s 格'), 'pseudoquark.quill.searching': ('Searching for %s…', '正在尋找 %s…'), 'pseudoquark.quill.failed': ('Could not find %s', '找不到 %s'), 'pseudoquark.quill.target': ('Destination: %s', '目的地：%s'), 'pseudoquark.quill.map': ('Map to %s', '前往 %s 的地圖'),
 'pseudoquark.tome.of': ('Raises %s by one level', '將 %s 提升一級'), 'pseudoquark.rune.rainbow': ('Rainbow glint', '彩虹附魔光'), 'pseudoquark.rune.none': ('Hidden glint', '隱藏附魔光'), 'pseudoquark.rune.color': ('%s glint', '%s附魔光'), 'pseudoquark.pouch': ('%s seeds: %s / %s', '%s：%s / %s'), 'biome.pseudoquark.glimmering_weald': ('Glimmering Weald', '微光林地'), 'pseudoquark.crafting.next': ('Next: %s', '下一步：%s'),
 'entity.pseudoquark.seat': ('Seat', '座位'), 'entity.pseudoquark.gravisand': ('Gravisand', '重力沙'), 'entity.pseudoquark.torch_arrow': ('Torch Arrow', '火把箭'), 'entity.pseudoquark.pickarang': ('Pickarang', '迴旋鎬'), 'entity.pseudoquark.glass_item_frame': ('Glass Item Frame', '玻璃物品展示框'), 'pseudoquark.emotes': ('Emotes', '表情')}
for k, (a_, b_) in UI.items(): en[k] = a_; zh[k] = b_
for i, n, z in (('wave', 'Wave', '揮手'), ('nod', 'Nod', '點頭'), ('shake', 'Shake', '搖頭'), ('salute', 'Salute', '敬禮'), ('cheer', 'Cheer', '歡呼'), ('clap', 'Clap', '拍手'), ('point', 'Point', '指向'), ('shrug', 'Shrug', '聳肩'), ('facepalm', 'Facepalm', '掩面'), ('headbang', 'Headbang', '甩頭'), ('weep', 'Weep', '哭泣'), ('dance', 'Dance', '跳舞')): en[f'emote.{NS}.{i}'] = n; zh[f'emote.{NS}.{i}'] = z; en[f'key.{NS}.emote.{i}'] = 'Emote: '+n; zh[f'key.{NS}.emote.{i}'] = '表情：'+z
