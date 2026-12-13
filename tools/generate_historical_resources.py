"""Deterministic 1.21.1 resources for the six historical entries and classic village parts."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import json
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources';A=RES/'assets/relict';D=RES/'data/relict'
VANILLA=ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar')
written=[]
def put(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8');written.append(str(path.relative_to(ROOT)))
def vanilla(path):return json.loads(VANILLA.read(path))
def item(name):put(A/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'relict:item/{name}'}})
def block_item(name,parent=None):put(A/f'models/item/{name}.json',{'parent':f'relict:block/{parent or name}'})
def self_drop(name,item_id=None,conditions=None):
    put(D/f'loot_table/blocks/{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':item_id or f'relict:{name}'}], 'conditions':[{'condition':'minecraft:survives_explosion'}]+(conditions or [])}]})
def tag(registry,name,values):
    path=RES/f'data/minecraft/tags/{registry}/{name}.json'
    data=json.loads(path.read_text(encoding='utf8')) if path.exists() else {'replace':False,'values':[]}
    for value in values:
        if value not in data['values']:data['values'].append(value)
    put(path,data)
def cube(name,texture=None):
    put(A/f'blockstates/{name}.json',{'variants':{'':{'model':f'relict:block/{name}'}}})
    put(A/f'models/block/{name}.json',{'parent':'minecraft:block/cube_all','textures':{'all':f'relict:block/{texture or name}'}});block_item(name)
def family(name,source,replacements,cutout=False):
    states=vanilla(f'assets/minecraft/blockstates/{source}.json');models=set()
    def edit(data):
        if isinstance(data,dict):return {k:edit(v) for k,v in data.items()}
        if isinstance(data,list):return [edit(v) for v in data]
        if isinstance(data,str):
            if data.startswith('minecraft:block/'+source):
                model=data.split('/')[-1];models.add(model)
                return 'relict:block/'+name+model[len(source):]
            return replacements.get(data,data)
        return data
    put(A/f'blockstates/{name}.json',edit(states))
    for model in sorted(models):
        out=edit(vanilla(f'assets/minecraft/models/block/{model}.json'))
        if cutout:out['render_type']='minecraft:cutout'
        put(A/f'models/block/{name+model[len(source):]}.json',out)
    if source.endswith('fence'):
        inv=edit(vanilla(f'assets/minecraft/models/block/{source}_inventory.json'));put(A/f'models/block/{name}_inventory.json',inv);block_item(name,name+'_inventory')
    elif source.endswith('door'):item(name)
    elif source.endswith('pane'):
        put(A/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:block/glass'}})
    else:block_item(name)

def main():
    item('ruby')
    for egg in ('human_spawn_egg','old_zombie_pigman_spawn_egg'):put(A/f'models/item/{egg}.json',{'parent':'minecraft:item/template_spawn_egg'})
    for name in ('ruby_ore','glowing_obsidian','old_netherrack'):cube(name)
    put(A/'blockstates/nether_reactor_core.json',{'variants':{f'phase={i}':{'model':'relict:block/nether_reactor_core'+suffix} for i,suffix in enumerate(('','_active','_spent'))}})
    for suffix in ('','_active','_spent'):
        put(A/f'models/block/nether_reactor_core{suffix}.json',{'parent':'minecraft:block/cube_all','textures':{'all':f'relict:block/nether_reactor_core{suffix}'}})
    block_item('nether_reactor_core')
    put(A/'blockstates/cyan_rose.json',{'variants':{'':{'model':'relict:block/cyan_rose'}}})
    put(A/'models/block/cyan_rose.json',{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':'relict:block/cyan_rose'}})
    put(A/'models/item/cyan_rose.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:block/cyan_rose'}})
    put(A/'blockstates/potted_cyan_rose.json',{'variants':{'':{'model':'relict:block/potted_cyan_rose'}}})
    put(A/'models/block/potted_cyan_rose.json',{'parent':'minecraft:block/flower_pot_cross','render_type':'minecraft:cutout','textures':{'plant':'relict:block/cyan_rose'}})
    for n in ('ruby_ore','cyan_rose','nether_reactor_core','old_netherrack','old_cobblestone_stairs','old_oak_fence'):self_drop(n)
    self_drop('glowing_obsidian','minecraft:obsidian')
    pot=vanilla('data/minecraft/loot_table/blocks/potted_poppy.json')
    put(D/'loot_table/blocks/potted_cyan_rose.json',json.loads(json.dumps(pot).replace('minecraft:poppy','relict:cyan_rose')))
    pane=vanilla('data/minecraft/loot_table/blocks/glass_pane.json')
    put(D/'loot_table/blocks/old_glass_pane.json',json.loads(json.dumps(pane).replace('minecraft:glass_pane','relict:old_glass_pane')))
    door=vanilla('data/minecraft/loot_table/blocks/oak_door.json')
    put(D/'loot_table/blocks/old_oak_door.json',json.loads(json.dumps(door).replace('minecraft:oak_door','relict:old_oak_door')))
    family('old_cobblestone_stairs','cobblestone_stairs',{'minecraft:block/cobblestone':'relict:block/cobblestone'})
    family('old_oak_fence','oak_fence',{'minecraft:block/oak_planks':'relict:block/oak_planks'})
    family('old_oak_door','oak_door',{'minecraft:block/oak_door_top':'relict:block/old_oak_door_top','minecraft:block/oak_door_bottom':'relict:block/old_oak_door_bottom'},True)
    # Door inventory icon also comes from the 1.0 item atlas, not modern art.
    with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.0-client.jar') as archive:
        sheet=Image.open(BytesIO(archive.read('gui/items.png'))).convert('RGBA')
        sheet.crop((11*16,2*16,12*16,3*16)).save(A/'textures/item/old_oak_door.png')
        terrain=Image.open(BytesIO(archive.read('terrain.png'))).convert('RGBA')
        terrain.crop((4*16,9*16,5*16,10*16)).save(A/'textures/block/old_glass_pane_top.png')
    family('old_glass_pane','glass_pane',{'minecraft:block/glass':'relict:block/glass','minecraft:block/glass_pane_top':'relict:block/old_glass_pane_top'},True)
    put(D/'recipe/nether_reactor_core.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':['IDI','IDI','IDI'],
        'key':{'I':{'item':'relict:iron_ingot'},'D':{'item':'relict:diamond'}},'result':{'id':'relict:nether_reactor_core','count':1}})
    put(D/'recipe/gold_block_from_old_ingots.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':['GGG','GGG','GGG'],
        'key':{'G':{'item':'relict:gold_ingot'}},'result':{'id':'minecraft:gold_block','count':1}})
    put(D/'loot_table/entities/human.json',{'type':'minecraft:entity','pools':[]})
    tag('block','mineable/pickaxe',[f'relict:{n}' for n in ('ruby_ore','nether_reactor_core','glowing_obsidian','old_netherrack','old_cobblestone_stairs')])
    tag('block','needs_iron_tool',['relict:ruby_ore']);tag('block','needs_diamond_tool',['relict:glowing_obsidian'])
    tag('block','mineable/axe',['relict:old_oak_fence','relict:old_oak_door'])
    tag('block','wooden_fences',['relict:old_oak_fence']);tag('block','wooden_doors',['relict:old_oak_door'])
    tag('block','flowers',['relict:cyan_rose']);tag('block','flower_pots',['relict:potted_cyan_rose'])
    tag('worldgen/structure','eye_of_ender_located',['relict:old_stronghold'])
    put(D/'worldgen/configured_feature/patch_cyan_rose.json',{'type':'minecraft:random_patch','config':{'tries':64,'xz_spread':7,'y_spread':3,
        'feature':{'feature':{'type':'minecraft:simple_block','config':{'to_place':{'type':'minecraft:simple_state_provider','state':{'Name':'relict:cyan_rose'}}}},
            'placement':[{'type':'minecraft:block_predicate_filter','predicate':{'type':'minecraft:matching_blocks','blocks':'minecraft:air'}}]}}})
    put(D/'worldgen/placed_feature/patch_cyan_rose.json',{'feature':'relict:patch_cyan_rose','placement':[{'type':'minecraft:rarity_filter','chance':8},
        {'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING'},{'type':'minecraft:biome'}]})
    put(D/'neoforge/biome_modifier/add_cyan_roses.json',{'type':'neoforge:add_features','biomes':'relict:old_plains','features':'relict:patch_cyan_rose','step':'vegetal_decoration'})
    base={'biomes':'relict:old_plains','step':'surface_structures','terrain_adaptation':'none','spawn_overrides':{}}
    put(D/'worldgen/structure/brick_pyramid.json',dict(base,type='relict:brick_pyramid'))
    put(D/'worldgen/structure/old_stronghold.json',dict(base,type='relict:marked_stronghold',step='strongholds'))
    put(D/'worldgen/structure_set/brick_pyramids.json',{'structures':[{'structure':'relict:brick_pyramid','weight':1}],'placement':{'type':'relict:infdev_grid'}})
    put(D/'worldgen/structure_set/old_strongholds.json',{'structures':[{'structure':'relict:old_stronghold','weight':1}],
        'placement':{'type':'minecraft:concentric_rings','salt':0,'distance':24,'spread':3,'count':3,'preferred_biomes':'relict:old_plains'}})
    names={
        'item.relict.ruby':('红宝石','Ruby'),'block.relict.ruby_ore':('红宝石矿石','Ruby Ore'),
        'block.relict.cyan_rose':('青色玫瑰','Cyan Rose'),'block.relict.potted_cyan_rose':('青色玫瑰盆栽','Potted Cyan Rose'),
        'block.relict.nether_reactor_core':('下界反应核','Nether Reactor Core'),'block.relict.glowing_obsidian':('发光黑曜石','Glowing Obsidian'),
        'block.relict.old_netherrack':('旧下界岩','Old Netherrack'),'block.relict.old_cobblestone_stairs':('旧圆石楼梯','Old Cobblestone Stairs'),
        'block.relict.old_oak_door':('旧橡木门','Old Oak Door'),'block.relict.old_oak_fence':('旧橡木栅栏','Old Oak Fence'),
        'block.relict.old_glass_pane':('旧玻璃板','Old Glass Pane'),
        'entity.relict.human':('早期人形生物','Human'),'entity.relict.old_zombie_pigman':('旧僵尸猪人','Old Zombie Pigman'),
        'item.relict.human_spawn_egg':('早期人形生物刷怪蛋','Human Spawn Egg'),'item.relict.old_zombie_pigman_spawn_egg':('旧僵尸猪人刷怪蛋','Old Zombie Pigman Spawn Egg')}
    for language,index in [('zh_cn',0),('en_us',1)]:
        from prepare_prim_resources import normalize_value
        path=A/f'lang/{language}.json';data=json.loads(path.read_text(encoding='utf8'));data.update({k:normalize_value(language,v[index]) for k,v in names.items()});put(path,data)
    preview=Image.new('RGBA',(640,360),'#303846');draw=ImageDraw.Draw(preview)
    for n,name in enumerate(('ruby','ruby_ore','cyan_rose','nether_reactor_core','nether_reactor_core_active','nether_reactor_core_spent','glowing_obsidian','old_netherrack')):
        kind='item' if name=='ruby' else 'block';im=Image.open(A/f'textures/{kind}/{name}.png').convert('RGBA')
        x=(n%4)*160;y=(n//4)*180;preview.alpha_composite(im.resize((112,112),Image.Resampling.NEAREST),(x+24,y+12));draw.text((x+5,y+135),name,fill='white')
    preview.save(ROOT/'build/tmp/historical-batch-assets.png')
    put(ROOT/'build/tmp/historical-resource-manifest.json',written.copy())
    print(f'Generated/merged {len(written)-1} resource files; source PNGs preserved. Manifest: build/tmp/historical-resource-manifest.json')

if __name__=='__main__':main()
