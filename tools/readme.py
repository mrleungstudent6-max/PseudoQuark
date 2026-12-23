#!/usr/bin/env python3
"""Writes README.md; the feature table comes from features.txt."""
import os
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
CAT = dict(automation='自動化 Automation', building='建築 Building', client='客戶端 Client', management='背包管理 Management', tools='工具 Tools', tweaks='原版調整 Tweaks', world='世界 World')
SIDE = dict(C='客戶端', S='伺服器', B='兩邊'); RELOAD = dict(live='即時', data='`/reload` 或重開世界', world='重開世界', restart='重啟遊戲（只影響新區塊）')
PART = {
 'ashen_wood': '沒有告示牌及船', 'trumpet_wood': '沒有告示牌及船', 'azalea_wood': '沒有告示牌及船；杜鵑樹苗與樹葉沿用原版',
 'variant_chests': '未做 Lootr 相容', 'trowel': '未測試第三方方塊（例如 Create Copycat）', 'chute': '走原版 `WorldlyContainer` 介面；未測試第三方管道',
 'emotes': '沒有自訂動作格式', 'automatic_tool_restock': '只補工具，不補食物', 'runic_etching': '有盔甲紋飾的盔甲，紋飾層仍用原版光色',
 'variant_furnaces': '靈魂火以粒子表現，沒有另外的爐口貼圖', 'glimmering_weald': '沒有 Stonelings（生物類暫不製作）', 'buckets_show_inhabitants': '熱帶魚與蠑螈；螃蟹屬暫不製作範圍',
}
rows = [l.rstrip('\n').split('|') for l in open(os.path.join(R, 'tools/features.txt'), encoding='utf-8') if l.strip() and l[0] != '#']
t = ''
for c, n in CAT.items():
    t += f'\n### {n}\n\n| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |\n|---|---|---|---|---|---|\n'
    for r in rows:
        if r[0] != c: continue
        o = ', '.join(f'`{x}`' for x in r[7].split(';')) if len(r) > 7 and r[7] else ''
        t += f'| {r[6]} {r[5]} | `{r[1]}` | {SIDE[r[2]]} | {RELOAD[r[4]]} | {o} | {PART.get(r[1], "")} |\n'
open(os.path.join(R, 'README.md'), 'w', encoding='utf-8').write(f'''# PseudoQuark

Minecraft Java **26.4.1** 模組，支援 **Fabric、Forge、NeoForge**：{len(rows)} 項小型、偏原版風格的建築、紅石、背包、工具與探索功能，每項都可獨立開關。

從零編寫，**不需要 Zeta，也不含 Quark 或 Zeta 的程式碼、貼圖、音效**。所有 ID 使用自己的 `pseudoquark` 命名空間，與 Quark 存檔不相容。與 Quark 作者無任何關係。

> English: a from-scratch mod for Minecraft 26.4.1 (Fabric, Forge, NeoForge) with {len(rows)} independently switchable vanilla-style features. No Zeta, no Quark code or assets.

## 安裝

需要 Java 25。按載入器選一個 jar 放進 `mods/`，不要混用：

| 載入器 | 檔案 | 需要 |
|---|---|---|
| Fabric | `pseudoquark-fabric-*.jar` | Fabric Loader 0.20.1 或以上、[Fabric API](https://modrinth.com/mod/fabric-api) 0.170.1+26.4.1 |
| Forge | `pseudoquark-forge-*.jar` | Forge 68.0.1 或以上 |
| NeoForge | `pseudoquark-neoforge-*.jar` | NeoForge 26.4.1.5-beta 或以上 |

多人遊戲時，伺服器與所有玩家都要安裝，而且用同一種載入器。三個版本的功能、設定檔與方塊 ID 相同；但附在實體上的資料（例如物品框顏色）各載入器的存法不同，存檔轉換載入器時這些資料不保證保留，請先備份。

Forge 會對含有模組生態域的世界顯示一次「實驗性設定」確認，這是 Forge 的一般行為，每個世界只問一次。

## 設定

- 遊戲內：「選項」畫面的 **PQ** 按鈕，或在按鍵設定綁定「開啟設定」。可搜尋，並會標示需要重載的項目。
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

共用程式在 `src/`；`fabric/`、`forge/`、`neoforge/` 只放各載入器的薄轉接層，`forgelike/` 是 Forge 與 NeoForge 共用的部分。

| | Fabric | Forge | NeoForge |
|---|---|---|---|
| 建置 | `./gradlew build` | `./gradlew -p forge build` | `./gradlew -p neoforge build` |
| 伺服器測試 | `./gradlew runGameTest` | `./gradlew -p forge runGametestGameTestServer` | `./gradlew -p neoforge runGametest` |
| 客戶端測試 | `./gradlew runClientGameTest` | `./gradlew -p forge runGametestClient -Pclienttest=all` | `./gradlew -p neoforge runClientTest` |

jar 在各自的 `build/libs/`。建置 Forge 版時，ForgeGradle 除了 Java 25 還需要一份 JDK 8；找不到時加上 `-Porg.gradle.java.installations.paths=<JDK 8 路徑>,<JDK 25 路徑>`。

`src/main/generated` 由 `tools/gen.py <解壓的原版 jar>` 產生，不要手動修改。`tools/check_ids.py` 檢查功能 ID，`tools/check_loops.py <解壓的原版 jar>` 檢查配方有沒有兩步增益循環。

## 授權

尚未選定授權，因此保留所有權利。
''')
