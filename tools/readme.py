#!/usr/bin/env python3
"""Writes README.md; the feature table comes from features.txt."""
import os, re
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
CAT = dict(automation='自動化 Automation', building='建築 Building', client='客戶端 Client', management='背包管理 Management', tools='工具 Tools', tweaks='原版調整 Tweaks', world='世界 World')
SIDE = dict(C='客戶端', S='伺服器', B='兩邊'); RELOAD = dict(live='即時', data='`/reload` 或重開世界', world='重開世界', restart='重啟遊戲（只影響新區塊）')
PART = {
 'attack_through_plants': '準心對着草、花、農作物等沒有碰撞的植物時，改為攻擊後面最近的生物，不會打爛植物；`ignore`（黑名單）與 `allow`（白名單）填生物 ID，用逗號分隔，例如 `minecraft:cow, minecraft:villager`；`allow` 不受 `hostile_only`、`ignore_passive` 限制，兩邊都有時以 `ignore` 為準；中立生物（狼、蜜蜂等）與玩家不算被動生物，已馴服的動物算',
 'ashen_wood': '這個遊戲版本沒有懸掛式告示牌及運輸船', 'trumpet_wood': '這個遊戲版本沒有懸掛式告示牌及運輸船', 'azalea_wood': '這個遊戲版本沒有懸掛式告示牌及運輸船；杜鵑樹苗與樹葉沿用原版',
 'variant_chests': '全用同一種木材才合出該木材的箱子，混合木材出原版箱子；自家箱子可單獨合回原版箱子；未做 Lootr 相容', 'variant_bookshelves': '全用同一種木材才合出該木材的書架，混合木材出原版書架', 'slabs_to_blocks': '兩塊半磚橫放；直放留給雕紋方塊與柱', 'compressed_blocks': '地獄疙瘩袋是 8 個地獄疙瘩圍住 1 個皮革（9 個是原版的地獄疙瘩塊）', 'more_stone_variants': '有磨製或切製版本的石材，石磚用 2 塊原石與 2 塊磨製（切製）石斜放', 'trowel': '未測試第三方方塊（例如 Create Copycat）', 'chute': '走原版 `WorldlyContainer` 介面；未測試第三方管道',
 'emotes': '沒有自訂動作格式', 'automatic_tool_restock': '只補工具', 'automatic_food_restock': '吃完手上最後一份時，從背包（不含快捷列）補上完全相同的食物；剩下的碗或瓶會放到那一格', 'runic_etching': '有盔甲紋飾的盔甲，紋飾層仍用原版光色',
 'variant_furnaces': '靈魂火以粒子表現，沒有另外的爐口貼圖', 'glimmering_weald': '沒有 Stonelings（生物類暫不製作）', 'buckets_show_inhabitants': '熱帶魚與蠑螈；螃蟹屬暫不製作範圍',
}
# branch: (version, Java, Fabric API, Forge, NeoForge, what vanilla lacks there)
S5 = '方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚'
S2 = S5 + '；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚'
S1 = S2 + '；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動'
S4 = S1 + '；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge）'
P4 = S4 + '；淺色橡木與樹脂系列'
P2 = P4 + '；凝灰岩、磨製凝灰岩與凝灰岩磚的直立半磚；書卷沒有緻密、破甲與風爆'
P9 = P2 + '；竹與櫻花系列；盆栽沒有粉紅花簇與瓶子草；沒有鍛造模板，所以符文蝕刻的步驟不同；沒有嗅探獸，灰燼樹苗改在古城箱子'
P8 = P9.replace('古城箱子', '要塞圖書館箱子') + '；紅樹與泥巴系列；`/locatebiome` 要在地底用才找得到微光林地（`/execute positioned ~ 5 ~ run locatebiome pseudoquark:glimmering_weald`）'
P6 = P9.replace('古城箱子', '要塞圖書館箱子') + '；紅樹與泥巴系列；滴水石、方解石、粗礦磚、深板岩與切製銅系列；靈魂蠟燭、可再生孢子；杜鵑葉的地毯與樹籬；微光林地是地底洞穴結構，用 `/locate pseudoquark:glimmering_weald` 找'
VERSIONS = [
 ('main', '26.4.1', 25, '0.170.1+26.4.1', '68.0.1', '26.4.1.5-beta', '—'),
 ('26.3', '26.3', 25, '0.170.0+26.3', '66.1.13', '26.3.0.119', S5),
 ('26.2', '26.2', 25, '0.161.2+26.2', '65.1.10', '26.2.0.95', S2),
 ('26.1.2', '26.1.2', 25, '0.155.5+26.1.2', '64.1.8', '26.1.2.130', S1),
 ('1.21.11', '1.21.11', 21, '0.141.7+1.21.11', '61.2.6', '21.11.48', S1),
 ('1.21.4', '1.21.4', 21, '0.119.4+1.21.4', '54.1.6', '21.4.161', S4),
 ('1.21.1', '1.21.1', 21, '0.116.19+1.21.1', None, None, P4),
 ('1.20.1', '1.20.1', 17, '0.92.13+1.20.1', None, None, P2),
 ('1.19.2', '1.19.2', 17, '0.77.0+1.19.2', None, None, P9),
 ('1.18.2', '1.18.2', 17, '0.77.0+1.18.2', None, None, P8),
 ('1.16.5', '1.16.5', 8, '0.42.0+1.16', None, None, P6),
]
MC = re.search(r'^minecraft_version=(.*)$', open(os.path.join(R, 'gradle.properties')).read(), re.M)[1].strip()
_, _, JAVA, FAPI, FORGE, NEO, LACKS = next(v for v in VERSIONS if v[1] == MC)
ALL = bool(FORGE)
LOADERS = f'''
| Forge | `Forge{MC}-PseudoQuark-*.jar` | Forge {FORGE} 或以上 |
| NeoForge | `NeoForge{MC}-PseudoQuark-*.jar` | NeoForge {NEO} 或以上 |''' if ALL else ''
MULTI = '''多人遊戲時，伺服器與所有玩家都要安裝，而且用同一種載入器。三個版本的功能、設定檔與方塊 ID 相同；但附在實體上的資料（例如物品框顏色）各載入器的存法不同，存檔轉換載入器時這些資料不保證保留，請先備份。

Forge 會對含有模組生態域的世界顯示一次「實驗性設定」確認，這是 Forge 的一般行為，每個世界只問一次。''' if ALL else '多人遊戲時，伺服器與所有玩家都要安裝。'
DEV = '''共用程式在 `src/`；`fabric/`、`forge/`、`neoforge/` 只放各載入器的薄轉接層，`forgelike/` 是 Forge 與 NeoForge 共用的部分。

| | Fabric | Forge | NeoForge |
|---|---|---|---|
| 建置 | `./gradlew build` | `./gradlew -p forge build` | `./gradlew -p neoforge build` |
| 伺服器測試 | `./gradlew runGameTest` | `./gradlew -p forge runGametestGameTestServer` | `./gradlew -p neoforge runGametest` |
| 客戶端測試 | `./gradlew runClientGameTest` | `./gradlew -p forge runGametestClient -Pclienttest=all` | `./gradlew -p neoforge runClientTest` |

jar 在各自的 `build/libs/`。執行 Gradle 需要 Java 25。建置 Forge 版時，ForgeGradle 除了 Java 25 還需要一份 JDK 8；找不到時加上 `-Porg.gradle.java.installations.paths=<JDK 8 路徑>,<JDK 25 路徑>`。''' if ALL else '''共用程式在 `src/`，`fabric/` 只放載入器的薄轉接層。建置用 `./gradlew build`，伺服器測試用 `./gradlew runGameTest`，客戶端測試用 `./gradlew runClientGameTest`。執行 Gradle 需要 Java 25，jar 在 `build/libs/`。'''
URL = 'https://github.com/mrleungstudent6-max/PseudoQuark/tree/'
table = ''.join(f'| {"**" + v + "**（本分支）" if v == MC else v} | [`{b}`]({URL}{b}) | {j} | {f or "—"} | {n or "—"} | {a} | {l} |\n' for b, v, j, a, f, n, l in VERSIONS)
rows = [l.rstrip('\n').split('|') for l in open(os.path.join(R, 'tools/features.txt'), encoding='utf-8') if l.strip() and l[0] != '#']
t = ''
for c, n in CAT.items():
    t += f'\n### {n}\n\n| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |\n|---|---|---|---|---|---|\n'
    for r in rows:
        if r[0] != c: continue
        o = ', '.join(f'`{x}`' for x in re.sub(r'=on\b', '=true', re.sub(r'=off\b', '=false', r[7])).split(';')) if len(r) > 7 and r[7] else ''
        t += f'| {r[6]} {r[5]} | `{r[1]}` | {SIDE[r[2]]} | {RELOAD[r[4]]} | {o} | {PART.get(r[1], "")} |\n'
open(os.path.join(R, 'README.md'), 'w', encoding='utf-8').write(f'''# PseudoQuark

Minecraft Java **{MC}** 模組，支援 **{'Fabric、Forge、NeoForge' if ALL else 'Fabric'}**：{len(rows)} 項小型、偏原版風格的建築、紅石、背包、工具與探索功能，每項都可獨立開關。

從零編寫，**不需要 Zeta，也不含 Quark 或 Zeta 的程式碼、貼圖、音效**。所有 ID 使用自己的 `pseudoquark` 命名空間，與 Quark 存檔不相容。與 Quark 作者無任何關係。

> English: a from-scratch mod for Minecraft {MC} ({'Fabric, Forge, NeoForge' if ALL else 'Fabric'}) with {len(rows)} independently switchable vanilla-style features. No Zeta, no Quark code or assets.

## 支援版本

每個 Minecraft 版本有自己的分支與 jar，**jar 檔名開頭的載入器與版本必須與遊戲相同**（例如 `Fabric{MC}-PseudoQuark-….jar`）。下表的載入器版本是最低要求。

| Minecraft | 分支 | Java | Forge | NeoForge | Fabric API | 比 26.4.1 少了（原版沒有對應材料） |
|---|---|---|---|---|---|---|
{table}
## 安裝

需要 Java {JAVA}。{'按載入器選一個 jar 放進 `mods/`，不要混用：' if ALL else '這個版本只有 Fabric。把 jar 放進 `mods/`：'}

| 載入器 | 檔案 | 需要 |
|---|---|---|
| Fabric | `Fabric{MC}-PseudoQuark-*.jar` | Fabric Loader 0.20.1 或以上、[Fabric API](https://modrinth.com/mod/fabric-api) {FAPI} |{LOADERS}

{MULTI}

## 設定

- 遊戲內：「選項」畫面的 **PQ** 按鈕、在聊天欄輸入 `/PseudoQuarkconfig`（全小寫也可以）、在按鍵設定綁定「開啟設定」，或（Fabric）裝了 [Mod Menu](https://modrinth.com/mod/modmenu) 時按模組列表的設定按鈕。可搜尋，並會標示需要重載的項目。
- 檔案：`config/pseudoquark.json`。未知的功能會忽略並在日誌警告；檔案損壞時會備份成 `pseudoquark.json.broken` 再用預設值。
- 連到伺服器時，非客戶端功能一律跟隨伺服器的設定。
- 關閉某功能後，它的配方、掉落、生成與互動會停用；已放置的方塊仍然保留，舊存檔可以照常載入。
- 世界生成只影響新區塊，不會回填到已存在的區塊。

預設按鍵：`Z` 快捷列切換、`K` 鎖定方向、滑鼠側鍵返回。其餘（自動前進、拍照模式、表情動作等）預設不綁定。

## 未製作

規格列為「暫時不做」的 **Mobs** 與 **Quark Oddities** 沒有製作。

## 功能列表
{t}
## 開發

{DEV}

`src/main/generated` 由 `tools/gen.py <解壓的原版 jar>` 產生，不要手動修改。`tools/check_ids.py` 檢查功能 ID，`tools/check_loops.py <解壓的原版 jar>` 檢查配方有沒有兩步增益循環。

## 授權

尚未選定授權，因此保留所有權利。
''')
