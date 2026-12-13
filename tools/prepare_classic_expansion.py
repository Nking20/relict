"""Reproducible original-asset extraction and C-batch data generation; no minecraft assets overrides."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
import copy,hashlib,io,json,re,urllib.request

ROOT=Path(__file__).resolve().parents[1]
R=ROOT/'src/main/resources';A=R/'assets/relict';D=R/'data/relict';written=[]
def put(path,data):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8');written.append(str(path.relative_to(ROOT)))
def png(path,im):path.parent.mkdir(parents=True,exist_ok=True);im.convert('RGBA').save(path);written.append(str(path.relative_to(ROOT)))
def tag(path,values):
    data=json.loads(path.read_text(encoding='utf8')) if path.exists() else {'replace':False,'values':[]}
    data['values']=list(dict.fromkeys(data['values']+values));put(path,data)
def itemloot(name,count=1):return {'type':'minecraft:item','name':name,'functions':[{'function':'minecraft:set_count','count':count}]}
def chest(items):return {'type':'minecraft:chest','pools':[{'rolls':1,'entries':[itemloot(name,count)]} for name,count in items]}

def main():
    jar=ROOT/'build/tmp/official_old_textures/minecraft-1.0-client.jar'
    assert hashlib.sha1(jar.read_bytes()).hexdigest()=='b679fea27f2284836202e9365e13a82552092e5d'
    with ZipFile(jar) as source:
        terrain=Image.open(io.BytesIO(source.read('terrain.png'))).convert('RGBA');items=Image.open(io.BytesIO(source.read('gui/items.png'))).convert('RGBA')
        for name,col in [('leather',0),('chainmail',1),('iron',2),('diamond',3),('gold',4)]:
            old='cloth' if name=='leather' else 'chain' if name=='chainmail' else name
            for layer in (1,2):png(A/f'textures/models/armor/classic_{name}_layer_{layer}.png',Image.open(io.BytesIO(source.read(f'armor/{old}_{layer}.png'))))
            for row,(part,zh) in enumerate([('helmet','头盔'),('chestplate','胸甲'),('leggings','护腿'),('boots','靴子')]):
                key=f'classic_{name}_{part}';png(A/f'textures/item/{key}.png',items.crop((col*16,row*16,(col+1)*16,(row+1)*16)))
                put(A/f'models/item/{key}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'relict:item/{key}'}})
                if name!='chainmail':
                    material={'leather':'minecraft:leather','iron':'relict:iron_ingot','gold':'gold_ingot','diamond':'minecraft:diamond'}[name]
                    ingredient=[{'item':'minecraft:'+material},{'item':'relict:'+material}] if ':' not in material else {'item':material}
                    pattern={'helmet':['###','# #'],'chestplate':['# #','###','###'],'leggings':['###','# #','# #'],'boots':['# #','# #']}[part]
                    put(D/f'recipe/{key}.json',{'type':'minecraft:crafting_shaped','pattern':pattern,'key':{'#':ingredient},'result':{'id':'relict:'+key,'count':1}})
        for name,x,y in [('classic_birch_log',5,7),('classic_birch_log_top',5,1),('classic_birch_sapling',15,4),('classic_spawner',1,4)]:png(A/f'textures/block/{name}.png',terrain.crop((x*16,y*16,(x+1)*16,(y+1)*16)))
        leaf=terrain.crop((64,48,80,64));leaf.putdata([(r*128//255,g*167//255,b*85//255,a) for r,g,b,a in leaf.getdata()]);png(A/'textures/block/classic_birch_leaves.png',leaf)
    for sound,h in [('open','5bb5a04e776d69ca12b1d7bc369975f9bf62e741'),('close','9ea8a9e105321891bda18b9007b383b40aa7c076')]:
        cache=ROOT/f'build/tmp/official_old_sounds/{h}.ogg';cache.parent.mkdir(parents=True,exist_ok=True)
        if not cache.exists():urllib.request.urlretrieve(f'https://resources.download.minecraft.net/{h[:2]}/{h}',cache)
        data=cache.read_bytes();assert hashlib.sha1(data).hexdigest()==h
        path=A/f'sounds/block/classic_door_{sound}.ogg';path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data);written.append(str(path.relative_to(ROOT)))
    sounds=json.loads((A/'sounds.json').read_text(encoding='utf8')) if (A/'sounds.json').exists() else {}
    sounds.update({f'classic_door_{s}':{'subtitle':'subtitles.block.door.toggle','sounds':[f'relict:block/classic_door_{s}']} for s in ['open','close']});put(A/'sounds.json',sounds)
    for name,parent,tex in [('classic_bricks','minecraft:block/cube_all',{'all':'relict:block/infdev_bricks'}),('classic_birch_leaves','minecraft:block/leaves',{'all':'relict:block/classic_birch_leaves'}),('classic_birch_sapling','minecraft:block/cross',{'cross':'relict:block/classic_birch_sapling'}),('classic_spawner','minecraft:block/cube_all',{'all':'relict:block/classic_spawner'}),('classic_birch_log','minecraft:block/cube_column',{'end':'relict:block/classic_birch_log_top','side':'relict:block/classic_birch_log'})]:
        model={'parent':parent,'textures':tex}
        if name in ('classic_spawner','classic_birch_leaves','classic_birch_sapling'):model['render_type']='minecraft:cutout'
        put(A/f'models/block/{name}.json',model)
        put(A/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:block/classic_birch_sapling'}} if name=='classic_birch_sapling' else {'parent':'relict:block/'+name})
        if name=='classic_birch_log':
            variants={'axis=y':{'model':'relict:block/'+name},'axis=x':{'model':'relict:block/'+name,'x':90,'y':90},'axis=z':{'model':'relict:block/'+name,'x':90}}
        else:variants={'':{'model':'relict:block/'+name}}
        put(A/f'blockstates/{name}.json',{'variants':variants})
        if name=='classic_spawner':loot={'type':'minecraft:block','pools':[]}
        elif name=='classic_birch_leaves':
            loot={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[
                {'type':'minecraft:item','name':'relict:classic_birch_leaves','conditions':[{'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}]},
                {'type':'minecraft:item','name':'relict:classic_birch_sapling','conditions':[{'condition':'minecraft:random_chance','chance':.05}]}]}]}]}
        else:loot={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'relict:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
        put(D/f'loot_table/blocks/{name}.json',loot)
    # Block models for sapling stages do not depend on the stage value; the empty variant is valid.
    put(D/'recipe/classic_birch_planks.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'relict:classic_birch_log'}],'result':{'id':'relict:oak_planks','count':4}})
    for path,values in [('block/logs',['classic_birch_log']),('block/logs_that_burn',['classic_birch_log']),('item/logs',['classic_birch_log']),('item/logs_that_burn',['classic_birch_log']),('block/leaves',['classic_birch_leaves']),('block/saplings',['classic_birch_sapling']),('block/mineable/axe',['classic_birch_log']),('block/mineable/pickaxe',['classic_bricks','classic_spawner'])]:tag(R/f'data/minecraft/tags/{path}.json',['relict:'+v for v in values])
    tree=json.loads((D/'worldgen/configured_feature/old_oak.json').read_text());tree['config']['trunk_provider']['state']['Name']='relict:classic_birch_log';tree['config']['foliage_provider']['state']['Name']='relict:classic_birch_leaves';tree['config']['trunk_placer'].update(base_height=5,height_rand_a=2,height_rand_b=0);put(D/'worldgen/configured_feature/classic_birch.json',tree)
    placed=json.loads((D/'worldgen/placed_feature/old_oak.json').read_text());placed['feature']='relict:classic_birch';placed['placement'][0]={'type':'minecraft:count','count':8};placed['placement'][-2]['predicate']['state']['Name']='relict:classic_birch_sapling';put(D/'worldgen/placed_feature/classic_birch.json',placed)
    plains=json.loads((D/'worldgen/biome/old_plains.json').read_text());forest=copy.deepcopy(plains);forest['temperature']=.6;forest['downfall']=.6;forest['features'][9]=['relict:classic_birch' if f=='relict:old_oak' else f for f in forest['features'][9]]
    for biome,name in [(plains,'old_plains'),(forest,'old_birch_forest')]:
        if 'relict:old_dungeon' not in biome['features'][3]:biome['features'][3].append('relict:old_dungeon')
        put(D/f'worldgen/biome/{name}.json',biome)
    dim=json.loads((D/'dimension/old_world.json').read_text());common={'humidity':[-1,1],'continentalness':[-2,2],'erosion':[-1,1],'weirdness':[-1,1],'depth':[-2,2],'offset':0}
    dim['generator']['biome_source']={'type':'minecraft:multi_noise','biomes':[{'biome':'relict:old_plains','parameters':dict(common,temperature=[-1,.15])},{'biome':'relict:old_birch_forest','parameters':dict(common,temperature=[.15,1])}]};put(D/'dimension/old_world.json',dim)
    noise=json.loads((D/'worldgen/noise_settings/old_world.json').read_text());noise['noise_router']['temperature']={'type':'minecraft:noise','noise':'minecraft:temperature','xz_scale':.25,'y_scale':0};put(D/'worldgen/noise_settings/old_world.json',noise)
    for name,chance in [('old_cave',.22),('old_canyon',.009)]:
        path=D/f'worldgen/configured_carver/{name}.json';data=json.loads(path.read_text());data['config']['probability']=chance
        if name=='old_canyon':data['config']['replaceable']=json.loads((D/'worldgen/configured_carver/old_cave.json').read_text())['config']['replaceable']
        put(path,data)
    put(D/'worldgen/configured_feature/old_dungeon.json',{'type':'relict:old_dungeon','config':{}})
    put(D/'worldgen/placed_feature/old_dungeon.json',{'feature':'relict:old_dungeon','placement':[{'type':'minecraft:count','count':8},{'type':'minecraft:in_square'},{'type':'minecraft:height_range','height':{'type':'minecraft:uniform','min_inclusive':{'absolute':8},'max_inclusive':{'absolute':52}}},{'type':'minecraft:biome'}]})
    put(D/'worldgen/structure/old_house.json',{'type':'relict:old_house','biomes':['relict:old_plains','relict:old_birch_forest'],'step':'surface_structures','terrain_adaptation':'none','spawn_overrides':{}})
    put(D/'worldgen/structure_set/old_houses.json',{'structures':[{'structure':'relict:old_house','weight':1}],'placement':{'type':'minecraft:random_spread','spacing':24,'separation':12,'salt':476533,'exclusion_zone':{'other_set':'relict:old_villages','chunk_count':4}}})
    put(D/'neoforge/biome_modifier/leafless_birch.json',{'type':'neoforge:add_features','biomes':'relict:old_birch_forest','features':'relict:leafless_birch','step':'vegetal_decoration'})
    # Underground mineshafts/strongholds/pyramids may also occur underneath the new old-world forest.
    for path in (D/'worldgen/structure').glob('*.json'):
        if path.stem in ('old_house','old_village'):continue
        data=json.loads(path.read_text());
        if data.get('biomes')=='relict:old_plains':data['biomes']=['relict:old_plains','relict:old_birch_forest'];put(path,data)
    put(D/'loot_table/entities/old_zombie.json',{'type':'minecraft:entity','pools':[
        {'rolls':1,'entries':[itemloot('minecraft:rotten_flesh',{'type':'minecraft:uniform','min':0,'max':2})]},
        {'rolls':1,'conditions':[{'condition':'minecraft:killed_by_player'},{'condition':'minecraft:random_chance','chance':.025}],
         'entries':[{'type':'minecraft:item','name':v} for v in ['relict:iron_ingot','relict:carrot','relict:potato']]}]})
    put(D/'loot_table/chests/indev_empty.json',chest([]));put(D/'loot_table/chests/indev_tnt.json',chest([('minecraft:tnt',64)]*27))
    put(D/'loot_table/chests/indev_tools.json',chest([(v,1) for v in ['relict:iron_shovel','relict:iron_pickaxe','relict:iron_axe','minecraft:flint_and_steel','minecraft:bow']]+[('minecraft:apple',64),('minecraft:arrow',64)]))
    blocknames=['stone','grass_block','cobblestone','oak_planks','oak_sapling','sand','gravel','gold_ore','iron_ore','coal_ore','oak_log','oak_leaves','glass','dandelion','poppy','mossy_cobblestone','classic_bricks']
    put(D/'loot_table/chests/indev_blocks.json',chest([('relict:'+v,64) for v in blocknames]+[('minecraft:'+v,64) for v in ['bedrock','sponge','brown_mushroom','red_mushroom','gold_block','iron_block','smooth_stone_slab','bookshelf','obsidian','torch']]))
    colors=['red','orange','yellow','lime','green','cyan','light_blue','blue','purple','magenta','pink','white','light_gray','gray','black','brown'];put(D/'loot_table/chests/indev_cloth.json',chest([('minecraft:'+v+'_wool',64) for v in colors]))
    put(D/'loot_table/chests/old_dungeon.json',{'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':3,'max':6},'entries':[itemloot(v,{'type':'minecraft:uniform','min':1,'max':3}) for v in ['relict:iron_ingot','relict:wheat','relict:bread','minecraft:gunpowder','minecraft:string','minecraft:redstone','minecraft:bucket','minecraft:saddle']]}]})
    for language in ('zh_cn','en_us'):
        path=A/f'lang/{language}.json';data=json.loads(path.read_text(encoding='utf8'));zh=language=='zh_cn'
        for key,cn,en in [('classic_bricks','PRIM砖块','PRIM Bricks'),('classic_birch_log','PRIM白桦原木','PRIM Birch Log'),('classic_birch_leaves','PRIM白桦树叶','PRIM Birch Leaves'),('classic_birch_sapling','PRIM白桦树苗','PRIM Birch Sapling'),('classic_spawner','PRIM刷怪笼','PRIM Spawner')]:data['block.relict.'+key]=cn if zh else en
        data['biome.relict.old_birch_forest']='PRIM白桦林' if zh else 'PRIM Birch Forest'
        for material,cn in [('leather','皮革'),('chainmail','锁链'),('iron','铁'),('gold','金'),('diamond','钻石')]:
            for part,pn in [('helmet','头盔'),('chestplate','胸甲'),('leggings','护腿'),('boots','靴子')]:data[f'item.relict.classic_{material}_{part}']='PRIM'+cn+pn if zh else 'PRIM '+material.title()+' '+part.title()
        put(path,data)
    # Bulk mechanical attack-speed migration: effective player base 4 + item modifier 6 = 10.
    path=ROOT/'src/main/java/com/foam/relict/registry/ModItems.java';text=path.read_text(encoding='utf8');text,n=re.subn(r'(createAttributes\([^,\n]+,\s*[^,\n]+,\s*)[-.\d]+F',r'\g<1>6.0F',text);assert n==20,n;path.write_text(text,encoding='utf8')
    put(ROOT/'build/tmp/expansion-c-resource-manifest.json',{'files':written.copy(),'armor_items':20,'recipes':16,'brick_recipe':False,'sound_asset_index':'https://launchermeta.mojang.com/v1/packages/1863782e33ce7b584fc45b037325a1964e095d3e/1.7.10.json','sounds_sha1':{'open':'5bb5a04e776d69ca12b1d7bc369975f9bf62e741','close':'9ea8a9e105321891bda18b9007b383b40aa7c076'}})
    print(f'Prepared {len(written)} resources; 20 tools use +6 attack speed; vanilla assets untouched.')

if __name__=='__main__':main()
