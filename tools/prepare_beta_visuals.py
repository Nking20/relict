"""Beta-1.5 ground and reference-matched early opaque leaves.

Exact historical extraction, not generated/redrawn pixel art. Run LAST after older
resource generators. --preview never writes production; --install backs up changes.
"""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
from hashlib import sha1
import argparse, json, shutil
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/relict';D=ROOT/'src/main/resources/data/relict'
OLD=ROOT/'build/tmp/official_old_textures';PRE=ROOT/'build/tmp/beta-visuals-preview';BACK=ROOT/'build/tmp/beta-visuals-backup'
BETA_SHA1='f5ce1699cd728213c21054fa2f1490d162b002b4'
ALPHA_SHA1='98ce80c7630ccb3bb38687ff98bfd18935d49a57'

def archive_image(jar,name,expected):
    path=OLD/jar
    if sha1(path.read_bytes()).hexdigest()!=expected:raise SystemExit('Historical archive checksum mismatch: '+str(path))
    with ZipFile(path) as z:return Image.open(BytesIO(z.read(name))).convert('RGBA')
def tile(im,x,y):return im.crop((x*16,y*16,x*16+16,y*16+16))
def tint(im,rgb):
    out=im.copy()
    for y in range(im.height):
        for x in range(im.width):
            r,g,b,a=im.getpixel((x,y));out.putpixel((x,y),(r*rgb[0]//255,g*rgb[1]//255,b*rgb[2]//255,a))
    return out
def opaque(im):
    out=Image.new('RGBA',im.size,(0,0,0,255));out.alpha_composite(im);return out
def read(p):return json.loads(p.read_text(encoding='utf8'))

def build():
    atlas=archive_image('minecraft-beta-1.5-client.jar','terrain.png',BETA_SHA1)
    alpha=archive_image('minecraft-alpha-1.0.16.jar','terrain.png',ALPHA_SHA1)
    colors=archive_image('minecraft-beta-1.5-client.jar','misc/grasscolor.png',BETA_SHA1)
    files={}
    for name,x,y in [('grass_block_top',0,0),('dirt',2,0),('grass_block_side',3,0),('grass_block_side_overlay',6,2),('grass_block_snow',4,4),('snow',2,4)]:
        files[A/f'textures/block/{name}.png']=tile(atlas,x,y)
    # The supplied tsitems origin leaf is byte-for-byte the official Alpha fancy
    # leaf. Its cube_all/solid treatment shows transparent black pixels as black.
    # Make that intentional and consistent in inventory too, without depending on
    # another mod's assets or tint callbacks. Birch keeps the historical birch tint.
    files[A/'textures/block/oak_leaves.png']=opaque(tile(alpha,4,3))
    files[A/'textures/block/classic_birch_leaves.png']=opaque(tint(tile(atlas,4,3),(128,167,85)))
    for name in ['oak_leaves','classic_birch_leaves']:
        files[A/f'models/block/{name}.json']={'parent':'minecraft:block/cube_all','render_type':'minecraft:solid','textures':{'all':'relict:block/'+name}}
    files[A/'models/block/grass_block_snow.json']={'parent':'minecraft:block/cube_bottom_top','textures':{'top':'relict:block/snow','bottom':'relict:block/dirt','side':'relict:block/grass_block_snow'}}
    states=read(A/'blockstates/grass_block.json');states['variants']['snowy=true']={'model':'relict:block/grass_block_snow'};files[A/'blockstates/grass_block.json']=states
    palette={}
    for name in ['old_plains','old_forest','old_birch_forest','old_desert']:
        p=D/f'worldgen/biome/{name}.json';v=read(p);temperature=max(0,min(1,v['temperature']));humidity=max(0,min(1,v['downfall']))
        rgb=colors.getpixel((int((1-temperature)*255),int((1-humidity*temperature)*255)))[:3]
        color=(rgb[0]<<16)|(rgb[1]<<8)|rgb[2];v['effects']['grass_color']=color;files[p]=v;palette[name]=f'#{color:06x}'
    reference_match=None
    jar=ROOT/'run/mods/tsitems-1.2.0beta-neoforge-1.21.1.jar'
    if jar.exists():
        with ZipFile(jar) as z:reference=Image.open(BytesIO(z.read('assets/tsitems/textures/block/origin_oak_leaves.png'))).convert('RGBA')
        reference_match=reference.tobytes()==tile(alpha,4,3).tobytes()
        if not reference_match:raise SystemExit('Reference no longer matches the recorded official Alpha leaf')
    return files,{'beta_version':'b1.5','beta_sha1':BETA_SHA1,'alpha_sha1':ALPHA_SHA1,'reference_matches_official_alpha_leaf':reference_match,
                  'leaf_adaptation':'Black-backed fully opaque Alpha oak; Beta leaf pattern with historical birch tint. Untinted solid cube models.',
                  'grass_colors_from_beta_colormap':palette,'owner':'Mojang; no tsitems code or assets copied','targets':[str(p.relative_to(ROOT)).replace('\\','/') for p in files]}

def json_bytes(v):return (json.dumps(v,ensure_ascii=False,indent=2)+'\n').encode('utf8')
def equal(p,v):
    if not p.exists():return False
    if isinstance(v,Image.Image):
        installed=Image.open(p).convert('RGBA');return installed.size==v.size and installed.tobytes()==v.tobytes()
    return read(p)==v
def side(top,overlay,color):
    out=top.copy();out.alpha_composite(tint(overlay,color));return out
def preview(files,manifest):
    PRE.mkdir(parents=True,exist_ok=True)
    names=['grass_block_top','grass_block_side','dirt','oak_leaves','classic_birch_leaves','grass_block_snow']
    old=[];new=[]
    oldcolor=read(D/'worldgen/biome/old_plains.json')['effects']['grass_color'];oldrgb=((oldcolor>>16)&255,(oldcolor>>8)&255,oldcolor&255)
    newcolor=int(manifest['grass_colors_from_beta_colormap']['old_plains'][1:],16);newrgb=((newcolor>>16)&255,(newcolor>>8)&255,newcolor&255)
    oldoverlay=Image.open(A/'textures/block/grass_block_side_overlay.png').convert('RGBA');newoverlay=files[A/'textures/block/grass_block_side_overlay.png']
    for name in names:
        p=A/f'textures/block/{name}.png';before=Image.open(p).convert('RGBA') if p.exists() else Image.new('RGBA',(16,16),(0,0,0,0));after=files[p]
        if name=='grass_block_top':before=tint(before,oldrgb);after=tint(after,newrgb)
        if name=='grass_block_side':before=side(before,oldoverlay,oldrgb);after=side(after,newoverlay,newrgb)
        if name=='oak_leaves' and read(A/'models/block/oak_leaves.json').get('parent')=='minecraft:block/leaves':
            color=read(D/'worldgen/biome/old_plains.json')['effects']['foliage_color'];before=tint(before,((color>>16)&255,(color>>8)&255,color&255))
        old.append(before);new.append(after)
    sheet=Image.new('RGBA',(len(names)*144,352),(95,130,160,255));draw=ImageDraw.Draw(sheet)
    for row,images in enumerate([old,new]):
        draw.text((6,row*176+3),'CURRENT' if row==0 else 'BETA GROUND / REFERENCE LEAVES',fill='white')
        for i,(name,im) in enumerate(zip(names,images)):
            sheet.alpha_composite(im.resize((128,128),Image.Resampling.NEAREST),(i*144+8,row*176+24));draw.text((i*144+3,row*176+156),name,fill='white')
    sheet.save(PRE/'before_after.png')
    tiled=Image.new('RGBA',(96,48),(95,130,160,255))
    for col,name in enumerate(['oak_leaves','classic_birch_leaves']):
        for x in range(3):
            for y in range(3):tiled.alpha_composite(files[A/f'textures/block/{name}.png'],(col*48+x*16,y*16))
    tiled.resize((768,384),Image.Resampling.NEAREST).save(PRE/'leaves_tile3.png')
    for p,v in files.items():
        if isinstance(v,Image.Image):v.save(PRE/p.name)
    (PRE/'manifest.json').write_bytes(json_bytes(manifest))
    print('Preview: '+str(PRE/'before_after.png'))

if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('--plan',action='store_true');parser.add_argument('--preview',action='store_true');parser.add_argument('--install',action='store_true');parser.add_argument('--check',action='store_true');args=parser.parse_args()
    files,manifest=build()
    if args.plan:
        for p in files:print(p.relative_to(ROOT).as_posix())
    if args.preview:preview(files,manifest)
    if args.install:
        changed=0
        for p,v in files.items():
            if equal(p,v):continue
            backup=BACK/p.relative_to(ROOT)
            if p.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,backup)
            p.parent.mkdir(parents=True,exist_ok=True)
            if isinstance(v,Image.Image):v.save(p)
            else:p.write_bytes(json_bytes(v))
            changed+=1
        PRE.mkdir(parents=True,exist_ok=True);(PRE/'manifest.json').write_bytes(json_bytes(manifest));print(f'Installed {changed} changed visual files; backups retained.')
    if args.check:
        for p,v in files.items():
            if not equal(p,v):raise SystemExit('Installed visual differs: '+str(p))
        for name in ['oak_leaves','classic_birch_leaves']:
            assert files[A/f'textures/block/{name}.png'].getchannel('A').getextrema()==(255,255)
            assert files[A/f'models/block/{name}.json']['parent']=='minecraft:block/cube_all'
        print('PASS: exact Beta ground; reference-matched opaque leaves; untinted models; own snowy grass; Beta biome colors.')
