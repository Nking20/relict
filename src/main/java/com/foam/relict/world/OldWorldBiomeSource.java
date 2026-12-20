package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.world.legacy.LegacyBiomeLayers;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldWorldBiomeSource extends BiomeSource {
    public static final int RAINFOREST_FOLIAGE = 0x37b812;
    private static final ResourceKey<Biome> OLD_BIRCH = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_birch_forest"));
    private static final ResourceKey<Biome> LEAFLESS_BIRCH = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "leafless_birch_forest"));
    public static final MapCodec<OldWorldBiomeSource> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Biome.CODEC.listOf().fieldOf("biomes").forGetter(s->s.biomes),
        Codec.intRange(1,10).optionalFieldOf("land_chance",3).forGetter(s->s.landChance),
        Biome.CODEC.listOf().optionalFieldOf("potato_biomes",List.of()).forGetter(s->s.potatoBiomes),
        Biome.CODEC.optionalFieldOf("indev_woods").forGetter(s->s.indevWoods),
        Biome.CODEC.optionalFieldOf("leafless_birch").forGetter(s->s.leaflessBirch),
        RegistryOps.<Biome, OldWorldBiomeSource>retrieveGetter(Registries.BIOME)
    ).apply(i, (biomes, chance, potato, woods, leafless, lookup) -> {
        Optional<Holder<Biome>> grove = leafless;
        // Older saves have this biome list but no serialized grove field.
        if (grove.isEmpty() && biomes.size() > 5 && biomes.get(5).is(OLD_BIRCH)) {
            grove = lookup.get(LEAFLESS_BIRCH).map(holder -> holder);
        }
        var anomalies=List.of("classic_chunk","infdev_chunk","error_chunk").stream()
                .map(name->(Holder<Biome>)lookup.getOrThrow(ResourceKey.create(Registries.BIOME,
                        ResourceLocation.fromNamespaceAndPath("relict",name)))).toList();
        return new OldWorldBiomeSource(biomes, chance, potato, woods, grove, anomalies, lookup.get(EternalNight.BIOME).map(holder -> holder), lookup.get(AncientPlains.BIOME).map(holder -> holder));
    }));
    private final List<Holder<Biome>> anomalies;
    private final Optional<Holder<Biome>> eternalNight, ancientPlains;
    private final List<Holder<Biome>> biomes;
    private final List<Holder<Biome>> potatoBiomes;
    private final Optional<Holder<Biome>> indevWoods;
    private final Optional<Holder<Biome>> leaflessBirch;
    public final int landChance;
    private volatile Seeded seeded;
    interface AncientExclusion { boolean contains(int quartCenterX,int quartCenterZ); }
    private volatile AncientExclusion ancientExclusion=(x,z)->false;
    void excludeAncient(AncientExclusion exclusion){ancientExclusion=exclusion;}
    public OldWorldBiomeSource(List<Holder<Biome>> biomes,int chance){
        this(biomes,chance,List.of());
    }
    public OldWorldBiomeSource(List<Holder<Biome>> biomes,int chance,List<Holder<Biome>> potatoBiomes){
        this(biomes,chance,potatoBiomes,Optional.empty());
    }
    public OldWorldBiomeSource(List<Holder<Biome>> biomes,int chance,List<Holder<Biome>> potatoBiomes,
                               Optional<Holder<Biome>> indevWoods){
        this(biomes, chance, potatoBiomes, indevWoods, Optional.empty(),List.of(),Optional.empty(),Optional.empty());
    }
    private OldWorldBiomeSource(List<Holder<Biome>> biomes, int chance, List<Holder<Biome>> potatoBiomes,
                                Optional<Holder<Biome>> indevWoods, Optional<Holder<Biome>> leaflessBirch,List<Holder<Biome>> anomalies, Optional<Holder<Biome>> eternalNight, Optional<Holder<Biome>> ancientPlains) {
        this.ancientPlains=ancientPlains;
        this.eternalNight=eternalNight;
        this.anomalies=anomalies;
        this.indevWoods=indevWoods;
        this.leaflessBirch = leaflessBirch;
        if(biomes.size()<8 || biomes.size()>10)throw new IllegalArgumentException("Expected eight legacy biomes, optional rainforest and classic jungle");
        if(!potatoBiomes.isEmpty() && potatoBiomes.size()!=PotatoRegion.BiomeKind.values().length)
            throw new IllegalArgumentException("Expected five potato biomes in region order");
        this.potatoBiomes=List.copyOf(potatoBiomes);
        this.biomes=List.copyOf(biomes);landChance=chance;seeded=new Seeded(0,chance,0,0);
    }
    public void bindSeed(long seed) {
        bindSeed(seed, seeded.wallRadius, seeded.farLandsStart);
    }

    void bindSeed(long seed, int wallRadius, int farLandsStart) {
        if (seeded.seed != seed || seeded.wallRadius != wallRadius || seeded.farLandsStart != farLandsStart) {
            seeded = new Seeded(seed, landChance, wallRadius, farLandsStart);
        }
    }
    @Override protected MapCodec<? extends BiomeSource> codec(){return CODEC;}
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes(){
        return Stream.concat(Stream.concat(Stream.concat(biomes.stream(),anomalies.stream()), potatoBiomes.stream()),
                Stream.concat(Stream.concat(indevWoods.stream(), leaflessBirch.stream()),Stream.concat(eternalNight.stream(),ancientPlains.stream())));
    }
    PotatoRegion potatoRegion(){return potatoBiomes.isEmpty() ? null : seeded.potato;}
    AnomalyTerrain.Region anomalyAt(int blockX, int blockZ) {
        var state = seeded;
        int x = (blockX & ~3) + 2;
        int z = (blockZ & ~3) + 2;
        return anomalyAt(state, x, z);
    }

    private AnomalyTerrain.Region anomalyAt(Seeded state, int x, int z) {
        if (anomalies.isEmpty()) return null;
        var region = AnomalyTerrain.regionAt(state.seed, x, z, state.wallRadius, state.farLandsStart);
        if (region == null || !potatoBiomes.isEmpty() && state.potato.sample(x, z).kind() != null) return null;
        for (int[] offset : LAND_PROBES) {
            int sampleX = x + offset[0], sampleZ = z + offset[1];
            int id = state.biomeAt(sampleX, sampleZ);
            if (id == 0 || id == 7) return null; // Do not replace legacy oceans or rivers.
        }
        return region;
    }

    private static final int[][] LAND_PROBES = {{0, 0}, {-4, 0}, {4, 0}, {0, -4}, {0, 4}};

    long terrainSeed(){return seeded.seed;}
    boolean ancientAt(int blockX,int blockZ){
        var state=seeded;
        if(ancientPlains.isEmpty() || !AncientPlains.region(state.seed,(blockX&~3)+2,(blockZ&~3)+2,state.wallRadius))return false;
        return getNoiseBiome(blockX>>2,16,blockZ>>2,null).is(AncientPlains.BIOME);
    }

    @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler ignored){
        return selectBiome(x,z,true);
    }
    Holder<Biome> preAncientBiome(int x,int z){return selectBiome(x,z,false);}
    private Holder<Biome> selectBiome(int x,int z,boolean allowAncient){
        int bx=(x<<2)+2,bz=(z<<2)+2;
        var state=seeded;
        // Continuous biome footprint; existing chunks retain their recorded biome palette.
        if (eternalNight.isPresent() && EternalNight.region(state.seed,bx,bz)) return eternalNight.get();
        if(!potatoBiomes.isEmpty()){
            var kind=state.potato.sample(bx,bz).kind();
            if(kind!=null)return potatoBiomes.get(kind.ordinal());
        }
        var region = anomalyAt(state, bx, bz);
        if (region != null) return anomalies.get(region.kind().ordinal());
        int id = state.biomeAt(bx, bz);
        // A coherent climate overlay on legacy forest. It does not touch the terrain density
        // mapping or the eight indices serialized by older versions of PRIM.
        if(id==4){
            if(biomes.size()>=9 && state.rainforestAt(bx,bz))id=8;
            else if(biomes.size()==10 && state.jungleAt(bx,bz))id=9;
            else if(indevWoods.isPresent() && state.woodsAt(bx,bz))return indevWoods.get();
        }
        if (id == 5 && leaflessBirch.isPresent() && state.leaflessAt(bx, bz)) return leaflessBirch.get();
        // Only overlay ordinary terrestrial biomes, not the Far Lands or rare historical forests.
        boolean farLands=state.farLandsStart>0 && Math.max(Math.abs((long)bx), Math.abs((long)bz))
                >=Math.max(1,state.farLandsStart-3);
        if(allowAncient && id>0 && id<7 && !farLands && ancientPlains.isPresent()
                && AncientPlains.region(state.seed,bx,bz,state.wallRadius) && !ancientExclusion.contains(bx,bz)) return ancientPlains.get();
        return biomes.get(id);
    }
    private static final class Seeded {
        final long seed;final LegacyBiomeLayers layers;
        final int wallRadius, farLandsStart;
        final ImprovedNoise warmth, moisture, jungle, woods;
        final PotatoRegion potato;
        final ThreadLocal<LinkedHashMap<Long,int[]>> tiles=ThreadLocal.withInitial(()->new LinkedHashMap<>(64,.75F,true){
            @Override protected boolean removeEldestEntry(Map.Entry<Long,int[]> e){return size()>64;}
        });
        int biomeAt(int x, int z) {
            int cx = x >> 4, cz = z >> 4;
            long key = ((long) cx << 32) ^ (cz & 0xffffffffL);
            int[] tile = tiles.get().computeIfAbsent(key, ignored -> layers.surface(cx * 16, cz * 16, 16, 16));
            return tile[(x & 15) + (z & 15) * 16];
        }

        Seeded(long seed,int chance,int wallRadius,int farLandsStart){
            this.wallRadius = wallRadius;
            this.farLandsStart = farLandsStart;
            this.seed=seed;layers=new LegacyBiomeLayers(seed,chance);
            potato=new PotatoRegion(seed);
            var random=RandomSource.create(seed^0x41F2F7629AE17239L);
            warmth=new ImprovedNoise(random);moisture=new ImprovedNoise(random);
            jungle=new ImprovedNoise(RandomSource.create(seed^0x5479B48A01F3EC61L));
            woods=new ImprovedNoise(RandomSource.create(seed^0x38BDCD66630C4F05L));
        }
        boolean woodsAt(int x,int z){
            // One broad field, with a smaller perturbation to soften the boundary.
            return woods.noise(x/440.0,0,z/440.0) + .16*woods.noise(x/105.0,23.5,z/105.0) > .21;
        }
        boolean leaflessAt(int x, int z) {
            int cellSize = 144;
            int cellX = Math.floorDiv(x, cellSize);
            int cellZ = Math.floorDiv(z, cellSize);
            long key = net.minecraft.util.Mth.getSeed(cellX, 0, cellZ) ^ Long.rotateLeft(seed, 17);
            if (Math.floorMod(key, 3) != 0) return false;
            int dx = Math.floorMod(x, cellSize) - (46 + Math.floorMod(key >>> 13, 53));
            int dz = Math.floorMod(z, cellSize) - (46 + Math.floorMod(key >>> 28, 53));
            int radius = 27 + Math.floorMod(key >>> 41, 13);
            return dx * dx + dz * dz < radius * radius;
        }
        boolean rainforestAt(int x,int z){
            return warmth.noise(x/460.0,0,z/460.0)>-0.08 && moisture.noise(x/285.0,0,z/285.0)>0.21;
        }
        boolean jungleAt(int x,int z){
            return warmth.noise(x/460.0,0,z/460.0)>-0.15 && jungle.noise(x/310.0,0,z/310.0)>0.28;
        }
    }
    @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.BIOME_SOURCE,ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"old_biomes"),()->CODEC);}
}
