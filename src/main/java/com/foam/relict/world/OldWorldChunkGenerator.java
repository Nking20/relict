package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.legacy.LegacyBetaTerrain;
import com.foam.relict.world.legacy.LegacyCaves;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Own terrain density, retaining native structure/carver/feature scheduling. */
@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldWorldChunkGenerator extends NoiseBasedChunkGenerator {
    public static final int WORLD_HEIGHT = 256;
    private static final int TERRAIN_HEIGHT = LegacyBetaTerrain.HEIGHT;
    public static final int DEFAULT_COORDINATE_WALL_RADIUS=512;
    public static final int DEFAULT_FAR_LANDS_START=8192;
    public static final MapCodec<OldWorldChunkGenerator> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        BiomeSource.CODEC.fieldOf("biome_source").forGetter(OldWorldChunkGenerator::getBiomeSource),
        NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(OldWorldChunkGenerator::generatorSettings),
        Codec.intRange(0,30_000_000).optionalFieldOf("coordinate_wall_radius",DEFAULT_COORDINATE_WALL_RADIUS)
                .forGetter(OldWorldChunkGenerator::coordinateWallRadius),
        Codec.intRange(0,30_000_000).optionalFieldOf("far_lands_start",DEFAULT_FAR_LANDS_START)
                .forGetter(OldWorldChunkGenerator::farLandsStart),
        Codec.BOOL.optionalFieldOf("monoliths",false).forGetter(OldWorldChunkGenerator::monolithsEnabled),
        Codec.BOOL.optionalFieldOf("gentle_relief",false).forGetter(g->g.gentleRelief)
    ).apply(i,OldWorldChunkGenerator::new));
    private final int coordinateWallRadius;
    private final int farLandsStart;
    private final boolean monolithsEnabled;
    private final boolean gentleRelief;
    private final OldWorldStructureSpacing structureSpacing = new OldWorldStructureSpacing();
    private volatile TerrainState terrain;
    private record TerrainState(LegacyBetaTerrain legacy, InfdevMonoliths monoliths) {
        InfdevMonoliths.Field monolithField(int x, int z) {
            return monoliths == null ? null : monoliths.at(x, z);
        }
    }
    public OldWorldChunkGenerator(BiomeSource source,Holder<NoiseGeneratorSettings> settings){
        this(source,settings,DEFAULT_COORDINATE_WALL_RADIUS,DEFAULT_FAR_LANDS_START);
    }
    public OldWorldChunkGenerator(BiomeSource source,Holder<NoiseGeneratorSettings> settings,int coordinateWallRadius,int farLandsStart){
        this(source,settings,coordinateWallRadius,farLandsStart,false);
    }
    public OldWorldChunkGenerator(BiomeSource source,Holder<NoiseGeneratorSettings> settings,int coordinateWallRadius,int farLandsStart,boolean monolithsEnabled){
        this(source,settings,coordinateWallRadius,farLandsStart,monolithsEnabled,false);
    }
    public OldWorldChunkGenerator(BiomeSource source,Holder<NoiseGeneratorSettings> settings,int coordinateWallRadius,int farLandsStart,boolean monolithsEnabled,boolean gentleRelief){
        super(source,settings);
        this.gentleRelief=gentleRelief;
        if(!(source instanceof OldWorldBiomeSource))throw new IllegalArgumentException("PRIM legacy biome source required");
        if(getGenDepth()!=WORLD_HEIGHT||getMinY()!=0)throw new IllegalArgumentException("PRIM old world requires height256/minY0");
        this.coordinateWallRadius=coordinateWallRadius;
        this.farLandsStart=farLandsStart;
        this.monolithsEnabled=monolithsEnabled;
        bindSeed(0);
    }
    public int coordinateWallRadius(){return coordinateWallRadius;}
    public int farLandsStart(){return farLandsStart;}
    boolean monolithsEnabled(){return monolithsEnabled;}
    public void bindSeed(long seed){
        bindSeed(seed, null, List.of());
    }
    private void bindSeed(long seed, ChunkGeneratorStructureState structures, List<InfdevMonoliths.ReservedSite> sites){
        var source=(OldWorldBiomeSource)getBiomeSource();
        source.bindSeed(seed, coordinateWallRadius, farLandsStart);
        var region = source.potatoRegion();
        var legacy = new LegacyBetaTerrain(seed,source.landChance,getSeaLevel(),farLandsStart,
                !gentleRelief ? null : (x,z) -> region == null || region.sample(x,z).kind() == null);
        var initialized = new TerrainState(legacy, monolithsEnabled
                ? new InfdevMonoliths(seed,getSeaLevel(),coordinateWallRadius,farLandsStart,legacy,source.potatoRegion(),structures,sites)
                : null);
        terrain=initialized;
        source.excludeAncient((x,z)->{
            var field=initialized.monolithField(x,z);
            if(field==null)return false;
            for(int dx=-2;dx<=1;dx++)for(int dz=-2;dz<=1;dz++){
                if(field.covering(x+dx,z+dz)!=null)return true;
            }
            return false;
        });
    }
    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures,RandomState random,long seed){
        // Native state creation also takes the list of possible biomes.
        ((OldWorldBiomeSource)getBiomeSource()).bindSeed(seed, coordinateWallRadius, farLandsStart);
        var state=super.createState(structures,random,seed);
        var sites=new ArrayList<InfdevMonoliths.ReservedSite>();
        if(monolithsEnabled){
            reserve(structures,sites,"old_strongholds",128,random);
            reserve(structures,sites,"old_mineshafts",32,random);
            reserve(structures,sites,"old_villages",80,random);
        }
        bindSeed(seed,state,sites);
        return state;
    }

    @Override public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state,
                                           StructureManager manager, ChunkAccess chunk,
                                           net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates) {
        var existing = new HashSet<net.minecraft.world.level.levelgen.structure.Structure>();
        chunk.getAllStarts().forEach((structure,start)->{if(start.isValid())existing.add(structure);});
        super.createStructures(registries,state,manager,chunk,templates);
        structureSpacing.removeOverlaps(this,registries,state,chunk,templates,existing);
    }
    private void reserve(HolderLookup<StructureSet> structures,List<InfdevMonoliths.ReservedSite> sites,String name,int clearance,RandomState random){
        var key=ResourceKey.create(Registries.STRUCTURE_SET,ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,name));
        structures.get(key).ifPresent(holder->sites.add(new InfdevMonoliths.ReservedSite(holder.value().placement(),clearance,(x,z)->{
            // Planned pillars rely on the old structure eligibility, without re-entering the ancient overlay.
        var biome=((OldWorldBiomeSource)getBiomeSource()).preAncientBiome((x<<2)+2,(z<<2)+2);
            return holder.value().structures().stream().anyMatch(entry->entry.structure().value().biomes().contains(biome));
        })));
    }
    InfdevMonoliths.Field monolithField(int x,int z){return terrain.monolithField(x,z);}
    InfdevMonoliths monolithPlanner(){return terrain.monoliths();}
    InfdevMonoliths.Footprint monolithFootprint(int x,int z){
        var field=monolithField(x,z);
        return field==null?null:field.primary();
    }
    @Override protected MapCodec<? extends ChunkGenerator> codec(){return CODEC;}
    public static BlockState state(int id){return switch(id){
        case 1->ModBlocks.STONE.get().defaultBlockState();case 2->ModBlocks.GRASS_BLOCK.get().defaultBlockState();
        case 3->ModBlocks.DIRT.get().defaultBlockState();case 7->Blocks.BEDROCK.defaultBlockState();
        case 9->Blocks.WATER.defaultBlockState();case 12->ModBlocks.SAND.get().defaultBlockState();
        case 13->ModBlocks.GRAVEL.get().defaultBlockState();case 24->ClassicExpansion.SANDSTONE.get().defaultBlockState();
        case AnomalyTerrain.COAL -> ModBlocks.COAL_ORE.get().defaultBlockState();
        case AnomalyTerrain.IRON -> ModBlocks.IRON_ORE.get().defaultBlockState();
        default->Blocks.AIR.defaultBlockState();
    };}
    private AncientPlains.Surface ancientSurface(int x,int z) {
        var source=(OldWorldBiomeSource)getBiomeSource();
        return source.ancientAt(x,z)?AncientPlains.surface(source.terrainSeed(),x,z,getSeaLevel()):null;
    }
    private BlockState ancientBlock(AncientPlains.Surface surface,int y,int raw,int surfaced) {
        // The old generator adds its irregular floor in the surface pass, not in raw density.
        if(surfaced==7)return Blocks.BEDROCK.defaultBlockState();
        if(y>surface.y())return Blocks.AIR.defaultBlockState();
        if(y==surface.y()){
            if(surface.bedrock())return Blocks.BEDROCK.defaultBlockState();
            if(!surface.bare())return ModBlocks.ANCIENT_GRASS_BLOCK.get().defaultBlockState();
        }
        if(y<surface.y()-3 && (raw==0||raw==9))return state(raw);
        return ModBlocks.ANCIENT_COBBLESTONE.get().defaultBlockState();
    }
    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender,RandomState random,StructureManager structures,ChunkAccess chunk){
        var sampler = terrain;
        byte[] raw=sampler.legacy.raw(chunk.getPos().x,chunk.getPos().z),legacySurface=null;var p=new BlockPos.MutableBlockPos();
        var field=sampler.monolithField(chunk.getPos().getMinBlockX(),chunk.getPos().getMinBlockZ());
        var region=((OldWorldBiomeSource)getBiomeSource()).potatoRegion();
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            int bx=chunk.getPos().getMinBlockX()+x,bz=chunk.getPos().getMinBlockZ()+z;
            int offset=(x*16+z)*TERRAIN_HEIGHT;
            var ancient=ancientSurface(bx,bz);
            if(ancient!=null){
                if(legacySurface==null)legacySurface=sampler.legacy.surfaced(chunk.getPos().x,chunk.getPos().z);
                for(int y=0;y<TERRAIN_HEIGHT;y++){
                    var material=ancientBlock(ancient,y,raw[offset+y]&255,legacySurface[offset+y]&255);
                    if(!material.isAir())chunk.setBlockState(p.set(bx,y,bz),material,false);
                }
                continue;
            }
            var monolith=field==null?null:field.covering(bx,bz);
            int depth=monolith==null?-1:monolith.depth(bx,bz);
            var anomaly=depth<0?anomalyColumn(bx,bz,raw,offset):null;
            int floor=depth<0&&anomaly==null?regionalFloor(region,raw,offset,bx,bz):-1;
            int legacyTop=floor<0 ? TERRAIN_HEIGHT : solidTop(raw,offset);
            for(int y=0;y<TERRAIN_HEIGHT;y++){
                int id=depth>=0?monolith.block(depth,bx,bz,y):raw[offset+y]&255;
                if(anomaly!=null)id=anomaly.block(y,id);
                else if(y>legacyTop && y<=floor)id=1;
                if(id!=0)chunk.setBlockState(p.set(bx,y,bz),state(id),false);
            }
        }
        Heightmap.primeHeightmaps(chunk,EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG,Heightmap.Types.WORLD_SURFACE_WG));
        return CompletableFuture.completedFuture(chunk);
    }
    @Override public void buildSurface(WorldGenRegion level,StructureManager structures,RandomState random,ChunkAccess chunk){
        applyLegacySurface(chunk);
        applyPotatoSurface(chunk);
        applyCoordinateWalls(chunk);
    }
    private AnomalyTerrain.Column anomalyColumn(int x,int z,byte[] raw,int offset){
        var region=((OldWorldBiomeSource)getBiomeSource()).anomalyAt(x,z);
        return region==null?null:region.column(x,z,solidTop(raw,offset),getSeaLevel());
    }

    private int regionalFloor(PotatoRegion region,byte[] raw,int offset,int x,int z){
        if(region==null)return -1;
        var sample=region.sample(x,z);
        if(sample.kind()==null)return -1;
        int legacyTop=solidTop(raw,offset);
        int floor=region.terrainFloor(x,z,getSeaLevel(),legacyTop,sample);
        return floor>legacyTop ? floor : -1;
    }
    private static int solidTop(byte[] raw,int offset){
        for(int y=TERRAIN_HEIGHT-1;y>=0;y--)if(raw[offset+y]==1)return y;
        return 0;
    }
    private void applyPotatoSurface(ChunkAccess chunk){
        var region=((OldWorldBiomeSource)getBiomeSource()).potatoRegion();
        if(region==null)return;
        byte[] raw=terrain.legacy.raw(chunk.getPos().x,chunk.getPos().z);
        var pos=new BlockPos.MutableBlockPos();
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            int bx=chunk.getPos().getMinBlockX()+x,bz=chunk.getPos().getMinBlockZ()+z;
            if(ancientSurface(bx,bz)!=null)continue;
            var sample=region.sample(bx,bz);
            if(sample.kind()==null)continue;
            int top=region.terrainFloor(bx,bz,getSeaLevel(),solidTop(raw,(x*16+z)*TERRAIN_HEIGHT),sample);
            var cover=switch(sample.kind()){
                case FIELDS,ARBORETUM -> PotatoIslandBlocks.PEELGRASS.get();
                case CORRUPTION -> PotatoIslandBlocks.CORRUPTED.get();
                case WASTELAND -> region.wastelandSurface(bx,bz);
                case HASH -> PotatoIslandBlocks.GRAVTATER.get();
            };
            chunk.setBlockState(pos.set(bx,top,bz),cover.defaultBlockState(),false);
            for(int depth=1;depth<=3 && top-depth>0;depth++){
                pos.set(bx,top-depth,bz);
                if(chunk.getBlockState(pos).isSolid())chunk.setBlockState(pos,PotatoIslandBlocks.TERRE.get().defaultBlockState(),false);
            }
            int bottom = (int)((top - 4) * (1 - sample.land()));
            var potone = PotatoIslandBlocks.POTONE.get().defaultBlockState();
            var stone = ModBlocks.STONE.get();
            for (int y = top - 4; y > Math.max(0, bottom); y--) {
                if (chunk.getBlockState(pos.set(bx, y, bz)).is(stone)) chunk.setBlockState(pos, potone, false);
            }
        }
    }
    public void applyCoordinateWalls(ChunkAccess chunk){InfdevCoordinateWalls.generate(chunk,coordinateWallRadius);}
    public void applyLegacySurface(ChunkAccess chunk){
        var sampler=terrain;
        byte[] raw=sampler.legacy.raw(chunk.getPos().x,chunk.getPos().z),surface=sampler.legacy.surfaced(chunk.getPos().x,chunk.getPos().z);
        var field=sampler.monolithField(chunk.getPos().getMinBlockX(),chunk.getPos().getMinBlockZ());
        var p=new BlockPos.MutableBlockPos();
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            int bx=chunk.getPos().getBlockX(x),bz=chunk.getPos().getBlockZ(z);
            if(ancientSurface(bx,bz)!=null || field!=null && field.covering(bx,bz)!=null)continue;
            if(((OldWorldBiomeSource)getBiomeSource()).anomalyAt(bx,bz)!=null)continue;
            for(int y=0;y<TERRAIN_HEIGHT;y++){
                int index=(x*16+z)*TERRAIN_HEIGHT+y;
                if(raw[index]!=surface[index])chunk.setBlockState(p.set(bx,y,bz),state(surface[index]&255),false);
            }
        }
    }
    @Override public void applyCarvers(WorldGenRegion level,long seed,RandomState random,BiomeManager biomes,StructureManager structures,ChunkAccess chunk,GenerationStep.Carving step){
        if(step==GenerationStep.Carving.AIR)applyLegacyCaves(chunk,level,seed);
    }
    /** Native pipeline adapter; original algorithms operate on their own per-call byte buffer. */
    public void applyLegacyCaves(ChunkAccess chunk,LevelReader level,long seed){
        byte[] before=new byte[16*16*TERRAIN_HEIGHT];var p=new BlockPos.MutableBlockPos();
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<TERRAIN_HEIGHT;y++){
            var s=chunk.getBlockState(p.set(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z));
            int id=s.isAir()?0:s.is(ModBlocks.STONE.get())||s.is(PotatoIslandBlocks.POTONE.get())?1:s.is(ModBlocks.GRASS_BLOCK.get())?2:s.is(ModBlocks.DIRT.get())?3:
                s.getFluidState().is(net.minecraft.tags.FluidTags.WATER)?9:127;
            before[(x*16+z)*TERRAIN_HEIGHT+y]=(byte)id;
        }
        byte[] carved=before.clone();LegacyCaves.carve(seed,chunk.getPos().x,chunk.getPos().z,carved);
        var mask=chunk instanceof ProtoChunk proto?proto.getOrCreateCarvingMask(GenerationStep.Carving.AIR):null;
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=1;y<=120;y++){
            int index=(x*16+z)*TERRAIN_HEIGHT+y;if(before[index]==carved[index])continue;
            p.set(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z);
            if(carved[index]==0||carved[index]==10){
                boolean water=false;
                for(Direction direction:Direction.values()){
                    var neighbor=p.relative(direction);int nx=neighbor.getX()-chunk.getPos().getMinBlockX(),nz=neighbor.getZ()-chunk.getPos().getMinBlockZ(),ny=neighbor.getY();
                    if(nx>=0&&nx<16&&nz>=0&&nz<16&&ny>=0&&ny<TERRAIN_HEIGHT)water|=before[(nx*16+nz)*TERRAIN_HEIGHT+ny]==9;
                    else if(level!=null)water|=level.getFluidState(neighbor).is(net.minecraft.tags.FluidTags.WATER);
                }
                if(water)continue; // Preserve a real water seal across chunk seams.
            }
            var state=carved[index]==10?com.foam.relict.expansion.ClassicFluids.BLOCK.get().defaultBlockState():state(carved[index]&255);
            chunk.setBlockState(p,state,false);if(mask!=null&&(state.isAir()||!state.getFluidState().isEmpty()))mask.set(x,y,z);
        }
    }
    @Override public int getBaseHeight(int x,int z,Heightmap.Types type,LevelHeightAccessor height,RandomState random){
        var sampler=terrain;
        var field=sampler.monolithField(x,z);
        var ancient=ancientSurface(x,z);
        if(ancient!=null)return ancient.y()+1;
        if(field!=null && field.covering(x,z)!=null)return TERRAIN_HEIGHT;
        byte[] raw=sampler.legacy.raw(x>>4,z>>4);int offset=((x&15)*16+(z&15))*TERRAIN_HEIGHT;
        var anomaly=anomalyColumn(x,z,raw,offset);
        int floor=anomaly==null?regionalFloor(((OldWorldBiomeSource)getBiomeSource()).potatoRegion(),raw,offset,x,z):-1;
        int legacyTop=floor<0 ? TERRAIN_HEIGHT : solidTop(raw,offset);
        for(int y=TERRAIN_HEIGHT-1;y>=0;y--){
            int id=raw[offset+y]&255;
            if(anomaly!=null)id=anomaly.block(y,id);
            else if(y>legacyTop && y<=floor)id=1;
            if(type.isOpaque().test(state(id)))return y+1;
        }
        return 0;
    }
    @Override public NoiseColumn getBaseColumn(int x,int z,LevelHeightAccessor height,RandomState random){
        var sampler=terrain;
        BlockState[] column=new BlockState[getGenDepth()];
        var field=sampler.monolithField(x,z);
        var monolith=field==null?null:field.covering(x,z);
        int depth=monolith==null?-1:monolith.depth(x,z);
        var ancient=ancientSurface(x,z);
        if(ancient!=null){
            byte[] raw=sampler.legacy.raw(x>>4,z>>4);
            int offset=((x&15)*16+(z&15))*TERRAIN_HEIGHT;
            byte[] surfaced=sampler.legacy.surfaced(x>>4,z>>4);
            for(int y=0;y<TERRAIN_HEIGHT;y++)column[y]=ancientBlock(ancient,y,raw[offset+y]&255,surfaced[offset+y]&255);
        }else if(depth>=0){
            for(int y=0;y<TERRAIN_HEIGHT;y++)column[y]=state(monolith.block(depth,x,z,y));
        }else{
            byte[] raw=sampler.legacy.raw(x>>4,z>>4);int offset=((x&15)*16+(z&15))*TERRAIN_HEIGHT;
            var anomaly=anomalyColumn(x,z,raw,offset);
            int floor=anomaly==null?regionalFloor(((OldWorldBiomeSource)getBiomeSource()).potatoRegion(),raw,offset,x,z):-1;
            int legacyTop=floor<0 ? TERRAIN_HEIGHT : solidTop(raw,offset);
            for(int y=0;y<TERRAIN_HEIGHT;y++){
                int id=raw[offset+y]&255;
                if(anomaly!=null)id=anomaly.block(y,id);
                else if(y>legacyTop && y<=floor)id=1;
                column[y]=state(id);
            }
        }
        Arrays.fill(column,TERRAIN_HEIGHT,column.length,Blocks.AIR.defaultBlockState());
        return new NoiseColumn(getMinY(),column);
    }
    @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.CHUNK_GENERATOR,ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"old_terrain"),()->CODEC);}
}
