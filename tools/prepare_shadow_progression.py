"""Generate a vanilla advancements tab and this task's three structure/loot resources.
--plan lists exact files; --apply writes only those. Does not touch saves or global settings.
"""
from pathlib import Path
import argparse,json
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';OUT={};LANG={'zh_cn':{},'en_us':{}}
def put(p,d):OUT[RES/p]=json.dumps(d,ensure_ascii=False,indent=2)+'\n'
def loc(**kwargs):return {'trigger':'minecraft:location','conditions':{'player':[{'condition':'minecraft:location_check','predicate':{'dimension':'relict:old_world',**kwargs}}]}}
def inv(*items):return {'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[('relict:'+i) if ':' not in i else i]} for i in items]}}
def kill(entity):return {'trigger':'minecraft:player_killed_entity','conditions':{'entity':{'type':'relict:'+entity}}}
def interact(entity,item):return {'trigger':'minecraft:player_interacted_with_entity','conditions':{'item':{'items':[item]},'entity':{'type':'relict:'+entity}}}
def adv(name,parent,icon,zh,en,desc,endesc,criteria,any_of=False,frame='task'):
    key='advancements.relict.old_world.'+name
    for language,title,description in [('zh_cn',zh,desc),('en_us',en,endesc)]:LANG[language][key+'.title']=title;LANG[language][key+'.description']=description
    data={'display':{'icon':{'id':icon if ':' in icon else 'relict:'+icon},'title':{'translate':key+'.title'},'description':{'translate':key+'.description'},'frame':frame,'show_toast':name!='root','announce_to_chat':frame=='challenge','hidden':False},'criteria':criteria,
          'requirements':[list(criteria)] if any_of else [[c] for c in criteria]}
    if parent:data['parent']='relict:old_world/'+parent
    else:data['display']['background']='relict:textures/block/stone.png'
    if frame!='task':data['rewards']={'experience':10 if frame=='goal' else 30}
    put('data/relict/advancement/old_world/'+name+'.json',data)
def prepare():
    adv('root',None,'old_photograph','旧世界','The Old World','一张泛黄照片，通向另一段历史','A faded photograph opens another chapter of history',{'photo':inv('old_photograph'),'already_here':loc()},True)
    adv('album','root','old_album','记忆的木框','A Frame for Memories','获得旧相册，用照片与它交互','Obtain an old album and use a photograph on it',{'album':inv('old_album')})
    adv('enter','album','grass_block','走进照片','Into the Photograph','进入旧世界；已在其中的旅人也可解锁','Enter the Old World; existing travellers can also unlock this',{'entered':{'trigger':'minecraft:changed_dimension','conditions':{'to':'relict:old_world'}},'here':loc()},True)
    adv('return','enter','old_photograph','归途仍在','The Way Back','从旧世界返回主世界','Return from the Old World to the Overworld',{'returned':{'trigger':'minecraft:changed_dimension','conditions':{'from':'relict:old_world','to':'minecraft:overworld'}}})
    adv('fragment','root','photograph_fragment','拼起往事','Pieces of the Past','获得一块照片残片','Obtain a photograph fragment',{'fragment':inv('photograph_fragment')})
    adv('wood','enter','oak_log','一棵旧树','An Older Tree','获得橡树、白桦树或丛林的历史原木','Obtain a historical oak, birch or jungle log',{i:inv(i) for i in ['oak_log','classic_birch_log','classic_jungle_log']},True)
    adv('mixed_forest','wood','classic_birch_sapling','林间有别','Different Trees','收集橡树和白桦树原木','Collect historical oak and birch logs',{'logs':inv('oak_log','classic_birch_log')})
    adv('jungle','wood','classic_jungle_sapling','热带绿荫','Jungle Canopy','进入经典丛林','Visit the classic Jungle',{'jungle':loc(biomes=['relict:classic_jungle'])})
    adv('rainforest','wood','oak_leaves','雨林旧梦','Rainforest Memories','进入保留橡树生态的雨林','Visit the oak-rich Rainforest',{'rainforest':loc(biomes=['relict:rainforest'])})
    adv('warm_biomes','jungle','classic_jungle_leaves','同样潮湿，不同年代','Two Eras of Green','分别到访雨林与经典丛林','Visit both the Rainforest and the classic Jungle',{'rainforest':loc(biomes=['relict:rainforest']),'jungle':loc(biomes=['relict:classic_jungle'])},frame='goal')
    adv('jungle_wood','jungle','classic_jungle_planks','林冠之下','Under the Canopy','集齐丛林原木、树叶和树苗','Collect historical jungle logs, leaves and saplings',{'wood':inv('classic_jungle_log','classic_jungle_leaves','classic_jungle_sapling')})
    adv('buttercup','wood','buttercup','一朵毛茛','A Little Buttercup','获得毛茛花','Obtain a buttercup',{'flower':inv('buttercup')})
    adv('moobloom','buttercup','buttercup','金黄的来客','A Golden Visitor','用小麦或剪刀与哞花互动','Interact with a Moobloom using wheat or shears',{'wheat':interact('moobloom','minecraft:wheat'),'shears':interact('moobloom','minecraft:shears')},True)
    adv('crops','wood','wheat','田间的老味道','A Familiar Harvest','收集小麦、面包、马铃薯和胡萝卜','Collect historical wheat, bread, potatoes and carrots',{'crops':inv('wheat','bread','potato','carrot')},frame='goal')
    adv('meal','crops','classic_cooked_porkchop','熟悉的一餐','A Familiar Meal','吃一份旧世界熟猪排或牛排','Eat historical cooked pork or steak',{i:{'trigger':'minecraft:consume_item','conditions':{'item':{'items':['relict:'+i]}}} for i in ['classic_cooked_porkchop','classic_cooked_beef']},True)
    adv('stone_tools','enter','stone_pickaxe','石器起步','Stone Beginnings','获得石镐、石斧和石剑','Obtain a historical stone pickaxe, axe and sword',{'tools':inv('stone_pickaxe','stone_axe','stone_sword')})
    adv('smooth_stone','stone_tools','stone','让石头归位','Stone, Restored','获得历史石头：可将旧圆石放入熔炉烧炼','Obtain historical stone; smelt historical cobblestone in a furnace',{'stone':inv('stone')})
    adv('iron_tools','stone_tools','iron_pickaxe','铁器重逢','Iron, Again','获得旧铁锭和铁镐','Obtain historical iron ingots and an iron pickaxe',{'iron':inv('iron_ingot','iron_pickaxe')})
    adv('diamond_pickaxe','iron_tools','diamond_pickaxe','旧日锋芒','An Old Edge','获得钻石镐','Obtain a historical diamond pickaxe',{'diamond':inv('diamond_pickaxe')},frame='goal')
    adv('ruby','iron_tools','ruby','从未成为货币','The Unused Currency','找到红宝石','Obtain a ruby',{'ruby':inv('ruby')})
    adv('ruby_block','ruby','ruby_block','红色的珍藏','A Ruby Keepsake','将红宝石存成方块','Obtain a ruby block',{'block':inv('ruby_block')},frame='goal')
    adv('dust','iron_tools','temporal_dust','岁月的微尘','Dust of Time','获得岁月尘，转换普通与历史方块','Obtain Temporal Dust for historical block conversions',{'dust':inv('temporal_dust')})
    adv('rascal','dust','temporal_dust','矿道里的淘气鬼','Rascal in the Tunnels','击败淘气鬼；它会掉落岁月尘','Defeat a Rascal, which drops Temporal Dust',{'kill':kill('mine_sprite')})
    structures=[('village','enter','old_oak_door','旧村的灯火','Old Village Lights','old_village','找到旧村庄','Find an old village'),('mineshaft','iron_tools','minecraft:rail','废矿回声','Echoes Below','old_mineshaft','探索废弃矿井','Explore an old mineshaft'),('desert_temple','village','classic_sandstone','沙下机关','Traps beneath Sand','old_desert_temple','进入沙漠神殿','Enter an old desert temple'),('jungle_temple','jungle','mossy_cobblestone','苔影密室','A Mossy Secret','classic_jungle_temple','进入经典丛林神庙','Enter the classic jungle temple'),('shadow_lodge','village','minecraft:iron_sword','无声的住客','Silent Residents','shadow_lodge','找到幽居小屋，小心里面的住客','Find a Shadow Lodge and beware its residents'),('pyramid','desert_temple','classic_bricks','砖筑巨影','A Mountain of Bricks','brick_pyramid','进入砖块金字塔遗址','Find the brick pyramid')]
    for name,parent,icon,zh,en,sid,desc,endesc in structures:adv(name,parent,icon,zh,en,desc,endesc,{'visit':loc(structures=['relict:'+sid])},frame='goal')
    adv('shadow_defeated','shadow_lodge','iron_sword','低垂的目光','The Lowered Gaze','击败黑面史蒂夫','Defeat a Black-Faced Steve',{'kill':kill('low_head_steve')},frame='goal')
    adv('reactor','enter','nether_reactor_core','蓝金之心','A Blue and Gold Heart','获得下界反应核','Obtain a Nether Reactor Core',{'core':inv('nether_reactor_core')})
    adv('reactor_active','reactor','glowing_obsidian','反应开始','The Reaction Begins','与运转中的下界反应核交互','Interact with an active Nether Reactor Core',{'active':{'trigger':'minecraft:item_used_on_block','conditions':{'location':[{'condition':'minecraft:block_state_property','block':'relict:nether_reactor_core','properties':{'phase':'1'}}]}}},frame='goal')
    adv('relic','dust','fire_item','不该在背包里的东西','Out of Place','获得一种技术遗物','Obtain a technical relic',{i:inv(i) for i in ['fire_item','soul_fire_item','stationary_water_item','stationary_lava_item','piston_head_item','moving_piston_item']},True)
    adv('camera','fragment','pe_camera','为往事留影','Capture the Past','获得 PE 相机','Obtain the PE Camera',{'camera':inv('pe_camera')})
    adv('cyan_rose','buttercup','cyan_rose','花开青蓝','A Cyan Bloom','找到青色玫瑰','Obtain a cyan rose',{'rose':inv('cyan_rose')})
    for name,parent,icon,title,en,entity,desc,endesc in [('spider','stone_tools','minecraft:string','棕色来客','A Brown Visitor','classic_spider','击败不会爬墙的经典蜘蛛','Defeat a classic spider'),('iceologer','iron_tools','minecraft:ice','躲过冰影','Beyond the Falling Ice','iceologer','击败冰术士','Defeat an Iceologer'),('wildfire','reactor_active','minecraft:blaze_rod','焰盾熄灭','Shields Extinguished','wildfire','击败野火','Defeat a Wildfire'),('red_dragon','diamond_pickaxe','minecraft:dragon_breath','红翼落幕','Red Wings Fall','red_dragon','击败红龙','Defeat a Red Dragon')]:adv(name,parent,icon,title,en,desc,endesc,{'kill':kill(entity)},frame='challenge' if name=='red_dragon' else 'goal')
    adv('golden_apples','diamond_pickaxe','enchanted_golden_apple','金色的旧日','Golden Memories','收集普通与附魔金苹果','Collect both historical golden apples',{'apples':inv('golden_apple','enchanted_golden_apple')},frame='goal')
    adv('explorer','shadow_lodge','old_photograph','沿着旧路走远','Old Roads, Far Horizons','到访村庄、矿井、两座神殿与幽居小屋','Visit a village, mineshaft, both temples and a Shadow Lodge',{sid:loc(structures=['relict:'+sid]) for sid in ['old_village','old_mineshaft','old_desert_temple','classic_jungle_temple','shadow_lodge']},frame='challenge')
    adv('collection','camera','old_album','留下历史的人','Keeper of History','收集照片、相机、反应核、红宝石块和青色玫瑰','Collect a photograph, camera, reactor core, ruby block and cyan rose',{'collection':inv('old_photograph','pe_camera','nether_reactor_core','ruby_block','cyan_rose')},frame='challenge')
    put('data/relict/worldgen/structure/shadow_lodge.json',{'type':'relict:shadow_lodge','biomes':['relict:old_plains','relict:old_forest','relict:old_birch_forest'],'step':'surface_structures','terrain_adaptation':'none','spawn_overrides':{}})
    put('data/relict/worldgen/structure_set/shadow_lodges.json',{'structures':[{'structure':'relict:shadow_lodge','weight':1}],'placement':{'type':'minecraft:random_spread','spacing':32,'separation':12,'salt':197305421,'exclusion_zone':{'other_set':'relict:farmsteads','chunk_count':2}}})
    entries=[]
    for name,lo,hi in [('classic_cooked_porkchop',2,5),('classic_cooked_beef',2,5),('bread',2,6),('ancestral_coal',2,4),('iron_ingot',1,2)]:entries.append({'type':'minecraft:item','name':'relict:'+name,'weight':1 if name=='iron_ingot' else 3,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':lo,'max':hi}}]})
    put('data/relict/loot_table/chests/shadow_lodge.json',{'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':2,'max':4},'entries':entries}]})
    for language,extra in LANG.items():
        path=RES/f'assets/relict/lang/{language}.json';data=json.loads(path.read_text(encoding='utf8'));data.pop('item.relict.faded_spirit_dust',None);data.update(extra);data['structure.relict.shadow_lodge']='幽居小屋' if language=='zh_cn' else 'Shadow Lodge';put(str(path.relative_to(RES)),data)
def main():
    p=argparse.ArgumentParser();p.add_argument('--apply',action='store_true');args=p.parse_args();prepare()
    if not args.apply:print('\n'.join(str(f.relative_to(ROOT)) for f in OUT));return
    for f,data in OUT.items():f.parent.mkdir(parents=True,exist_ok=True);f.write_text(data,encoding='utf8')
    (ROOT/'build/tmp/shadow-progress-files.json').write_text(json.dumps([str(f.relative_to(ROOT)) for f in OUT],indent=2),encoding='utf8')
    print(f'Wrote {len(OUT)} scoped files, including {sum("/advancement/" in f.as_posix() for f in OUT)} visible advancements')
if __name__=='__main__':main()
