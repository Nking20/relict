#!/usr/bin/env python3
"""Re-export the selected source art and recipes from Mojang's 24w14potato client (not the JAR)."""
from argparse import ArgumentParser
from hashlib import sha1
import json
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources'
MACHINES = ('frying_table','poisonous_potato_cutter','potato_battery','big_brain')
FOODS = ('poisonous_potato_slices','poisonous_potato_sticks','poisonous_potato_chips','poisonous_potato_fries','hash_browns','potato_of_knowledge')
NATIVE_BLOCK_MODELS = (*MACHINES,'frying_table_lit','potato_battery_inverted')
SNAPSHOT_SHA1 = 'b3be1d7926319d4d58f3d8f25d648bf7d1e43970'


def write(name, data):
    path = ROOT / name
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_bytes(data)


def obj(name,data):
    write(name,(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode())


def source(z,name):
    return json.loads(z.read(name))


def model_id(text):
    raw=text.removeprefix('minecraft:')
    if raw in {f'block/{n}' for n in NATIVE_BLOCK_MODELS}:
        return f'relict:{raw}'
    return text


def model(z, section, name):
    data=source(z,f'assets/minecraft/models/{section}/{name}.json')
    if 'parent' in data:
        data['parent']=model_id(data['parent'])
    for key, absolute in data.get('textures',{}).items():
        raw=absolute.removeprefix('minecraft:')
        if not raw.startswith(('block/','item/')):
            continue
        side,base=raw.split('/',1)
        old=f'assets/minecraft/textures/{raw}.png'
        if old not in z.namelist():
            raise ValueError(f'Missing historical texture {old}')
        new=f'{side}/potato_archive/{base}'
        write(f'assets/relict/textures/{new}.png',z.read(old))
        if old+'.mcmeta' in z.namelist():
            write(f'assets/relict/textures/{new}.png.mcmeta',z.read(old+'.mcmeta'))
        data['textures'][key]='relict:'+new
    if name=='poisonous_potato_cutter' and section=='block':
        data['render_type']='minecraft:cutout'
    obj(f'assets/relict/models/{section}/{name}.json',data)


def recipes(z):
    historic=('potone','potato_planks','iron_ingot','poisonous_potato')
    for name in MACHINES:
        native=source(z,f'data/minecraft/recipes/{name}.json')
        for item in native['key'].values():
            key=item.get('item','').removeprefix('minecraft:')
            if key=='poisonous_potato':
                item.clear();item['tag']='relict:potato_cutter_input'
            elif key in historic:
                item['item']='relict:'+key
        native['result']['id']='relict:'+name
        obj(f'data/relict/recipe/{name}.json',native)
    products={'poisonous_potato_chips':'poisonous_potato_slices','poisonous_potato_fries':'poisonous_potato_sticks'}
    for out,raw in products.items():
        for suffix in ('','_from_smoking','_from_campfire_cooking'):
            name=out+suffix
            native=source(z,f'data/minecraft/recipes/{name}.json')
            native['ingredient']['item']='relict:'+raw
            native['result']['id']='relict:'+out
            obj(f'data/relict/recipe/{name}.json',native)
    name='hash_browns_from_campfire_cooking'
    native=source(z,f'data/minecraft/recipes/{name}.json')
    values=[v['item'].replace('minecraft:','relict:',1) for v in native['ingredient']]
    native['ingredient']={'tag':'relict:fryable_potato_peels'}
    native['result']['id']='relict:hash_browns'
    obj(f'data/relict/recipe/{name}.json',native)
    obj('data/relict/tags/item/fryable_potato_peels.json',{'replace':False,'values':values})
    obj('data/relict/tags/item/potato_cutter_input.json',{'replace':False,'values':['relict:poisonous_potato','minecraft:poisonous_potato']})


def crunch(z):
    native='nothingtoseeheremovealong'
    source_event=source(z,f'assets/{native}/sounds.json')['entity.potato.chips']
    sounds=[]
    for entry in source_event['sounds']:
        namespace,_,asset=entry.partition(':')
        assert namespace==native
        remapped='item/potato_archive/'+asset.rsplit('/',1)[-1]
        write(f'assets/relict/sounds/{remapped}.ogg',z.read(f'assets/{native}/sounds/{asset}.ogg'))
        sounds.append('relict:'+remapped)
    file=ROOT/'assets/relict/sounds.json'
    existing=file.read_text(encoding='utf-8')
    entry={'sounds':sounds,'subtitle':'subtitles.relict.potato_chips'}
    old=json.loads(existing).get('item.potato.chips')
    if old is not None:
        assert old==entry
    else:
        text=json.dumps({'item.potato.chips':entry},indent=2)
        file.write_text(existing[:existing.rindex('}')].rstrip()+',\n'+text[2:]+'\n',encoding='utf-8')


def main():
    ap=ArgumentParser(description=__doc__);ap.add_argument('client_jar',type=Path);p=ap.parse_args().client_jar
    assert sha1(p.read_bytes()).hexdigest()==SNAPSHOT_SHA1, 'Not the verified Mojang client archive'
    with ZipFile(p) as z:
        for name in NATIVE_BLOCK_MODELS:
            model(z,'block',name)
        for name in (*MACHINES,*FOODS):
            model(z,'item',name)
        for name in MACHINES:
            data=source(z,f'assets/minecraft/blockstates/{name}.json')
            for variant in data['variants'].values(): variant['model']=model_id(variant['model'])
            obj(f'assets/relict/blockstates/{name}.json',data)
            # The 1.21.1 block table handles the block item; Brain.getDrops adds the XP pod from its tile.
            obj(f'data/relict/loot_table/blocks/{name}.json',{'type':'minecraft:block','pools':[{'rolls':1.0,
                'entries':[{'type':'minecraft:item','name':'relict:'+name}], 'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
        recipes(z)
        crunch(z)


if __name__=='__main__': main()
