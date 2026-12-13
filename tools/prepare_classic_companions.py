"""Import exact Beta 1.5 wolf skins and generate scoped companion resources."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
OLD = ROOT / 'build/tmp/official_old_textures'

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')

def main():
    archive = OLD / 'minecraft-beta-1.5-client.jar'
    meta = json.loads((OLD / 'b1.5.json').read_text(encoding='utf-8'))
    assert hashlib.sha1(archive.read_bytes()).hexdigest() == meta['downloads']['client']['sha1']
    with ZipFile(archive) as jar:
        for suffix in ('', '_tame', '_angry'):
            source = f'mob/wolf{suffix}.png'
            target = RES / f'assets/relict/textures/entity/classic_wolf{suffix}.png'
            target.write_bytes(jar.read(source))
    write(RES/'assets/relict/models/item/classic_wolf_spawn_egg.json', {'parent':'minecraft:item/template_spawn_egg'})
    for lang, name, egg in [('zh_cn','狼','狼刷怪蛋'), ('en_us','Wolf','Wolf Spawn Egg')]:
        path = RES/f'assets/relict/lang/{lang}.json'
        data = json.loads(path.read_text(encoding='utf-8'))
        data['entity.relict.classic_wolf'] = name
        data['item.relict.classic_wolf_spawn_egg'] = egg
        write(path, data)
    write(RES/'data/relict/neoforge/biome_modifier/classic_wolves.json', {
        'type':'neoforge:add_spawns', 'biomes':['relict:old_forest','relict:old_birch_forest'],
        'spawners':[{'type':'relict:classic_wolf','weight':5,'minCount':2,'maxCount':4}]})
    for name, entries in {
        'woodland_farm_supplies': [('minecraft:bread',4,1,3),('relict:wheat_seeds',5,3,8),('minecraft:string',3,1,4),('minecraft:leather',2,1,3),('minecraft:fishing_rod',1,1,1),('relict:oak_planks',3,3,8)],
        'stone_farm_supplies': [('relict:potato',4,2,6),('relict:carrot',4,2,6),('minecraft:coal',4,2,5),('relict:iron_ingot',1,1,2),('relict:iron_pickaxe',1,1,1),('minecraft:torch',3,2,6)],
    }.items():
        rows = []
        for item, weight, low, high in entries:
            functions = [{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':low,'max':high}}]
            if item.endswith('pickaxe') or item.endswith('fishing_rod'):
                functions.append({'function':'minecraft:set_damage','damage':{'type':'minecraft:uniform','min':0.35,'max':0.8}})
            rows.append({'type':'minecraft:item','name':item,'weight':weight,'functions':functions})
        write(RES/f'data/relict/loot_table/chests/{name}.json', {'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':3,'max':5},'entries':rows}]})
    print('Imported 3 byte-exact Beta 1.5 wolf skins; generated egg, names, forest spawns and 2 loot tables.')

if __name__ == '__main__':
    main()
