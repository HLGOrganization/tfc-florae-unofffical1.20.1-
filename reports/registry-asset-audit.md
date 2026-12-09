# 注册 / 资源审计（A/B/C/X）

由 `tools/audit_register_assets.py` 生成。判定依据：展开源码里的 `register(...)` 调用（含 `mapOfKeys` / `for` 循环变量），再对照 `assets/tfcflorae/{blockstates,models/block,models/item}` 与 `lang/{zh_cn,en_us}.json`，并用 `reports/runtime-registries.json`（真实注册表 dump）交叉验证。**A 类只包含 dump 里确实存在的 id**；dump 里没有的一律进 X（expander-only）。

| 类别 | 数量 | 含义 | 处理 |
|---|---|---|---|
| A | 505 | 已注册（dump 有），但无 lang、无任何模型 | 删除注册 |
| B | 2 | 有模型、缺 lang | 补翻译 |
| C | 0 | 有 lang、缺模型 | 补模型 |
| X | 189 | expander-only：源码展开有、dump 没有 | 未获 dump 证实：先修展开器或重采 dump，**不可**据此删资源 |

统计：方块 3827、物品 3834；未解析注册点 52；expander-only 185；dump-only 6370。

dump：`D:\学习资料\附属模组工作区\tfc_florae_port\reports\runtime-registries.json`，采集于 2026-10-24 22:41，TFC 3.2.20。

> **注意**：dump is 45.0 days older than the registration sources (source edits never rewrite it)

> **注意**：dump was taken 2026-10-24 22:41, 45 days ago: re-take it before any delete/add decision

> **注意**：6370 dumped block ids (64%) are no longer produced by the source: the dump is stale, use it for the in_dump cross-check only, never as a delete list

## A 类（删注册）

### wood/axle（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/axle/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/axle/yew` | TFCFBlocks.java:1774 | 有 |

### wood/barrel（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/barrel/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/barrel/yew` | TFCFBlocks.java:1774 | 有 |

### wood/bladed_axle（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/bladed_axle/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/bladed_axle/yew` | TFCFBlocks.java:1774 | 有 |

### wood/bookshelf（32）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/bookshelf/alder` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/angelim` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/argyle_eucalyptus` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/bamboo` | TFCFBlocks.java:1628 | 有 |
| `wood/bookshelf/cocobolo` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/ghaf` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/ginkgo` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/greenheart` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/iroko` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/juniper` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/logwood` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/mahoe` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/marblewood` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/messmate` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/purple_jacaranda` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/purpleheart` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/red_cypress` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/wenge` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/white_jacaranda` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/yellow_meranti` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/yew` | TFCFBlocks.java:1774 | 有 |
| `wood/bookshelf/zebrawood` | TFCFBlocks.java:1774 | 有 |

### wood/button（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/button/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/button/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/button/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/button/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/button/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/button/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/button/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/button/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/button/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/button/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/button/yew` | TFCFBlocks.java:1774 | 有 |

### wood/chest（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/chest/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/chest/yew` | TFCFBlocks.java:1774 | 有 |

### wood/clutch（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/clutch/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/clutch/yew` | TFCFBlocks.java:1774 | 有 |

### wood/door（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/door/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/door/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/door/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/door/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/door/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/door/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/door/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/door/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/door/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/door/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/door/yew` | TFCFBlocks.java:1774 | 有 |

### wood/encased_axle（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/encased_axle/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/encased_axle/yew` | TFCFBlocks.java:1774 | 有 |

### wood/fallen_leaves（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/fallen_leaves/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/fallen_leaves/yew` | TFCFBlocks.java:1774 | 有 |

### wood/fence（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/fence/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/fence/yew` | TFCFBlocks.java:1774 | 有 |

### wood/fence_gate（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/fence_gate/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/fence_gate/yew` | TFCFBlocks.java:1774 | 有 |

### wood/gear_box（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/gear_box/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/gear_box/yew` | TFCFBlocks.java:1774 | 有 |

### wood/horizontal_support（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/horizontal_support/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/horizontal_support/yew` | TFCFBlocks.java:1774 | 有 |

### wood/jar_shelf（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/jar_shelf/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/jar_shelf/yew` | TFCFBlocks.java:1774 | 有 |

### wood/leaves（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/leaves/hawthorn` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/jabuticabeira` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/maclura` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/medlar` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/mulberry` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/pear` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/persimmon` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/quince` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/sorb` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/syzygium` | TFCFBlocks.java:1686 | 有 |
| `wood/leaves/yew` | TFCFBlocks.java:1686 | 有 |

### wood/lectern（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/lectern/hawthorn` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/jabuticabeira` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/maclura` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/medlar` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/mulberry` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/pear` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/persimmon` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/quince` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/sorb` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/syzygium` | TFCFBlocks.java:1739 | 有 |
| `wood/lectern/yew` | TFCFBlocks.java:1739 | 有 |

### wood/log（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/log/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/log/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/log/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/log/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/log/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/log/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/log/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/log/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/log/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/log/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/log/yew` | TFCFBlocks.java:1774 | 有 |

### wood/log_fence（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/log_fence/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/log_fence/yew` | TFCFBlocks.java:1774 | 有 |

### wood/log_wall（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/log_wall/hawthorn` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/jabuticabeira` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/maclura` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/medlar` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/mulberry` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/pear` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/persimmon` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/quince` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/sorb` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/syzygium` | TFCFBlocks.java:2100 | 有 |
| `wood/log_wall/yew` | TFCFBlocks.java:2100 | 有 |

### wood/loom（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/loom/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/loom/yew` | TFCFBlocks.java:1774 | 有 |

### wood/planks（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/planks/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/planks/yew` | TFCFBlocks.java:1774 | 有 |

### wood/potted_sapling（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/potted_sapling/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/potted_sapling/yew` | TFCFBlocks.java:1774 | 有 |

### wood/pressure_plate（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/pressure_plate/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/pressure_plate/yew` | TFCFBlocks.java:1774 | 有 |

### wood/sapling（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/sapling/hawthorn` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/jabuticabeira` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/maclura` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/medlar` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/mulberry` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/pear` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/persimmon` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/quince` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/sorb` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/syzygium` | TFCFBlocks.java:1662 | 有 |
| `wood/sapling/yew` | TFCFBlocks.java:1662 | 有 |

### wood/scribing_table（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/scribing_table/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/scribing_table/yew` | TFCFBlocks.java:1774 | 有 |

### wood/sewing_table（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/sewing_table/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/sewing_table/yew` | TFCFBlocks.java:1774 | 有 |

### wood/sign（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/sign/hawthorn` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/jabuticabeira` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/maclura` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/medlar` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/mulberry` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/pear` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/persimmon` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/quince` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/sorb` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/syzygium` | TFCFBlocks.java:1708 | 有 |
| `wood/sign/yew` | TFCFBlocks.java:1708 | 有 |

### wood/slab（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/slab/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/slab/yew` | TFCFBlocks.java:1774 | 有 |

### wood/sluice（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/sluice/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/sluice/yew` | TFCFBlocks.java:1774 | 有 |

### wood/stairs（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/stairs/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/stairs/yew` | TFCFBlocks.java:1774 | 有 |

### wood/stripped_log（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/stripped_log/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_log/yew` | TFCFBlocks.java:1774 | 有 |

### wood/stripped_wood（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/stripped_wood/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/stripped_wood/yew` | TFCFBlocks.java:1774 | 有 |

### wood/tool_rack（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/tool_rack/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/tool_rack/yew` | TFCFBlocks.java:1774 | 有 |

### wood/trapdoor（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/trapdoor/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/trapdoor/yew` | TFCFBlocks.java:1774 | 有 |

### wood/trapped_chest（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/trapped_chest/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/trapped_chest/yew` | TFCFBlocks.java:1774 | 有 |

### wood/twig（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/twig/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/twig/yew` | TFCFBlocks.java:1774 | 有 |

### wood/vertical_support（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/vertical_support/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/vertical_support/yew` | TFCFBlocks.java:1774 | 有 |

### wood/wall_sign（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/wall_sign/hawthorn` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/jabuticabeira` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/maclura` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/medlar` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/mulberry` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/pear` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/persimmon` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/quince` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/sorb` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/syzygium` | TFCFBlocks.java:1723 | 有 |
| `wood/wall_sign/yew` | TFCFBlocks.java:1723 | 有 |

### wood/water_wheel（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/water_wheel/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/water_wheel/yew` | TFCFBlocks.java:1774 | 有 |

### wood/windmill（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/windmill/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/windmill/yew` | TFCFBlocks.java:1774 | 有 |

### wood/wood（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/wood/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/wood/yew` | TFCFBlocks.java:1774 | 有 |

### wood/wood_wall（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/wood_wall/hawthorn` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/jabuticabeira` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/maclura` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/medlar` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/mulberry` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/pear` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/persimmon` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/quince` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/sorb` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/syzygium` | TFCFBlocks.java:2118 | 有 |
| `wood/wood_wall/yew` | TFCFBlocks.java:2118 | 有 |

### wood/workbench（11）

| id | 代码位置 | 注册表 dump |
|---|---|---|
| `wood/workbench/hawthorn` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/jabuticabeira` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/maclura` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/medlar` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/mulberry` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/pear` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/persimmon` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/quince` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/sorb` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/syzygium` | TFCFBlocks.java:1774 | 有 |
| `wood/workbench/yew` | TFCFBlocks.java:1774 | 有 |


## B 类（补 lang）

| id | 代码位置 |
|---|---|
| `dense_grass/bog_iron` | TFCFBlocks.java:198 |
| `sparse_grass/bog_iron` | TFCFBlocks.java:185 |

## C 类（补模型）

| id | 代码位置 |
|---|---|

## X 类（expander-only，不可据此删资源）

源码展开出这些 id，但运行期 dump 里没有。可能原因：展开器仍有过近似（谓词/守卫求不出来）、或 dump 早于这批注册。任何一条都要先查清楚，**不能**当成「已注册但缺资源」去删。

| id | 代码位置 | block | item |
|---|---|---|---|
| `ceramic/earthenware/pot` | TFCFBlocks.java:1297 | 是 | 是 |
| `ceramic/stoneware/pot` | TFCFBlocks.java:1297 | 是 | 是 |
| `earthenware_clay/fluvisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay/mollisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay/oxisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay/podzol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay_grass/fluvisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay_grass/mollisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay_grass/oxisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `earthenware_clay_grass/podzol` | TFCFBlocks.java:1404 | 是 | 是 |
| `rock/column/tuff` | TFCFBlocks.java:631 | 是 | 是 |
| `rock/magma/tuff` | TFCFBlocks.java:723 | 是 | 是 |
| `rock/polished_column/tuff` | TFCFBlocks.java:657 | 是 | 是 |
| `rock/smoke_block/tuff` | TFCFBlocks.java:692 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/andesite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/basalt` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/boninite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/carbonatite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/chalk` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/chert` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/claystone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/conglomerate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/dacite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/diorite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/dolomite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/gabbro` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/gneiss` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/granite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/jaspillite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/laterite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/limestone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/marble` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/mudstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/phyllite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/porphyry` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/quartzite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/red_granite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/rhyolite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/schist` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/shale` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/slate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/soapstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/tuff` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/fluvisol/wackestone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/loam/tuff` | TFCFBlocks.java:2709 | 是 | 是 |
| `rockier_compact_dirt/mollisol/andesite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/basalt` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/boninite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/carbonatite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/chalk` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/chert` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/claystone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/conglomerate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/dacite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/diorite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/dolomite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/gabbro` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/gneiss` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/granite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/jaspillite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/laterite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/limestone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/marble` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/mudstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/phyllite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/porphyry` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/quartzite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/red_granite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/rhyolite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/schist` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/shale` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/slate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/mollisol/soapstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/tuff` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/mollisol/wackestone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/andesite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/basalt` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/boninite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/carbonatite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/chalk` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/chert` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/claystone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/conglomerate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/dacite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/diorite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/dolomite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/gabbro` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/gneiss` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/granite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/jaspillite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/laterite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/limestone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/marble` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/mudstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/phyllite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/porphyry` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/quartzite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/red_granite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/rhyolite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/schist` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/shale` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/slate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/oxisol/soapstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/tuff` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/oxisol/wackestone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/andesite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/basalt` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/boninite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/carbonatite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/chalk` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/chert` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/claystone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/conglomerate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/dacite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/diorite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/dolomite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/gabbro` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/gneiss` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/granite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/jaspillite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/laterite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/limestone` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/marble` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/mudstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/phyllite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/porphyry` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/quartzite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/red_granite` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/rhyolite` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/schist` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/shale` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/slate` | TFCFBlocks.java:2669 | 是 | 是 |
| `rockier_compact_dirt/podzol/soapstone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/tuff` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/podzol/wackestone` | TFCFBlocks.java:2748 | 是 | 是 |
| `rockier_compact_dirt/sandy_loam/tuff` | TFCFBlocks.java:2709 | 是 | 是 |
| `rockier_compact_dirt/silt/tuff` | TFCFBlocks.java:2709 | 是 | 是 |
| `rockier_compact_dirt/silty_loam/tuff` | TFCFBlocks.java:2709 | 是 | 是 |
| `sand/rocky/black/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `sand/rocky/brown/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `sand/rocky/green/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `sand/rocky/pink/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `sand/rocky/red/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `sand/rocky/white/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `sand/rocky/yellow/tuff` | TFCFBlocks.java:2594 | 是 | 是 |
| `soil_pile/fluvisol` | TFCFItems.java:146 | 否 | 是 |
| `soil_pile/mollisol` | TFCFItems.java:146 | 否 | 是 |
| `soil_pile/oxisol` | TFCFItems.java:146 | 否 | 是 |
| `soil_pile/podzol` | TFCFItems.java:146 | 否 | 是 |
| `stoneware_clay/fluvisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay/mollisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay/oxisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay/podzol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay_grass/fluvisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay_grass/mollisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay_grass/oxisol` | TFCFBlocks.java:1404 | 是 | 是 |
| `stoneware_clay_grass/podzol` | TFCFBlocks.java:1404 | 是 | 是 |
| `wood/planks/alder_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/angelim_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/argyle_eucalyptus_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/bamboo_bookshelf` | TFCFBlocks.java:1529 | 是 | 是 |
| `wood/planks/cocobolo_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/ghaf_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/ginkgo_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/greenheart_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/hawthorn_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/iroko_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/jabuticabeira_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/juniper_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/logwood_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/maclura_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/mahoe_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/marblewood_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/medlar_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/messmate_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/mulberry_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/pear_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/persimmon_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/purple_jacaranda_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/purpleheart_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/quince_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/red_cypress_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/sorb_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/syzygium_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/wenge_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/white_jacaranda_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/yellow_meranti_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/yew_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |
| `wood/planks/zebrawood_bookshelf` | TFCFBlocks.java:1759 | 是 | 是 |

## 关键谓词（mapOfKeys 过滤器）

- `TFCFBlocks.java:167` 产出 0 个 id；谓词整体排除的分支 1 个；未知判定 0 个
  - `variant -> variant -> !variant.isTfeOnly()`（TFCFVariant，4 个常量）
- `TFCFBlocks.java:168` 产出 0 个 id；谓词整体排除的分支 1 个；未知判定 0 个
  - `variant -> variant -> !variant.isTfeOnly()`（TFCFVariant，4 个常量）
- `TFCFBlocks.java:173` 产出 0 个 id；谓词整体排除的分支 1 个；未知判定 0 个
  - `variant -> variant -> !variant.isTfeOnly()`（TFCFVariant，4 个常量）
- `TFCFBlocks.java:301` 产出 7 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `color -> color -> color.hasLayered()`（Colors，7 个常量）
- `TFCFBlocks.java:314` 产出 7 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `color -> color -> color.hasLayered()`（Colors，7 个常量）
- `TFCFBlocks.java:319` 产出 7 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `color -> color -> color.hasLayered()`（Colors，7 个常量）
- `TFCFBlocks.java:324` 产出 7 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `color -> color -> color.hasLayered()`（Colors，7 个常量）
- `TFCFBlocks.java:348` 产出 108 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `rock -> rock -> rock != TFCFRock.TUFF`（TFCFRock，10 个常量）
  - `ore -> ore -> !ore.isGraded() && !ORE_WITHOUT_BLOCK.contains(ore)`（Ore，32 个常量）
- `TFCFBlocks.java:358` 产出 324 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `rock -> rock -> rock != TFCFRock.TUFF`（TFCFRock，10 个常量）
  - `ore -> Ore::isGraded`（Ore，32 个常量）
- `TFCFBlocks.java:367` 产出 36 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `rock -> rock -> rock != TFCFRock.TUFF`（TFCFRock，10 个常量）
- `TFCFBlocks.java:387` 产出 0 个 id；谓词整体排除的分支 20 个；未知判定 0 个
  - `ore -> ore -> !ore.isGraded() && ore != TFCFOre.ANTHRACITE`（TFCFOre，1 个常量）
- `TFCFBlocks.java:397` 产出 0 个 id；谓词整体排除的分支 20 个；未知判定 0 个
  - `ore -> ore -> false`（TFCFOre，1 个常量）
- `TFCFBlocks.java:404` 产出 0 个 id；谓词整体排除的分支 10 个；未知判定 0 个
  - `ore -> ore -> !ore.isGraded() && ore != TFCFOre.ANTHRACITE`（TFCFOre，1 个常量）
- `TFCFBlocks.java:414` 产出 0 个 id；谓词整体排除的分支 10 个；未知判定 0 个
  - `ore -> TFCFOre::isGraded`（TFCFOre，1 个常量）
- `TFCFBlocks.java:506` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFBlocks.java:522` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFBlocks.java:542` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFBlocks.java:560` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFBlocks.java:578` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFBlocks.java:596` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFBlocks.java:707` 产出 4 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `rock -> rock -> rock != TFCFRock.TUFF && (rock.category() == RockCategory.IGNEOUS_EXTRUSIVE || rock.category() == RockCategory.IGNEOUS_INTRUSIVE)`（TFCFRock，10 个常量）
- `TFCFBlocks.java:723` 产出 5 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `rock -> rock -> rock.category() == RockCategory.IGNEOUS_EXTRUSIVE || rock.category() == RockCategory.IGNEOUS_INTRUSIVE`（TFCFRock，10 个常量）
- `TFCFBlocks.java:743` 产出 9 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `rock -> rock -> rock != TFCFRock.TUFF`（TFCFRock，10 个常量）
- `TFCFBlocks.java:906` 产出 31 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `plant -> TFCFPlant::hasFlowerPot`（TFCFPlant，143 个常量）
- `TFCFBlocks.java:1404` 产出 16 个 id；谓词整体排除的分支 31 个；未知判定 0 个
  - `variant -> variant -> !variant.isTfeOnly() || type.supportsTfeVariants()`（TFCFVariant，4 个常量）
- `TFCFItems.java:59` 产出 0 个 id；谓词整体排除的分支 1 个；未知判定 0 个
  - `ore -> ore -> !ore.isGraded() && ore != TFCFOre.ANTHRACITE`（TFCFOre，1 个常量）
  - `type -> ore -> !ore.isGraded() && ore != TFCFOre.ANTHRACITE`（TFCFOre，1 个常量）
- `TFCFItems.java:64` 产出 0 个 id；谓词整体排除的分支 1 个；未知判定 0 个
  - `ore -> TFCFOre::isGraded`（TFCFOre，1 个常量）
- `TFCFItems.java:68` 产出 1 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `powder -> powder -> powder != TFCFPowder.ANTHRACITE`（TFCFPowder，2 个常量）
- `TFCFItems.java:75` 产出 2 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `gem -> gem -> gem == net.dries007.tfc.common.blocks.Gem.AMETHYST || gem == net.dries007.tfc.common.blocks.Gem.RUBY`（Gem，9 个常量）
- `TFCFItems.java:81` 产出 0 个 id；谓词整体排除的分支 1 个；未知判定 0 个
  - `mineral -> Clay::hasRock`（Clay，2 个常量）
- `TFCFItems.java:87` 产出 9 个 id；谓词整体排除的分支 0 个；未知判定 0 个
  - `type -> type -> type != TFCFRock.TUFF`（TFCFRock，10 个常量）
