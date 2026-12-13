"""U resource migration after the explicit resource retirement manifest.

No save edits; no vanilla resource overrides. Birch uses Mojang Java 1.5.2's
pre-1.14 wood tile; the independent diamond uses the Java 1.0 item tile.
Native model/state JSON is mechanically namespaced, not hand approximated.
"""
import json
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources';A=RES/'assets/relict';D=RES/'data/relict'
BACK=ROOT/'build/tmp/cleanup-u-backup/src/main/resources'
RETIRED=('primordial_steel','echo_adamant')


def read(path):return json.loads(path.read_text(encoding='utf-8'))
def write(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def bad(text):return isinstance(text,str) and any(k in text for k in RETIRED)
MISSING=object()
def prune(value):
    if bad(value):return MISSING
    if isinstance(value,list):return [clean for item in value if (clean:=prune(item)) is not MISSING]
    if isinstance(value,dict):
        if any(bad(value.get(k)) for k in ('name','item','id','Name')):return MISSING
        return {k:clean for k,v in value.items() if not bad(k) and (clean:=prune(v)) is not MISSING}
    return value
def tag(kind,name,values):
    path=RES/f'data/minecraft/tags/{kind}/{name}.json'
    data=read(path) if path.exists() else {'replace':False,'values':[]}
    data['values']=list(dict.fromkeys(data['values']+values));write(path,data)
def remap(value):
    if isinstance(value,str):
        for prefix in ('minecraft:block/birch_','block/birch_'):
            if value.startswith(prefix):return 'relict:block/classic_birch_'+value[len(prefix):]
        return value.replace('minecraft:birch_','relict:classic_birch_')
    if isinstance(value,list):return [remap(x) for x in value]
    if isinstance(value,dict):return {k:remap(v) for k,v in value.items()}
    return value


def main():
    changed=[]
    # Remove retired IDs from shared tags, biome feature lists and common loot.
    for path in RES.rglob('*.json'):
        data=read(path);clean=prune(data)
        if clean is MISSING:raise ValueError(f'Whole resource must be explicitly retired, not partly rewritten: {path}')
        if clean!=data:write(path,clean);changed.append(str(path.relative_to(ROOT)))
    for path in (D/'worldgen/biome').glob('old_*.json'):
        data=read(path);baseline=read(BACK/path.relative_to(RES))
        p=baseline.get('creature_spawn_probability',.078)
        data['creature_spawn_probability']=round(1.2*p/(1+.2*p),9)
        monsters={s['type'] for s in data['spawners'].get('monster',[])}
        # Vanilla's two category caps are separate. Shared potential was an extra throttle.
        data['spawn_costs']={entity:{**cost,'energy_budget':round(.455*1.2,6)}
                             for entity,cost in data.get('spawn_costs',{}).items() if entity not in monsters}
        write(path,data)
    pyramid=read(D/'worldgen/structure/brick_pyramid.json')
    pyramid['biomes']=['relict:'+p.stem for p in sorted((D/'worldgen/biome').glob('old_*.json'))]
    write(D/'worldgen/structure/brick_pyramid.json',pyramid)
    update=read(D/'worldgen/placed_feature/old_update_ore.json');update['placement'][0]['chance']=4
    write(D/'worldgen/placed_feature/old_update_ore.json',update)

    with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.5.2-client.jar') as jar:
        birch=Image.open(BytesIO(jar.read('textures/blocks/wood_birch.png'))).convert('RGBA')
    assert birch.size==(16,16);birch.save(A/'textures/block/classic_birch_planks.png')
    with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.0-client.jar') as jar:
        items=Image.open(BytesIO(jar.read('gui/items.png'))).convert('RGBA')
    items.crop((112,48,128,64)).save(A/'textures/item/diamond.png')
    write(A/'models/item/diamond.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:item/diamond'}})
    types=['planks','stairs','slab','fence','fence_gate']
    models=['planks','stairs','stairs_inner','stairs_outer','slab','slab_top','fence_post','fence_side','fence_inventory','fence_gate','fence_gate_open','fence_gate_wall','fence_gate_wall_open']
    with ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as jar:
        for suffix in models:write(A/f'models/block/classic_birch_{suffix}.json',remap(json.loads(jar.read(f'assets/minecraft/models/block/birch_{suffix}.json'))))
        for suffix in types:
            name='classic_birch_'+suffix
            write(A/f'blockstates/{name}.json',remap(json.loads(jar.read(f'assets/minecraft/blockstates/birch_{suffix}.json'))))
            write(A/f'models/item/{name}.json',{'parent':f'relict:block/{name}'+('_inventory' if suffix=='fence' else '')})
            write(D/f'loot_table/blocks/{name}.json',remap(json.loads(jar.read(f'data/minecraft/loot_table/blocks/birch_{suffix}.json'))))
    def recipe(name,pattern,key,count):write(D/f'recipe/{name}.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':pattern,'key':{k:{'item':v} for k,v in key.items()},'result':{'id':'relict:'+name,'count':count}})
    write(D/'recipe/classic_birch_planks.json',{'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':'relict:classic_birch_log'}],'result':{'id':'relict:classic_birch_planks','count':4}})
    plank='relict:classic_birch_planks'
    recipe('classic_birch_stairs',['P  ','PP ','PPP'],{'P':plank},4)
    recipe('classic_birch_slab',['PPP'],{'P':plank},6)
    recipe('classic_birch_fence',['PSP','PSP'],{'P':plank,'S':'minecraft:stick'},3)
    recipe('classic_birch_fence_gate',['SPS','SPS'],{'P':plank,'S':'minecraft:stick'},1)
    for kind in ['block','item']:
        tag(kind,'planks',['relict:oak_planks',plank])
        for suffix,native in [('stairs','wooden_stairs'),('slab','wooden_slabs'),('fence','wooden_fences'),('fence_gate','fence_gates')]:tag(kind,native,['relict:classic_birch_'+suffix])
        tag(kind,'logs_that_burn',['relict:oak_log','relict:classic_birch_log'])
        tag(kind,'logs',['relict:oak_log','relict:classic_birch_log'])
    tag('block','mineable/axe',['relict:classic_birch_'+s for s in types])
    write(D/'tags/item/wood_planks.json',{'replace':False,'values':['relict:oak_planks',plank]})
    boat=read(D/'recipe/classic_boat.json');boat['key']['P']={'tag':'relict:wood_planks'};write(D/'recipe/classic_boat.json',boat)

    # Separate material loops: no one-block conversion to/from vanilla metal blocks.
    recipe('classic_diamond_block',['###','###','###'],{'#':'relict:diamond'},1)
    write(D/'recipe/classic_diamond_block_gems.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'item':'relict:classic_diamond_block'}],'result':{'id':'relict:diamond','count':9}})
    for path in (D/'recipe').glob('*.json'):
        data=read(path);result=data.get('result',{});target=result.get('id','') if isinstance(result,dict) else result
        if target.startswith('relict:') and any(k in target for k in ['diamond','classic_gold_','classic_iron_']):
            text=json.dumps(data).replace('"minecraft:diamond"','"relict:diamond"').replace('"minecraft:gold_ingot"','"relict:gold_ingot"').replace('"minecraft:iron_ingot"','"relict:iron_ingot"')
            write(path,json.loads(text))
    path=D/'loot_table/blocks/diamond_ore.json';write(path,json.loads(json.dumps(read(path)).replace('"minecraft:diamond"','"relict:diamond"')))
    labels={'item.relict.diamond':('PRIM钻石','PRIM Diamond'),'message.relict.mine_sprite.guide_diamond':('矿灵开始寻找附近的钻石矿。','The mine sprite searches for nearby diamond ore.')}
    for suffix,zh,en in [('planks','板','Planks'),('stairs','楼梯','Stairs'),('slab','台阶','Slab'),('fence','栅栏','Fence'),('fence_gate','栅栏门','Fence Gate')]:labels['block.relict.classic_birch_'+suffix]=('PRIM白桦木'+zh,'PRIM Birch '+en)
    for index,locale in enumerate(['zh_cn','en_us']):
        path=A/f'lang/{locale}.json';language=read(path)
        language={k:v for k,v in language.items() if k not in ['message.relict.mine_sprite.guide_steel','message.relict.mine_sprite.guide_adamant']}
        language.update({k:v[index] for k,v in labels.items()});write(path,language)
    write(ROOT/'build/tmp/cleanup-u-shared-reference-edits.json',changed)
    print('U resources: retired references removed; independent birch family/material recipes; cold/land biomes preserved; old-world spawn data and exposed update blocks adjusted.')


if __name__=='__main__':main()
