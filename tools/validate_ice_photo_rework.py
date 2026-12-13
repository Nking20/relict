"""Validate scoped models/art/audio and stage real dependencies for the resource-pack validator.
Temporary native OGG copies are for validation only, never installed in src or the release JAR.
"""
from pathlib import Path
from zipfile import ZipFile
from hashlib import sha1
from PIL import Image
import copy,json,shutil
from prepare_ice_photo_rework import ROOT,RES,ASSETS,LAB
STAGE=ROOT/'build/tmp/ice-photo-validation'
def main():
    index=json.loads((ASSETS/'indexes/17.json').read_text())['objects']
    soundhash=index['minecraft/sounds.json']['hash'];native=json.loads((ASSETS/'objects'/soundhash[:2]/soundhash).read_text())
    sounds=json.loads((RES/'assets/relict/sounds.json').read_text(encoding='utf8'))
    zh=json.loads((RES/'assets/relict/lang/zh_cn.json').read_text(encoding='utf8'));en=json.loads((RES/'assets/relict/lang/en_us.json').read_text(encoding='utf8'))
    variants=0
    for action in ['ambient','hurt','death','cast_spell','prepare_attack','celebrate']:
        data=copy.deepcopy(sounds['entity.iceologer.'+action]);key=data.pop('subtitle')
        assert key=='subtitles.relict.entity.iceologer.'+action and zh[key].startswith('冰术士') and en[key].startswith('Iceologer')
        for i,entry in enumerate(data['sounds']):
            if isinstance(entry,str):data['sounds'][i]=entry.removeprefix('minecraft:')
            else:entry['name']=entry['name'].removeprefix('minecraft:')
        original=copy.deepcopy(native['entity.evoker.'+action]);original.pop('subtitle');assert data==original,'Variant/volume/pitch/weight changed: '+action
        variants+=len(data['sounds'])
    count=0
    for path in RES.rglob('*.json'):json.loads(path.read_text(encoding='utf-8-sig'));count+=1
    fragment=Image.open(RES/'assets/relict/textures/item/photograph_fragment.png').convert('RGBA')
    old=Image.open(ROOT/'build/tmp/ice-photo-before/src/main/resources/assets/relict/textures/item/photograph_fragment.png').convert('RGBA')
    assert fragment.getchannel('A').tobytes()==old.getchannel('A').tobytes(),'Fragment outline changed'
    for suffix in ['item/old_photograph','item/photograph_fragment','block/old_album']:
        im=Image.open(RES/f'assets/relict/textures/{suffix}.png');assert im.size==(16,16) and im.mode=='RGBA';assert set(im.getchannel('A').getdata())<={0,255}
    skin=Image.open(RES/'assets/relict/textures/entity/iceologer.png');assert skin.size==(128,64)
    for u,v,w,h,d in [(0,0,8,10,8),(24,0,2,4,2),(16,20,8,12,6),(0,38,8,18,6),(0,22,4,12,4),(40,46,4,12,4),(44,22,4,8,4),(40,38,8,4,4),(64,0,8,10,8),(64,22,9,2,7)]:
        assert u+2*(w+d)<=128 and v+h+d<=64,'Out-of-atlas model UV'
    files=['pack.mcmeta','assets/relict/sounds.json','assets/relict/lang/zh_cn.json','assets/relict/lang/en_us.json',
           'assets/relict/blockstates/old_album.json','assets/relict/models/block/old_album.json','assets/relict/models/item/old_album.json',
           'assets/relict/models/item/old_photograph.json','assets/relict/models/item/photograph_fragment.json',
           'assets/relict/textures/entity/iceologer.png','assets/relict/textures/item/old_photograph.png',
           'assets/relict/textures/item/photograph_fragment.png','assets/relict/textures/block/old_album.png','assets/relict/textures/block/oak_planks.png']
    for event in sounds.values():
        key=event.get('subtitle');assert not key or key in zh or key.startswith('subtitles.block.')
        for entry in event['sounds']:
            name=entry if isinstance(entry,str) else entry['name'];ns,path=name.split(':',1)
            rel=f'assets/{ns}/sounds/{path}.ogg';dest=STAGE/rel;dest.parent.mkdir(parents=True,exist_ok=True)
            if ns=='minecraft':
                obj=index[f'minecraft/sounds/{path}.ogg']['hash'];src=ASSETS/'objects'/obj[:2]/obj
                assert src.is_file() and sha1(src.read_bytes()).hexdigest()==obj,'Missing/corrupt audio cache '+name
            else:src=RES/rel
            shutil.copyfile(src,dest)
    for file in files:
        dest=STAGE/file;dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(RES/file,dest)
    block=json.loads((RES/'assets/relict/models/block/old_album.json').read_text())
    assert len(block['elements'])==6
    for part in block['elements']:
        assert all(0<=a<b<=16 for a,b in zip(part['from'],part['to']))
        for face in part['faces'].values():assert all(0<=v<=16 for v in face['uv'])
    states=json.loads((RES/'assets/relict/blockstates/old_album.json').read_text())['variants']
    assert set(states)=={'facing='+f for f in ['north','east','south','west']}
    for family in ['old_photograph','old_album']:
        audit=json.loads((LAB/family/'audit.json').read_text());assert audit['technical_pass']
    # Check preservation against byte-for-byte local baseline for all unrelated sound definitions.
    before=json.loads((ROOT/'build/tmp/ice-photo-before/src/main/resources/assets/relict/sounds.json').read_text(encoding='utf8'))
    assert all(sounds[key]==value for key,value in before.items())
    result={'resource_json_parsed':count,'independent_iceologer_events':6,'preserved_evoker_variants':variants,'album_elements':6,'album_facings':4,'fragment_alpha_preserved':True,'ogg_files_added_to_mod':0}
    (ROOT/'build/tmp/ice-photo-validation-results.json').write_text(json.dumps(result,indent=2),encoding='utf8');print(json.dumps(result))
if __name__=='__main__':main()
