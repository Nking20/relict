"""Copy native model structures and historical Mojang tiles under independent IDs."""
import json
from pathlib import Path
from zipfile import ZipFile

root=Path(__file__).resolve().parents[1]/'src/main/resources'
assets=root/'assets/relict';data=root/'data/relict'
mapping={
    'infested_stone_bricks':'classic_infested_stone_bricks',
    'mossy_stone_bricks':'classic_mossy_stone_bricks',
    'cracked_stone_bricks':'classic_cracked_stone_bricks',
    'stone_brick_stairs':'classic_stone_brick_stairs',
    'stone_brick_slab':'classic_stone_brick_slab',
    'stone_bricks':'classic_stone_bricks',
}
def write(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def remap(obj):
    if isinstance(obj,str):
        for old,new in mapping.items():
            for prefix in ('minecraft:block/','block/','minecraft:'):
                if obj.startswith(prefix+old):return 'relict:'+('block/' if 'block/' in prefix else '')+new+obj[len(prefix+old):]
        return obj
    if isinstance(obj,list):return [remap(v) for v in obj]
    if isinstance(obj,dict):return {k:remap(v) for k,v in obj.items()}
    return obj
models=['stone_bricks','mossy_stone_bricks','cracked_stone_bricks','stone_brick_stairs','stone_brick_stairs_inner','stone_brick_stairs_outer','stone_brick_slab','stone_brick_slab_top']
with ZipFile('build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as jar:
    for name in models:
        target=remap('minecraft:block/'+name).split('/')[-1]
        write(assets/f'models/block/{target}.json',remap(json.loads(jar.read(f'assets/minecraft/models/block/{name}.json'))))
    for old,new in mapping.items():
        write(assets/f'blockstates/{new}.json',remap(json.loads(jar.read(f'assets/minecraft/blockstates/{old}.json'))))
        write(data/f'loot_table/blocks/{new}.json',remap(json.loads(jar.read(f'data/minecraft/loot_table/blocks/{old}.json'))))
        if old!='infested_stone_bricks':write(assets/f'models/item/{new}.json',{'parent':f'relict:block/{new}'})
write(assets/'models/block/classic_infested_stone_bricks.json',{'parent':'relict:block/classic_stone_bricks'})
with ZipFile('build/tmp/official_old_textures/minecraft-1.5.2-client.jar') as jar:
    for old,new in [('stonebricksmooth','classic_stone_bricks'),('stonebricksmooth_mossy','classic_mossy_stone_bricks'),('stonebricksmooth_cracked','classic_cracked_stone_bricks')]:
        path=assets/f'textures/block/{new}.png';path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(jar.read(f'textures/blocks/{old}.png'))
def shaped(name,pattern,key,count):
    write(data/f'recipe/{name}.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':pattern,'key':{k:{'item':v} for k,v in key.items()},'result':{'id':'relict:'+name,'count':count}})
shaped('classic_stone_bricks',['SS','SS'],{'S':'relict:stone'},4)
shaped('classic_stone_brick_stairs',['S  ','SS ','SSS'],{'S':'relict:classic_stone_bricks'},4)
shaped('classic_stone_brick_slab',['SSS'],{'S':'relict:classic_stone_bricks'},6)
tag=root/'data/minecraft/tags/block/mineable/pickaxe.json';content=json.loads(tag.read_text(encoding='utf8'))
content['values']=list(dict.fromkeys(content['values']+['relict:'+name for name in mapping.values()]));write(tag,content)
labels={
 'classic_stone_bricks':('PRIM石砖','PRIM Stone Bricks'),
 'classic_mossy_stone_bricks':('PRIM苔石砖','PRIM Mossy Stone Bricks'),
 'classic_cracked_stone_bricks':('PRIM裂纹石砖','PRIM Cracked Stone Bricks'),
 'classic_stone_brick_stairs':('PRIM石砖楼梯','PRIM Stone Brick Stairs'),
 'classic_stone_brick_slab':('PRIM石砖台阶','PRIM Stone Brick Slab'),
 'classic_infested_stone_bricks':('PRIM虫蚀石砖','PRIM Infested Stone Bricks'),
}
for index,lang in enumerate(['zh_cn','en_us']):
    path=assets/f'lang/{lang}.json';content=json.loads(path.read_text(encoding='utf8'));content.update({'block.relict.'+k:v[index] for k,v in labels.items()});write(path,content)
print('Generated independent stone-brick states, models, original local textures, loot and recipes.')
