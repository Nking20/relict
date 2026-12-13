"""Static JSON/reference validation and conservative local-recipe overlap audit."""
import itertools
import json
import re
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / 'src/main/resources'
DATA = RES / 'data'
CLIENT = ROOT / 'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar'
errors = []

def read_json(text, path):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result: raise ValueError('duplicate key ' + key)
            result[key] = value
        return result
    try: return json.loads(text, object_pairs_hook=unique)
    except Exception as exc:
        errors.append(f'{path}: {exc}')
        return {}

sources = {}
for path in (ROOT / 'src/main/java').rglob('*.java'):
    sources[path.relative_to(ROOT).as_posix()] = path.read_text(encoding='utf-8')
resources = {}
for path in RES.rglob('*.json'):
    resources[path.relative_to(RES).as_posix()] = read_json(path.read_text(encoding='utf-8'), path)

tags = {}
with ZipFile(CLIENT) as z:
    for path in z.namelist():
        m = re.fullmatch(r'data/([^/]+)/tags/item/(.+)\.json', path)
        if m:
            tags[m[1] + ':' + m[2]] = read_json(z.read(path).decode('utf-8'), path).get('values', [])
for path, value in resources.items():
    m = re.fullmatch(r'data/([^/]+)/tags/item/(.+)\.json', path)
    if m:
        key = m[1] + ':' + m[2]
        tags[key] = ([] if value.get('replace', False) else tags.get(key, [])) + value.get('values', [])

unknown = set()
def expand_tag(name, seen=frozenset()):
    if name in seen or name not in tags:
        unknown.add(name)
        return {'*'}
    out = set()
    for raw in tags[name]:
        raw = raw.get('id', '') if isinstance(raw, dict) else raw
        if raw.startswith('#'):
            nested = expand_tag(raw[1:], seen | {name})
            out.update(nested)
        elif raw: out.add(raw if ':' in raw else 'minecraft:' + raw)
    return out

def ingredient(value):
    if isinstance(value, list):
        values = [ingredient(v) for v in value]
        return set().union(*values)
    if 'item' in value:
        return {value['item'] if ':' in value['item'] else 'minecraft:' + value['item']}
    if 'tag' in value: return expand_tag(value['tag'])
    unknown.add('custom ingredient ' + repr(value))
    return {'*'}

def compatible(a, b):
    return '*' in a or '*' in b or bool(a & b)

def can_match(left, right):
    if len(left) != len(right): return False
    if not left: return True
    for j, val in enumerate(right):
        if compatible(left[0], val) and can_match(left[1:], right[:j] + right[j+1:]): return True
    return False

def shaped(recipe):
    pattern = recipe['pattern']
    while pattern and all(c == ' ' for c in pattern[0]): pattern = pattern[1:]
    while pattern and all(c == ' ' for c in pattern[-1]): pattern = pattern[:-1]
    used = [i for i in range(len(pattern[0])) if any(row[i] != ' ' for row in pattern)]
    pattern = [row[min(used):max(used)+1] for row in pattern]
    return [[None if char == ' ' else ingredient(recipe['key'][char]) for char in row] for row in pattern]

def results(recipe):
    value = recipe.get('result')
    return value if isinstance(value,str) else (value or {}).get('id', (value or {}).get('item', '?'))

recipes = [(p, v) for p,v in resources.items() if re.fullmatch(r'data/[^/]+/recipe/.+\.json',p)]
local_recipes = len(recipes)
with ZipFile(CLIENT) as z:
    for path in z.namelist():
        if re.fullmatch(r'data/minecraft/recipe/.+\.json',path) and path not in resources:
            recipes.append((path, read_json(z.read(path).decode('utf-8'),path)))
collisions = []
for (p,a),(q,b) in itertools.combinations(recipes,2):
    if p not in resources and q not in resources: continue
    ta,tb=a.get('type'),b.get('type')
    crafting = {'minecraft:crafting_shaped','minecraft:crafting_shapeless'}
    if ta in crafting and tb in crafting:
        ga = shaped(a) if ta.endswith('shaped') and not ta.endswith('shapeless') else None
        gb = shaped(b) if tb.endswith('shaped') and not tb.endswith('shapeless') else None
        if ga is not None and gb is not None:
            if len(ga)!=len(gb) or len(ga[0])!=len(gb[0]): continue
            match=False
            for grid in (gb,[list(reversed(row)) for row in gb]):
                match = all((x is None and y is None) or (x is not None and y is not None and compatible(x,y))
                            for ra,rb in zip(ga,grid) for x,y in zip(ra,rb))
                if match: break
        else:
            def components(recipe, grid):
                return [x for row in grid for x in row if x is not None] if grid is not None else [ingredient(x) for x in recipe['ingredients']]
            match=can_match(components(a,ga),components(b,gb))
    # Stonecutting exposes multiple explicit selectable outputs, unlike one-result crafting/cooking.
    elif ta==tb and ta in {'minecraft:smelting','minecraft:blasting','minecraft:smoking','minecraft:campfire_cooking'}:
        match=compatible(ingredient(a['ingredient']),ingredient(b['ingredient']))
    else: continue
    if match and results(a)!=results(b): collisions.append((p,results(a),q,results(b)))

# Mechanically check required cross-references and all current ore biome hooks.
for p,v in resources.items():
    if re.fullmatch(r'data/relict/worldgen/placed_feature/.+\.json',p):
        feature=v.get('feature')
        if isinstance(feature,str) and feature.startswith('relict:') and 'data/relict/worldgen/configured_feature/'+feature.split(':')[1]+'.json' not in resources:
            errors.append(f'{p}: missing configured feature {feature}')
for biome in ('old_plains','old_forest','old_birch_forest','old_desert','old_snowy_plains','old_mountains','old_river','old_ocean','rainforest'):
    p=f'data/relict/worldgen/biome/{biome}.json'
    if 'relict:ore_ruby' not in resources[p]['features'][6]: errors.append(f'{p}: missing ruby ore')
if resources['data/relict/worldgen/configured_feature/ore_ruby.json']['config']['targets'][0]['target'].get('block')!='relict:stone': errors.append('ruby target mismatch')
if resources['data/relict/worldgen/placed_feature/ore_ruby.json'].get('feature')!='relict:ore_ruby': errors.append('ruby configured link mismatch')
if 'relict:pe_camera' not in json.dumps(resources['data/relict/loot_table/chests/old_dungeon.json']): errors.append('camera missing')
for tag in ('mineable/pickaxe','needs_iron_tool'):
    if 'relict:ruby_ore' not in resources[f'data/minecraft/tags/block/{tag}.json']['values']: errors.append('ruby mining tag missing: '+tag)

print(f'Scanned {len(sources)} Java files, {len(resources)} JSON files, {local_recipes} local + {len(recipes)-local_recipes} vanilla recipes.')
print(f'Unresolved ingredient tags/types: {sorted(unknown)}')
print(f'Potential differing-output recipe overlaps: {len(collisions)}')
for entry in collisions: print('OVERLAP:', *entry, sep=' | ')
for error in errors: print('ERROR:', error)
if errors: raise SystemExit(1)
print('PASS: all JSON parses, required worldgen/loot links and mining tags checked.')
