"""Scoped deterministic data/asset generation for the ecology expansion.
Historical PNGs are extracted byte-for-byte, never recoloured. New icons use the local pixel workbench.
Run --plan before --apply. Does not touch saves, external tool settings or vanilla visual resources.
"""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha1
import argparse, json, importlib.util, shutil
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
OUT={}
def put(path,data): OUT[RES/path]=json.dumps(data,ensure_ascii=False,indent=2)+'\n'
def read(path): return json.loads((RES/path).read_text(encoding='utf-8-sig'))
def tag(path,values):
    p=RES/path;data=read(path) if p.exists() else {'replace':False,'values':[]}
    data['values']=list(dict.fromkeys(data['values']+values));put(path,data)
def recipe(name,pattern,key,target,count):put(f'data/relict/recipe/{name}.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':pattern,'key':key,'result':{'id':target,'count':count}})
def prepare():
    with ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as z:
        def native(path):return json.loads(z.read('assets/minecraft/'+path))
        for part in ['log','leaves','sapling','stairs','slab','planks']:
            name='classic_jungle_'+part
            # Native axis/stair/slab states retain every facing, half, shape and powered-independent key.
            if part!='planks':state=native(f'blockstates/jungle_{part}.json')
            else:state={'variants':{'':{'model':'minecraft:block/jungle_planks'}}}
            put(f'assets/relict/blockstates/{name}.json',json.loads(json.dumps(state).replace('minecraft:block/jungle_','relict:block/classic_jungle_')))
            suffixes={'log':['','_horizontal'],'stairs':['','_inner','_outer'],'slab':['','_top']}.get(part,[''])
            for suffix in suffixes:
                model=native(f'models/block/jungle_{part}{suffix}.json')
                model=json.loads(json.dumps(model).replace('minecraft:block/jungle_','relict:block/classic_jungle_'))
                if part=='leaves':model['render_type']='minecraft:cutout_mipped'
                if part=='sapling':model['render_type']='minecraft:cutout'
                put(f'assets/relict/models/block/{name}{suffix}.json',model)
            put(f'assets/relict/models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'relict:block/{name}'}} if part=='sapling' else {'parent':f'relict:block/{name}'})
            loot=json.loads(z.read(f'data/minecraft/loot_table/blocks/jungle_{part}.json'))
            loot=json.loads(json.dumps(loot).replace('minecraft:jungle_', 'relict:classic_jungle_'))
            put(f'data/relict/loot_table/blocks/{name}.json',loot)
        # Normal, huge and shrub trees keep native tested shapes, with only historical providers.
        for name in ['jungle_tree','mega_jungle_tree','jungle_bush','fancy_oak']:
            tree=json.loads(z.read(f'data/minecraft/worldgen/configured_feature/{name}.json'))
            s=json.dumps(tree).replace('minecraft:jungle_log','relict:classic_jungle_log').replace('minecraft:jungle_leaves','relict:classic_jungle_leaves')
            s=s.replace('minecraft:oak_log','relict:oak_log').replace('minecraft:oak_leaves','relict:oak_leaves').replace('minecraft:dirt','relict:dirt')
            # Jungle shrubs historically use oak foliage; ordinary/huge jungle canopies use jungle leaves.
            put(f'data/relict/worldgen/configured_feature/classic_{name}.json',json.loads(s))
        mappings={'jungle_tree':'classic_jungle_tree','jungle_bush':'classic_jungle_bush','mega_jungle_tree_checked':'classic_mega_jungle_tree_checked','fancy_oak_checked':'classic_fancy_oak_checked','trees_jungle':'classic_trees_jungle'}
        for old,new in mappings.items():
            placed=json.loads(z.read(f'data/minecraft/worldgen/placed_feature/{old}.json'))
            s=json.dumps(placed)
            for a,b in {'trees_jungle':'classic_trees_jungle','jungle_tree':'classic_jungle_tree','jungle_bush':'classic_jungle_bush','mega_jungle_tree':'classic_mega_jungle_tree','fancy_oak':'classic_fancy_oak','jungle_sapling':'classic_jungle_sapling','oak_sapling':'oak_sapling'}.items():s=s.replace('minecraft:'+a,'relict:'+b)
            put(f'data/relict/worldgen/placed_feature/{new}.json',json.loads(s))
        selector=json.loads(z.read('data/minecraft/worldgen/configured_feature/trees_jungle.json'))
        s=json.dumps(selector)
        for a,b in mappings.items():s=s.replace('minecraft:'+a,'relict:'+b)
        put('data/relict/worldgen/configured_feature/classic_trees_jungle.json',json.loads(s))
        vanilla_chest=json.loads(z.read('data/minecraft/recipe/chest.json'))
        for v in vanilla_chest['key'].values():
            if v.get('tag')=='minecraft:planks':v.clear();v.update(type='neoforge:difference',base={'tag':'minecraft:planks'},subtracted={'tag':'relict:wood_planks'})
        put('data/minecraft/recipe/chest.json',vanilla_chest)
    biome=read('data/relict/worldgen/biome/classic_jungle.json')
    biome['features'][9]=['relict:classic_trees_jungle' if f=='minecraft:trees_jungle' else f for f in biome['features'][9]]
    put('data/relict/worldgen/biome/classic_jungle.json',biome)
    put('data/relict/recipe/classic_jungle_planks.json',{'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':'relict:classic_jungle_log'}],'result':{'id':'relict:classic_jungle_planks','count':4}})
    recipe('classic_jungle_stairs',['P  ','PP ','PPP'],{'P':{'item':'relict:classic_jungle_planks'}},'relict:classic_jungle_stairs',4)
    recipe('classic_jungle_slab',['PPP'],{'P':{'item':'relict:classic_jungle_planks'}},'relict:classic_jungle_slab',6)
    chest=read('data/relict/recipe/classic_chest.json');chest['key']['#']={'tag':'relict:wood_planks'};put('data/relict/recipe/classic_chest.json',chest)
    for kind in ['item','block']:
        for name,values in {'jungle_logs':['classic_jungle_log'],'logs':['classic_jungle_log'],'logs_that_burn':['classic_jungle_log'],'leaves':['classic_jungle_leaves'],'saplings':['classic_jungle_sapling'],'planks':['classic_jungle_planks'],'wooden_stairs':['classic_jungle_stairs'],'wooden_slabs':['classic_jungle_slab'],'small_flowers':['buttercup'],'flowers':['buttercup']}.items():tag(f'data/minecraft/tags/{kind}/{name}.json',['relict:'+v for v in values])
    tag('data/relict/tags/item/wood_planks.json',['relict:classic_jungle_planks'])
    tag('data/minecraft/tags/block/mineable/axe.json',['relict:classic_jungle_'+p for p in ['log','planks','stairs','slab']])
    tag('data/minecraft/tags/block/mineable/hoe.json',['relict:classic_jungle_leaves'])
    tag('data/relict/tags/block/classic_jungle_logs.json',['relict:classic_jungle_log'])
    baseline={'abandoned_houses':24,'classic_jungle_temples':32,'farmsteads':23,'old_desert_temples':29,'old_graves':20,'old_houses':21,'old_stone_towers':36,'old_villages':25}
    for path,old in baseline.items():
        data=read(f'data/relict/worldgen/structure_set/{path}.json');p=data['placement']
        new=max(p['separation']+1,int(old/(1.5**.5)));p['spacing']=new
        # Match +50% candidate density even with integer spacing; old villages had a sub-one frequency.
        p['frequency']=min(1.,(.9566326530612245 if path=='old_villages' else 1.)*1.5*(new/old)**2)
        put(f'data/relict/worldgen/structure_set/{path}.json',data)
    # Mineshafts keep their one-chunk grid, changing only the low candidate probability.
    data=read('data/relict/worldgen/structure_set/old_mineshafts.json');data['placement']['frequency']=.0048*1.5;put('data/relict/worldgen/structure_set/old_mineshafts.json',data)
    data=read('data/relict/worldgen/placed_feature/old_dungeon.json');data['placement'][0]['count']=12;put('data/relict/worldgen/placed_feature/old_dungeon.json',data)
    data=read('data/relict/worldgen/placed_feature/old_desert_well.json');data['placement'][0]['chance']=171;put('data/relict/worldgen/placed_feature/old_desert_well.json',data)
    put('assets/relict/models/item/temporal_dust.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:item/temporal_dust'}})
    put('assets/relict/models/block/buttercup.json',{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':'relict:block/buttercup'}})
    put('assets/relict/blockstates/buttercup.json',{'variants':{'':{'model':'relict:block/buttercup'}}})
    put('assets/relict/models/item/buttercup.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:block/buttercup'}})
    put('data/relict/loot_table/blocks/buttercup.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[{'condition':'minecraft:survives_explosion'}],'entries':[{'type':'minecraft:item','name':'relict:buttercup'}]}]})
    put('data/relict/recipe/buttercup_yellow_dye.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'item':'relict:buttercup'}],'result':{'id':'minecraft:yellow_dye','count':1}})
    for name,chance in [('old_mineshaft',.3),('old_dungeon',.25),('old_desert_temple',.4),('classic_jungle_temple',.4),('old_house_supplies',.2)]:
        data=read(f'data/relict/loot_table/chests/{name}.json')
        data['pools']=[p for p in data['pools'] if not any(e.get('name')=='relict:temporal_dust' for e in p.get('entries',[]))]
        data['pools'].append({'rolls':1,'conditions':[{'condition':'minecraft:random_chance','chance':chance}], 'entries':[{'type':'minecraft:item','name':'relict:temporal_dust','functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':3}}]}]})
        put(f'data/relict/loot_table/chests/{name}.json',data)
    for lang in ['zh_cn','en_us']:
        data=read(f'assets/relict/lang/{lang}.json');cn=lang=='zh_cn'
        for part,zh,en in [('log','丛林原木','Jungle Log'),('planks','丛林木板','Jungle Planks'),('leaves','丛林树叶','Jungle Leaves'),('sapling','丛林树苗','Jungle Sapling'),('stairs','丛林木楼梯','Jungle Stairs'),('slab','丛林木台阶','Jungle Slab')]:data['block.relict.classic_jungle_'+part]=zh if cn else en
        data.update({'item.relict.temporal_dust':'岁月尘' if cn else 'Temporal Dust','block.relict.buttercup':'毛茛花' if cn else 'Buttercup','entity.relict.mine_sprite':'淘气鬼' if cn else 'Rascal','item.relict.mine_sprite_spawn_egg':'淘气鬼刷怪蛋' if cn else 'Rascal Spawn Egg'})
        for key,value in list(data.items()):
            if key.startswith('message.relict.mine_sprite.'):
                data[key]=value.replace('遗矿精灵','淘气鬼').replace('矿灵','淘气鬼').replace('The mine sprites','The rascal').replace('The mine sprite','The rascal').replace('the mine sprite','the rascal').replace('PRIM铁矿','铁矿').replace('PRIM iron','iron')
            if key.startswith('subtitles.relict.beta_cow_'):data[key]=value.replace('PRIM','').lstrip()
        put(f'assets/relict/lang/{lang}.json',data)

def historical_pixels():
    archive=ROOT/'build/tmp/official_old_textures/minecraft-1.7.2-client.jar'
    assert sha1(archive.read_bytes()).hexdigest()=='0c8689f904922af71c7144dcfb81bce976cadd49'
    with ZipFile(archive) as z:
        for new,old in {'log':'log_jungle','log_top':'log_jungle_top','planks':'planks_jungle','leaves':'leaves_jungle','sapling':'sapling_jungle'}.items():
            dest=RES/f'assets/relict/textures/block/classic_jungle_{new}.png';dest.parent.mkdir(parents=True,exist_ok=True)
            dest.write_bytes(z.read(f'assets/minecraft/textures/blocks/{old}.png'))

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--apply',action='store_true');args=parser.parse_args();prepare()
    if not args.apply:
        print('\n'.join(str(p.relative_to(ROOT)) for p in OUT));return
    for path,data in OUT.items():path.parent.mkdir(parents=True,exist_ok=True);path.write_text(data,encoding='utf8')
    historical_pixels()
    (ROOT/'build/tmp/ecology-generated-files.json').write_text(json.dumps([str(p.relative_to(ROOT)) for p in OUT],indent=2),encoding='utf8')
    print(f'Generated {len(OUT)} scoped JSON resources plus 5 exact historical PNGs')
if __name__=='__main__':main()
