"""Native-grid authoring and scoped resource generation; --apply installs reviewed proposals.
Original model/assets are preserved in build/tmp/ice-photo-before. No third-party artwork is copied.
"""
from pathlib import Path
from PIL import Image,ImageDraw
import argparse,copy,importlib.util,json,shutil
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';LAB=ROOT/'art/texture-lab/ice-photo'
ASSETS=Path('C:/Users/潘迈杰/.gradle/caches/neoformruntime/assets')
PAL={'w':'#e5d7ae','p':'#cfc09a','e':'#a89a79','s':'#bcb594','m':'#8e927b','t':'#686e5b','b':'#6b5036','d':'#403729','h':'#98754c','l':'#c1a074'}
def photograph(i):
    im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
    shapes=[(1,2,14,13),(3,1,12,14),(2,2,14,14),(1,1,14,14)];box=shapes[i]
    d.rectangle(box,fill=PAL['e']);x,y,r,b=box;d.rectangle((x,y,r-1,b-1),fill=PAL['w'])
    d.rectangle((x+2,y+2,r-2,b-3),fill=PAL['s'])
    d.polygon([(x+2,b-4),(x+5,y+4),(x+7,y+6),(r-2,y+3),(r-2,b-3)],fill=PAL['m'])
    if i in [0,3]:
        d.line((x+4,b-4,x+4,y+4),fill=PAL['b']);d.rectangle((x+3,y+3,x+5,y+5),fill=PAL['t'])
    elif i==1:d.rectangle((x+3,y+5,x+4,b-4),fill=PAL['t'])
    else:d.line((x+3,y+6,r-3,y+4),fill=PAL['t'])
    d.line((x+1,b-1,r-2,b-1),fill=PAL['p']);d.point((r,y),fill=(0,0,0,0));d.point((x,b),fill=(0,0,0,0))
    if i==2:d.polygon([(x,y),(x+2,y),(x,y+2)],fill=(0,0,0,0))
    if i==3:d.polygon([(r-2,y),(r,y),(r,y+2)],fill=PAL['p'])
    return im
def album(i):
    im=Image.new('RGBA',(16,16),PAL['b']);d=ImageDraw.Draw(im)
    for y in [1,6,11]:d.line((0,y,15,y),fill=PAL['d'])
    inset=[2,3,2,1][i];d.rectangle((inset,inset,15-inset,15-inset),fill=PAL['w'])
    d.rectangle((inset+1,inset+1,14-inset,14-inset),fill=PAL['s'])
    d.polygon([(inset+1,12-inset),(7,6),(10,9),(13-inset,5),(14-inset,14-inset),(inset+1,14-inset)],fill=PAL['m'])
    d.line((5,11,5,6),fill=PAL['b']);d.rectangle((4,5,6,7),fill=PAL['t'])
    d.line((0,0,15,0),fill=PAL['l']);d.line((0,0,0,15),fill=PAL['h']);d.line((1,15,15,15),fill=PAL['d']);d.line((15,1,15,15),fill=PAL['d'])
    if i==1:d.rectangle((6,13,9,14),fill=PAL['p'])
    if i==2:d.point((2,2),fill=PAL['e']);d.point((13,12),fill=PAL['e'])
    if i==3:d.line((1,1,14,1),fill=PAL['p'])
    return im
def grid(image):
    reverse={tuple(bytes.fromhex(v[1:])):k for k,v in PAL.items()}
    return [''.join('.' if image.getpixel((x,y))[3]==0 else reverse[image.getpixel((x,y))[:3]] for x in range(16)) for y in range(16)]
def candidates():
    path=Path('C:/Users/潘迈杰/.codex/tools/minecraft-pixel-workbench')
    spec=importlib.util.spec_from_file_location('pixel_workbench',path/'scripts/workbench.py');wb=importlib.util.module_from_spec(spec);spec.loader.exec_module(wb)
    cfg=wb.settings();cfg['output_root']=str(LAB);wb.settings=lambda:cfg;LAB.mkdir(parents=True,exist_ok=True)
    for name,fn,kind,designs in [('old_photograph',photograph,'item',['Landscape print','Portrait print','Torn corner print','Folded corner print']),('old_album',album,'block',['Broad wooden rim','Inset caption rim','Worn inset frame','Thin paper surround'])]:
        recipe={'name':name,'kind':kind,'size':16,'brief':'Native 16px faded old-world landscape, warm paper, simple old wood; no text or modern UI','palette':PAL,'candidates':[{'id':str(i+1),'label':designs[i],'design':designs[i],'pixels':grid(fn(i))} for i in range(4)]}
        src=LAB/(name+'.recipe.json');src.write_text(json.dumps(recipe,indent=2),encoding='utf8');out=LAB/name
        if not out.exists():wb.render(src,out,'blockpixel')
        (out/'codex-selection.json').write_text(json.dumps({'selected_by':'Codex','candidate':1,'reason':'Broad readable landscape, warm paper and restrained frame; matches the paired asset.'},indent=2),encoding='utf8')
def skin():
    im=Image.new('RGBA',(128,64));d=ImageDraw.Draw(im)
    def cube(u,v,w,h,z,color):
        for (x,y,ww,hh),f in zip([(u+z,v,w,z),(u+z+w,v,w,z),(u,v+z,z,h),(u+z,v+z,w,h),(u+z+w,v+z,z,h),(u+2*z+w,v+z,w,h)],[1.12,.82,.82,1,.9,.78]):
            d.rectangle((x,y,x+ww-1,y+hh-1),fill=tuple(min(255,round(c*f)) for c in color)+(255,))
    cube(0,0,8,10,8,(132,143,144));cube(24,0,2,4,2,(111,127,130))
    cube(16,20,8,12,6,(60,91,125));cube(0,38,8,18,6,(44,66,101))
    cube(0,22,4,12,4,(66,82,101));cube(40,46,4,12,4,(49,79,116))
    cube(44,22,4,8,4,(49,79,116));cube(40,38,8,4,4,(49,79,116))
    cube(64,0,8,10,8,(29,50,85));cube(64,22,9,2,7,(116,148,166))
    # Eye sockets/brow, long nose and open hood. No emissive eye layer.
    d.rectangle((9,12,14,12),fill='#46585b');d.point((11,13),fill='#596a6b');d.point((12,13),fill='#596a6b')
    d.rectangle((9,13,10,14),fill='#d0c6b1');d.rectangle((13,13,14,14),fill='#d0c6b1');d.point((10,14),fill='#793f3d');d.point((13,14),fill='#793f3d')
    d.line((10,17,13,17),fill='#59656a');d.rectangle((73,11,78,17),fill=(0,0,0,0))
    d.line((72,10,79,10),fill='#89a3b7');d.line((72,11,72,17),fill='#708caa');d.line((79,11,79,17),fill='#607a9a')
    # Readable coat front seam, light cuffs and hem; large clusters rather than random noise.
    d.line((9,45,9,60),fill='#9db6c3');d.line((10,45,10,60),fill='#26374e');d.line((6,60,13,60),fill='#7899b2')
    d.line((7,46,7,58),fill='#3b5278');d.line((12,46,12,58),fill='#253952')
    d.rectangle((44,58,47,59),fill='#9ab3bf');d.rectangle((44,60,47,61),fill='#839498')
    d.rectangle((48,31,51,32),fill='#9ab3bf');d.rectangle((48,33,51,33),fill='#839498')
    d.rectangle((4,35,7,37),fill='#293642');im.save(LAB/'iceologer.png')
    return im
def proposal(im):
    # UV-based orthographic proposal, not a Minecraft render.
    board=Image.new('RGBA',(660,330),'#cbd3d8');d=ImageDraw.Draw(board)
    for origin,side,label in [(45,False,'Front / idle'),(265,True,'Side'),(485,False,'Back')]:
        x,y=origin,45;scale=7
        def face(rect,px,py):
            patch=im.crop(rect);board.alpha_composite(patch.resize((patch.width*scale,patch.height*scale),Image.Resampling.NEAREST),(x+px*scale,y+py*scale))
        d.text((x,15),label,fill='#26394f')
        if side:
            face((0,8,8,18),1,0);face((64,8,72,18),1,0);face((0,44,6,62),2,10);face((0,26,4,38),3,22)
        else:
            back=label=='Back';face((24,8,32,18) if back else (8,8,16,18),1,0)
            face((88,8,96,18) if back else (72,8,80,18),1,0)
            if not back:face((26,2,28,6),4,7)
            face((20,44,28,62) if back else (6,44,14,62),1,10)
            face((4,26,8,38),1,22);face((4,26,8,38),5,22)
            if not back:
                face((48,26,52,34),-3,11);face((48,26,52,34),9,11);face((44,42,52,46),1,14)
    board.convert('RGB').save(LAB/'iceologer-proposal.png')
    photo=photograph(0);al=album(0);sheet=Image.new('RGBA',(760,260),'#d7d3c9');dd=ImageDraw.Draw(sheet)
    for x,label,img in [(20,'Photograph',photo),(270,'Album front',al),(520,'Existing fragment outline',fragment(photo))]:
        dd.text((x,10),label,fill='#42372b');sheet.alpha_composite(img.resize((224,224),Image.Resampling.NEAREST),(x,30))
    sheet.convert('RGB').save(LAB/'photo-family-proposal.png')
def fragment(photo):
    old=Image.open(ROOT/'build/tmp/ice-photo-before/src/main/resources/assets/relict/textures/item/photograph_fragment.png').convert('RGBA')
    out=old.copy()
    for y in range(16):
        for x in range(16):
            if old.getpixel((x,y))[3]:out.putpixel((x,y),photo.getpixel((min(12,max(3,x)),min(11,max(4,y)))))
    return out
def jsons():
    index=json.loads((ASSETS/'indexes/17.json').read_text());h=index['objects']['minecraft/sounds.json']['hash'];native=json.loads((ASSETS/'objects'/h[:2]/h).read_text())
    path=RES/'assets/relict/sounds.json';sounds=json.loads(path.read_text(encoding='utf8'))
    actions=['ambient','hurt','death','cast_spell','prepare_attack','celebrate']
    for action in actions:
        data=copy.deepcopy(native['entity.evoker.'+action]);data['subtitle']='subtitles.relict.entity.iceologer.'+action
        for i,entry in enumerate(data['sounds']):
            if isinstance(entry,str):data['sounds'][i]='minecraft:'+entry
            else:entry['name']='minecraft:'+entry['name'] if ':' not in entry['name'] else entry['name']
        sounds['entity.iceologer.'+action]=data
    out={path:sounds}
    for lang in ['zh_cn','en_us']:
        path=RES/f'assets/relict/lang/{lang}.json';data=json.loads(path.read_text(encoding='utf8'));cn=lang=='zh_cn'
        for action,zh,en in zip(actions,['冰术士低语','冰术士受伤','冰术士死亡','冰术士施法','冰术士准备施法','冰术士庆祝'],['Iceologer murmurs','Iceologer hurts','Iceologer dies','Iceologer casts a spell','Iceologer prepares a spell','Iceologer celebrates']):data['subtitles.relict.entity.iceologer.'+action]=zh if cn else en
        for key,zh,en in [('preparing','正在寻找安全落点……','Finding a safe landing…'),('unsafe','附近没有安全落点，传送已取消。','No safe landing nearby. Travel cancelled.'),('cooldown','请稍等片刻再使用照片。','Wait a moment before using the photograph again.'),('cancelled','你已离开相册，传送已取消。','You moved away from the album. Travel cancelled.'),('timeout','目标区块暂未就绪，请稍后重试。','Destination chunks are not ready. Please try again shortly.')]:data['message.relict.travel.'+key]=zh if cn else en
        out[path]=data
    # Keep the old full-block collision envelope, with a visibly recessed photo and four functional wood rails.
    def box(a,b,texture,front=None):
        uv={'north':[a[0],16-b[1],b[0],16-a[1]],'south':[a[0],16-b[1],b[0],16-a[1]],
            'east':[a[2],16-b[1],b[2],16-a[1]],'west':[a[2],16-b[1],b[2],16-a[1]],
            'up':[a[0],a[2],b[0],b[2]],'down':[a[0],a[2],b[0],b[2]]}
        faces={f:{'texture':'#'+texture,'uv':uv[f]} for f in uv}
        if front:faces['north']={'texture':'#photo','uv':[2,2,14,14]}
        return {'from':a,'to':b,'faces':faces}
    model={'parent':'minecraft:block/block','textures':{'wood':'relict:block/oak_planks','photo':'relict:block/old_album','particle':'relict:block/oak_planks'},'elements':[
        box([0,0,1],[16,16,16],'wood'),box([2,2,.5],[14,14,1],'wood',True),
        box([0,0,0],[16,2,1],'wood'),box([0,14,0],[16,16,1],'wood'),box([0,2,0],[2,14,1],'wood'),box([14,2,0],[16,14,1],'wood')]}
    out[RES/'assets/relict/models/block/old_album.json']=model
    out[RES/'assets/relict/models/item/old_album.json']={'parent':'relict:block/old_album'}
    out[RES/'assets/relict/blockstates/old_album.json']={'variants':{f'facing={f}':{'model':'relict:block/old_album',**({'y':r} if r else {})} for f,r in [('north',0),('east',90),('south',180),('west',270)]}}
    return out
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--apply',action='store_true');args=parser.parse_args()
    candidates();im=skin();proposal(im);resources=jsons()
    if args.apply:
        for path,data in resources.items():path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
        for source,target in [(LAB/'iceologer.png','entity/iceologer.png'),(LAB/'old_photograph/1.png','item/old_photograph.png'),(LAB/'old_album/1.png','block/old_album.png')]:shutil.copyfile(source,RES/'assets/relict/textures'/target)
        fragment(photograph(0)).save(RES/'assets/relict/textures/item/photograph_fragment.png')
        (LAB/'installed-files.json').write_text(json.dumps([str(p.relative_to(ROOT)) for p in resources],indent=2),encoding='utf8')
    print('Proposals ready; '+('installed scoped assets.' if args.apply else 'production assets unchanged.'))
if __name__=='__main__':main()
