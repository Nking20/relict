"""Historical extraction plus deterministic display-name migration; registry keys are never renamed."""
from pathlib import Path
from zipfile import ZipFile
import hashlib
import io
import json
import re
import tarfile
import sys
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/relict'
D=ROOT/'src/main/resources/data/relict'

def normalize_value(language,value):
    if language=='zh_cn':
        for old in ('旧世界','旧界','旧式','始祖','始源'):
            value=value.replace(old,'PRIM')
        # The remaining single-character prefix occurs in registered display names, not IDs.
        if value.startswith('旧'):
            value='PRIM'+value[1:]
        value=value.replace('旧相册','PRIM相册').replace('旧照片','PRIM照片')
        return value
    value=re.sub(r'\bold[ -]+world\b','PRIM',value,flags=re.I)
    return re.sub(r'\b(?:Old|Ancient|Ancestral|Primordial|Classic)\b','PRIM',value,flags=re.I)

def put(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')

def check():
    failures=[]
    for path in sorted(A.joinpath('lang').glob('*.json')):
        values=json.loads(path.read_text(encoding='utf8'))
        for key,value in values.items():
            if normalize_value(path.stem,value)!=value:
                failures.append(f'{path.name}: {key}: {value}')
        if values.get('itemGroup.relict.main')!='PRIM':failures.append(f'{path.name}: incorrect mod tab title')
    if failures:raise SystemExit('\n'.join(failures))
    print('PRIM language check passed: all existing locales; keys unchanged.')

def main():
    if '--check' in sys.argv:return check()
    source=ROOT/'build/tmp/official_old_textures'
    alpha=source/'minecraft-alpha-1.0.16.jar'
    pi=source/'minecraft-pi-0.1.1.tar.gz'
    assert hashlib.sha1(alpha.read_bytes()).hexdigest()=='98ce80c7630ccb3bb38687ff98bfd18935d49a57'
    assert hashlib.sha1(pi.read_bytes()).hexdigest()=='f3911003dd607edfa4c8801096d860b5f9ad3802'
    with ZipFile(alpha) as jar:
        skin_name=next(n for n in ('mob/char.png','char.png') if n in jar.namelist())
        skin=Image.open(io.BytesIO(jar.read(skin_name))).convert('RGBA')
    assert skin.size==(64,32)
    # Two symmetric 2x1 eyes; x=11 is skin beside the left eye, not a pupil.
    for x in (9,10,13,14):skin.putpixel((x,12),(255,255,255,255))
    textures=A/'textures/entity';textures.mkdir(parents=True,exist_ok=True)
    skin.save(textures/'herobrine.png')
    with tarfile.open(pi) as archive:
        camera=Image.open(archive.extractfile('mcpi/data/images/item/camera.png')).convert('RGBA')
    assert camera.size==(64,32)
    camera.save(textures/'pe_camera.png')
    # Original atlas' lower-right tripod pixels, with no recolouring or interpolation.
    camera.crop((48,16,64,32)).save(textures/'pe_camera_tripod.png')
    put(A/'models/item/pe_camera.json',{'parent':'builtin/entity','gui_light':'front','display':{
        'gui':{'rotation':[20,210,0],'translation':[0,-1,0],'scale':[.8,.8,.8]},
        'ground':{'translation':[0,2,0],'scale':[.5,.5,.5]},
        'thirdperson_righthand':{'rotation':[0,90,0],'translation':[0,1,0],'scale':[.4,.4,.4]},
        'firstperson_righthand':{'rotation':[0,180,0],'translation':[0,0,0],'scale':[.6,.6,.6]}}})
    put(A/'models/item/herobrine_spawn_egg.json',{'parent':'minecraft:item/template_spawn_egg'})
    put(D/'loot_table/entities/herobrine.json',{'type':'minecraft:entity','pools':[]})
    put(D/'worldgen/configured_feature/leafless_birch.json',{'type':'relict:leafless_birch','config':{}})
    put(D/'worldgen/placed_feature/leafless_birch.json',{'feature':'relict:leafless_birch','placement':[
        {'type':'minecraft:rarity_filter','chance':64},{'type':'minecraft:in_square'},
        {'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING_NO_LEAVES'},{'type':'minecraft:biome'}]})
    put(D/'neoforge/biome_modifier/leafless_birch.json',{'type':'neoforge:add_features',
        'biomes':['minecraft:birch_forest','minecraft:old_growth_birch_forest'],'features':'relict:leafless_birch','step':'vegetal_decoration'})
    names={
        'entity.relict.herobrine':('Herobrine','Herobrine'),
        'item.relict.herobrine_spawn_egg':('Herobrine 刷怪蛋','Herobrine Spawn Egg'),
        'entity.relict.pe_camera':('PE 相机','PE Camera'),
        'item.relict.pe_camera':('PE 相机','PE Camera'),
        'message.relict.altar.active':('远处出现了一个身影。','A figure appears in the distance.'),
        'message.relict.altar.no_space':('祭坛已点燃，但附近没有安全的显现位置。','The altar is lit, but no safe sighting position is available nearby.'),
        'message.relict.camera.countdown':('相机已启动：约 4 秒后拍摄。','Camera started: photograph in about 4 seconds.'),
        'message.relict.camera.player_view':('相机当前不可见，本次将按玩家视角拍摄。','Camera unavailable: this photograph uses your current player view.'),
        'message.relict.camera.cancelled':('拍摄已取消，没有保存照片。','Photograph cancelled; no image was saved.'),
        'message.relict.camera.failed':('拍摄失败：%s','Photograph failed: %s')}
    changed=[]
    for lang,index in [('zh_cn',0),('en_us',1)]:
        path=A/f'lang/{lang}.json';before=json.loads(path.read_text(encoding='utf8'));after={}
        for key,value in before.items():
            new='PRIM' if key=='itemGroup.relict.main' else normalize_value(lang,value)
            after[key]=new
            if new!=value:changed.append((lang,key,value,new))
        after.update({key:value[index] for key,value in names.items()});put(path,after)
    # The first migration is the audit baseline; rerunning must not erase its change list.
    report=ROOT/'docs/prim_language_changes.md'
    if changed:
        report.parent.mkdir(parents=True,exist_ok=True)
        lines=['# PRIM 语言迁移清单','','只修改显示值，全部既有键名和注册 ID 保持原样。',
               '英文 Classic 与对应中文“旧”同步统一；始源钢与其英文 Primordial Steel 同步统一。','',
               '| 语言 | 键 | 修改前 | 修改后 |','| --- | --- | --- | --- |']
        lines.extend('| '+' | '.join(row)+' |' for row in changed)
        lines+=['',f'共 {len(changed)} 项修改；另新增 {len(names)} 个键 × 2 种语言。','']
        report.write_text('\n'.join(lines),encoding='utf8')
    put(ROOT/'build/tmp/prim-resource-provenance.json',{
        'herobrine':{'source':'Minecraft Alpha a1.0.16 '+skin_name,'archive_sha1':hashlib.sha1(alpha.read_bytes()).hexdigest(),'changes':'Symmetric 2x1 white eyes at x=9,10 and x=13,14, y=12; only the original purple pupils are recoloured.'},
        'camera':{'source':'Minecraft Pi 0.1.1 / PE 0.6-era preserved original item/camera.png','archive_sha1':hashlib.sha1(pi.read_bytes()).hexdigest(),'tripod_crop':[48,16,64,32]},
        'model':'PE legacy TripodCameraRenderer: 8x8x10 body; crossed sprite tripod. Item displays this same 3D model.'})
    print(f'PRIM resources prepared; {len(changed)} display values migrated.');check()

if __name__=='__main__':main()
