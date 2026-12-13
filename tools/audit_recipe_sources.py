"""Cross-check registered items against local data-pack recipes and loot references.

Read PRIM_ITEM:<id> records on stdin from RecipeAuditProbe; write the report below.
This is an inventory of static evidence, not a reachability or compatibility proof.
"""
import json
import sys
from collections import defaultdict
from pathlib import Path

root = Path(__file__).resolve().parents[1]
data = root / 'src/main/resources/data'
lang = json.loads((root / 'src/main/resources/assets/relict/lang/zh_cn.json').read_text(encoding='utf-8'))
items = sorted({line.strip().removeprefix('PRIM_ITEM:') for line in sys.stdin if line.startswith('PRIM_ITEM:')})
if not items:
    raise SystemExit('No actual registry entries received; refusing to create a misleading report.')

outputs = defaultdict(list)
loot = defaultdict(list)
for path in data.glob('*/recipe/**/*.json'):
    entry = json.loads(path.read_text(encoding='utf-8'))
    result = entry.get('result')
    result_id = result if isinstance(result, str) else (result or {}).get('id', (result or {}).get('item'))
    if result_id:
        outputs[result_id].append(path.relative_to(data).as_posix())

def find_ids(value):
    if isinstance(value, str) and value.startswith('relict:'):
        yield value
    elif isinstance(value, dict):
        for child in value.values(): yield from find_ids(child)
    elif isinstance(value, list):
        for child in value: yield from find_ids(child)

for path in data.glob('*/loot_table/**/*.json'):
    entry = json.loads(path.read_text(encoding='utf-8'))
    for item in set(find_ids(entry)):
        loot[item].append(path.relative_to(data).as_posix())

missing = [item for item in items if item not in outputs]
groups = {'刷怪蛋': [], '存在方块战利品引用': [], '存在非方块战利品引用': [], '未发现静态战利品引用': []}
for item in missing:
    paths = sorted(loot[item])
    if item.endswith('_spawn_egg'):
        group = '刷怪蛋'
    elif any('/loot_table/blocks/' in path for path in paths):
        group = '存在方块战利品引用'
    elif paths:
        group = '存在非方块战利品引用'
    else:
        group = '未发现静态战利品引用'
    groups[group].append((item, paths))

lines = ['# PRIM 无静态配方物品盘点', '',
         f'检查实际注册的 `relict` 物品 {len(items)} 项；其中 {len(items)-len(missing)} 项有本工程静态配方输出，{len(missing)} 项没有。', '',
         '范围：工程 `src/main/resources/data/*/recipe` 中静态 JSON 的输出，以及 `loot_table` 中对 ID 的直接引用。',
         '注意：无配方不等于无法生存获得；挖掘、自然生成、实体行为、交易、其他模组配方和代码动态奖励不一定能从静态引用判断。',
         '方块自身掉落表只证明方块被破坏时可能掉落，**不证明这个方块在生存中可获得**。刷怪蛋通常是创造测试物品。',
         '附魔、染色、特殊配方等无显式 result 的机制及运行时数据包未包含在内。物品使用注册 ID，不按名称合并。', '']
lines += ['## 代码补充核查', '',
          '- 照片残片：遗矿精灵的互动奖励由 Java 代码发放，因此没有静态战利品引用不代表无法获取。',
          '- 黯淡灵尘：遗矿精灵死亡掉落由 Java 代码实现。',
          '- PE 相机：旧世界地牢箱子新增 15% 独立概率；破坏已放置的相机可返还物品。',
          '- 红宝石：旧世界新生成的红宝石矿石普通挖掘掉落红宝石，支持精准采集和时运。',
          '- PRIM 刷怪笼：当前方块战利品表为空，不能把它当成可挖取掉落。',
          '- PRIM 砖块、发光黑曜石等可能是有意不设配方的历史内容；本报告不自动改变设计。', '']
for title, entries in groups.items():
    lines += [f'## {title}（{len(entries)}）', '']
    if not entries:
        lines += ['无。', '']
        continue
    for item, paths in entries:
        key = item.split(':', 1)[1]
        name = lang.get('item.relict.' + key, lang.get('block.relict.' + key, key))
        refs = '；引用：' + '、'.join(f'`{p}`' for p in paths) if paths else ''
        lines.append(f'- {name}（`{item}`）{refs}')
    lines.append('')
target = root / 'docs/prim_recipe_audit.md'
target.write_text('\n'.join(lines), encoding='utf-8')
print(f'Items: {len(items)}; with static recipe: {len(items)-len(missing)}; no static recipe: {len(missing)}')
for title, entries in groups.items(): print(f'{title}: {len(entries)}')
print(f'Report: {target}')
