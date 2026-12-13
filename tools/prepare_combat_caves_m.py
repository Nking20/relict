"""M: owned blocking displays, +30% spawn controls, and exact Beta cave port."""
import argparse,json,math,re,shutil
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
REF=ROOT/'build/tmp/blocking-m-reference/decompiled'
BASE=ROOT/'src/main/resources'

def cave_source():
    bodies=[]
    for old,new in [('aad','LegacyCaveWorker'),('nj','LegacyRavineWorker')]:
        s=(REF/(old+'.java')).read_text().replace('import java.util.Random;','')
        s=re.sub(r'\b'+old+r'\b',new,s).replace('public class '+new+' extends sh','final class '+new+' extends LegacyCarverBase')
        s=s.replace('protected void a(rv var1, int var2, int var3, int var4, int var5, byte[] var6)', 'protected void a(int var2, int var3, int var4, int var5, byte[] var6)')
        s=s.replace('et.','LegacyCaveMath.')
        for a,b in {'lr.B.bA':'8','lr.C.bA':'9','lr.u.bA':'1','lr.v.bA':'2','lr.w.bA':'3','lr.D.bA':'10'}.items():s=s.replace(a,b)
        bodies.append(s)
    return '''package com.foam.relict.world.legacy;
import java.util.Random;

/** Beta1.8.1 MapGenCaves/MapGenRavine. No independent large sphere feature.
 * Local workers retain the original RNG order, sine table, branching, tapered
 * tunnel walk, occasional entrance rooms, and canyon cross-section variation.
 */
public final class LegacyCaves {
    private LegacyCaves(){}
    public static void carve(long seed,int x,int z,byte[] blocks){new LegacyCaveWorker().carve(seed,x,z,blocks);new LegacyRavineWorker().carve(seed,x,z,blocks);}
}
abstract class LegacyCarverBase {
    protected int b=8;protected Random c=new Random();
    final void carve(long seed,int x,int z,byte[] blocks){
        c.setSeed(seed);long sx=c.nextLong(),sz=c.nextLong();
        for(int nx=x-b;nx<=x+b;nx++)for(int nz=z-b;nz<=z+b;nz++){c.setSeed((long)nx*sx^(long)nz*sz^seed);a(nx,nz,x,z,blocks);}
    }
    protected abstract void a(int x,int z,int chunkX,int chunkZ,byte[] blocks);
}
final class LegacyCaveMath {
    private static final float[] SIN=new float[65536];
    static{for(int i=0;i<65536;i++)SIN[i]=(float)Math.sin((double)i*Math.PI*2.0/65536.0);}
    static float a(float angle){return SIN[(int)(angle*10430.378F)&65535];}
    static float b(float angle){return SIN[(int)(angle*10430.378F+16384.0F)&65535];}
    static int b(double value){int i=(int)value;return value<i?i-1:i;}
}
'''+'\n'.join(bodies)

def ident():return [[float(i==j) for j in range(4)] for i in range(4)]
def mul(a,b):return [[sum(a[i][k]*b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]
def tr(x,y,z):
    m=ident();m[0][3]=x;m[1][3]=y;m[2][3]=z;return m
def sc(x,y,z):
    m=ident();m[0][0]=x;m[1][1]=y;m[2][2]=z;return m
def rot(axis,degrees):
    m=ident();a=math.radians(degrees);c,s=math.cos(a),math.sin(a)
    if axis=='x':m[1][1]=m[2][2]=c;m[1][2]=-s;m[2][1]=s
    if axis=='y':m[0][0]=m[2][2]=c;m[0][2]=s;m[2][0]=-s
    if axis=='z':m[0][0]=m[1][1]=c;m[0][1]=-s;m[1][0]=s
    return m
def chain(*args):
    m=ident()
    for a in args:m=mul(m,a)
    return m

def third_display():
    # Inverse of 1.21.1 ItemInHandLayer's fixed transform, then 1.0 zr/n.
    inv=chain(tr(-1/16,-.125,.625),rot('y',-180),rot('x',90))
    old=chain(tr(-.0625,.4375,.0625),tr(.05,0,-.1),rot('y',-50),rot('x',-10),rot('z',-60),
        tr(0,.1875,0),sc(.625,-.625,.625),rot('x',-100),rot('y',45),
        tr(0,-.3,0),sc(1.5,1.5,1.5),rot('y',50),rot('z',-25),tr(-.4375,.4375,-.03125),sc(-1,1,1))
    m=mul(inv,old);s=.9375
    angles=[math.atan2(-m[1][2],m[2][2]),math.asin(max(-1,min(1,m[0][2]/s))),math.atan2(-m[0][1],m[0][0])]
    return {'rotation':[round(math.degrees(v),7) for v in angles],'translation':[round(m[i][3]*16,7) for i in range(3)],'scale':[s,s,s]}

def resources():
    out={}
    for name in ['old_plains','old_forest','old_birch_forest','old_desert','old_mountains','old_ocean','old_river']:
        p='data/relict/worldgen/biome/'+name+'.json';d=json.loads((BASE/p).read_text())
        # Read the pre-M baseline so rerunning never repeatedly scales populations.
        backup=ROOT/'build/tmp/combat-caves-m-backup/src/main/resources'/p
        baseline=json.loads(backup.read_text()) if backup.exists() else d
        d['creature_spawn_probability']=round(baseline['creature_spawn_probability']*1.3,6)
        for kind,cost in d['spawn_costs'].items():cost['energy_budget']=round(baseline['spawn_costs'][kind]['energy_budget']*1.3,6)
        d['features']=[[f for f in step if f!='relict:old_cavern'] for step in d['features']]
        out['src/main/resources/'+p]=d
    for name in ['iron_sword','diamond_sword','primordial_steel_sword','echo_adamant_sword']:
        p='assets/relict/models/item/'+name+'.json';d=json.loads((BASE/p).read_text())
        d['overrides']=[o for o in d.get('overrides',[]) if 'relict:blocking' not in o.get('predicate',{})]
        d['overrides'].append({'predicate':{'relict:blocking':1},'model':'relict:item/'+name+'_blocking'})
        out['src/main/resources/'+p]=d
        display=third_display();left=dict(display);left['scale']=[-.9375,.9375,.9375]
        out['src/main/resources/assets/relict/models/item/'+name+'_blocking.json']={'parent':'minecraft:item/handheld','textures':d['textures'],'display':{'thirdperson_righthand':display,'thirdperson_lefthand':left}}
    return out

def render_preview():
    from PIL import Image,ImageDraw
    folder=ROOT/'build/tmp/combat-caves-m-preview'
    mats=json.loads((folder/'pose_matrices.json').read_text())
    texture=Image.open(BASE/'assets/relict/textures/item/iron_sword.png').convert('RGBA')
    canvas=Image.new('RGB',(1200,640),(191,213,226));draw=ImageDraw.Draw(canvas)
    def project(matrix,x,y,z,perspective):
        p=[sum(matrix[i][k]*[x,y,z,1][k] for k in range(4)) for i in range(3)]
        if perspective:return (200+p[0]/(-p[2])/math.tan(math.radians(35))*112.5,180-p[1]/(-p[2])/math.tan(math.radians(35))*112.5)
        return (150+p[0]*160,120+p[1]*160)
    for key,label,offset in [('before','Before: missing UV reflection',0),('right','Corrected: right hand',400),('left','Corrected: left hand',800)]:
        raw=mats[key];matrix=[[raw[j*4+i] for j in range(4)] for i in range(4)]
        draw.text((offset+12,12),label,fill='black')
        for y in range(16):
            for x in range(16):
                color=texture.getpixel((x,y))
                if color[3]<128:continue
                points=[project(matrix,(x+dx)/16-.5,.5-(y+dy)/16,.03125,True) for dx,dy in [(0,0),(1,0),(1,1),(0,1)]]
                draw.polygon([(px+offset,py+22) for px,py in points],fill=color[:3])
    raw=mats['third_right'];matrix=[[raw[j*4+i] for j in range(4)] for i in range(4)]
    arm=chain(tr(-5/16,2/16,0),rot('x',-54),matrix)
    for panel,yaw in enumerate([0,90,180,270]):
        m=mul(rot('y',yaw),arm);draw.text((panel*300+10,390),'3rd hand frame: yaw '+str(yaw),fill='black')
        for y in range(16):
            for x in range(16):
                color=texture.getpixel((x,y))
                if color[3]<128:continue
                points=[project(m,(x+dx)/16-.5,.5-(y+dy)/16,.03125,False) for dx,dy in [(0,0),(1,0),(1,1),(0,1)]]
                draw.polygon([(px+panel*300,py+400) for px,py in points],fill=color[:3])
    draw.text((12,620),'CPU projection of native pose matrices; not an in-game screenshot.',fill='black')
    canvas.save(folder/'blocking_comparison.png');print(folder/'blocking_comparison.png')

if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--source',action='store_true');p.add_argument('--plan',action='store_true');p.add_argument('--install',action='store_true');p.add_argument('--check',action='store_true');p.add_argument('--preview',action='store_true');p.add_argument('--render-preview',action='store_true');a=p.parse_args()
    if a.render_preview:render_preview();raise SystemExit
    if a.source:print(json.dumps({'src/main/java/com/foam/relict/world/legacy/LegacyCaves.java':cave_source()}));raise SystemExit
    files=resources()
    if a.plan:print('\n'.join(files));raise SystemExit
    if a.preview:
        folder=ROOT/'build/tmp/combat-caves-m-preview/models';folder.mkdir(parents=True,exist_ok=True)
        for path,value in files.items():
            if '/models/item/' in path:(folder/Path(path).name).write_text(json.dumps(value,indent=2),encoding='utf-8')
        print('Prototype models:',folder);raise SystemExit
    for path,data in files.items():
        target=ROOT/path;blob=(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode('utf-8')
        if a.install:
            backup=ROOT/'build/tmp/combat-caves-m-backup'/path
            if target.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(target,backup)
            target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(blob)
        elif a.check:assert target.read_bytes()==blob,path
        else:p.error('Choose --source/--plan/--install/--check')
    print(('Installed' if a.install else 'Verified')+' '+str(len(files))+' M resource files')
