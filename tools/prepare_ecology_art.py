"""Native-grid authoring: four local-workbench candidates per icon plus a UV-aligned Rascal skin.
No image generation service, no resizing illustrations into sprites. Global workbench config is read-only.
"""
from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import importlib.util,json,shutil,random

ROOT=Path(__file__).resolve().parents[1]
LAB=ROOT/'art/texture-lab/ecology'
def recipe(name,palette,designs,canvas):
    result={'name':name,'kind':'item','size':16,'brief':'Native 16x16 transparent sprite; limited palette, top-left highlights.','palette':palette,'candidates':[]}
    for i,design in enumerate(designs):result['candidates'].append({'id':f'candidate_{i+1}','label':design,'design':design,'pixels':[''.join(row) for row in canvas(i)]})
    return result
def dot(grid,x,y,c):
    if 0<=x<16 and 0<=y<16:grid[y][x]=c
def dust(i):
    g=[['.']*16 for _ in range(16)];rng=random.Random(752+i)
    shapes=[[(7,8,5),(5,9,6),(4,10,7),(4,11,8),(3,12,9),(2,13,10),(3,12,11),(4,11,12)],
            [(9,11,4),(8,12,5),(7,11,6),(6,10,7),(5,9,8),(4,8,9),(3,7,10),(2,6,11),(3,5,12)],
            [(4,5,6),(3,7,7),(2,8,8),(3,7,9),(9,11,10),(8,12,11),(9,11,12)],
            [(4,6,3),(3,7,4),(4,6,5),(7,8,7),(6,10,8),(7,11,9),(8,12,10),(9,13,11),(10,12,12)]]
    for lo,hi,y in shapes[i]:
        for x in range(lo,hi+1):dot(g,x,y,'s' if x==hi or y==12 else rng.choice('mmhms'))
    for x,y in [[(3,5),(12,6),(1,11)],[(5,4),(11,9),(7,12)],[(11,6),(3,12),(8,4)],[(8,3),(3,9),(13,7)]][i]:dot(g,x,y,'h')
    return g
def flower(i):
    g=[['.']*16 for _ in range(16)]
    heads=[[(7,5)],[(8,6)],[(5,5),(10,7)],[(8,4)]][i]
    for cx,cy in heads:
        for y in range(cy+2,15):dot(g,cx+(1 if i==1 and y>10 else 0),y,'t')
        for dx,dy in [(-2,0),(-1,-2),(1,-2),(2,0),(0,2)]:
            dot(g,cx+dx,cy+dy,'y');dot(g,cx+dx+1,cy+dy,'l');dot(g,cx+dx,cy+dy+1,'g')
        for x,y in [(cx,cy),(cx+1,cy),(cx,cy+1)]:dot(g,x,y,'c')
        for x,y in [(cx-1,11),(cx-2,10),(cx-3,10),(cx+1,12),(cx+2,11)]:dot(g,x,y,'v')
    return g
def icons():
    home=Path('C:/Users/潘迈杰/.codex/tools/minecraft-pixel-workbench')
    spec=importlib.util.spec_from_file_location('local_pixel_workbench',home/'scripts/workbench.py');mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod)
    cfg=mod.settings();cfg['output_root']=str(LAB);mod.settings=lambda:cfg
    LAB.mkdir(parents=True,exist_ok=True)
    for name,pal,designs,fn,selected,target in [
        ('temporal_dust',{'s':'#665e51','m':'#a59a77','h':'#d1c6a2'},['Loose grain mound','Diagonal scattered trail','Two separated piles','Falling grain plume'],dust,1,'item/temporal_dust.png'),
        ('buttercup',{'t':'#42652e','v':'#6e903d','y':'#e1ad29','l':'#ffe570','g':'#aa7820','c':'#c78c20'},['Five cupped petals','Short curved stem','Twin flowers','Tall star petals'],flower,1,'block/buttercup.png')]:
        data=recipe(name,pal,designs,fn);source=LAB/(name+'.recipe.json');source.write_text(json.dumps(data,indent=2),encoding='utf8')
        out=LAB/(name+'_v2' if name=='temporal_dust' else name)
        if not out.exists():mod.render(source,out,'blockpixel')
        report=json.loads((out/'audit.json').read_text(encoding='utf8'))
        # Audit schema is retained with the source; sprite selection is Codex's visual decision.
        (out/'codex-selection.json').write_text(json.dumps({'selected_by':'Codex','candidate':selected,'reason':'Readable silhouette and restrained historical palette','target':target},indent=2),encoding='utf8')
        dest=ROOT/'src/main/resources/assets/relict/textures'/target;dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(out/f'candidate_{selected}.png',dest)
def skin():
    image = Image.new('RGBA', (64, 64))
    draw = ImageDraw.Draw(image)
    faces = {}

    def cube(name, u, v, w, h, depth, color):
        net = {
            'top': (u + depth, v, w, depth),
            'bottom': (u + depth + w, v, w, depth),
            'west': (u, v + depth, depth, h),
            'front': (u + depth, v + depth, w, h),
            'east': (u + depth + w, v + depth, depth, h),
            'back': (u + 2 * depth + w, v + depth, w, h),
        }
        faces[name] = net
        for (x, y, width, height), shade in zip(net.values(), (1.15, .72, .85, 1., .9, .82)):
            base = tuple(round(channel * shade) for channel in color)
            draw.rectangle((x, y, x + width - 1, y + height - 1), fill=base + (255,))
            for dy in range(height):
                for dx in range(width):
                    tone = (-7, 6, 0, 0, 0)[(dx * 5 + dy * 7 + dx * dy * 3 + x) % 5]
                    if tone:
                        draw.point((x + dx, y + dy), tuple(channel + tone for channel in base) + (255,))

    def pixels(name, face, rows, palette):
        x, y, width, height = faces[name][face]
        assert len(rows) <= height and all(len(row) <= width for row in rows)
        for dy, row in enumerate(rows):
            for dx, symbol in enumerate(row):
                if symbol in palette:
                    draw.point((x + dx, y + dy), palette[symbol])

    cloth = (66, 115, 108)
    cube('head', 0, 0, 8, 7, 7, (165, 135, 97))
    cube('hood', 0, 16, 8, 7, 7, cloth)
    cube('body', 32, 0, 7, 7, 4, (81, 100, 88))
    cube('arm', 32, 16, 3, 8, 3, cloth)
    cube('leg', 48, 16, 3, 6, 3, (95, 85, 67))
    cube('pack', 0, 32, 6, 6, 3, (127, 88, 53))
    cube('nose', 24, 32, 2, 2, 2, (171, 138, 98))
    cube('roll', 0, 43, 6, 2, 3, (143, 121, 71))
    cube('scarf', 18, 42, 6, 2, 4, (58, 103, 96))
    cube('clasp', 34, 37, 2, 2, 1, (183, 142, 77))

    pixels('hood', 'front', (' ++++++ ', '++rrrr++', '+r....r+', ' r....r ',
                            'r......r', 'r......r', 'rr....rr'),
           {'+': '#57877c', 'r': '#35564f', '.': (0, 0, 0, 0)})
    pixels('hood', 'back', ('   h    ', '   h    ', '   h    ', '   h    ',
                           '  h     ', ' h      ', 'ssssssss'), {'h': '#4a7970', 's': '#30534b'})
    pixels('head', 'front', ('ssssssss', ' ssssss ', ' sb  bs ', '  e  e  ',
                            ' h    h ', '   mm   ', '  ssss  '),
           {'s': '#896c4f', 'b': '#694f3d', 'e': '#222b24', 'h': '#b8946a', 'm': '#765742'})
    pixels('body', 'front', (' s   s ', ' s   s ', ' s   s ', ' s   s ',
                            ' s   s ', ' bbbbb ', '  sss  '), {'s': '#5d4835', 'b': '#494437'})
    for face in ('front', 'back', 'east', 'west'):
        pixels('arm', face, ('   ', '   ', '   ', '   ', '   ', 'sss', 'hhh', 'hhh'),
               {'s': '#355a54', 'h': '#a88760'})
        pixels('leg', face, ('   ', '   ', '   ', '   ', 'bbb', 'sss'),
               {'b': '#4e473a', 's': '#383630'})
    pixels('pack', 'back', ('      ', ' hhhh ', 'ffffff', 'ssssss', 's    s', 'ssssss'),
           {'h': '#a47443', 'f': '#986638', 's': '#5d412e'})
    pixels('roll', 'back', (' s  s ', ' s  s '), {'s': '#685436'})
    pixels('scarf', 'front', (' hhhh ', 'ssssss'), {'h': '#518175', 's': '#355951'})

    out = ROOT / 'build/tmp/ecology-art'
    out.mkdir(parents=True, exist_ok=True)
    image.save(out / 'rascal.png')
    preview_rascal(image, faces).save(out / 'rascal-proposal.png')
    return out / 'rascal.png'


def preview_rascal(image, faces):
    """Flat orthographic projections of the model's unanimated texture faces."""
    boxes = [
        ('body', -3.5, 11, -1.5, 7, 7, 4), ('scarf', -3, 10.5, -2.35, 6, 2, 4),
        ('pack', -3, 12.25, 2.5, 6, 6, 3), ('roll', -3, 11.25, 3, 6, 2, 3),
        ('clasp', -1, 14, 5.45, 2, 2, 1), ('head', -4, 4, -4.15, 8, 7, 7),
        ('hood', -4.25, 3.75, -4.4, 8.5, 7.5, 7.5), ('nose', -.85, 8.15, -5.65, 1.7, 1.7, 1.7),
        ('arm', -6.25, 11.5, -1.25, 3, 8, 3), ('arm', 3.25, 11.5, -1.25, 3, 8, 3),
        ('leg', -3.3, 18, -1, 3, 6, 3), ('leg', .3, 18, -1, 3, 6, 3),
    ]
    preview = Image.new('RGBA', (660, 325), '#242c2c')
    draw = ImageDraw.Draw(preview)
    for anchor, label in ((110, 'Front'), (330, 'Side'), (550, 'Back')):
        draw.text((anchor - 17, 17), label, fill='#d0ddd7')
        draw.line((anchor - 69, 287, anchor + 69, 287), fill='#47544f')
        projections = []
        for name, x, y, z, w, h, depth in boxes:
            if label == 'Front':
                face, horizontal, size, distance = 'front', x, w, z
            elif label == 'Side':
                face, horizontal, size, distance = 'east', -z-depth, depth, -x-w
            else:
                face, horizontal, size, distance = 'back', -x-w, w, -z-depth
            u, v, width, height = faces[name][face]
            tile = image.crop((u, v, u + width, v + height))
            tile = tile.resize((round(size * 10), round(h * 10)), Image.Resampling.NEAREST)
            projections.append((distance, tile, (anchor + round(horizontal * 10), 45 + round(y * 10))))
        for _, tile, position in sorted(projections, key=lambda entry: entry[0], reverse=True):
            preview.alpha_composite(tile, position)
    return preview
if __name__=='__main__':
    icons();skin();print('Native candidates and Rascal proposal prepared; Rascal skin remains in build/tmp until preview review.')
