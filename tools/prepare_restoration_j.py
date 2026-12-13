"""Alpha-1.2.0 ground/storage, old-world ecology and built-in-only music.

Run LAST after older generators. --plan lists exact production paths; --install
backs up every existing target once, then writes only those paths.
"""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
from hashlib import sha1,sha256
from copy import deepcopy
import argparse,json,shutil
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1]
R=ROOT/'src/main/resources';A=R/'assets/relict';D=R/'data/relict'
OLD=ROOT/'build/tmp/official_old_textures';BACK=ROOT/'build/tmp/restoration-j-backup'
PRE=ROOT/'build/tmp/restoration-j-preview'
ALPHA='8632ea716fd083c2975f16d612306fd80bee46db'
TS='74911267db7cd24efffa3f0689fcede7633a2ca9495e844caa6241f4c956a742'
SONGS=['creative/haunt_muskie','mice_on_venus','subwoofer_lullaby','wet_hands','sweden','living_mice','clark','haggstrom']

def read(p):return json.loads(p.read_text(encoding='utf8'))
def tile(im,x,y):return im.crop((x*16,y*16,x*16+16,y*16+16))
def build():
    jar=OLD/'minecraft-alpha-1.2.0-client.jar'
    assert sha1(jar.read_bytes()).hexdigest()==ALPHA,'Wrong Alpha archive'
    with ZipFile(jar) as z:
        atlas=Image.open(BytesIO(z.read('terrain.png'))).convert('RGBA')
        colors=Image.open(BytesIO(z.read('misc/grasscolor.png'))).convert('RGBA')
    f={}
    for name,x,y in [('grass_block_top',0,0),('dirt',2,0),('grass_block_side',3,0),('grass_block_snow',4,4),('snow',2,4),('classic_chest_top',9,1),('classic_chest_side',10,1),('classic_chest_front',11,1),('classic_chest_back_left',9,2),('classic_chest_back_right',10,2),('classic_chest_front_left',9,3),('classic_chest_front_right',10,3),('classic_cactus_top',5,4),('classic_cactus_side',6,4),('classic_cactus_bottom',7,4)]:
        f[A/f'textures/block/{name}.png']=tile(atlas,x,y)
    # Alpha predates the grass side overlay: terrain(6,2) was still iron-block side!
    grass=read(A/'models/block/grass_block.json');grass['elements']=grass['elements'][:1]
    grass['textures'].pop('overlay',None);grass['render_type']='minecraft:solid';f[A/'models/block/grass_block.json']=grass
    for name,col in [('iron',6),('gold',7),('diamond',8)]:
        block='classic_'+name+'_block'
        for face,row in [('top',1),('side',2),('bottom',3)]:f[A/f'textures/block/{block}_{face}.png']=tile(atlas,col,row)
        f[A/f'models/block/{block}.json']={'parent':'minecraft:block/cube_bottom_top','textures':{face:'relict:block/'+block+'_'+face for face in ['top','side','bottom']}}
    # One unmodified LGPLv3 reference asset, with source/author/license bundled.
    ts=ROOT/'run/mods/tsitems-1.2.0beta-neoforge-1.21.1.jar';assert sha256(ts.read_bytes()).hexdigest()==TS
    with ZipFile(ts) as z:f[A/'textures/block/update_block.png']=z.read('assets/tsitems/textures/block/uptate_block.png')
    f[R/'META-INF/licenses/tsitems-LGPL-3.0.txt']=(ROOT/'build/tmp/lgpl-3.0.txt').read_bytes()
    f[R/'META-INF/licenses/tsitems-GPL-3.0.txt']=(ROOT/'build/tmp/gpl-3.0.txt').read_bytes()
    f[R/'META-INF/licenses/tsitems-update-block.txt']=('Unmodified asset: assets/tsitems/textures/block/uptate_block.png\n'
        'Source: Tutes & Sweetink\'s Items 1.2.0beta, NeoForge 1.21.1\nAuthors: Tutes_cn, SWEETINK6015\n'
        'Source JAR SHA256: '+TS+'\nLicense declared by source mod: LGPLv3. This PNG retains LGPLv3; it is not relicensed.\n'
        'Preferred source is the unchanged PNG itself. Other PRIM files are not derived from tsitems code.\n').encode()
    f[A/'models/block/update_block.json']={'parent':'minecraft:block/cube_all','textures':{'all':'relict:block/update_block'}}
    f[A/'models/block/classic_cactus.json']={'parent':'minecraft:block/cactus','render_type':'minecraft:cutout','textures':{x:'relict:block/classic_cactus_'+x for x in ['top','side','bottom']}}
    for kind in ['single','left','right']:
        front='classic_chest_front'+('' if kind=='single' else '_'+kind)
        back='classic_chest_side' if kind=='single' else 'classic_chest_back_'+('right' if kind=='left' else 'left')
        textures={x:'relict:block/'+v for x,v in {'top':'classic_chest_top','side':'classic_chest_side','front':front,'back':back}.items()}
        faces={d:{'texture':'#'+t,'cullface':d} for d,t in {'up':'top','down':'top','north':'front','south':'back','east':'side','west':'side'}.items()}
        f[A/f'models/block/classic_chest_{kind}.json']={'parent':'minecraft:block/block','textures':dict(textures,particle=textures['side']),'elements':[{'from':[0,0,0],'to':[16,16,16],'faces':faces}]}
    f[A/'blockstates/classic_chest.json']={'variants':{f'facing={face},type={kind}':{'model':'relict:block/classic_chest_'+kind,**({'y':rot} if rot else {})} for face,rot in [('north',0),('east',90),('south',180),('west',270)] for kind in ['single','left','right']}}
    names=['classic_chest','classic_cactus','classic_iron_block','classic_gold_block','classic_diamond_block','update_block']
    for n in names:
        if n!='classic_chest':f[A/f'blockstates/{n}.json']={'variants':{'':{'model':'relict:block/'+n}}}
        f[A/f'models/item/{n}.json']={'parent':'relict:block/'+('classic_chest_single' if n=='classic_chest' else n)}
        f[D/f'loot_table/blocks/{n}.json']={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'relict:'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
    for n in ['iron','diamond','primordial_steel','echo_adamant']:
        p=A/f'models/item/{n}_sword.json';v=read(p);v['parent']='minecraft:item/handheld';f[p]=v
    labels={'classic_chest':('PRIM早期箱子','PRIM Alpha Chest'),'classic_cactus':('PRIM早期仙人掌','PRIM Alpha Cactus'),'classic_iron_block':('PRIM早期铁块','PRIM Alpha Iron Block'),'classic_gold_block':('PRIM早期金块','PRIM Alpha Gold Block'),'classic_diamond_block':('PRIM早期钻石块','PRIM Alpha Diamond Block'),'update_block':('PRIM更新方块','PRIM Update Block')}
    for lang,index in [('zh_cn',0),('en_us',1)]:
        p=A/f'lang/{lang}.json';v=read(p)
        for n,label in labels.items():v['block.relict.'+n]=label[index]
        v['biome.relict.old_mountains']=('PRIM旧界山脉','PRIM Old Mountains')[index];f[p]=v
    sounds=read(A/'sounds.json');sounds['old_world_music']={'sounds':[{'name':'minecraft:music/game/'+n,'type':'file','stream':True,'weight':1} for n in SONGS]};f[A/'sounds.json']=sounds
    # Conversion avoids introducing a second nine-vanilla-diamonds recipe.
    for metal in ['iron','gold','diamond']:
        own='relict:classic_'+metal+'_block';modern='minecraft:'+metal+'_block'
        for suffix,ingredient,result,count in [('from_modern',modern,own,1),('to_modern',own,modern,1)]:
            f[D/f'recipe/classic_{metal}_block_{suffix}.json']={'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':ingredient}],'result':{'id':result,'count':count}}
        if metal!='diamond':
            f[D/f'recipe/classic_{metal}_block.json']={'type':'minecraft:crafting_shaped','category':'building','pattern':['###']*3,'key':{'#':{'item':'relict:'+metal+'_ingot'}},'result':{'id':own,'count':1}}
            f[D/f'recipe/classic_{metal}_block_ingots.json']={'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'item':own}],'result':{'id':'relict:'+metal+'_ingot','count':9}}
    f[D/'recipe/classic_chest.json']={'type':'minecraft:crafting_shaped','category':'misc','pattern':['###','# #','###'],'key':{'#':{'item':'relict:oak_planks'}},'result':{'id':'relict:classic_chest','count':1}}
    for tag,add in [('mineable/pickaxe',['classic_iron_block','classic_gold_block','classic_diamond_block','update_block']),('mineable/axe',['classic_chest']),('needs_stone_tool',['classic_iron_block']),('needs_iron_tool',['classic_gold_block','classic_diamond_block'])]:
        p=R/f'data/minecraft/tags/block/{tag}.json';v=read(p) if p.exists() else {'replace':False,'values':[]}
        v['values']=list(dict.fromkeys(v['values']+['relict:'+n for n in add]));f[p]=v
    entries=[]
    for n,weight,lo,hi in [('relict:oak_planks',3,3,8),('minecraft:bread',3,1,3),('relict:wheat_seeds',2,2,5),('minecraft:coal',2,1,4),('minecraft:stick',2,2,6),('minecraft:torch',2,2,5),('relict:iron_ingot',1,1,2)]:
        entries.append({'type':'minecraft:item','name':n,'weight':weight,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':lo,'max':hi}}]})
    f[D/'loot_table/chests/old_house_supplies.json']={'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':3,'max':5},'entries':entries}]}
    # Three independent feature codecs; Update Block decoration runs AFTER ore placement.
    for n,placements in {
        'old_cactus':[{'type':'minecraft:rarity_filter','chance':2},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'WORLD_SURFACE_WG'},{'type':'minecraft:biome'}],
        'old_cavern':[{'type':'minecraft:rarity_filter','chance':4},{'type':'minecraft:in_square'},{'type':'minecraft:height_range','height':{'type':'minecraft:uniform','min_inclusive':{'absolute':21},'max_inclusive':{'absolute':43}}},{'type':'minecraft:biome'}],
        'old_update_ore':[{'type':'minecraft:rarity_filter','chance':8},{'type':'minecraft:biome'}],
    }.items():
        f[D/f'worldgen/configured_feature/{n}.json']={'type':'relict:'+n,'config':{}}
        f[D/f'worldgen/placed_feature/{n}.json']={'feature':'relict:'+n,'placement':placements}
    mt=deepcopy(read(D/'worldgen/placed_feature/old_woodland_trees.json'));mt['placement'][0]={'type':'minecraft:count','count':1};f[D/'worldgen/placed_feature/old_mountain_trees.json']=mt
    well=read(D/'worldgen/placed_feature/old_desert_well.json');well['placement'][0]['chance']=256;f[D/'worldgen/placed_feature/old_desert_well.json']=well
    plains=read(D/'worldgen/biome/old_plains.json');mountain=deepcopy(plains);mountain.update(temperature=.5,downfall=.3)
    mountain['features'][9]=['relict:old_mountain_trees','relict:old_reeds']
    for n in ['old_plains','old_forest','old_birch_forest','old_desert','old_mountains']:
        p=D/f'worldgen/biome/{n}.json';v=mountain if n=='old_mountains' else read(p)
        t=max(0,min(1,v['temperature']));h=max(0,min(1,v['downfall']));rgb=colors.getpixel((int((1-t)*255),int((1-h*t)*255)))[:3]
        v['effects']['grass_color']=(rgb[0]<<16)|(rgb[1]<<8)|rgb[2]
        v['creature_spawn_probability']=.06
        for category in ['creature','monster']:
            for entry in v['spawners'].get(category,[]):entry['minCount']=1;entry['maxCount']=2
        v['spawn_costs']={e['type']:{'energy_budget':.35,'charge':1.0} for category in ['creature','monster'] for e in v['spawners'].get(category,[])}
        v['features'][3]=list(dict.fromkeys(['relict:old_cavern']+v['features'][3]))
        v['features'][7]=list(dict.fromkeys(v['features'][7]+['relict:old_update_ore']))
        if n=='old_desert':v['features'][9]=list(dict.fromkeys(v['features'][9]+['relict:old_cactus']))
        f[p]=v
    dim=read(D/'dimension/old_world.json');cells=[]
    for t,regions in [([-1,-.05],[([-1,.05],'old_plains'),([.05,.3],'old_forest'),([.3,1],'old_birch_forest')]),([-.05,.25],[([-1,-.25],'old_plains'),([-.25,.25],'old_forest'),([.25,1],'old_birch_forest')]),([.25,1],[([-1,-.12],'old_desert'),([-.12,.45],'old_forest'),([.45,1],'old_birch_forest')])]:
        for h,biome in regions:
            for continents,erosion in [([-2,2],[-.25,1]),([-2,-.22],[-1,-.25])]:
                cells.append({'biome':'relict:'+biome,'parameters':{'temperature':t,'humidity':h,'continentalness':continents,'erosion':erosion,'depth':[-2,2],'weirdness':[-1,1],'offset':0}})
    cells.append({'biome':'relict:old_mountains','parameters':{'temperature':[-1,1],'humidity':[-1,1],'continentalness':[-.22,2],'erosion':[-1,-.25],'depth':[-2,2],'weirdness':[-1,1],'offset':0}})
    dim['generator']['biome_source']['biomes']=cells;f[D/'dimension/old_world.json']=dim
    noise=read(D/'worldgen/noise_settings/old_world.json')
    def mountains(obj):
        if isinstance(obj,dict):
            if obj.get('type')=='minecraft:spline' and obj['spline']['coordinate'].get('noise')=='minecraft:erosion':
                obj['spline']['points']=[{'location':x,'value':v,'derivative':0} for x,v in [(-1,1.65),(-.65,1.5),(-.4,1.12),(-.25,.5),(-.15,.0625),(0,0),(1,0)]]
            else:
                for value in obj.values():mountains(value)
        elif isinstance(obj,list):
            for value in obj:mountains(value)
    for key in ['initial_density_without_jaggedness','final_density']:mountains(noise['noise_router'][key])
    surface={'type':'minecraft:condition','if_true':{'type':'minecraft:biome','biome_is':['relict:old_mountains']},'then_run':{'type':'minecraft:condition','if_true':{'type':'minecraft:y_above','anchor':{'absolute':96},'surface_depth_multiplier':0,'add_stone_depth':False},'then_run':{'type':'minecraft:block','result_state':{'Name':'relict:stone'}}}}
    sequence=noise['surface_rule']['sequence'];sequence[:]=[x for x in sequence if x.get('if_true',{}).get('biome_is')!=['relict:old_mountains']];sequence.insert(-1,surface)
    f[D/'worldgen/noise_settings/old_world.json']=noise
    for n in ['old_cave','old_canyon']:
        p=D/f'worldgen/configured_carver/{n}.json';v=read(p);cfg=v['config']
        if n=='old_cave':cfg['horizontal_radius_multiplier'].update(min_inclusive=1.0,max_exclusive=1.45);cfg['vertical_radius_multiplier'].update(min_inclusive=.9,max_exclusive=1.2);cfg['yScale']={'type':'minecraft:uniform','min_inclusive':.65,'max_exclusive':1.0}
        else:cfg['shape']['horizontal_radius_factor'].update(min_inclusive=.7,max_exclusive=1.0);cfg['shape']['thickness'].update(max=2.0,plateau=.6);cfg['shape']['vertical_radius_default_factor']=.8
        f[p]=v
    return f

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--plan',action='store_true');parser.add_argument('--install',action='store_true');parser.add_argument('--check',action='store_true');args=parser.parse_args()
    files=build()
    if args.plan:
        for p in files:print(p.relative_to(ROOT))
        print('PRODUCTION FILES',len(files));return
    PRE.mkdir(parents=True,exist_ok=True)
    if args.install:
        for p,data in files.items():
            target=BACK/p.relative_to(ROOT)
            if p.exists() and not target.exists():target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,target)
            p.parent.mkdir(parents=True,exist_ok=True)
            if isinstance(data,Image.Image):data.save(p)
            elif isinstance(data,bytes):p.write_bytes(data)
            else:p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
        print('INSTALLED',len(files),'scoped files; backups',BACK)
    if args.check:
        for p,data in files.items():
            if isinstance(data,Image.Image):assert Image.open(p).convert('RGBA').tobytes()==data.tobytes(),p
            elif isinstance(data,bytes):assert p.read_bytes()==data,p
            else:assert read(p)==data,p
        index=read(Path.home()/'.gradle/caches/neoformruntime/assets/indexes/17.json')['objects']
        assert len(SONGS)==len(set(SONGS))==8
        for song in SONGS:assert 'minecraft/sounds/music/game/'+song+'.ogg' in index,song
        assert not any(p.suffix=='.ogg' for p in files),'Never bundle music audio'
        print('J CHECK PASS: exact Alpha pixels, scoped resources, eight equal-weight existing built-in songs; no music audio written.')
    sheet=Image.new('RGBA',(8*112,3*130),(58,64,68,255));draw=ImageDraw.Draw(sheet)
    imgs=[(p,data) for p,data in files.items() if isinstance(data,Image.Image)]
    for i,(p,im) in enumerate(imgs):
        if i>=24:break
        sheet.alpha_composite(im.resize((96,96),Image.Resampling.NEAREST),((i%8)*112+8,(i//8)*130));draw.text(((i%8)*112+2,(i//8)*130+99),p.stem.replace('classic_','')[:18],fill='white')
    sheet.save(PRE/'alpha_assets.png')
    (PRE/'manifest.json').write_text(json.dumps({'alpha_sha1':ALPHA,'tsitems_sha256':TS,'files':[str(p.relative_to(ROOT)) for p in files],'songs':SONGS},indent=2),encoding='utf8')
if __name__=='__main__':main()
