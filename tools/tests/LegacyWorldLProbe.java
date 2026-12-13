import com.foam.relict.world.*;
import com.foam.relict.world.legacy.*;
import com.foam.relict.restoration.*;
import com.foam.relict.registry.*;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.storage.loot.LootTable;

/** Isolated native codecs/chunks/placement plus a read-only historical-client oracle. */
class LegacyWorldLProbe {
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    static final Path OUT=Path.of("build/tmp/legacy-overhaul-l-preview");
    public static void main(String[] args)throws Exception{
        if(args.length>0&&args[0].equals("land")){
            for(long seed:new long[]{0,1030,8675309})for(int chance:new int[]{2,3,4}){int[] ids=new LegacyBiomeLayers(seed,chance).generation(-384,-384,768,768);long land=Arrays.stream(ids).filter(v->v!=0).count();System.out.printf("seed=%d chance=%d land=%.1f%%%n",seed,chance,land*100.0/ids.length);}return;
        }
        Files.createDirectories(OUT);oracle();
        if(args.length>0&&args[0].equals("oracle"))return;
        ExpansionEProbe.main(new String[0]);
        var lookup=ExpansionEProbe.lookupForTests;var ops=RegistryOps.create(JsonOps.INSTANCE,lookup);
        var genJson=PrimContentProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").deepCopy();
        genJson.add("settings",PrimContentProbe.json("worldgen/noise_settings/old_world.json"));
        var gen=(OldWorldChunkGenerator)ChunkGenerator.CODEC.parse(ops,genJson).getOrThrow();
        gen.bindSeed(1030);check(gen.getGenDepth()==128&&gen.getMinY()==0&&gen.getSeaLevel()==63,"Legacy height bounds and historical sea63");
        var settings=gen.generatorSettings().value();
        var random=RandomState.create(settings,lookup.lookupOrThrow(Registries.NOISE),1030);
        var terrain=new LegacyBetaTerrain(1030,3,63);var layers=new LegacyBiomeLayers(1030,3);
        var chunkBiomes=new MappedRegistry<net.minecraft.world.level.biome.Biome>(Registries.BIOME,com.mojang.serialization.Lifecycle.stable());
        lookup.lookupOrThrow(Registries.BIOME).listElements().forEach(h->Registry.register(chunkBiomes,h.key(),h.value()));
        Registry.register(chunkBiomes,net.minecraft.world.level.biome.Biomes.PLAINS,lookup.lookupOrThrow(Registries.BIOME).listElements().findFirst().orElseThrow().value());
        for(int[] c:new int[][]{{0,0},{-7,4},{21,-33}}){
            var chunk=new ProtoChunk(new ChunkPos(c[0],c[1]),UpgradeData.EMPTY,LevelHeightAccessor.create(0,128),chunkBiomes,null);
            gen.fillFromNoise(net.minecraft.world.level.levelgen.blending.Blender.empty(),random,null,chunk).join();
            gen.applyLegacySurface(chunk);byte[] expected=terrain.surfaced(c[0],c[1]);
            for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                int top=0;for(int y=0;y<128;y++){var p=new BlockPos(c[0]*16+x,y,c[1]*16+z);BlockState s=OldWorldChunkGenerator.state(expected[(x*16+z)*128+y]&255);check(chunk.getBlockState(p).equals(s),"Actual protochunk matches legacy column");if(!s.isAir())top=y+1;}
                int base=gen.getBaseHeight(c[0]*16+x,c[1]*16+z,Heightmap.Types.WORLD_SURFACE_WG,chunk,random);
                check(Math.abs(base-top)<=2,"Base height and surfaced height agree");
            }
        }
        var root=com.foam.relict.client.BetaCowModel.createLayer().bakeRoot();var cubes=net.minecraft.client.model.geom.ModelPart.class.getDeclaredField("cubes");cubes.setAccessible(true);
        var head=(net.minecraft.client.model.geom.ModelPart.Cube)((List<?>)cubes.get(root.getChild("head"))).getFirst();
        var right=(net.minecraft.client.model.geom.ModelPart.Cube)((List<?>)cubes.get(root.getChild("right_horn"))).getFirst();
        var left=(net.minecraft.client.model.geom.ModelPart.Cube)((List<?>)cubes.get(root.getChild("left_horn"))).getFirst();
        check(vertexX(right,true)>vertexX(head,true)&&vertexX(left,false)<vertexX(head,false),"Horn side faces are no longer coplanar with head");
        var eggTypes=new HashSet<EntityType<?>>();
        for(Item item:BuiltInRegistries.ITEM)if(item instanceof SpawnEggItem egg)eggTypes.add(egg.getType(new ItemStack(item)));
        for(String name:List.of("mine_sprite","old_cow","old_pig","old_chicken","old_sheep","old_zombie","old_skeleton","human","old_zombie_pigman","living_pigman","village_guard","herobrine"))check(eggTypes.contains(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("relict",name))),"Spawn egg for "+name);
        LootTable.DIRECT_CODEC.parse(ops,PrimContentProbe.json("loot_table/chests/old_desert_temple.json")).getOrThrow();
        temple();preview(terrain,layers);
        System.out.println("L PASS: legacy oracle / parallel determinism; native generator codec, negative-coordinate protochunks and base heights; horn face separation; all12 mob eggs; temple4 orientations/NBT/9TNT/1plate/4own-loot-chests; terrain previews.");
    }
    static void oracle()throws Exception{
        Path jar=Path.of("E:/另一个PCl/.minecraft/versions/b1.8.1/b1.8.1.jar");
        try(var loader=new URLClassLoader(new URL[]{jar.toUri().toURL()},ClassLoader.getPlatformClassLoader())){
            Class<?> layer=loader.loadClass("rj"),provider=loader.loadClass("adp"),biome=loader.loadClass("vh");
            var make=layer.getMethod("a",long.class);var area=layer.getMethod("a",int.class,int.class,int.class,int.class);
            var ctor=provider.getConstructor(loader.loadClass("rv"),long.class,boolean.class);
            var unsafeField=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");unsafeField.setAccessible(true);
            var unsafe=(sun.misc.Unsafe)unsafeField.get(null);
            // The old compiler emitted world.getClass() for its constant world-height field.
            Object referenceWorld=unsafe.allocateInstance(loader.loadClass("rv"));
            var yf=provider.getDeclaredField("y");yf.setAccessible(true);
            var field=biome.getField("a");Object[] registry=(Object[])field.get(null);
            var density=provider.getDeclaredMethod("a",double[].class,int.class,int.class,int.class,int.class,int.class,int.class);density.setAccessible(true);
            int matches=0;
            for(long seed:new long[]{0,1030,8675309}){
                Object[] old=(Object[])make.invoke(null,seed);Object original=ctor.newInstance(referenceWorld,seed,false);
                var own=new LegacyBiomeLayers(seed,10);var terrain=new LegacyBetaTerrain(seed,10,63);
                for(int[] point:new int[][]{{0,0},{-275,99},{614,-1000}}){
                    for(int index=0;index<2;index++){
                        int[] expected=(int[])area.invoke(old[index],point[0],point[1],33,25);
                        int[] actual=index==0?own.generation(point[0],point[1],33,25):own.surface(point[0],point[1],33,25);
                        check(Arrays.equals(Arrays.copyOf(expected,825),actual),"Historical layer parity seed="+seed+" layer="+index);matches+=825;
                    }
                    int[] ids=(int[])area.invoke(old[0],point[0]-2,point[1]-2,10,10);Object array=Array.newInstance(biome,100);
                    for(int n=0;n<100;n++)Array.set(array,n,registry[ids[n]]);yf.set(original,array);
                    double[] expected=(double[])density.invoke(original,null,point[0],0,point[1],5,17,5);
                    double[] actual=terrain.density(point[0],point[1]);
                    for(int n=0;n<425;n++)check(Double.doubleToLongBits(expected[n])==Double.doubleToLongBits(actual[n]),"Exact historical density seed="+seed+" index="+n+" "+expected[n]+" != "+actual[n]);matches+=425;
                }
            }
            var shared=new LegacyBetaTerrain(1030,4,61);var jobs=new ArrayList<CompletableFuture<Void>>();
            for(int i=0;i<8;i++){int x=i-4,z=3-i;byte[] expected=shared.raw(x,z).clone();jobs.add(CompletableFuture.runAsync(()->check(Arrays.equals(expected,shared.raw(x,z)),"Parallel immutable sampling")));}
            CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new)).join();
            double[] a=shared.density(-4,20),b=shared.density(0,20);for(int z=0;z<5;z++)for(int y=0;y<17;y++)check(Math.abs(a[(4*5+z)*17+y]-b[z*17+y])<1e-8,"Shared chunk boundary density");
            System.out.println("L ORACLE PASS: "+matches+" exact biome/Voronoi/density values across3seeds and negative coordinates, parallel consistency and shared boundaries.");
        }
    }
    static float vertexX(net.minecraft.client.model.geom.ModelPart.Cube cube,boolean min)throws Exception{
        var field=cube.getClass().getDeclaredField("polygons");field.setAccessible(true);float result=min?Float.POSITIVE_INFINITY:Float.NEGATIVE_INFINITY;
        for(Object polygon:(Object[])field.get(cube)){
            var vf=polygon.getClass().getDeclaredField("vertices");vf.setAccessible(true);
            for(Object vertex:(Object[])vf.get(polygon)){var pf=vertex.getClass().getDeclaredField("pos");pf.setAccessible(true);float x=((org.joml.Vector3f)pf.get(vertex)).x();result=min?Math.min(result,x):Math.max(result,x);}
        }
        return result;
    }
    static void temple()throws Exception{
        var context=new StructurePieceSerializationContext(null,RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),null);
        var orientations=EnumSet.noneOf(Direction.class);
        for(int n=0;n<40&&orientations.size()<4;n++){
            var piece=new OldDesertTempleStructure.TemplePiece(new ClassicTempleBody(RandomSource.create(n*341873128712L+132897987541L),0,0));
            if(!orientations.add(piece.getOrientation()))continue;
            var world=new TempleWorld();var clip=new BoundingBox(-64,0,-64,64,127,64);
            piece.postProcess(world.level,null,null,RandomSource.create(1),clip,new ChunkPos(0,0),BlockPos.ZERO);
            for(var entry:world.blocks.entrySet())check(entry.getValue().isAir()||BuiltInRegistries.BLOCK.getKey(entry.getValue().getBlock()).getNamespace().equals("relict"),"Temple never writes non-PRIM material: "+entry);
            check(world.count(TempleContent.TNT.get())==9,"Nine TNT in classic trap");check(world.count(Blocks.STONE_PRESSURE_PLATE)==1,"One vanilla pressure plate");check(world.count(RestorationContent.CHEST.get())==4,"Four independent chests");
            for(BlockEntity entity:world.entities.values())if(entity instanceof RandomizableContainerBlockEntity chest)check(OldDesertTempleStructure.LOOT.equals(chest.getLootTable()),"Own temple loot table");
            var tag=piece.createTag(context);var type=BuiltInRegistries.STRUCTURE_PIECE.get(ResourceLocation.parse(tag.getString("id")));
            var copy=(OldDesertTempleStructure.TemplePiece)type.load(context,tag);int before=world.chestWrites;
            copy.postProcess(world.level,null,null,RandomSource.create(2),clip,new ChunkPos(0,0),BlockPos.ZERO);
            check(world.chestWrites==before,"Chest placement flags survive save/reload");
        }
        check(orientations.size()==4,"All four temple directions");
    }
    static final class TempleWorld implements InvocationHandler {
        final Map<BlockPos,BlockState> blocks=new HashMap<>();final Map<BlockPos,BlockEntity> entities=new HashMap<>();int chestWrites;
        final WorldGenLevel level=(WorldGenLevel)java.lang.reflect.Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class<?>[]{WorldGenLevel.class},this);
        long count(Block block){return blocks.values().stream().filter(s->s.is(block)).count();}
        public Object invoke(Object proxy,Method method,Object[] args){return switch(method.getName()){
            case "getBlockState"->blocks.getOrDefault((BlockPos)args[0],((BlockPos)args[0]).getY()<=64?ModBlocks.SAND.get().defaultBlockState():Blocks.AIR.defaultBlockState());
            case "getFluidState"->Blocks.AIR.defaultBlockState().getFluidState();
            case "setBlock","setBlockAndUpdate"->{var p=((BlockPos)args[0]).immutable();var state=(BlockState)args[1];blocks.put(p,state);if(state.getBlock() instanceof EntityBlock block){entities.put(p,block.newBlockEntity(p,state));chestWrites++;}yield true;}
            case "getBlockEntity"->entities.get(args[0]);case "getHeight"->args==null?128:65;
            case "getHeightmapPos"->new BlockPos(((BlockPos)args[1]).getX(),65,((BlockPos)args[1]).getZ());
            case "getMinBuildHeight"->0;case "getMaxBuildHeight"->128;case "getSeed"->1030L;
            case "isStateAtPosition"->((java.util.function.Predicate<BlockState>)args[1]).test((BlockState)invoke(proxy,findGet(),new Object[]{args[0]}));
            default->{Class<?> r=method.getReturnType();if(r==boolean.class)yield false;if(r==int.class)yield 0;if(r==long.class)yield 0L;yield null;}
        };}
        static Method findGet(){try{return WorldGenLevel.class.getMethod("getBlockState",BlockPos.class);}catch(Exception e){throw new RuntimeException(e);}}
    }
    static void preview(LegacyBetaTerrain terrain,LegacyBiomeLayers layers)throws Exception{
        int width=768;int[] map=layers.generation(-384,-384,width,width);int[] count=new int[8];for(int id:map)count[id]++;
        System.out.println("L BIOMES sample3072x3072: "+Arrays.toString(count));
        var image=new java.awt.image.BufferedImage(width,width,java.awt.image.BufferedImage.TYPE_INT_RGB);int[] colors={0x315c99,0x79a450,0xdac480,0x65865a,0x346c32,0x598348,0x55793b,0x458acc};
        int mountain=-1,best=Integer.MAX_VALUE;
        for(int z=0;z<width;z++)for(int x=0;x<width;x++){int id=map[x+z*width];image.setRGB(x,z,colors[id]);int dist=(x-384)*(x-384)+(z-384)*(z-384);if(id==3&&dist<best){mountain=x+z*width;best=dist;}}
        javax.imageio.ImageIO.write(image,"PNG",OUT.resolve("biomes.png").toFile());check(mountain>=0,"Mountains present");
        int centerX=(mountain%width-384)*4,centerZ=(mountain/width-384)*4;
        var surfaceCache=new HashMap<Long,byte[]>();int[] surfaceBiomes=layers.surface(centerX-256,centerZ-256,512,512);
        var height=new java.awt.image.BufferedImage(256,256,java.awt.image.BufferedImage.TYPE_INT_RGB);var slice=new java.awt.image.BufferedImage(512,128,java.awt.image.BufferedImage.TYPE_INT_RGB);
        int peak=0,grassHigh=0;Set<Integer> floors=new TreeSet<>(),riverBeds=new TreeSet<>();Set<Integer> riverDepths=new TreeSet<>();
        for(int z=0;z<256;z++)for(int x=0;x<256;x++){
            int wx=centerX-256+x*2,wz=centerZ-256+z*2;byte[] bytes=surfaceCache.computeIfAbsent(((long)(wx>>4)<<32)^((wz>>4)&0xffffffffL),k->terrain.surfaced(wx>>4,wz>>4));int off=((wx&15)*16+(wz&15))*128,y=127;while(y>0&&bytes[off+y]==0)y--;peak=Math.max(peak,y);
            if(y>=96&&bytes[off+y]==2)grassHigh++;
            int color=bytes[off+y]==9?0x315c99:bytes[off+y]==12?0xdac480:bytes[off+y]==13?0x88847b:bytes[off+y]==1?0x777777:0x6a9951;
            double shade=.52+y/170.0;int rr=Math.min(255,(int)(((color>>16)&255)*shade)),gg=Math.min(255,(int)(((color>>8)&255)*shade)),bb=Math.min(255,(int)((color&255)*shade));height.setRGB(x,z,(rr<<16)|(gg<<8)|bb);
            if(bytes[off+y]==9){int bed=y;while(bed>0&&bytes[off+bed]==9)bed--;floors.add((int)bytes[off+bed]);if(surfaceBiomes[x*2+z*2*512]==7){riverBeds.add((int)bytes[off+bed]);riverDepths.add(y-bed);}}
        }
        for(int x=0;x<512;x++){int wx=centerX-256+x,wz=centerZ;byte[] bytes=terrain.surfaced(wx>>4,wz>>4);int off=((wx&15)*16+(wz&15))*128;for(int y=0;y<128;y++){int c=switch(bytes[off+y]){case 1->0x777777;case 2->0x6a9951;case 3->0x815b3d;case 9->0x315c99;case 12,24->0xdac480;case 13->0x88847b;case 7->0x222222;default->0xb7d1eb;};slice.setRGB(x,127-y,c);}}
        javax.imageio.ImageIO.write(height,"PNG",OUT.resolve("mountain_height.png").toFile());javax.imageio.ImageIO.write(slice,"PNG",OUT.resolve("mountain_slice.png").toFile());
        check(peak>=96&&grassHigh>0,"High mountains retain grass instead of a height96 stone cap");
        System.out.println("L TERRAIN center="+centerX+","+centerZ+" peak="+peak+" grass>=96="+grassHigh+" waterbed materials="+floors+" river materials="+riverBeds+" river depths="+riverDepths);
    }
}
