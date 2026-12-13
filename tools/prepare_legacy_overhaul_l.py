"""Reproducible L assets / source adaptation; never writes production sources itself.

--sources emits exact, mechanically renamed historical algorithms for apply_patch.
The reference jars remain outside the shipped mod.
"""
import argparse
import hashlib
import io
import json
import re
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
REF = ROOT / 'build/tmp/legacy-terrain-reference/decompiled'
JAVA = 'src/main/java/com/foam/relict/'


def method(source, signature):
    start = source.index(signature)
    opening = source.index('{', start)
    depth = 1
    end = opening + 1
    while depth:
        depth += (source[end] == '{') - (source[end] == '}')
        end += 1
    return source[start:end]


def sources():
    names = dict(rj='Layer', xz='Island', acp='FuzzyZoom', re='Zoom',
                 qf='AddIsland', hl='RiverInit', tj='RiverLayer', ea='Smooth',
                 aaq='SelectBiome', acn='RiverMix', vi='Voronoi')
    texts = []
    for old, new in names.items():
        s = (REF / (old + '.java')).read_text()
        if old == 'rj':
            s = s.replace(method(s, 'public static rj[] a(long var0)'), '')
        for a, b in names.items():
            s = re.sub(r'\b' + a + r'\b', b, s)
        s = s.replace('public class ', 'class ').replace('public abstract class ', 'abstract class ')
        s = re.sub(r'w\.a\(([^;]+)\)', r'new int[\1]', s)
        s = re.sub(r'\bvh\b', 'LegacyBiomes', s)
        if old == 'xz':
            s = s.replace('public Island(long var1)', 'private final int landChance;\n   public Island(long var1, int landChance)')
            s = s.replace('super(var1);', 'super(var1); this.landChance = landChance;')
            s = s.replace('this.a(10)', 'this.a(this.landChance)')
        texts.append(s)
    wrapper = '''package com.foam.relict.world.legacy;

/** Beta 1.8.1 island/zoom/biome/river/Voronoi pipeline.
 * Mutable legacy RNG is confined to one layer graph per worker thread.
 * landChance=10 reproduces the reference; PRIM uses 3 for more walkable land.
 */
public final class LegacyBiomeLayers {
    private final ThreadLocal<Layer[]> layers;
    public LegacyBiomeLayers(long seed,int landChance){
        if(landChance<1||landChance>10)throw new IllegalArgumentException("landChance");
        layers=ThreadLocal.withInitial(()->create(seed,landChance));
    }
    public int[] generation(int x,int z,int width,int depth){return layers.get()[0].a(x,z,width,depth);}
    public int[] surface(int x,int z,int width,int depth){return layers.get()[1].a(x,z,width,depth);}
    private static Layer[] create(long seed,int chance){
        Layer base=new Island(1L,chance);
        base=new FuzzyZoom(2000L,base);base=new AddIsland(1L,base);
        for(int i=1;i<=4;i++){base=new Zoom(2000L+i,base);base=new AddIsland(i==1?2L:3L,base);}
        Layer river=new RiverInit(100L,base);river=Zoom.a(1000L,river,6);
        river=new Smooth(1000L,new RiverLayer(1L,river));
        Layer biomes=Zoom.a(1000L,new SelectBiome(200L,base),2);
        for(int i=0;i<4;i++){biomes=new Zoom(1000L+i,biomes);if(i==0)biomes=new AddIsland(3L,biomes);}
        Layer mixed=new RiverMix(100L,new Smooth(1000L,biomes),river);
        Layer voronoi=new Voronoi(10L,mixed);mixed.b(seed);voronoi.b(seed);
        return new Layer[]{mixed,voronoi};
    }
}

/** Historical biome IDs / density parameters, independent of modern registry IDs. */
final class LegacyBiomes {
    static final LegacyBiomes[] a=new LegacyBiomes[8];
    static final LegacyBiomes b=new LegacyBiomes(0,-1F,.5F),c=new LegacyBiomes(1,.1F,.3F),
        d=new LegacyBiomes(2,.1F,.2F),e=new LegacyBiomes(3,.2F,1.8F),
        f=new LegacyBiomes(4,.1F,.3F),g=new LegacyBiomes(5,.1F,.4F),
        h=new LegacyBiomes(6,-.2F,.1F),i=new LegacyBiomes(7,-.5F,0F);
    final int y;final float q,r;final byte n,o;
    private LegacyBiomes(int id,float height,float scale){y=id;q=height;r=scale;n=(byte)(id==2?12:2);o=(byte)(id==2?12:3);a[id]=this;}
    static LegacyBiomes[] map(int[] ids){var out=new LegacyBiomes[ids.length];for(int j=0;j<ids.length;j++)out[j]=a[ids[j]];return out;}
}
'''
    out = {JAVA + 'world/legacy/LegacyBiomeLayers.java': wrapper + '\n'.join(texts)}
    s = (REF / 'lh.java').read_text() + '\n' + (REF / 'ag.java').read_text()
    s = s.replace('import java.util.Random;', '')
    s = re.sub(r'\blh\b', 'LegacyOctaves', s)
    s = re.sub(r'\bag\b', 'ImprovedNoise', s)
    s = s.replace(' extends br', '').replace('public class ImprovedNoise', 'final class ImprovedNoise')
    s = s.replace('et.c(var17)', '(long)Math.floor(var17)').replace('et.c(var21)', '(long)Math.floor(var21)')
    out[JAVA + 'world/legacy/LegacyOctaves.java'] = 'package com.foam.relict.world.legacy;\nimport java.util.Random;\n/** Exact legacy octave sampling, including its special 2D branch and Y-cell cache. */\n' + s
    original = (REF / 'adp.java').read_text()
    raw = method(original, 'public void a(int var1, int var2, byte[] var3)')
    raw = re.sub(r'this.y = this.s.a\(\).b\([^;]+;', 'this.y = LegacyBiomes.map(biomes.generation(var1*4-2,var2*4-2,10,10));', raw)
    raw = raw.replace('byte var6 = 63;', 'int var6 = seaLevel;')
    surface = method(original, 'public void a(int var1, int var2, byte[] var3, vh[] var4)')
    surface = surface.replace('byte var5 = 63;', 'int var5 = seaLevel;\n      this.n.setSeed((long)var1*341873128712L+(long)var2*132897987541L);\n      double[] shore=this.r.a(null,var1*16+10987,var2*16-7319,16,16,.03125,.03125,.5);')
    surface = surface.replace('if (var12 == -1) {', 'if (var12 == -1) {\n                        boolean submerged=var15<var5 && var3[var16+1]==9;')
    # Restore patchy shores, rather than assigning gravel to an entire height band.
    surface = surface.replace('var14 = var10.o;\n                        }', '''var14 = var10.o;
                           if(submerged && var10.y!=2 && shore[var9*16+var8]>1.4){var13=13;var14=13;}
                           else if(submerged && var10.y!=2 && shore[var9*16+var8]<-.6){var13=12;var14=12;}
                        }
                        if(submerged && var15<var5-4 && var10.y!=2 && shore[var9*16+var8]>1.4){var13=13;var14=13;}''')
    density = method(original, 'private double[] a(double[] var1, int var2, int var3, int var4, int var5, int var6, int var7)')
    density = density.replace('et.c((float)(var8 * var8 + var9 * var9) + 0.2F)', '(float)Math.sqrt((float)(var8 * var8 + var9 * var9) + 0.2F)')
    body = '\n'.join([raw, surface, density])
    for a, b in {'lr.C.bA':'9', 'lr.u.bA':'1', 'lr.A.bA':'7', 'lr.F.bA':'12', 'lr.R.bA':'24'}.items():
        body = body.replace(a, b)
    body = re.sub(r'\bvh\b', 'LegacyBiomes', body)
    out[JAVA + 'world/legacy/LegacyBetaTerrain.java'] = '''package com.foam.relict.world.legacy;
import java.util.*;

/** Beta 1.8.1 5x17x5 density field and 4x8x4 interpolation; 128-block world.
 * Adaptations: land ratio, submerged shore patches, PRIM palettes/vegetation/carvers.
 * This is not a claim of whole-world same-seed parity with a historical client.
 */
public final class LegacyBetaTerrain {
    public static final int HEIGHT=128;
    private final ThreadLocal<Worker> workers;
    public LegacyBetaTerrain(long seed,int landChance,int seaLevel){workers=ThreadLocal.withInitial(()->new Worker(seed,landChance,seaLevel));}
    public byte[] raw(int x,int z){return workers.get().raw(x,z);}
    public byte[] surfaced(int x,int z){var w=workers.get();byte[] data=w.raw(x,z).clone();w.a(x,z,data,LegacyBiomes.map(w.biomes.surface(x*16,z*16,16,16)));return data;}
    public double[] density(int cellX,int cellZ){var w=workers.get();w.y=LegacyBiomes.map(w.biomes.generation(cellX-2,cellZ-2,10,10));return w.a(null,cellX,0,cellZ,5,17,5);}
    private static final class Worker {
        final Random n;final LegacyOctaves o,p,q,r,a,b,c;final LegacyBiomeLayers biomes;final int seaLevel;
        double[] u,v=new double[256],g,h,i,j,k;float[] l;LegacyBiomes[] y;
        final LinkedHashMap<Long,byte[]> cache=new LinkedHashMap<>(16,.75F,true){protected boolean removeEldestEntry(Map.Entry<Long,byte[]> e){return size()>16;}};
        Worker(long seed,int chance,int sea){n=new Random(seed);o=new LegacyOctaves(n,16);p=new LegacyOctaves(n,16);q=new LegacyOctaves(n,8);r=new LegacyOctaves(n,4);a=new LegacyOctaves(n,10);b=new LegacyOctaves(n,16);c=new LegacyOctaves(n,8);biomes=new LegacyBiomeLayers(seed,chance);seaLevel=sea;}
        byte[] raw(int x,int z){long key=((long)x<<32)^(z&0xffffffffL);return cache.computeIfAbsent(key,unused->{byte[] bytes=new byte[32768];a(x,z,bytes);return bytes;});}
''' + body + '\n    }\n}\n'
    sdk = ZipFile(ROOT / 'build/moddev/artifacts/neoforge-21.1.219-sources.jar')
    s = sdk.read('net/minecraft/world/level/levelgen/structure/structures/DesertPyramidPiece.java').decode()
    header = s[:s.index('public class DesertPyramidPiece')]
    header = header.replace('package net.minecraft.world.level.levelgen.structure.structures;', 'package com.foam.relict.world;\nimport net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;')
    process = method(s, 'public void postProcess(').replace('            this.addCellar(level, box);', '').replace('BuiltInLootTables.DESERT_PYRAMID','OldDesertTempleStructure.LOOT')
    save = method(s, 'protected void addAdditionalSaveData(')
    out[JAVA + 'world/ClassicTempleBody.java'] = header + '''/** Classic pyramid layout from the native coordinate template, without archaeology.
 * Only this standalone body is delegated through the PRIM palette / saved piece.
 */
public final class ClassicTempleBody extends DesertPyramidPiece {
    private final boolean[] hasPlacedChest=new boolean[4];
    public ClassicTempleBody(RandomSource random,int x,int z){super(random,x,z);}
    public ClassicTempleBody(CompoundTag tag){super(tag);for(int i=0;i<4;i++)hasPlacedChest[i]=tag.getBoolean("hasPlacedChest"+i);}
    @Override
''' + save + '\n    @Override\n' + process + '\n}\n'
    return out


def resources():
    from PIL import Image
    base = ROOT / 'src/main/resources'
    out = {}
    def read(p): return json.loads((base / p).read_text('utf-8'))
    def put(p, value): out['src/main/resources/' + p] = value
    def image(p, im):
        buf=io.BytesIO();im.convert('RGBA').save(buf,format='PNG');put(p,buf.getvalue())
    def add_tag(p, values):
        d=read(p) if (base/p).exists() else {'replace':False,'values':[]}
        d['values']=list(dict.fromkeys(d['values']+values));put(p,d)
    unique = {
        'old_photograph':('照片','Photograph'), 'old_album':('相册','Album'),
        'raw_primordial_steel':('始源粗钢','Raw Primordial Steel'),
        'primordial_steel_ingot':('始源钢锭','Primordial Steel Ingot'),
        'primordial_steel_ore':('始源钢矿石','Primordial Steel Ore'),
        'human':('人形生物','Human'), 'living_pigman':('猪人','Pigman'),
        'old_zombie_pigman':('僵尸猪人','Zombie Pigman'),
        'village_guard':('村庄守卫','Village Guard'), 'update_block':('更新方块','Update Block'),
        'mine_sprite':('遗矿精灵','Mine Sprite')
    }
    for part,zh,en in [('sword','剑','Sword'),('pickaxe','镐','Pickaxe'),('axe','斧','Axe'),('hoe','锄','Hoe'),('shovel','锹','Shovel')]:
        unique['primordial_steel_'+part]=('始源钢'+zh,'Primordial Steel '+en)
    blocks = {
        'classic_cut_sandstone':('切制砂岩','Cut Sandstone'),
        'classic_chiseled_sandstone':('雕纹砂岩','Chiseled Sandstone'),
        'classic_sandstone_stairs':('砂岩楼梯','Sandstone Stairs'),
        'classic_orange_wool':('橙色羊毛','Orange Wool'),
        'classic_blue_wool':('蓝色羊毛','Blue Wool'),
        'classic_stone_pressure_plate':('石质压力板','Stone Pressure Plate'),
        'classic_tnt':('TNT','TNT')
    }
    for locale,ix in [('zh_cn',0),('en_us',1)]:
        d=read('assets/relict/lang/'+locale+'.json')
        for k,v in list(d.items()):
            if k.startswith(('item.relict.','block.relict.','entity.relict.')):
                v=re.sub(r'\b(?:Alpha|Beta|Early)\s+','',v).replace('早期','')
                name=k.rsplit('.',1)[-1]
                egg=name.endswith('_spawn_egg');plain=name.removesuffix('_spawn_egg')
                if plain in unique:v=unique[plain][ix]+(('刷怪蛋' if ix==0 else ' Spawn Egg') if egg else '')
                d[k]=v
        d['item.relict.mine_sprite_spawn_egg']='遗矿精灵刷怪蛋' if ix==0 else 'Mine Sprite Spawn Egg'
        for n,names in blocks.items():d['block.relict.'+n]=('PRIM' if ix==0 else 'PRIM ')+names[ix]
        d['biome.relict.old_ocean']='旧海洋' if ix==0 else 'Old Ocean'
        d['biome.relict.old_river']='旧河流' if ix==0 else 'Old River'
        d['subtitles.relict.beta_cow_ambient']='PRIM牛：哞哞叫' if ix==0 else 'PRIM Cow moos'
        d['subtitles.relict.beta_cow_hurt']='PRIM牛：受伤' if ix==0 else 'PRIM Cow hurts'
        if ix==0:d['message.relict.mine_sprite.guide_steel']=d['message.relict.mine_sprite.guide_steel'].replace('PRIM钢矿','始源钢矿')
        put('assets/relict/lang/'+locale+'.json',d)
    put('assets/relict/models/item/mine_sprite_spawn_egg.json',{'parent':'minecraft:item/template_spawn_egg'})
    jar = ROOT / 'build/tmp/official_old_textures/minecraft-1.0-client.jar'
    expected=json.loads((jar.parent/'1.0.json').read_text())['downloads']['client']['sha1']
    assert hashlib.sha1(jar.read_bytes()).hexdigest()==expected, 'Official 1.0 jar hash'
    atlas=Image.open(io.BytesIO(ZipFile(jar).read('terrain.png'))).convert('RGBA')
    def tile(x,y):return atlas.crop((x*16,y*16,x*16+16,y*16+16))
    for name,x,y in [('iron',6,1),('gold',7,1),('diamond',8,1)]:
        for face in ['top','side','bottom']:image('assets/relict/textures/block/classic_'+name+'_block_'+face+'.png',tile(x,y))
        put('assets/relict/models/block/classic_'+name+'_block.json',{'parent':'minecraft:block/cube_all','textures':{'all':'relict:block/classic_'+name+'_block_top'}})
    image('assets/relict/textures/block/classic_lapis_block.png',tile(0,9))
    later=ZipFile(jar.parent/'minecraft-1.5.2-client.jar')
    for n,src in [('classic_cut_sandstone','sandstone_smooth'),('classic_chiseled_sandstone','sandstone_carved'),('classic_orange_wool','cloth_1'),('classic_blue_wool','cloth_11')]:
        image('assets/relict/textures/block/'+n+'.png',Image.open(io.BytesIO(later.read('textures/blocks/'+src+'.png'))))
    for face,x,y in [('side',8,0),('top',9,0),('bottom',10,0)]:image('assets/relict/textures/block/classic_tnt_'+face+'.png',tile(x,y))
    native=ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar')
    for n in blocks:
        path='assets/relict/models/block/'+n+'.json'
        if n.endswith('_stairs'):
            def stair_model(parent):return {'parent':'minecraft:block/'+parent,'textures':{'bottom':'relict:block/classic_sandstone_bottom','top':'relict:block/classic_sandstone_top','side':'relict:block/classic_sandstone'}}
            put(path,stair_model('stairs'));put(path.replace('.json','_inner.json'),stair_model('inner_stairs'));put(path.replace('.json','_outer.json'),stair_model('outer_stairs'))
            states=json.loads(native.read('assets/minecraft/blockstates/sandstone_stairs.json'))
            states=json.loads(json.dumps(states).replace('minecraft:block/sandstone_stairs','relict:block/'+n))
        elif n.endswith('pressure_plate'):
            for suffix,parent in [('', 'pressure_plate_up'),('_down','pressure_plate_down')]:put(path.replace('.json',suffix+'.json'),{'parent':'minecraft:block/'+parent,'textures':{'texture':'relict:block/stone'}})
            states={'variants':{'powered=false':{'model':'relict:block/'+n},'powered=true':{'model':'relict:block/'+n+'_down'}}}
        else:
            model={'parent':'minecraft:block/cube_all','textures':{'all':'relict:block/'+n}}
            if n in ('classic_cut_sandstone','classic_chiseled_sandstone'):
                model={'parent':'minecraft:block/cube_bottom_top','textures':{'bottom':'relict:block/classic_sandstone_bottom','top':'relict:block/classic_sandstone_top','side':'relict:block/'+n}}
            if n=='classic_tnt':model={'parent':'minecraft:block/cube_bottom_top','textures':{f:'relict:block/classic_tnt_'+f for f in ['top','side','bottom']}}
            put(path,model);states={'variants':{'':{'model':'relict:block/'+n}}}
        put('assets/relict/blockstates/'+n+'.json',states)
        put('assets/relict/models/item/'+n+'.json',{'parent':'relict:block/'+n})
        put('data/relict/loot_table/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'relict:'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    add_tag('data/minecraft/tags/block/mineable/pickaxe.json',['relict:'+n for n in blocks if 'wool' not in n and n!='classic_tnt'])
    for tag,values in [('stairs',['classic_sandstone_stairs']),('pressure_plates',['classic_stone_pressure_plate']),('wool',['classic_orange_wool','classic_blue_wool'])]:add_tag('data/minecraft/tags/block/'+tag+'.json',['relict:'+n for n in values])
    biome=read('data/relict/worldgen/biome/old_plains.json')
    import copy
    for name in ['old_ocean','old_river']:
        d=copy.deepcopy(biome);d['spawners']['creature']=[];d['features'][9]=['relict:old_reeds'];put('data/relict/worldgen/biome/'+name+'.json',d)
    mappings=['old_ocean','old_plains','old_desert','old_mountains','old_forest','old_birch_forest','old_forest','old_river']
    put('data/relict/dimension/old_world.json',{'type':'relict:old_world','generator':{'type':'relict:old_terrain','biome_source':{'type':'relict:old_biomes','land_chance':3,'biomes':['relict:'+n for n in mappings]},'settings':'relict:old_world'}})
    # Native carver surface repair retains only biome-driven surface materials.
    settings=read('data/relict/worldgen/noise_settings/old_world.json')
    settings['sea_level']=63
    def clean(node):
        if isinstance(node,dict):
            if node.get('type')=='minecraft:condition' and node.get('if_true',{}).get('type')=='minecraft:y_above' and node['if_true'].get('anchor',{}).get('absolute')==96:return None
            result={k:clean(v) for k,v in node.items()}
            if result.get('type')=='minecraft:condition' and result.get('then_run') is None:return None
            return result
        if isinstance(node,list):return [v for x in node if (v:=clean(x)) is not None]
        return node
    settings['surface_rule']=clean(settings['surface_rule'])
    # No longer retain J's uniform river-height clamp, even in auxiliary native queries.
    def uncap(node):
        if isinstance(node,dict):
            if node.get('type')=='minecraft:min':return uncap(node['argument1'])
            return {k:uncap(v) for k,v in node.items()}
        if isinstance(node,list):return [uncap(v) for v in node]
        return node
    settings['noise_router']['final_density']=uncap(settings['noise_router']['final_density'])
    put('data/relict/worldgen/noise_settings/old_world.json',settings)
    structure={'type':'relict:old_desert_temple','biomes':'relict:old_desert','step':'surface_structures','spawn_overrides':{},'terrain_adaptation':'none'}
    put('data/relict/worldgen/structure/old_desert_temple.json',structure)
    put('data/relict/worldgen/structure_set/old_desert_temples.json',{'structures':[{'structure':'relict:old_desert_temple','weight':1}],'placement':{'type':'minecraft:random_spread','salt':14357617,'spacing':32,'separation':8}})
    entries=[]
    for n,weight,lo,hi in [('relict:iron_ingot',5,1,5),('relict:gold_ingot',4,2,7),('minecraft:diamond',3,1,3),('minecraft:bone',10,4,6),('relict:classic_rotten_flesh',10,3,7),('minecraft:emerald',2,1,3)]:
        entries.append({'type':'minecraft:item','name':n,'weight':weight,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':lo,'max':hi}}]})
    put('data/relict/loot_table/chests/old_desert_temple.json',{'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':2,'max':4},'entries':entries}]})
    model=json.loads((ROOT/'art/models/beta_cow.bbmodel').read_text('utf-8'))
    for e in model['elements']:
        if 'horn' in e.get('name',''):e['inflate']=-.01
    out['art/models/beta_cow.bbmodel']=model
    out['art/references/legacy_overhaul_l_sources.json']={'terrain':'Beta 1.8.1 rj/adp/lh/ag from user PCL client','terrain_sha1':'6b562463ccc2c7ff12ff350a2b04a67b3adcd37b','metal_version':'1.0','metal_jar_sha1':expected,'temple_palette':'1.0 TNT, 1.5.2 cut/chiseled sandstone and orange/blue wool','adaptations':['historical sea level63 restored in N','island land chance1/3 instead1/10','taiga ID5 mapped to PRIM birch; swamp ID6 to forest','patchy submerged sand/gravel rather than material height bands','existing dry carvers and independent vegetation','classic pyramid body without archaeology']}
    return out


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--sources', action='store_true')
    parser.add_argument('--plan', action='store_true')
    parser.add_argument('--install', action='store_true')
    parser.add_argument('--check', action='store_true')
    args = parser.parse_args()
    if args.sources:
        print(json.dumps(sources(),ensure_ascii=False))
    else:
        files=resources()
        if args.plan:print('\n'.join(files))
        elif args.install or args.check:
            import shutil
            backup=ROOT/'build/tmp/legacy-overhaul-l-backup'
            for path,value in files.items():
                data=value if isinstance(value,bytes) else (json.dumps(value,ensure_ascii=False,indent=2)+'\n').encode('utf-8')
                dest=ROOT/path
                if args.install:
                    if dest.exists() and not (backup/path).exists():(backup/path).parent.mkdir(parents=True,exist_ok=True);shutil.copy2(dest,backup/path)
                    dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(data)
                else:assert dest.read_bytes()==data, 'Mismatch '+path
            print(('Installed' if args.install else 'Verified')+' '+str(len(files))+' exact resource/art targets')
        else:parser.error('Use --sources, --plan, --install or --check')
