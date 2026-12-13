import com.foam.relict.world.FarmsteadStructure;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.HistoricalMobs;
import com.foam.relict.registry.ModBlocks;
import com.google.gson.Gson;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.resources.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.*;

/** Native blueprint, chunk clipping, crop support and resident save/retry checks. */
class FarmsteadProbe {
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    static final class SlopedRegion extends AdditionTProbe.Region {
        final Map<BlockPos,Integer> heights=new HashMap<>();
        BoundingBox activeClip;
        SlopedRegion()throws Exception{super(AdditionTProbe.world());}
        int height(int x,int z){return heights.getOrDefault(new BlockPos(x,0,z),65);}
        @Override net.minecraft.world.level.block.state.BlockState get(BlockPos p){
            var placed=blocks.get(p);if(placed!=null)return placed;
            int h=height(p.getX(),p.getZ());
            return p.getY()>h?Blocks.AIR.defaultBlockState():p.getY()==h?
                    ModBlocks.GRASS_BLOCK.get().defaultBlockState():ModBlocks.DIRT.get().defaultBlockState();
        }
        @Override public Object invoke(Object proxy,java.lang.reflect.Method method,Object[] args)throws Throwable{
            if(method.getName().equals("getHeight")&&args!=null&&args.length==3)return height((int)args[1],(int)args[2])+1;
            if(method.getName().equals("setBlock"))check(activeClip.isInside((BlockPos)args[0]),"Terrain writes stay in current generation clip");
            if(method.getName().equals("getRawBrightness"))return 15;
            if(method.getName().equals("canSeeSky"))return true;
            return super.invoke(proxy,method,args);
        }
    }
    static void slopes()throws Exception{
        for(int kind=0;kind<2;kind++)for(int rotation=0;rotation<4;rotation++)for(int end:new int[]{-2,2}){
            Map<BlockPos,net.minecraft.world.level.block.state.BlockState> reference=null;
            for(boolean reverse:new boolean[]{false,true}){
                var piece=new FarmsteadStructure.FarmPiece(new BlockPos(0,67,0),kind,1,rotation);
                var region=new SlopedRegion();
                for(int x=-4;x<=23;x++)for(int z=-4;z<=23;z++){
                    var p=piece.world(new BlockPos(x,0,z));
                    region.heights.put(new BlockPos(p.getX(),0,p.getZ()),z>=13?67+end:x>=20?70:x>=12?68:65);
                }
                // Terrain/log obstructions at the door route and plot entrance must be cleared.
                for(int z:new int[]{12,16,19})for(int y=1;y<=3;y++)
                    region.blocks.put(piece.world(new BlockPos(4,y,z)),ModBlocks.OAK_LOG.get().defaultBlockState());
                for(int y=1;y<=4;y++)region.blocks.put(piece.world(new BlockPos(15,y,9)),ModBlocks.DIRT.get().defaultBlockState());
                var clips=new ArrayList<BoundingBox>();
                for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)clips.add(new BoundingBox(x*16,0,z*16,x*16+15,127,z*16+15));
                if(reverse)Collections.reverse(clips);
                for(var clip:clips){
                    region.activeClip=clip;
                    piece.postProcess(region.level,null,null,RandomSource.create(1030),clip,new ChunkPos(clip.minX()>>4,clip.minZ()>>4),BlockPos.ZERO);
                }
                check(region.get(piece.world(new BlockPos(1,-1,1))).is(ModBlocks.COBBLESTONE.get()),"Exposed house footing is supported by stone");
                check(region.get(piece.world(new BlockPos(0,-1,3))).is(ModBlocks.GRASS_BLOCK.get()),"Low edge rises one block through a grass apron");
                check(region.get(piece.world(new BlockPos(20,1,5))).is(ModBlocks.GRASS_BLOCK.get()),"High edge cuts down to a grass apron");
                for(var p:List.of(new BlockPos(4,1,12),new BlockPos(15,1,9)))
                    check(region.get(piece.world(p)).isAir()&&region.get(piece.world(p.above())).isAir(),"Plot gate and porch route have headroom");
                check(region.get(piece.world(new BlockPos(15,4,9))).isAir(),"No floating terrain cap above the plot gate");
                int previous=0,stairs=0;
                for(int z=13;z<=19;z++){
                    int h=Math.round(end*(z-12)/7F),base=h+(h<previous?1:0);
                    for(int x=3;x<=5;x++){
                        var p=piece.world(new BlockPos(x,base,z));var state=region.get(p);
                        check(state.is(ModBlocks.GRAVEL.get())||state.is(HistoricalContent.COBBLE_STAIRS.get()),"Continuous three-wide entry lane");
                        check(!region.get(p.below()).isAir(),"No floating entry lane");
                        check(region.get(p.above()).isAir()&&region.get(p.above(2)).isAir(),"Entry lane is walkable");
                        if(state.is(HistoricalContent.COBBLE_STAIRS.get())){
                            check(state.getValue(StairBlock.FACING)==Rotation.values()[rotation].rotate(end<0?Direction.NORTH:Direction.SOUTH),"Stairs face the upper landing");stairs++;
                        }
                    }
                    previous=h;
                }
                check(stairs==6,"Two half-step transitions across the lane");
                check(region.world.actors.size()==2,"Slope fitting preserves both residents");
                if(reference==null)reference=new HashMap<>(region.blocks);
                else check(reference.equals(region.blocks),"Reverse chunk order gives identical fitted terrain");
            }
        }
        System.out.println("TERRAIN FIT PASS: slopes, stone support, grass apron, stairs, headroom and reversed chunk order in all rotations.");
    }
    public static void main(String[] args)throws Exception{
        History020Probe.main(args);
        var preview=new ArrayList<Object>();
        var all=new BoundingBox(0,0,0,31,127,31);
        for(int kind=0;kind<2;kind++){
            var plan=FarmsteadStructure.blueprint(kind,91823);
            for(int x:new int[]{13,14,16,17})for(int z=3;z<=7;z++){
                var p=new BlockPos(x,1,z);var below=plan.get(p.below());
                check(below.is(ModBlocks.FARMLAND.get())&&below.getValue(FarmBlock.MOISTURE)==7,"Hydrated PRIM farmland");
                check(plan.get(new BlockPos(15,0,z)).is(Blocks.WATER),"Irrigation channel stays full");
            }
            check(plan.get(new BlockPos(4,1,kind==0?8:9)).is(HistoricalContent.OAK_DOOR.get()),"Doorway exists");
            preview.add(plan.entrySet().stream().filter(e->!e.getValue().isAir()).map(e->{
                var s=e.getValue();var props=new TreeMap<String,String>();
                s.getValues().forEach((key,value)->props.put(key.getName(),value.toString()));
                return Map.of("p",List.of(e.getKey().getX(),e.getKey().getY(),e.getKey().getZ()),
                        "id",BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString(),"props",props);
            }).toList());
            for(int turn=0;turn<4;turn++)for(long seed=0;seed<2;seed++){
                var region=new AdditionTProbe.Region(AdditionTProbe.world()){
                    @Override public Object invoke(Object proxy,java.lang.reflect.Method method,Object[] args)throws Throwable{
                        if(method.getName().equals("getRawBrightness"))return 15;
                        if(method.getName().equals("canSeeSky"))return true;
                        return super.invoke(proxy,method,args);
                    }
                };
                var piece=new FarmsteadStructure.FarmPiece(new BlockPos(0,65,0),kind,seed,turn);
                var visited=new ArrayList<BoundingBox>();
                for(int cx=0;cx<2;cx++)for(int cz=0;cz<2;cz++)visited.add(new BoundingBox(cx*16,0,cz*16,cx*16+15,127,cz*16+15));
                if((turn&1)==1)Collections.reverse(visited);
                for(var clip:visited)piece.postProcess(region.level,null,null,RandomSource.create(1),clip,new ChunkPos(clip.minX()>>4,clip.minZ()>>4),BlockPos.ZERO);
                check(region.world.actors.size()==piece.residentCount(),"Exactly 1–2 residents");
                check(region.world.actors.stream().allMatch(HistoricalMobs.Human.class::isInstance),"Only ordinary human NPCs");
                for(var e:plan.entrySet()){
                    var q=piece.world(e.getKey());
                    check(piece.getBoundingBox().isInside(q),"Every blueprint block inside piece bounds");
                }
                for(int slot=0;slot<piece.residentCount();slot++){
                    var p=piece.residentPosition(slot);
                    check(region.get(p).isAir()&&region.get(p.above()).isAir(),"Resident has two blocks headroom");
                }
                for(int x:new int[]{13,14,16,17})for(int z=3;z<=7;z++){
                    var p=piece.world(new BlockPos(x,1,z));
                    check(region.get(p).canSurvive(region.level,p),"Every rotated PRIM crop survives its soil");
                }
                var restored=new FarmsteadStructure.FarmPiece(piece.createTag(null));
                restored.spawnResidents(region.level,all);
                check(region.world.actors.size()==piece.residentCount(),"Reload cannot duplicate residents");
                var failing=new AdditionTProbe.Region(AdditionTProbe.world());failing.accept=false;
                var retry=new FarmsteadStructure.FarmPiece(new BlockPos(0,65,0),kind,seed,turn);
                retry.postProcess(failing.level,null,null,RandomSource.create(1),all,new ChunkPos(0,0),BlockPos.ZERO);
                check(retry.createTag(null).getInt("FarmResidents")==0,"Failed spawns remain retryable");
                failing.accept=true;retry.spawnResidents(failing.level,all);
                check(failing.world.actors.size()==retry.residentCount(),"Retry creates only the missing residents");
            }
        }
        Path dir=Path.of("build/tmp/farmstead-preview");Files.createDirectories(dir);
        Files.writeString(dir.resolve("blueprints.json"),new Gson().toJson(preview));
        var lookup=ExpansionEProbe.lookupForTests;
        var ops=RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,lookup);
        var json=ExpansionEProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").deepCopy();
        json.add("settings",ExpansionEProbe.json("worldgen/noise_settings/old_world.json"));
        var generator=com.foam.relict.world.OldWorldChunkGenerator.CODEC.codec().parse(ops,json).getOrThrow();
        generator.bindSeed(1030);
        // The standalone registry harness omits the loader's post-registration state cache pass.
        ModBlocks.STONE.get().getStateDefinition().getPossibleStates().forEach(net.minecraft.world.level.block.state.BlockState::initCache);
        var settings=net.minecraft.world.level.levelgen.NoiseGeneratorSettings.DIRECT_CODEC
                .parse(ops,ExpansionEProbe.json("worldgen/noise_settings/old_world.json")).getOrThrow();
        var randomState=RandomState.create(settings,lookup.lookupOrThrow(Registries.NOISE),1030);
        var set=lookup.lookupOrThrow(Registries.STRUCTURE_SET).getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,FarmsteadStructure.id("farmsteads"))).value();
        var spread=(net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)set.placement();
        for(String name:List.of("timber_farmhouse","stone_farmhouse")){
            var structure=lookup.lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE,FarmsteadStructure.id(name))).value();
            boolean found=false;int terrainSites=0;
            scan: for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++){
                var candidate=spread.getPotentialStructureChunk(1030,x*23,z*23);
                var c=new Structure.GenerationContext(AdditionTProbe.world().registryAccess(),generator,generator.getBiomeSource(),
                        randomState,null,1030,candidate,LevelHeightAccessor.create(0,128),structure.biomes()::contains);
                var stub=((FarmsteadStructure)structure).findGenerationPoint(c);
                if(stub.isPresent()){
                    terrainSites++;
                    var pos=stub.get().position();
                    if(structure.biomes().contains(generator.getBiomeSource().getNoiseBiome(
                            QuartPos.fromBlock(pos.getX()),QuartPos.fromBlock(pos.getY()),QuartPos.fromBlock(pos.getZ()),randomState.sampler()))){
                        found=true;System.out.println("NATURAL FARM: "+name+" "+pos);break scan;
                    }
                }
            }
            check(found,"Native terrain has a valid natural farmstead site: "+name+"; terrain-only candidates="+terrainSites);
        }
        slopes();
        System.out.println("FARMSTEAD PASS: 2 unique plans x 4 rotations x 2 populations; chunk order, crop survival, saved dedup, failed spawn retry.");
    }
}
