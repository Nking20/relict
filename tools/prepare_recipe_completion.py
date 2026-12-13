"""Scoped vanilla-pattern recipe completion. Preserve existing historical special recipes.
No registry inference by translated names. Pure-vanilla ingredients need a dust surcharge to avoid vanilla conflicts.
"""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import argparse,copy,json,colorsys
from PIL import Image
from prepare_ecology_resources import ROOT,RES,pairs

OUT={}
def load(path):return json.loads((RES/path).read_text(encoding='utf8'))
def put(path,data):OUT[RES/path]=json.dumps(data,ensure_ascii=False,indent=2)+'\n'
def output(data):
    value=data.get('result',{});return value if isinstance(value,str) else value.get('id','')
def surcharge(data):
    if '@' in data.get('key',{}):return data
    rows=[r.ljust(max(map(len,data['pattern']))) for r in data['pattern']]
    for y,row in enumerate(rows):
        if ' ' in row:rows[y]=row.replace(' ','@',1);break
    else:
        if len(rows[0])<3:rows[0]+='@';rows=[r.ljust(len(rows[0])) for r in rows]
        elif len(rows)<3:rows.append('@'+' '*(len(rows[0])-1))
        else:raise ValueError('No free slot for compatibility dust')
    data['pattern']=rows;data['key']['@']={'item':'relict:temporal_dust'};return data
def remap(value,mapping):
    if isinstance(value,dict):return {k:(mapping.get(v,v) if k in ('item','id') and isinstance(v,str) else remap(v,mapping)) for k,v in value.items()}
    if isinstance(value,list):return [remap(v,mapping) for v in value]
    return value
def prepare():
    names=pairs();names.update({'cobblestone_stairs':'old_cobblestone_stairs','sandstone':'classic_sandstone','sandstone_slab':'classic_sandstone_slab','sandstone_stairs':'classic_sandstone_stairs','cut_sandstone':'classic_cut_sandstone','chiseled_sandstone':'classic_chiseled_sandstone','stonecutter':'classic_stonecutter','iron_ingot':'iron_ingot','gold_ingot':'gold_ingot','diamond':'diamond','coal':'ancestral_coal','iron_block':'classic_iron_block','gold_block':'classic_gold_block','diamond_block':'classic_diamond_block','lapis_block':'classic_lapis_block','melon':'classic_melon','melon_slice':'classic_melon_slice','pumpkin':'classic_pumpkin','sugar_cane':'classic_sugar_cane','wheat':'wheat','bread':'bread','potato':'potato','baked_potato':'baked_potato','carrot':'carrot'})
    for material in ['wooden','stone','iron','diamond']:
        for part in ['sword','pickaxe','axe','shovel','hoe']:names[material+'_'+part]=material+'_'+part
    mapping={'minecraft:'+k:'relict:'+v for k,v in names.items()}
    for ore in ['coal','iron','gold','redstone','lapis','diamond']:mapping['minecraft:'+ore+'_ore']='relict:'+ore+'_ore'
    existing={}
    for path in (RES/'data/relict/recipe').glob('*.json'):
        data=json.loads(path.read_text(encoding='utf8'));existing.setdefault((output(data),data.get('type')),[]).append(path.name)
    with ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as z:
        native={Path(n).stem:json.loads(z.read(n)) for n in z.namelist() if n.startswith('data/minecraft/recipe/') and n.endswith('.json')}
        # Ten native tool recipes remain available for normal/other-mod materials, never old-world inputs.
        for material in ['wooden','stone']:
            for kind in ['sword','pickaxe','axe','shovel','hoe']:
                name=material+'_'+kind;data=copy.deepcopy(native[name]);old=copy.deepcopy(data)
                # Keep NeoForge's wooden-rod interoperability while excluding historical block materials.
                for v in data['key'].values():
                    if v.get('item')=='minecraft:stick':v.clear();v['tag']='c:rods/wooden'
                for v in data['key'].values():
                    if 'tag' in v and (v['tag']=='minecraft:planks' or v['tag']=='minecraft:stone_tool_materials'):
                        base=copy.deepcopy(v);v.clear();v.update(type='neoforge:difference',base=base,subtracted={'tag':'relict:wood_planks'} if material=='wooden' else {'item':'relict:cobblestone'})
                put(f'data/minecraft/recipe/{name}.json',data)
                for v in old['key'].values():
                    if v.get('tag')=='minecraft:planks':v['tag']='relict:wood_planks'
                    elif v.get('tag')=='minecraft:stone_tool_materials':v.clear();v['item']='relict:cobblestone'
                old['result']['id']='relict:'+name;put(f'data/relict/recipe/{name}.json',old)
                model={'parent':'minecraft:item/handheld','textures':{'layer0':'relict:item/'+name}}
                if kind=='sword':
                    model['overrides']=[{'predicate':{'relict:blocking':1},'model':'relict:item/'+name+'_blocking'}]
                    blocking=load('assets/relict/models/item/iron_sword_blocking.json');blocking['textures']['layer0']='relict:item/'+name
                    put(f'assets/relict/models/item/{name}_blocking.json',blocking)
                put(f'assets/relict/models/item/{name}.json',model)
        for name,data in native.items():
            result=output(data);kind=data.get('type');target=mapping.get(result)
            if target is None or kind not in ['minecraft:crafting_shaped','minecraft:crafting_shapeless','minecraft:smelting','minecraft:blasting','minecraft:smoking']:continue
            if result.startswith(('minecraft:wooden_','minecraft:stone_')) and result.rsplit(':',1)[1].split('_')[-1] in ['sword','pickaxe','axe','shovel','hoe']:continue
            if (target,kind) in existing:continue
            old=remap(copy.deepcopy(data),mapping)
            if kind in ['minecraft:smelting','minecraft:blasting','minecraft:smoking'] and 'relict:' not in json.dumps(old.get('ingredient',{})):continue
            if kind.startswith('minecraft:crafting'):
                # Only add real historical inputs, or explicitly charge dust for a shared vanilla pattern.
                if 'relict:' not in json.dumps({k:v for k,v in old.items() if k!='result'}):
                    if kind!='minecraft:crafting_shaped':continue
                    try:old=surcharge(old)
                    except ValueError:continue # Full shared 3x3 recipes use vanilla crafting + dust conversion instead.
            put(f'data/relict/recipe/vanilla_style_{name}.json',old)
            existing[(target,kind)]=['generated']
    for part in ['helmet','chestplate','leggings','boots']:
        path=f'data/relict/recipe/classic_leather_{part}.json';put(path,surcharge(load(path)))
    # Required pane recipe and stone smelting also get stable, obvious IDs.
    put('data/relict/recipe/old_glass_pane.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':['GGG','GGG'],'key':{'G':{'item':'relict:glass'}},'result':{'id':'relict:old_glass_pane','count':16}})
    # Remove alternate generated pane recipe if it was just queued, to avoid duplicate same-output IDs.
    OUT.pop(RES/'data/relict/recipe/vanilla_style_glass_pane.json',None)
    put('data/relict/recipe/stone_from_cobblestone.json',{'type':'minecraft:smelting','category':'blocks','ingredient':{'item':'relict:cobblestone'},'result':{'id':'relict:stone'},'experience':.1,'cookingtime':200})
    OUT.pop(RES/'data/relict/recipe/vanilla_style_stone.json',None)
    for ore,target in [('coal','relict:ancestral_coal'),('iron','relict:iron_ingot'),('gold','relict:gold_ingot'),('redstone','minecraft:redstone'),('lapis','minecraft:lapis_lazuli'),('diamond','relict:diamond'),('ruby','relict:ruby')]:
        for kind,time in [('smelting',200),('blasting',100)]:
            if (target,'minecraft:'+kind) in existing and ore not in ['redstone','lapis','ruby']:continue
            put(f'data/relict/recipe/{ore}_ore_{kind}.json',{'type':'minecraft:'+kind,'category':'misc','ingredient':{'item':'relict:'+ore+'_ore'},'result':{'id':target},'experience':.7 if ore in ['iron','gold'] else 1.,'cookingtime':time})
    put('assets/relict/blockstates/ruby_block.json',{'variants':{'':{'model':'relict:block/ruby_block'}}})
    put('assets/relict/models/block/ruby_block.json',{'parent':'minecraft:block/cube_all','textures':{'all':'relict:block/ruby_block'}})
    put('assets/relict/models/item/ruby_block.json',{'parent':'relict:block/ruby_block'})
    put('data/relict/recipe/ruby_block.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':['RRR','RRR','RRR'],'key':{'R':{'item':'relict:ruby'}},'result':{'id':'relict:ruby_block','count':1}})
    put('data/relict/recipe/ruby_from_block.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'item':'relict:ruby_block'}],'result':{'id':'relict:ruby','count':9}})
    put('data/relict/loot_table/blocks/ruby_block.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[{'condition':'minecraft:survives_explosion'}],'entries':[{'type':'minecraft:item','name':'relict:ruby_block'}]}]})
    for tag in ['mineable/pickaxe','needs_iron_tool']:
        path=f'data/minecraft/tags/block/{tag}.json';data=load(path);data['values']=list(dict.fromkeys(data['values']+['relict:ruby_block']));put(path,data)
    for part,tag in [('sword','swords'),('pickaxe','pickaxes'),('axe','axes'),('shovel','shovels'),('hoe','hoes')]:
        path=f'data/minecraft/tags/item/{tag}.json';data=load(path) if (RES/path).exists() else {'replace':False,'values':[]}
        data['values']=list(dict.fromkeys(data['values']+['relict:wooden_'+part,'relict:stone_'+part]));put(path,data)
    data=load('data/relict/loot_table/chests/old_dungeon.json');retired={'relict:classic_music_disc_13','relict:classic_music_disc_cat'}
    data['pools']=[p for p in data['pools'] if not all(e.get('name') in retired for e in p.get('entries',[]))];put('data/relict/loot_table/chests/old_dungeon.json',data)
    for lang in ['zh_cn','en_us']:
        data=load(f'assets/relict/lang/{lang}.json');cn=lang=='zh_cn'
        for key,value in list(data.items()):
            if key.startswith('entity.relict.') and value.upper().startswith('PRIM'):data[key]=value[4:].lstrip()
        data['block.relict.ruby_block']='红宝石块' if cn else 'Ruby Block'
        data['item.relict.classic_boat']='木船' if cn else 'Wooden Boat';data['entity.relict.classic_boat']=data['item.relict.classic_boat']
        for material,zh in [('wooden','木'),('stone','石')]:
            for part,zpart in [('sword','剑'),('pickaxe','镐'),('axe','斧'),('shovel','锹'),('hoe','锄')]:data[f'item.relict.{material}_{part}']=zh+zpart if cn else material.title()+' '+part.title()
        put(f'assets/relict/lang/{lang}.json',data)
def pixels():
    with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.7.2-client.jar') as z:
        for material in ['wooden','stone']:
            for part in ['sword','pickaxe','axe','shovel','hoe']:
                path=RES/f'assets/relict/textures/item/{material}_{part}.png'
                path.write_bytes(z.read(f'assets/minecraft/textures/items/{"wood" if material=="wooden" else material}_{part}.png'))
        image=Image.open(BytesIO(z.read('assets/minecraft/textures/blocks/emerald_block.png'))).convert('RGBA')
        recoloured=[]
        for r,g,b,a in image.getdata():
            h,s,v=colorsys.rgb_to_hsv(r/255,g/255,b/255);rgb=colorsys.hsv_to_rgb(.995 if s>.08 else h,min(1,s*1.05),v)
            recoloured.append(tuple(round(c*255) for c in rgb)+(a,))
        image.putdata(recoloured);image.save(RES/'assets/relict/textures/block/ruby_block.png')
    with ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as z:
        for kind,name in [('wide','steve'),('slim','alex')]:
            (RES/f'assets/relict/textures/entity/human_{name}.png').write_bytes(z.read(f'assets/minecraft/textures/entity/player/{kind}/{name}.png'))
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--apply',action='store_true');args=parser.parse_args();prepare()
    if not args.apply:print('\n'.join(str(p.relative_to(ROOT)) for p in OUT));return
    for path,data in OUT.items():path.parent.mkdir(parents=True,exist_ok=True);path.write_text(data,encoding='utf8')
    pixels();(ROOT/'build/tmp/recipe-completion-files.json').write_text(json.dumps([str(p.relative_to(ROOT)) for p in OUT],indent=2),encoding='utf8')
    print(f'Prepared {len(OUT)} scoped resources, 10 exact old tool PNGs, 2 native skins and the recoloured historical emerald-block texture')
if __name__=='__main__':main()
