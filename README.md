# PseudoQuark

Minecraft Java **1.21.11** 模組，支援 **Fabric、Forge、NeoForge**：138 項小型、偏原版風格的建築、紅石、背包、工具與探索功能，每項都可獨立開關。

從零編寫，**不需要 Zeta，也不含 Quark 或 Zeta 的程式碼、貼圖、音效**。所有 ID 使用自己的 `pseudoquark` 命名空間，與 Quark 存檔不相容。與 Quark 作者無任何關係。

> English: a from-scratch mod for Minecraft 1.21.11 (Fabric, Forge, NeoForge) with 138 independently switchable vanilla-style features. No Zeta, no Quark code or assets.

## 支援版本

每個 Minecraft 版本有自己的分支與 jar，**jar 檔名開頭的載入器與版本必須與遊戲相同**（例如 `Fabric1.21.11-PseudoQuark-….jar`）。下表的載入器版本是最低要求。

| Minecraft | 分支 | Java | Forge | NeoForge | Fabric API | 比 26.4.1 少了（原版沒有對應材料） |
|---|---|---|---|---|---|---|
| 26.4.1 | [`main`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/main) | 25 | 68.0.1 | 26.4.1.5-beta | 0.170.1+26.4.1 | — |
| 26.3 | [`26.3`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/26.3) | 25 | 66.1.13 | 26.3.0.119 | 0.170.0+26.3 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚 |
| 26.2 | [`26.2`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/26.2) | 25 | 65.1.10 | 26.2.0.95 | 0.161.2+26.2 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚 |
| 26.1.2 | [`26.1.2`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/26.1.2) | 25 | 64.1.8 | 26.1.2.130 | 0.155.5+26.1.2 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動 |
| **1.21.11**（本分支） | [`1.21.11`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.21.11) | 21 | 61.2.6 | 21.11.48 | 0.141.7+1.21.11 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動 |
| 1.21.4 | [`1.21.4`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.21.4) | 21 | 54.1.6 | 21.4.161 | 0.119.4+1.21.4 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge） |
| 1.21.1 | [`1.21.1`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.21.1) | 21 | — | — | 0.116.19+1.21.1 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge）；淺色橡木與樹脂系列 |
| 1.20.1 | [`1.20.1`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.20.1) | 17 | — | — | 0.92.13+1.20.1 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge）；淺色橡木與樹脂系列；凝灰岩、磨製凝灰岩與凝灰岩磚的直立半磚；書卷沒有緻密、破甲與風爆 |
| 1.19.2 | [`1.19.2`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.19.2) | 17 | — | — | 0.77.0+1.19.2 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge）；淺色橡木與樹脂系列；凝灰岩、磨製凝灰岩與凝灰岩磚的直立半磚；書卷沒有緻密、破甲與風爆；竹與櫻花系列；盆栽沒有粉紅花簇與瓶子草；沒有鍛造模板，所以符文蝕刻的步驟不同；沒有嗅探獸，灰燼樹苗改在古城箱子 |
| 1.18.2 | [`1.18.2`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.18.2) | 17 | — | — | 0.77.0+1.18.2 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge）；淺色橡木與樹脂系列；凝灰岩、磨製凝灰岩與凝灰岩磚的直立半磚；書卷沒有緻密、破甲與風爆；竹與櫻花系列；盆栽沒有粉紅花簇與瓶子草；沒有鍛造模板，所以符文蝕刻的步驟不同；沒有嗅探獸，灰燼樹苗改在要塞圖書館箱子；紅樹與泥巴系列；`/locatebiome` 要在地底用才找得到微光林地（`/execute positioned ~ 5 ~ run locatebiome pseudoquark:glimmering_weald`） |
| 1.16.5 | [`1.16.5`](https://github.com/mrleungstudent6-max/PseudoQuark/tree/1.16.5) | 8 | — | — | 0.42.0+1.16 | 方解石、磨製方解石、磨製方解石磚、浮冰磚、雪磚的直立半磚；白楊木系列（直立木板、直立半磚、書架、梯子、箱子、柱、空心原木、三色樹葉的地毯與樹籬）；混凝土與羊毛的直立半磚；硫磺與硃砂系列的直立半磚；發射器對硫磺方塊怪的互動；灌木、螢火蟲灌木、仙人掌花、矮乾草與高乾草的盆栽；書卷沒有突刺（Lunge）；淺色橡木與樹脂系列；凝灰岩、磨製凝灰岩與凝灰岩磚的直立半磚；書卷沒有緻密、破甲與風爆；竹與櫻花系列；盆栽沒有粉紅花簇與瓶子草；沒有鍛造模板，所以符文蝕刻的步驟不同；沒有嗅探獸，灰燼樹苗改在要塞圖書館箱子；紅樹與泥巴系列；滴水石、方解石、粗礦磚、深板岩與切製銅系列；靈魂蠟燭、可再生孢子；杜鵑葉的地毯與樹籬；微光林地是地底洞穴結構，用 `/locate pseudoquark:glimmering_weald` 找 |

## 安裝

需要 Java 21。按載入器選一個 jar 放進 `mods/`，不要混用：

| 載入器 | 檔案 | 需要 |
|---|---|---|
| Fabric | `Fabric1.21.11-PseudoQuark-*.jar` | Fabric Loader 0.20.1 或以上、[Fabric API](https://modrinth.com/mod/fabric-api) 0.141.7+1.21.11 |
| Forge | `Forge1.21.11-PseudoQuark-*.jar` | Forge 61.2.6 或以上 |
| NeoForge | `NeoForge1.21.11-PseudoQuark-*.jar` | NeoForge 21.11.48 或以上 |

多人遊戲時，伺服器與所有玩家都要安裝，而且用同一種載入器。三個版本的功能、設定檔與方塊 ID 相同；但附在實體上的資料（例如物品框顏色）各載入器的存法不同，存檔轉換載入器時這些資料不保證保留，請先備份。

Forge 會對含有模組生態域的世界顯示一次「實驗性設定」確認，這是 Forge 的一般行為，每個世界只問一次。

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

### 自動化 Automation

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 鏈條連接方塊 Chains Connect Blocks | `chains_connect_blocks` | 伺服器 | 即時 |  |  |
| 滑槽 Chute | `chute` | 兩邊 | `/reload` 或重開世界 |  | 走原版 `WorldlyContainer` 介面；未測試第三方管道 |
| 發射器放置方塊 Dispensers Place Blocks | `dispensers_place_blocks` | 伺服器 | 即時 |  |  |
| 終界守望者 Ender Watcher | `ender_watcher` | 兩邊 | `/reload` 或重開世界 | `range=64` |  |
| 飼料槽 Feeding Trough | `feeding_trough` | 兩邊 | `/reload` 或重開世界 | `range=10`, `max_animals=32`, `cooldown=200` |  |
| 重力沙 Gravisand | `gravisand` | 兩邊 | `/reload` 或重開世界 |  |  |
| 鐵桿 Iron Rod | `iron_rod` | 兩邊 | `/reload` 或重開世界 |  |  |
| 金屬按鈕 Metal Buttons | `metal_buttons` | 兩邊 | `/reload` 或重開世界 |  |  |
| 黑曜石壓力板 Obsidian Pressure Plate | `obsidian_pressure_plate` | 兩邊 | `/reload` 或重開世界 |  |  |
| 活塞移動方塊實體 Pistons Move Tile Entities | `pistons_move_tile_entities` | 兩邊 | 即時 |  |  |
| 紅石隨機器 Redstone Randomizer | `redstone_randomizer` | 兩邊 | `/reload` 或重開世界 |  |  |

### 建築 Building

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 慶典燈 Celebratory Lamps | `celebratory_lamps` | 兩邊 | `/reload` 或重開世界 |  |  |
| 壓縮方塊 Compressed Blocks | `compressed_blocks` | 兩邊 | `/reload` 或重開世界 |  | 地獄疙瘩袋是 8 個地獄疙瘩圍住 1 個皮革（9 個是原版的地獄疙瘩塊） |
| 暮縛方塊 Duskbound Blocks | `duskbound_blocks` | 兩邊 | `/reload` 或重開世界 |  |  |
| 鐵框玻璃 Framed Glass | `framed_glass` | 兩邊 | `/reload` 或重開世界 |  |  |
| 玻璃物品展示框 Glass Item Frames | `glass_item_frames` | 兩邊 | `/reload` 或重開世界 | `map_update_ticks=10` |  |
| 金柵欄 Gold Bars | `gold_bars` | 兩邊 | `/reload` 或重開世界 |  |  |
| 樹籬 Hedges | `hedges` | 兩邊 | `/reload` 或重開世界 |  |  |
| 中空原木 Hollow Logs | `hollow_logs` | 兩邊 | `/reload` 或重開世界 |  |  |
| 工業風格 Industrial Palette | `industrial_palette` | 兩邊 | `/reload` 或重開世界 |  |  |
| 鐵格柵 Iron Grate | `iron_grate` | 兩邊 | `/reload` 或重開世界 | `leashed_animals_pass=true` |  |
| 日本風格 Japanese Palette | `japanese_palette` | 兩邊 | `/reload` 或重開世界 |  |  |
| 樹葉地毯 Leaf Carpet | `leaf_carpet` | 兩邊 | `/reload` 或重開世界 |  |  |
| 翠綠方塊 Midori | `midori` | 兩邊 | `/reload` 或重開世界 |  |  |
| 更多磚塊 More Brick Types | `more_brick_types` | 兩邊 | `/reload` 或重開世界 |  |  |
| 更多泥磚 More Mud Blocks | `more_mud_blocks` | 兩邊 | `/reload` 或重開世界 |  |  |
| 更多盆栽 More Potted Plants | `more_potted_plants` | 兩邊 | 即時 |  |  |
| 更多石材變體 More Stone Variants | `more_stone_variants` | 兩邊 | `/reload` 或重開世界 |  | 有磨製或切製版本的石材，石磚用 2 塊原石與 2 塊磨製（切製）石斜放 |
| 地獄磚柵欄門 Nether Brick Fence Gate | `nether_brick_fence_gate` | 兩邊 | `/reload` 或重開世界 |  |  |
| 彩虹燈 Rainbow Lamps | `rainbow_lamps` | 兩邊 | `/reload` 或重開世界 |  |  |
| 原礦磚 Raw Ore Bricks | `raw_ore_bricks` | 兩邊 | `/reload` 或重開世界 |  |  |
| 繩索 Rope | `rope` | 兩邊 | `/reload` 或重開世界 | `max_length=64` |  |
| 修剪藤蔓尖端 Shear Vine Tips | `shear_vine_tips` | 伺服器 | 即時 |  |  |
| 屋瓦 Shingles | `shingles` | 兩邊 | `/reload` 或重開世界 |  |  |
| 靈魂砂岩 Soul Sandstone | `soul_sandstone` | 兩邊 | `/reload` 或重開世界 |  |  |
| 凳子 Stools | `stools` | 兩邊 | `/reload` 或重開世界 |  |  |
| 堅固石材 Sturdy Stone | `sturdy_stone` | 兩邊 | `/reload` 或重開世界 |  |  |
| 茅草 Thatch | `thatch` | 兩邊 | `/reload` 或重開世界 |  |  |
| 木材書架 Variant Bookshelves | `variant_bookshelves` | 兩邊 | `/reload` 或重開世界 |  | 全用同一種木材才合出該木材的書架，混合木材出原版書架 |
| 木材箱子 Variant Chests | `variant_chests` | 兩邊 | `/reload` 或重開世界 |  | 全用同一種木材才合出該木材的箱子，混合木材出原版箱子；自家箱子可單獨合回原版箱子；未做 Lootr 相容 |
| 石材熔爐 Variant Furnaces | `variant_furnaces` | 兩邊 | `/reload` 或重開世界 |  | 靈魂火以粒子表現，沒有另外的爐口貼圖 |
| 木材梯子 Variant Ladders | `variant_ladders` | 兩邊 | `/reload` 或重開世界 |  |  |
| 直向木板 Vertical Planks | `vertical_planks` | 兩邊 | `/reload` 或重開世界 |  |  |
| 直立半磚 Vertical Slabs | `vertical_slabs` | 兩邊 | `/reload` 或重開世界 |  |  |
| 木柱 Wooden Posts | `wooden_posts` | 兩邊 | `/reload` 或重開世界 |  |  |

### 客戶端 Client

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 自動前進快捷鍵 Auto Walk Keybind | `auto_walk` | 客戶端 | 即時 |  |  |
| 桶顯示生物 Buckets Show Inhabitants | `buckets_show_inhabitants` | 客戶端 | 即時 |  | 熱帶魚與蠑螈；螃蟹屬暫不製作範圍 |
| 拍照模式 Camera Mode | `camera_mode` | 客戶端 | 即時 | `day_first=false` |  |
| 箱子搜尋 Chest Searching | `chest_searching` | 客戶端 | 即時 |  |  |
| 鞘翅指示 Elytra Indicator | `elytra_indicator` | 客戶端 | 即時 |  |  |
| 更綠的草 Greener Grass | `greener_grass` | 客戶端 | 即時 | `alpha_style=false`, `red=-20`, `green=15`, `blue=-15` |  |
| 改良提示 Improved Tooltips | `improved_tooltips` | 客戶端 | 即時 | `food=true`, `shulker=true`, `map=true`, `enchanted_book=true`, `fuel=true` |  |
| 遠距離選取方塊 Long Range Pick Block | `long_range_pick_block` | 兩邊 | 即時 | `range=200` |  |
| 隔草攻擊 Attack Through Grass | `attack_through_plants` | 客戶端 | 即時 | `weapon_only=true`, `sword=true`, `axe=true`, `trident=true`, `mace=true`, `hostile_only=false`, `ignore_passive=false`, `ignore=""`, `allow=""` | 準心對着草、花、農作物等沒有碰撞的植物時，改為攻擊後面最近的生物，不會打爛植物；`ignore`（黑名單）與 `allow`（白名單）填生物 ID，用逗號分隔，例如 `minecraft:cow, minecraft:villager`；`allow` 不受 `hostile_only`、`ignore_passive` 限制，兩邊都有時以 `ignore` 為準；中立生物（狼、蜜蜂等）與玩家不算被動生物，已馴服的動物算 |
| 微合成助手 Microcrafting Helper | `microcrafting_helper` | 客戶端 | 即時 |  |  |
| 側鍵返回 Mouse 4 as Back | `back_button` | 客戶端 | 即時 |  |  |
| 靈魂蠟燭 Soul Candles | `soul_candles` | 客戶端 | 即時 |  |  |
| 使用提示 Usage Ticker | `usage_ticker` | 客戶端 | 即時 | `duration=60` |  |
| 詛咒用途 Uses for Curses | `uses_for_curses` | 客戶端 | 即時 |  |  |
| 動物外觀變體 Variant Animal Textures | `variant_animal_textures` | 客戶端 | 即時 | `rare_chance=64` |  |
| 羊毛消音礦車 Wool Shuts Up Minecarts | `wool_shuts_up_minecarts` | 客戶端 | 即時 |  |  |

### 背包管理 Management

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 自動補充食物 Automatic Food Restock | `automatic_food_restock` | 伺服器 | 即時 |  | 吃完手上最後一份時，從背包（不含快捷列）補上完全相同的食物；剩下的碗或瓶會放到那一格 |
| 自動補充工具 Automatic Tool Restock | `automatic_tool_restock` | 伺服器 | 即時 |  | 只補工具 |
| 快速轉移 Easy Transferring | `easy_transferring` | 兩邊 | 即時 |  |  |
| 擴充物品互動 Expanded Item Interactions | `expanded_item_interactions` | 兩邊 | 即時 | `invert_button=false` |  |
| 快捷列切換 Hotbar Changer | `hotbar_changer` | 兩邊 | 即時 |  |  |
| 背包排序 Inventory Sorting | `inventory_sorting` | 兩邊 | 即時 | `sort_hotbar=false` |  |
| 物品分享 Item Sharing | `item_sharing` | 兩邊 | 即時 | `cooldown=20` |  |
| 快速換甲 Quick Armor Swapping | `quick_armor_swapping` | 伺服器 | 即時 |  |  |

### 工具 Tools

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 算盤 Abacus | `abacus` | 兩邊 | `/reload` 或重開世界 | `range=48` |  |
| 環境唱片 Ambience Discs | `ambience_discs` | 兩邊 | `/reload` 或重開世界 |  |  |
| 遠古典籍 Ancient Tomes | `ancient_tomes` | 兩邊 | `/reload` 或重開世界 | `xp_cost=35` |  |
| 信標轉向 Beacon Redirection | `beacon_redirection` | 兩邊 | 即時 | `max_segments=64` |  |
| 瓶裝雲 Bottled Cloud | `bottled_cloud` | 兩邊 | `/reload` 或重開世界 | `min_y=191`, `max_y=196` |  |
| 尋路者地圖 Pathfinder Maps | `pathfinder_maps` | 兩邊 | `/reload` 或重開世界 | `radius=6400`, `search_ticks=200`, `retry=true` |  |
| 迴旋鎬 Pickarang | `pickarang` | 兩邊 | `/reload` 或重開世界 | `range=20` |  |
| 符文蝕刻 Runic Etching | `runic_etching` | 兩邊 | `/reload` 或重開世界 |  | 有盔甲紋飾的盔甲，紋飾層仍用原版光色 |
| 種子袋 Seed Pouch | `seed_pouch` | 兩邊 | `/reload` 或重開世界 | `max_items=640` |  |
| 骷髏矛 Skull Pikes | `skull_pikes` | 兩邊 | 即時 | `range=5` |  |
| 史萊姆桶 Slime Bucket | `slime_bucket` | 兩邊 | `/reload` 或重開世界 |  |  |
| 火把箭 Torch Arrows | `torch_arrows` | 兩邊 | `/reload` 或重開世界 |  |  |
| 泥刀 Trowel | `trowel` | 兩邊 | `/reload` 或重開世界 |  | 未測試第三方方塊（例如 Create Copycat） |

### 原版調整 Tweaks

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 有手臂的盔甲架 Armed Armor Stands | `armed_armor_stands` | 伺服器 | 即時 |  |  |
| 自動解鎖配方 Automatic Recipe Unlock | `automatic_recipe_unlock` | 伺服器 | 即時 |  |  |
| 改良鞘翅煙火 Better Elytra Rockets | `better_elytra_rockets` | 兩邊 | 即時 |  |  |
| 營火推升鞘翅 Campfires Boost Elytra | `campfires_boost_elytra` | 兩邊 | 即時 | `strength=40`, `range=25` |  |
| 指南針隨處可用 Compasses Work Everywhere | `compasses_work_everywhere` | 兩邊 | 即時 | `hide_uncrafted=false` |  |
| 仙人掌珊瑚 Coral on Cactus | `coral_on_cactus` | 伺服器 | 即時 |  |  |
| 雙門同開 Double Door Opening | `double_door_opening` | 兩邊 | 即時 |  |  |
| 龍鱗 Dragon Scales | `dragon_scales` | 兩邊 | `/reload` 或重開世界 |  |  |
| 可染色展示框 Dyeable Item Frames | `dyeable_item_frames` | 兩邊 | 即時 |  |  |
| 表情動作 Emotes | `emotes` | 兩邊 | 即時 |  | 沒有自訂動作格式 |
| 強化梯子 Enhanced Ladders | `enhanced_ladders` | 兩邊 | 即時 | `slide_speed=30` |  |
| 幸運金器 Fortunate Gold | `fortunate_gold` | 伺服器 | 即時 | `fortune=2`, `looting=2`, `efficiency=0`, `unbreaking=0`, `sharpness=0`, `silk_touch=0` |  |
| 玻璃碎片 Glass Shards | `glass_shards` | 兩邊 | `/reload` 或重開世界 |  |  |
| 抓起雞 Grab Chickens | `grab_chickens` | 兩邊 | 即時 |  |  |
| 鋤頭收割 Hoe Harvesting | `hoe_harvesting` | 伺服器 | 即時 |  |  |
| 鎖定方向 Lock Rotation | `lock_rotation` | 兩邊 | 即時 |  |  |
| 岩漿塊保持混凝土粉 Magma Keeps Concrete Powder | `magma_keeps_concrete_powder` | 伺服器 | 即時 |  |  |
| 清洗地圖 Map Washing | `map_washing` | 伺服器 | 即時 |  |  |
| 更多旗幟圖層 More Banner Layers | `more_banner_layers` | 兩邊 | 即時 | `layers=16` |  |
| 裝飾不損鐵砧 No Anvil Durability on Cosmetics | `cosmetic_anvil` | 伺服器 | 即時 |  |  |
| 撫摸狗狗 Pat the Dogs | `pat_the_dogs` | 伺服器 | 即時 | `cats=true` |  |
| 水面花瓣 Petals on Water | `petals_on_water` | 兩邊 | 即時 |  |  |
| 豬隻多胎 Pig Litters | `pig_litters` | 伺服器 | 即時 | `min=2`, `max=3`, `golden_max=5` |  |
| 毒馬鈴薯用途 Poison Potato Usage | `poison_potato_usage` | 伺服器 | 即時 | `chance=50` |  |
| 邊緣放置 Reacharound Placing | `reacharound_placing` | 兩邊 | 即時 |  |  |
| 可再生孢子花 Renewable Spores | `renewable_spores` | 伺服器 | 即時 | `chance=20` |  |
| 更安全的生物 Safer Creatures | `safer_creatures` | 伺服器 | 即時 | `height_reduction=5` |  |
| 鷹架延伸放置 Scaffolding Substitution | `scaffolding_substitution` | 伺服器 | 即時 | `max_bounces=1` |  |
| 界伏盒打包 Shulker Packing | `shulker_packing` | 伺服器 | 即時 |  |  |
| 簡易收割 Simple Harvest | `simple_harvest` | 伺服器 | 即時 | `hoe_area=false`, `hoe_radius=1` |  |
| 半磚還原 Slabs to Blocks | `slabs_to_blocks` | 伺服器 | `/reload` 或重開世界 |  | 兩塊半磚橫放；直放留給雕紋方塊與柱 |
| 史萊姆變岩漿立方怪 Slimes to Magma Cubes | `slimes_to_magma_cubes` | 伺服器 | 即時 |  |  |
| 雪人玩家頭顱 Snow Golem Player Heads | `snow_golem_player_heads` | 伺服器 | 即時 |  |  |
| 水面海綿 Sponges on the Water | `sponges_on_water` | 兩邊 | 即時 |  |  |
| 會游泳的馬 Swimming Horses | `swimming_horses` | 兩邊 | 即時 |  |  |
| 便利配方 Utility Recipes | `utility_recipes` | 伺服器 | `/reload` 或重開世界 | `chest_from_logs=true`, `redye=true`, `coral_dye=true`, `raw_blocks=true`, `compact_food=true`, `charcoal_dye=true`, `shortcuts=true`, `breath_consumes_bottle=true`, `torch_fuel=true`, `compost_rotten=true` |  |
| 惱鬼隨主死亡 Vexes Die With Their Masters | `vexes_die_with_masters` | 伺服器 | 即時 |  |  |
| 村民跟隨綠寶石 Villagers Follow Emeralds | `villagers_follow_emeralds` | 伺服器 | 即時 |  |  |
| 普通難度殭屍村民 Zombie Villagers on Normal | `zombie_villagers_on_normal` | 伺服器 | 即時 |  |  |

### 世界 World

| 功能 | 設定 ID | 作用範圍 | 改動生效 | 選項（預設） | 已知缺口 |
|---|---|---|---|---|---|
| 灰燼木 Ashen Wood | `ashen_wood` | 兩邊 | `/reload` 或重開世界 |  |  |
| 杜鵑木 Azalea Wood | `azalea_wood` | 兩邊 | `/reload` 或重開世界 |  | 杜鵑樹苗與樹葉沿用原版 |
| 櫻花水面花瓣 Cherry Grove Water Petals | `cherry_grove_water_petals` | 伺服器 | 重啟遊戲（只影響新區塊） | `clusters=3`, `size=4`, `leaf_litter=false` |  |
| 歌萊植被 Chorus Vegetation | `chorus_vegetation` | 兩邊 | 重啟遊戲（只影響新區塊） | `teleport_range=8`, `endermite_chance=5` |  |
| 剛玉 Corundum | `corundum` | 兩邊 | 重啟遊戲（只影響新區塊） | `max_height=4` |  |
| 仙女環 Fairy Rings | `fairy_rings` | 伺服器 | 重啟遊戲（只影響新區塊） | `diamond_percent=30` |  |
| 倒木 Fallen Logs | `fallen_logs` | 伺服器 | 重啟遊戲（只影響新區塊） |  |  |
| 微光林地 Glimmering Weald | `glimmering_weald` | 兩邊 | 重啟遊戲（只影響新區塊） |  | 沒有 Stonelings（生物類暫不製作） |
| 怪物盒 Monster Boxes | `monster_boxes` | 兩邊 | 重啟遊戲（只影響新區塊） | `activation_range=3` |  |
| 下界黑曜石尖刺 Nether Obsidian Spikes | `nether_obsidian_spikes` | 伺服器 | 重啟遊戲（只影響新區塊） | `crying_percent=5` |  |
| 新石材 New Stone Types | `new_stone_types` | 兩邊 | `/reload` 或重開世界 |  |  |
| 移除隱藏熔岩袋 No More Lava Pockets | `no_more_lava_pockets` | 伺服器 | 重啟遊戲（只影響新區塊） |  |  |
| 永凍土 Permafrost | `permafrost` | 兩邊 | 重啟遊戲（只影響新區塊） |  |  |
| 石材礦脈 Stone Clusters | `stone_clusters` | 伺服器 | 重啟遊戲（只影響新區塊） | `rarity=4`, `size=11`, `limestone=true`, `jasper=true`, `shale=true`, `calcite=true`, `myalite=true` |  |
| 螺旋尖塔 Spiral Spires | `spiral_spires` | 伺服器 | 重啟遊戲（只影響新區塊） |  |  |
| 喇叭花木 Trumpet Wood | `trumpet_wood` | 兩邊 | 重啟遊戲（只影響新區塊） |  |  |
| 糜稜岩導軌 Myalite Viaducts | `myalite_viaducts` | 兩邊 | 即時 | `max_length=24` |  |

## 開發

共用程式在 `src/`；`fabric/`、`forge/`、`neoforge/` 只放各載入器的薄轉接層，`forgelike/` 是 Forge 與 NeoForge 共用的部分。

| | Fabric | Forge | NeoForge |
|---|---|---|---|
| 建置 | `./gradlew build` | `./gradlew -p forge build` | `./gradlew -p neoforge build` |
| 伺服器測試 | `./gradlew runGameTest` | `./gradlew -p forge runGametestGameTestServer` | `./gradlew -p neoforge runGametest` |
| 客戶端測試 | `./gradlew runClientGameTest` | `./gradlew -p forge runGametestClient -Pclienttest=all` | `./gradlew -p neoforge runClientTest` |

jar 在各自的 `build/libs/`。執行 Gradle 需要 Java 25。建置 Forge 版時，ForgeGradle 除了 Java 25 還需要一份 JDK 8；找不到時加上 `-Porg.gradle.java.installations.paths=<JDK 8 路徑>,<JDK 25 路徑>`。

`src/main/generated` 由 `tools/gen.py <解壓的原版 jar>` 產生，不要手動修改。`tools/check_ids.py` 檢查功能 ID，`tools/check_loops.py <解壓的原版 jar>` 檢查配方有沒有兩步增益循環。

## 授權

尚未選定授權，因此保留所有權利。
