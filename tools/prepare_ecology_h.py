"""Scoped H data update. --plan is read-only; --install preserves backups.

Run after earlier resource generators: those predate mixed forests and seabed strata.
No historical textures are redrawn and no minecraft assets are replaced.
"""
from pathlib import Path
import argparse, copy, json, shutil

ROOT=Path(__file__).resolve().parents[1]
R=ROOT/'src/main/resources';D=R/'data/relict';A=R/'assets/relict'
def read(p):return json.loads(p.read_text(encoding='utf8'))
def build():
    files={}
    def put(p,v):files[p]=json.dumps(v,ensure_ascii=False,indent=2)+'\n'
    put(A/'models/item/classic_birch_sapling.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:block/classic_birch_sapling'}})
    # Keep sapling growth species-specific. Natural forest patches mix both trees.
    put(D/'worldgen/configured_feature/old_woodland_trees.json',{'type':'minecraft:random_selector','config':{
        'features':[{'chance':.25,'feature':{'feature':'relict:classic_birch','placement':[]}}],
        'default':{'feature':'relict:old_oak_variants','placement':[]}}})
    placed=read(D/'worldgen/placed_feature/old_oak.json');placed['feature']='relict:old_woodland_trees';put(D/'worldgen/placed_feature/old_oak.json',placed)
    woodland=copy.deepcopy(placed);woodland['placement'][0]={'type':'minecraft:count','count':12};put(D/'worldgen/placed_feature/old_woodland_trees.json',woodland)
    birch=read(D/'worldgen/placed_feature/classic_birch.json');birch['placement'][0]={'type':'minecraft:count','count':10};put(D/'worldgen/placed_feature/classic_birch.json',birch)
    forest=read(D/'worldgen/biome/old_plains.json');forest.update(temperature=.7,downfall=.7)
    forest['features'][9]=['relict:old_woodland_trees' if v=='relict:old_oak' else v for v in forest['features'][9]]
    put(D/'worldgen/biome/old_forest.json',forest)
    dimension=read(D/'dimension/old_world.json');original=dimension['generator']['biome_source']['biomes'][0]['parameters']
    bands=[('old_plains',[-1,.15],[-1,.05]),('old_forest',[-1,.15],[.05,.3]),
           ('old_birch_forest',[-1,.15],[.3,1]),('old_plains',[.15,.55],[-1,-.35]),
           ('old_forest',[.15,.55],[-.35,.25]),('old_birch_forest',[.15,.55],[.25,1]),
           ('old_desert',[.55,1],[-1,-.25]),('old_forest',[.55,1],[-.25,.45]),
           ('old_birch_forest',[.55,1],[.45,1])]
    dimension['generator']['biome_source']['biomes']=[]
    for biome,temperature,humidity in bands:
        params=copy.deepcopy(original);params.update(temperature=temperature,humidity=humidity)
        dimension['generator']['biome_source']['biomes'].append({'biome':'relict:'+biome,'parameters':params})
    put(D/'dimension/old_world.json',dimension)
    for name in ['brick_pyramid','old_house','old_mineshaft','old_stone_tower','old_stronghold']:
        p=D/f'worldgen/structure/{name}.json';v=read(p)
        if 'relict:old_forest' not in v['biomes']:v['biomes'].append('relict:old_forest')
        if name=='old_mineshaft':v['type']='relict:old_mineshaft';v.pop('mineshaft_type',None)
        put(p,v)
    p=D/'neoforge/biome_modifier/add_cyan_roses.json';v=read(p);v['biomes']=['relict:old_plains','relict:old_forest'];put(p,v)
    # Also permit actual tree trunks to replace our own grasses/flowers. Native
    # leaves are already in #minecraft:leaves; never replace another mod's tag.
    p=R/'data/minecraft/tags/block/replaceable_by_trees.json';v=read(p) if p.exists() else {'replace':False,'values':[]}
    v['values']=list(dict.fromkeys(v['values']+['relict:short_grass','relict:poppy','relict:dandelion','relict:cyan_rose']))
    put(p,v)
    settings=read(D/'worldgen/noise_settings/old_world.json')
    settings['noise_router']['temperature']['xz_scale']=.6
    settings['noise_router']['vegetation']['xz_scale']=.75
    block=lambda name:{'type':'minecraft:block','result_state':{'Name':'relict:'+name}}
    condition=lambda test,rule:{'type':'minecraft:condition','if_true':test,'then_run':rule}
    height=lambda y:{'type':'minecraft:y_above','anchor':{'absolute':y},'surface_depth_multiplier':0,'add_stone_depth':False}
    negate=lambda test:{'type':'minecraft:not','invert':test}
    water={'type':'minecraft:water','offset':0,'surface_depth_multiplier':0,'add_stone_depth':False}
    sediment={'type':'minecraft:sequence','sequence':[
        condition(negate(height(46)),block('stone')),
        condition(height(58),block('sand')),
        condition({'type':'minecraft:noise_threshold','noise':'minecraft:surface','min_threshold':-.2,'max_threshold':.2},block('dirt')),
        block('gravel')]}
    underwater=condition(negate(water),condition({'type':'minecraft:above_preliminary_surface'},
        condition({'type':'minecraft:stone_depth','offset':0,'add_surface_depth':True,'secondary_depth_range':0,'surface_type':'floor'},sediment)))
    seq=settings['surface_rule']['sequence']
    seq[:]=[v for v in seq if not(v.get('if_true',{}).get('type')=='minecraft:not' and v['if_true'].get('invert',{}).get('type')=='minecraft:water')]
    seq.insert(1,underwater);put(D/'worldgen/noise_settings/old_world.json',settings)
    for lang in ['zh_cn','en_us']:
        p=A/f'lang/{lang}.json';v=read(p);v['biome.relict.old_forest']='PRIM森林' if lang=='zh_cn' else 'PRIM Forest';put(p,v)
    return files

if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('--install',action='store_true');parser.add_argument('--plan',action='store_true');args=parser.parse_args()
    files=build()
    for p in files:print(p.relative_to(ROOT).as_posix())
    if args.install:
        for p,text in files.items():
            backup=ROOT/'build/tmp/ecology-h-backup'/p.relative_to(ROOT)
            if p.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,backup)
            p.parent.mkdir(parents=True,exist_ok=True);p.write_text(text,encoding='utf8')
        print(f'Installed {len(files)} scoped data/model files; no full older generator was run.')
