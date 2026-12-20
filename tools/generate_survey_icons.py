"""Build original Relict pins and adapt Mojang's Minecraft Java 1.6.4 map_empty.png.
Usage: python tools/generate_survey_icons.py path/to/official-1.6.4-client.jar
Requires Pillow. Official metadata:
https://piston-meta.mojang.com/v1/packages/b71bae449192fbbe1582ff32fb3765edf0b9b0a8/1.6.4.json
Client:
https://launcher.mojang.com/v1/objects/1703704407101cf72bd88e68579e3696ce733ecd/client.jar
The original paper, outline and colors remain; five inner pixels become a teal route.
"""
import hashlib, io, sys, zipfile
from pathlib import Path
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/relict/textures'
PINS={
'album':('3..33..3',' .3....3.','3......3','3.3..3.3','3......3','.333333.','..3333..','........'),
'old_village':('..1..1..','.111111.','11111111','11.11.11','11.11.11','11111111','........','........'),
'notch_manor':('1......1','11....11','111..111','11111111','1.1111.1','111..111','11111111','........'),
'brick_pyramid':('...22...','..2222..','..2..2..','.222222.','.22..22.','22222222','........','........'),
'old_desert_temple':('1......1','11....11','11111111','11222211','12211221','111..111','11111111','........'),
'classic_jungle_temple':('..4444..','..1111..','.411114.','.111111.','411..114','11111111','........','........'),
'old_stone_tower':('..1.1.1.','..11111.','...111..','...1.1..','...111..','...1.1..','...111..','........'),
'lumber_mill':('....4...','...444..','..44444.','1...2...','12122222','11111111','12122222','........'),
'rail_depot':('..5..5..','..5555..','..5..5..','..5555..','..5..5..','..5555..','..5..5..','........'),
'coast_light':('..1111..','...22...','....1...','...222..','...111..','...222..','..5555..','........'),
'moai':('..111...','..1111..','..11111.','..11....','..1111..','..111...','.11111..','........'),
'dolmen':('........','.111111.','11111111','.1....1.','.1....1.','.11..11.','.....4..','........'),
'sphinx':('..11....','.1111...','..11....','..1111..','.111111.','111.1111','11111111','........'),
'shadow_lodge':('.222222.','22222222','21122112','21122112','22222222','22.22.22','.222222.','........'),
'human_manor':('...22...','..2222..','.222222.','22222222','21.22.12','222..222','22222222','........'),
'human_hamlet':('.2...2..','222.222.','2.2.2.2.','222.222.','...22...','..222...','..2.2...','........'),
'human_mining_house':('..5555..','..5..5..','....5...','...5....','..5...2.','.5...222','.....2.2','........'),
'gobekli_tepe':('11111111','..1..1..','..1..1..','..1..1..','..1..1..','.111111.','........','........'),
'sun_gate':('...22...','.222222.','.2....2.','.2....2.','.2....2.','.22..22.','........','........'),
'stonehenge':('........','111..111','1.1..1.1','1.1..1.1','1.1..1.1','........','........','........'),
'obelisk':('...11...','...111..','...111..','...111..','...111..','...111..','..11111.','........'),
'tiwanaku_sun_gate':('..2222..','.221122.','22111122','22....22','22....22','22....22','........','........'),
'newgrange':('........','...44...','.444444.','44444444','111..111','111..111','11....11','........'),
'petra':('...22...','.222222.','22.22.22','22.22.22','22222222','22.22.22','222..222','........'),
'great_zimbabwe':('..1111..','.1...2.1','1...2221','1...2221','1...2221','.1....1.','..1111..','........'),
'nan_madol':('..5555..','111.1111','1.1.1..1','111.1111','55555555','111.1111','1.1.1..1','111.1111'),
}
PALETTE={'1':(231,211,157),'2':(212,144,85),'3':(202,139,221),'4':(103,168,111),'5':(158,197,211)}
def pins(kinds=None):
    for kind,shape in PINS.items():
        if kinds is not None and kind not in kinds:
            continue
        mask={(x,y):PALETTE[k] for y,row in enumerate(shape) for x,k in enumerate(row.strip()) if k in PALETTE}
        image=Image.new('RGBA',(10,10))
        for x,y in mask:
            for dx,dy in ((0,0),(-1,0),(1,0),(0,-1),(0,1)):
                image.putpixel((x+1+dx,y+1+dy),(49,42,34,255))
        for (x,y),rgb in mask.items():
            image.putpixel((x+1,y+1),(*rgb,255))
        image.save(ROOT/'map/decorations'/f'survey_{kind}.png')
def item(client):
    assert hashlib.sha1(Path(client).read_bytes()).hexdigest()=='1703704407101cf72bd88e68579e3696ce733ecd'
    with zipfile.ZipFile(client) as archive:
        raw=archive.read('assets/minecraft/textures/items/map_empty.png')
        img=Image.open(io.BytesIO(raw)).convert('RGBA')
    assert img.size==(16,16)
    for x,y in ((6,9),(7,8),(8,8),(9,7),(10,7)):
        assert img.getpixel((x,y))[3]==255
        img.putpixel((x,y),(55,109,101,255))
    img.save(ROOT/'item/old_world_map.png')
if __name__=='__main__':
    item(sys.argv[1])
    pins()
