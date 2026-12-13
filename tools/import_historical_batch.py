"""Import historical Mojang pixels without recolouring, with archive hashes and a labelled audit."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile
from hashlib import sha1
import tarfile
import argparse
import json
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'build/tmp/official_old_textures'
OUT=ROOT/'src/main/resources/assets/relict/textures'

def png(data): return Image.open(BytesIO(data)).convert('RGBA')
def tile(image,x,y): return image.crop((16*x,16*y,16*x+16,16*y+16))
def atlas_preview(image,name):
    preview=Image.new('RGBA',(16*48,16*60),'#37404d');draw=ImageDraw.Draw(preview)
    for y in range(16):
        for x in range(16):
            preview.alpha_composite(tile(image,x,y).resize((32,32),Image.Resampling.NEAREST),(x*48+8,y*60))
            draw.text((x*48+4,y*60+34),f'{x},{y}',fill='white')
    preview.save(ROOT/'build/tmp'/name)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--preview',action='store_true');args=parser.parse_args()
    expected={'minecraft-classic-client.jar':'7ba9e63aec8a15a99ecd47900c848cdce8a51a03',
              'minecraft-1.0-client.jar':'b679fea27f2284836202e9365e13a82552092e5d',
              'minecraft-12w21a-client.jar':'e755423a04b0efde01e035a9d651acadeba0aef9'}
    for name,digest in expected.items():
        if sha1((OLD/name).read_bytes()).hexdigest()!=digest: raise SystemExit(f'Archive mismatch: {name}')
    infdev_digest=json.loads((OLD/'inf-20100618.json').read_text(encoding='utf8'))['downloads']['client']['sha1']
    if sha1((OLD/'minecraft-infdev-client.jar').read_bytes()).hexdigest()!=infdev_digest:raise SystemExit('Infdev archive mismatch')
    if sha1((OLD/'minecraft-pi-0.1.1.tar.gz').read_bytes()).hexdigest()!='f3911003dd607edfa4c8801096d860b5f9ad3802':raise SystemExit('Pi archive mismatch')
    with tarfile.open(OLD/'minecraft-pi-0.1.1.tar.gz') as archive:
        pi=png(archive.extractfile('mcpi/data/images/terrain.png').read())
    with ZipFile(OLD/'minecraft-12w21a-client.jar') as archive:
        items=png(archive.read('gui/items.png'));terrain=png(archive.read('terrain.png'))
    atlas_preview(pi,'historical-pi-atlas.png');atlas_preview(items,'historical-ruby-items.png');atlas_preview(terrain,'historical-ruby-ores.png')
    if args.preview:return
    images={
        'block/cyan_rose.png':tile(pi,12,0),
        'block/nether_reactor_core.png':tile(pi,10,14),
        'block/nether_reactor_core_active.png':tile(pi,9,14),
        'block/nether_reactor_core_spent.png':tile(pi,8,14),
        'block/glowing_obsidian.png':tile(pi,10,13),
        'item/ruby.png':tile(items,10,10),
        'block/ruby_ore.png':tile(terrain,11,10),
    }
    with ZipFile(OLD/'minecraft-classic-client.jar') as archive:images['entity/classic_human.png']=png(archive.read('char.png'))
    with ZipFile(OLD/'minecraft-infdev-client.jar') as archive:images['block/infdev_bricks.png']=tile(png(archive.read('terrain.png')),7,0)
    with ZipFile(OLD/'minecraft-1.0-client.jar') as archive:
        images['entity/old_zombie_pigman.png']=png(archive.read('mob/pigzombie.png'))
        atlas=png(archive.read('terrain.png'))
        for name,xy in {'old_netherrack':(7,6),'old_oak_door_top':(1,5),'old_oak_door_bottom':(1,6)}.items():images[f'block/{name}.png']=tile(atlas,*xy)
    for relative,image in images.items():
        path=OUT/relative;path.parent.mkdir(parents=True,exist_ok=True)
        if path.exists() and png(path.read_bytes()).tobytes()!=image.tobytes():raise SystemExit(f'Refusing differing existing texture: {path}')
        image.save(path)
        assert png(path.read_bytes()).tobytes()==image.tobytes()
        print(f'ORIGINAL {relative} {image.width}x{image.height}')
    print('Pi archive SHA1',sha1((OLD/'minecraft-pi-0.1.1.tar.gz').read_bytes()).hexdigest())

if __name__=='__main__':main()
