#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""全库「挖了不掉 / 挖不动」方块审计（fail-closed）。

对每个**已注册**方块（注册代码展开结果 ∩ blockstate 存在）回答两个问题：
  1. 它的方块掉落表在不在、合不合法、掉的东西存不存在？
  2. 如果它 requiresCorrectToolForDrops()，它有没有进 mineable/<tool> 标签？

检查项（任一不过即 FAIL，不允许「查不出来就放行」，见 rules R47）:
  C1 blockstate ∩ 注册代码 的每个方块必须有 `data/tfcflorae/loot_tables/blocks/<id>.json`
  C2 掉落表结构（type / pools / entries / 已知 condition 必须有必需字段）合法
  C3 掉落表里每个 item id 必须存在：
       tfcflorae: 注册代码（含方块物品）或 item 模型；tfc/tfe: 对应 jar 的 item 模型 / 运行期 dump；
       minecraft: 运行期 dump 的 minecraft:item；其它命名空间: --mods 里所有 jar 的 item 模型
  C4 掉落表里写「方块 id」当物品时，该方块必须有 BlockItem（否则永远掉不出来）
  C5 掉落表空 pools/空 entries 只允许在 KNOWN_EMPTY（特殊掉落/隐形控制器）名单里
  C6 requiresCorrectToolForDrops 的方块必须至少在一个 `mineable/<tool>` 标签里
       （不在的话任何工具都过不了 ForgeHooks.isCorrectToolForDrops → 挖了不掉）
  C7 掉落表 match_tool 用到的工具标签必须真实存在
  C8 mineable 标签里 tfcflorae 的每个成员都必须是已注册方块（坏 id 会让整份标签失效，R27）

用法:
  python tools/audit_block_drops.py --out reports/block-drops.md
  python tools/audit_block_drops.py --tfc <tfc.jar> --tfe <tfe.jar> --mods <mods dir> --out <md> --json <json>
"""
from __future__ import annotations

import argparse
import collections
import json
import os
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src" / "main" / "resources"
JAVA_ROOT = ROOT / "src" / "main" / "java"
NS = "tfcflorae"

sys.path.insert(0, str(Path(__file__).resolve().parent))
import audit_register_assets as regaudit  # noqa: E402  (同目录工具，复用注册循环展开器)

# 源码里用枚举工厂创建、属性写死 requiresCorrectToolForDrops() 的方块族（不是 register(...) 内联写的）。
# 前缀 -> 证据。新增加号族时先回源码确认再往里加。
TOOL_PREFIXES = {
    "rock/": "TFCFRock.TFCFBlockType: strength(...).requiresCorrectToolForDrops()",
    "ore/": "TFCFOre / TFC Ore.create: requiresCorrectToolForDrops()",
    "crystal/": "TFCFBlocks 水晶/萤石 6 个登记点: requiresCorrectToolForDrops()",
    "mineral/": "Mineral.create: requiresCorrectToolForDrops()",
    "ceramic/": "Clay.create / 陶砖登记点: requiresCorrectToolForDrops()",
    "sand/sand_layer/": "TFCFBlocks.sandLayerMap: requiresCorrectToolForDrops()",
    "sand/rocky/": "TFCFRockSand: requiresCorrectToolForDrops()",
    "sand/sandy_tiles/": "TFCFRockSand: requiresCorrectToolForDrops()",
    "sand/sandier_tiles/": "TFCFRockSand: requiresCorrectToolForDrops()",
    "sand/sandiest_tiles/": "TFCFRockSand: requiresCorrectToolForDrops()",
    "rockier_compact_dirt/": "TFCFRockSoil: requiresCorrectToolForDrops()",
    "rockiest_compact_dirt/": "TFCFRockSoil: requiresCorrectToolForDrops()",
    "rocky_compact_dirt/": "TFCFRockSoil: requiresCorrectToolForDrops()",
    "pebble_compact_dirt/": "TFCFRockSoil: requiresCorrectToolForDrops()",
}

# 前缀族里不属于该工厂的登记点（mineral_sheet 不是 Mineral.create，属性在 register(...) 里单独写）
PREFIX_EXCLUDES = {
    "mineral/": {"mineral/mineral_sheet"},
}

# 允许「空掉落表」的方块：不是漏表，而是由方块类自己给掉落 / 本来就是不掉落的控制器。
EMPTY_ALLOWLIST = {
    "mineral/mineral_sheet": "MineralSheetBlock#onDestroyedByPlayer 按面逐个掉 sheet；写普通表会重复掉落",
    "wood/windmill/": "隐形旋转控制器（TFC 也没有掉落表）",
}

# 注册展开器解析不了的字符串拼接注册点（与 tools/rebuild_mineable_tags.py 的 VERIFIED_SITES 同源）：
# 这些 id 有 blockstate、有真实注册代码，不能当成「幻影资产」。
FRUIT_TREES = ("hawthorn jabuticabeira maclura medlar mulberry pear persimmon quince sorb syzygium yew").split()
CLAYS = ("earthenware stoneware kaolinite").split()
VERIFIED_ASSET_RE = [
    # TFCFBlocks.java:854-858 fruitTreeBlocks("plant/%s_*")
    re.compile(r"^plant/(?:%s)_(?:branch|growing_branch|leaves|sapling)$" % "|".join(FRUIT_TREES)),
    re.compile(r"^plant/potted/(?:%s)_sapling$" % "|".join(FRUIT_TREES)),
    # TFCFBlocks.java:1188-1240 clayBricksMap / clayDecoMap 的 brick_slab 字符串拼接
    re.compile(r"^ceramic/(?:%s)/brick_(?:slab|stairs|wall)$" % "|".join(CLAYS)),
]

# 掉落表里「写方块 id」当物品时必须有 BlockItem；这些方块本来就靠另一个物品 id 掉（支撑梁等）。
# 值 -> 期望的物品 id（只为报告的可读性；C4 只检查「有没有同名 BlockItem」）
KNOWN_NO_BLOCKITEM = {
    "wood/horizontal_support/": "wood/support/<wood>",
    "wood/vertical_support/": "wood/support/<wood>",
}


def rel(p: Path, base: Path) -> str:
    return p.relative_to(base).as_posix()


def load_json(p: Path):
    return json.loads(p.read_text(encoding="utf-8"))


def tag_values(p: Path) -> list[str]:
    try:
        d = load_json(p)
    except Exception:
        return []
    out = []
    for v in d.get("values", []):
        if isinstance(v, str):
            out.append(v)
        elif isinstance(v, dict) and isinstance(v.get("id"), str):
            out.append(v["id"])
    return out


def zip_tag_values(z: zipfile.ZipFile, name: str) -> list[str]:
    try:
        d = json.loads(z.read(name))
    except Exception:
        return []
    out = []
    for v in d.get("values", []):
        if isinstance(v, str):
            out.append(v)
        elif isinstance(v, dict) and isinstance(v.get("id"), str):
            out.append(v["id"])
    return out


def extract_call_args(text: str, start: int) -> str:
    """start = `register` 里 `(` 的下标；返回括号内文本（含嵌套）。"""
    depth = 0
    in_str = False
    esc = False
    i = start
    while i < len(text):
        c = text[i]
        if in_str:
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == '"':
                in_str = False
        else:
            if c == '"':
                in_str = True
            elif c == "(":
                depth += 1
            elif c == ")":
                depth -= 1
                if depth == 0:
                    return text[start + 1 : i]
        i += 1
    return text[start + 1 :]


def call_args_at_line(java_text: str, line: int) -> str:
    """找到该行（或其后）第一个 register( / registerRockBlock( 的实参文本。"""
    lines = java_text.splitlines(keepends=True)
    pos = sum(len(l) for l in lines[: line - 1])
    m = re.search(r"(?<![\w.$])(?:register|registerRockBlock)\s*\(", java_text[pos:])
    if not m:
        return ""
    open_paren = pos + m.end() - 1
    return extract_call_args(java_text, open_paren)


def iter_zip_names(path: Path):
    try:
        with zipfile.ZipFile(path) as z:
            return z.namelist()
    except Exception:
        return []


def jar_item_models(path: Path) -> set[str]:
    """assets/<ns>/models/item/<path>.json -> (ns, path) 集合，返回带命名空间的 id 字符串集合。"""
    out = set()
    for n in iter_zip_names(path):
        if n.startswith("assets/") and "/models/item/" in n and n.endswith(".json"):
            rest = n[len("assets/") :]
            ns, tail = rest.split("/", 1)
            p = tail[len("models/item/") : -len(".json")]
            out.add(f"{ns}:{p}")
    return out


class Sources:
    def __init__(self, tfc: Path | None, tfe: Path | None, mods: Path | None, dump: Path | None):
        self.tfc = tfc
        self.tfe = tfe
        self.mods = mods
        self.dump_items: set[str] = set()
        if dump and dump.exists():
            d = json.loads(dump.read_text(encoding="utf-8"))
            self.dump_items = set(d.get("registries", {}).get("minecraft:item", []))
        self.jar_items: set[str] = set()
        self.jar_tags: set[str] = set()
        self.mod_item_models: set[str] = set()
        self.tfc_block_tags: dict[str, set[str]] = collections.defaultdict(set)
        self.tfe_block_tags: dict[str, set[str]] = collections.defaultdict(set)
        jars = [p for p in (tfc, tfe) if p and p.exists()]
        if mods and mods.exists():
            # 排除本模组自己的旧构建：它带着上一版（已删方块）的标签/模型，会把审计结果污染成假阳性
            jars += [p for p in sorted(mods.glob("*.jar")) if "tfcflorae" not in p.name.lower()]
        for j in jars:
            self.jar_items |= jar_item_models(j)
            names = iter_zip_names(j)
            for n in names:
                if n.startswith("data/") and "/tags/" in n and n.endswith(".json"):
                    # data/<ns>/tags/{items,blocks}/<path>.json  -> tag id ns:path
                    rest = n[len("data/") :]
                    ns, tail = rest.split("/", 1)
                    for kind in ("items/", "blocks/"):
                        if tail.startswith("tags/" + kind):
                            self.jar_tags.add(ns + ":" + tail[len("tags/" + kind) : -len(".json")])
            for n in names:
                if n.startswith("data/") and "/tags/blocks/mineable/" in n and n.endswith(".json"):
                    ns = n[len("data/") :].split("/", 1)[0]
                    tool = n.rsplit("/", 1)[1][: -len(".json")]
                    vals = zip_tag_values(zipfile.ZipFile(j), n)
                    target = self.tfc_block_tags if j == tfc else self.tfe_block_tags
                    target[tool].update(vals)
        if mods and mods.exists():
            for j in sorted(mods.glob("*.jar")):
                if "tfcflorae" not in j.name.lower():
                    self.mod_item_models |= jar_item_models(j)

        self.src_tags: set[str] = set()
        tags_root = RES / "data"
        for p in tags_root.rglob("*.json"):
            relp = p.relative_to(tags_root).as_posix()
            if "/tags/items/" in relp or "/tags/blocks/" in relp:
                ns = relp.split("/", 1)[0]
                tail = relp[len(ns) + 1 :]
                for kind in ("items/", "blocks/"):
                    if tail.startswith("tags/" + kind):
                        self.src_tags.add(ns + ":" + tail[len("tags/" + kind) : -len(".json")])

    def tag_exists(self, tag_id: str) -> bool:
        return tag_id in self.jar_tags or tag_id in self.src_tags


def loot_problems(rel_id: str, loot: dict, problems: list, empty_allow: set[str]):
    """结构 lint + 返回 item 名列表。"""
    items: list[str] = []
    if loot.get("type") != "minecraft:block":
        problems.append((rel_id, "loot type != minecraft:block: %r" % (loot.get("type"),)))
    pools = loot.get("pools", [])
    if not pools:
        if not any(rel_id == k or (k.endswith("/") and rel_id.startswith(k)) for k in empty_allow):
            problems.append((rel_id, "empty loot table (no pools)"))
    for pi, pool in enumerate(pools):
        if not isinstance(pool, dict):
            problems.append((rel_id, "pool[%d] not object" % pi))
            continue
        if "rolls" not in pool:
            problems.append((rel_id, "pool[%d] missing rolls" % pi))
        entries = pool.get("entries", [])
        if not entries:
            problems.append((rel_id, "pool[%d] has no entries" % pi))

    ENTRY_TYPES = {
        "minecraft:item", "minecraft:alternatives", "minecraft:tag", "minecraft:loot_table",
        "minecraft:group", "minecraft:empty", "minecraft:dynamic",
    }

    def walk(o, ctx, in_entry=False):
        if isinstance(o, dict):
            if o.get("condition") == "minecraft:inverted" and "term" not in o:
                problems.append((rel_id, ctx + ": inverted without term"))
            if o.get("condition") in ("minecraft:any_of", "minecraft:all_of") and not o.get("terms"):
                problems.append((rel_id, ctx + ": %s without terms" % o.get("condition")))
            if o.get("condition") == "minecraft:match_tool" and not isinstance(o.get("predicate"), dict):
                problems.append((rel_id, ctx + ": match_tool without predicate"))
            if o.get("condition") == "minecraft:block_state_property" and not isinstance(o.get("block"), str):
                problems.append((rel_id, ctx + ": block_state_property without block"))
            if o.get("condition") == "minecraft:random_chance" and "chance" not in o:
                problems.append((rel_id, ctx + ": random_chance without chance"))
            t = o.get("type")
            if in_entry:
                if t == "minecraft:item":
                    nm = o.get("name")
                    if not isinstance(nm, str):
                        problems.append((rel_id, ctx + ": item without name"))
                    else:
                        items.append(nm)
                elif t == "minecraft:tag":
                    nm = o.get("name")
                    if not isinstance(nm, str):
                        problems.append((rel_id, ctx + ": tag entry without name"))
                elif t == "minecraft:alternatives":
                    ch = o.get("children")
                    if not isinstance(ch, list) or not ch:
                        problems.append((rel_id, ctx + ": alternatives without children"))
                elif not isinstance(t, str) or t not in ENTRY_TYPES:
                    # 掉落表里出现没见过的 entry 类型：可能是拼错（例如把 condition 写进 type）
                    problems.append((rel_id, ctx + ": unknown entry type %r" % (t,)))
            for k, v in o.items():
                if k in ("entries", "children") and isinstance(v, list):
                    for i, c in enumerate(v):
                        walk(c, ctx + "/" + k + "[%d]" % i, True)
                else:
                    walk(v, ctx + "/" + str(k), False)
        elif isinstance(o, list):
            for i, v in enumerate(o):
                walk(v, ctx + "[%d]" % i, False)

    walk(loot, "")
    return items


def collect_match_tool_tags(loot: dict, out: set):
    if isinstance(loot, dict):
        if loot.get("condition") == "minecraft:match_tool":
            p = loot.get("predicate", {})
            if isinstance(p, dict) and isinstance(p.get("tag"), str):
                out.add(p["tag"])
        for v in loot.values():
            collect_match_tool_tags(v, out)
    elif isinstance(loot, list):
        for v in loot:
            collect_match_tool_tags(v, out)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--tfc", default="", help="TFC jar（默认自动在仓库父目录找 *TerraFirmaCraft*.jar）")
    ap.add_argument("--tfe", default="", help="TFE jar（或由 --mods 自动找 *TerraFirmaEarth*.jar）")
    ap.add_argument("--mods", default="", help="整合包 mods 目录：用于外部 item id / 工具标签验证")
    ap.add_argument("--dump", default=str(ROOT / "reports" / "runtime-registries.json"),
                    help="运行期注册表 dump（校验 minecraft: 物品用）")
    ap.add_argument("--out", default="", help="markdown 报告路径（默认只打印摘要）")
    ap.add_argument("--json", default="", help="JSON 报告路径")
    ap.add_argument("--limit", type=int, default=40)
    args = ap.parse_args()

    # ---- 1. 注册 id 展开（复用 audit_register_assets 的 fail-closed 展开器）----
    paths = []
    for dp, _d, files in os.walk(JAVA_ROOT):
        for fn in files:
            if fn.endswith(".java"):
                paths.append(os.path.join(dp, fn))
    regaudit.collect_imports(paths)
    regaudit.index_static_sets(paths)
    regaudit.index_enums()
    targets = [p for p in paths if os.path.basename(p) in regaudit.TARGET_FILES]
    regs, unresolved = regaudit.collect_registrations(targets)

    blocks: dict[str, object] = {}
    items: dict[str, object] = {}
    for name, site in regs:
        if site.kind == "block":
            blocks.setdefault(name, site)
            if site.block_item:
                items.setdefault(name, site)
        else:
            items.setdefault(name, site)

    java_by_name = {os.path.basename(p): p for p in paths}
    java_text = {}
    for fn, p in java_by_name.items():
        if fn in regaudit.TARGET_FILES:
            java_text[fn] = Path(p).read_text(encoding="utf-8", errors="ignore")

    def block_needs_tool(name: str) -> str | None:
        for prefix, why in TOOL_PREFIXES.items():
            if name.startswith(prefix) and name not in PREFIX_EXCLUDES.get(prefix, ()):
                return why
        site = blocks.get(name)
        if not site:
            return None
        txt = java_text.get(site.file)
        if not txt:
            return None
        args = call_args_at_line(txt, site.line)
        if "requiresCorrectToolForDrops" in args:
            return "%s:%d register() 实参含 requiresCorrectToolForDrops()" % (site.file, site.line)
        return None

    # ---- 2. 资源 / 数据索引 ----
    bs_root = RES / "assets" / NS / "blockstates"
    blockstates = {rel(p, bs_root)[: -len(".json")] for p in bs_root.rglob("*.json")}
    lt_root = RES / "data" / NS / "loot_tables" / "blocks"
    loot_tables = {rel(p, lt_root)[: -len(".json")]: p for p in lt_root.rglob("*.json")}
    item_models = {rel(p, RES / "assets" / NS / "models" / "item")[: -len(".json")]
                   for p in (RES / "assets" / NS / "models" / "item").rglob("*.json")}

    # mineable 标签：我方 data + TFC / TFE jar
    member: dict[str, set[str]] = collections.defaultdict(set)
    tag_members: dict[str, set[str]] = collections.defaultdict(set)
    for p in (RES / "data").glob("*/tags/blocks/mineable/*.json"):
        tool = p.stem
        for v in tag_values(p):
            tag_members[tool].add(v)
            if v.startswith(NS + ":"):
                member[v.split(":", 1)[1]].add(tool)

    tfc = Path(args.tfc) if args.tfc else None
    if tfc is None:
        cand = sorted(ROOT.parent.glob("*TerraFirmaCraft*.jar"))
        tfc = cand[0] if cand else None
    tfe = Path(args.tfe) if args.tfe else None
    mods = Path(args.mods) if args.mods else None
    if tfe is None and mods and mods.exists():
        cand = sorted(mods.glob("*TerraFirmaEarth*.jar"))
        tfe = cand[0] if cand else None

    srcs = Sources(tfc, tfe, mods, Path(args.dump) if args.dump else None)
    for tool, vals in srcs.tfc_block_tags.items():
        tag_members[tool].update(vals)
        for v in vals:
            if v.startswith(NS + ":"):
                member[v.split(":", 1)[1]].add(tool)
    for tool, vals in srcs.tfe_block_tags.items():
        tag_members[tool].update(vals)
        for v in vals:
            if v.startswith(NS + ":"):
                member[v.split(":", 1)[1]].add(tool)

    # ---- 3. 逐项检查 ----
    problems: list[tuple[str, str]] = []
    rows = []
    match_tags: set[str] = set()

    # C1: blockstate ∩ 注册代码 必须有掉落表；掉落表不能孤儿
    for name in sorted(blocks):
        if name in blockstates and name not in loot_tables:
            problems.append((name, "C1 registered block with blockstate has no block loot table"))
    for name in sorted(blockstates):
        if name not in loot_tables:
            problems.append((name, "C1 blockstate without loot table"))
        if name not in blocks and not any(rx.match(name) for rx in VERIFIED_ASSET_RE):
            problems.append((name, "C1 blockstate has no registration site (phantom asset; see R37/R42)"))
    for name in sorted(loot_tables):
        if name not in blockstates:
            problems.append((name, "C1 loot table without blockstate"))

    # C2-C5, C7: 每张表
    item_refs: dict[str, list[str]] = collections.defaultdict(list)  # item id -> [loot ids]
    for name, p in sorted(loot_tables.items()):
        try:
            loot = load_json(p)
        except Exception as e:
            problems.append((name, "C2 invalid JSON: %s" % e))
            continue
        names = loot_problems(name, loot, problems, EMPTY_ALLOWLIST)
        collect_match_tool_tags(loot, match_tags)
        for nm in names:
            item_refs[nm].append(name)
            if ":" not in nm:
                problems.append((name, "C3 item id without namespace: %r" % nm))
                continue
            ns, path = nm.split(":", 1)
            if ns == NS:
                if nm in items:
                    continue
                if path in item_models:
                    continue  # 展开器未解析的注册点（例如果树/食物），有 jar item 模型
                problems.append((name, "C3 drop item does not exist: %s" % nm))
            elif ns in ("tfc", "tfe", "minecraft"):
                if ns == "minecraft":
                    ok = nm in srcs.dump_items
                else:
                    ok = nm in srcs.jar_items or (ns == "tfc" and nm in srcs.dump_items)
                if not ok:
                    problems.append((name, "C3 drop item not found in %s: %s" % (ns, nm)))
            else:
                if nm not in srcs.mod_item_models and nm not in srcs.dump_items:
                    problems.append((name, "C3 drop item in external namespace not found: %s" % nm))
            # C4: 掉落写方块 id 但方块没有 BlockItem
            if ns == NS and path in blocks and nm not in items:
                if not any(path.startswith(k) for k in KNOWN_NO_BLOCKITEM):
                    problems.append((name, "C4 loot references block id %s but block has no BlockItem" % nm))

    # C6: requiresCorrectToolForDrops 但不在任何 mineable 标签
    for name in sorted(blocks):
        why = block_needs_tool(name)
        if why and not member.get(name):
            problems.append((name, "C6 requiresCorrectToolForDrops but is in no mineable/<tool> tag (%s)" % why))

    # C7: match_tool 标签必须存在
    for t in sorted(match_tags):
        if not srcs.tag_exists(t):
            problems.append((t, "C7 match_tool tag does not exist in any data source"))

    # C8: mineable 标签里 tfcflorae 的成员必须已注册
    for tool, vals in sorted(tag_members.items()):
        for v in sorted(vals):
            if v.startswith(NS + ":") and v.split(":", 1)[1] not in blocks \
                    and not any(rx.match(v.split(":", 1)[1]) for rx in VERIFIED_ASSET_RE):
                problems.append((v, "C8 mineable/%s references unregistered tfcflorae block" % tool))

    # ---- 4. 报告 ----
    need = {name: block_needs_tool(name) for name in blocks}
    drop_ok = {}
    for name in sorted(blocks):
        has_table = name in loot_tables
        block_tool_gap = bool(need[name]) and not member.get(name)
        ok = has_table and not block_tool_gap
        if has_table:
            try:
                loot = load_json(loot_tables[name])
                if not loot.get("pools") and not any(
                    name == k or (k.endswith("/") and name.startswith(k)) for k in EMPTY_ALLOWLIST
                ):
                    ok = False
            except Exception:
                ok = False
        drop_ok[name] = ok
        rows.append({
            "id": name, "loot_table": has_table,
            "tools": sorted(member.get(name, [])),
            "requires_tool": need[name] or "",
            "drops_ok": ok,
            "reason": "" if ok else ("无掉落表" if not has_table else "requiresCorrectToolForDrops 但不在任何 mineable 标签"),
        })

    bad_blocks = [r for r in rows if not r["drops_ok"]]
    by_prefix = collections.Counter(r["id"].split("/")[0] for r in bad_blocks)

    summary = {
        "blocks": len(blocks),
        "items": len(items),
        "blockstates": len(blockstates),
        "loot_tables": len(loot_tables),
        "empty_tables": sorted(
            n for n, p in loot_tables.items()
            if not load_json(p).get("pools")
        ),
        "requires_tool_blocks": sum(1 for r in rows if r["requires_tool"]),
        "drop_ok_blocks": sum(1 for r in rows if r["drops_ok"]),
        "bad_blocks": len(bad_blocks),
        "problems": len(problems),
        "match_tool_tags": sorted(match_tags),
        "sources": {
            "tfc": str(tfc) if tfc else "",
            "tfe": str(tfe) if tfe else "",
            "mods": str(mods) if mods else "",
            "jar_items_indexed": len(srcs.jar_items),
            "mod_item_models_indexed": len(srcs.mod_item_models),
            "dump_items": len(srcs.dump_items),
        },
        "unresolved_register_sites": len(unresolved),
    }

    md = []
    md.append("# 方块掉落 / 工具标签审计（audit_block_drops.py）\n")
    md.append("> 生成工具：`tools/audit_block_drops.py`（fail-closed）。\n")
    md.append("- 注册方块：%d（含物品 %d）\n- blockstate：%d\n- 方块掉落表：%d\n"
              "- requiresCorrectToolForDrops 方块：%d\n- 判定会掉落的方块：%d / %d\n- 问题：%d\n"
              % (summary["blocks"], summary["items"], summary["blockstates"], summary["loot_tables"],
                 summary["requires_tool_blocks"], summary["drop_ok_blocks"], len(rows), len(problems)))
    md.append("\n## 判定「挖了不掉」的方块\n\n")
    if not bad_blocks:
        md.append("无。\n")
    else:
        md.append("| 方块 id | 有掉落表 | mineable 标签 | requiresCorrectToolForDrops 来源 | 原因 |\n|---|---|---|---|---|\n")
        for r in bad_blocks[: args.limit * 10]:
            md.append("| `%s` | %s | %s | %s | %s |\n" % (
                r["id"], "是" if r["loot_table"] else "否",
                ",".join(r["tools"]) or "—", r["requires_tool"] or "—", r["reason"]))
    md.append("\n## 问题清单（C1–C8）\n\n")
    if not problems:
        md.append("无。\n")
    else:
        group = collections.Counter(p[1].split(":")[0] for p in problems)
        md.append("| 检查项 | 条数 |\n|---|---|\n")
        for k, v in sorted(group.items()):
            md.append("| %s | %d |\n" % (k, v))
        md.append("\n")
        for name, why in problems[: args.limit * 10]:
            md.append("- `%s` — %s\n" % (name, why))
    md.append("\n## 允许的空掉落表\n\n")
    for k, v in sorted(EMPTY_ALLOWLIST.items()):
        md.append("- `%s`（前缀）— %s\n" % (k, v))
    md.append("\n## match_tool 工具标签\n\n")
    for t in summary["match_tool_tags"]:
        md.append("- `%s` — %s\n" % (t, "存在" if srcs.tag_exists(t) else "**不存在**"))
    md.append("\n## 数据源\n\n")
    for k, v in summary["sources"].items():
        md.append("- %s: %s\n" % (k, v))
    md.append("\n未解析注册点（audit_register_assets 的 unresolved）：%d\n" % len(unresolved))

    out_md = "".join(md)
    if args.out:
        Path(args.out).write_text(out_md, encoding="utf-8")
    if args.json:
        Path(args.json).write_text(json.dumps({
            "summary": summary, "problems": [{"id": a, "why": b} for a, b in problems],
            "bad_blocks": bad_blocks, "rows": rows,
        }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(json.dumps({"summary": {k: v for k, v in summary.items() if k not in ("empty_tables", "match_tool_tags")},
                      "bad_blocks": [r["id"] for r in bad_blocks[:60]],
                      "problems": [{"id": a, "why": b} for a, b in problems[:60]]},
                     ensure_ascii=False, indent=2))
    return 0 if not problems and not bad_blocks else 1


if __name__ == "__main__":
    raise SystemExit(main())
