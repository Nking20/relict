package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class PotatoRegionStructure extends Structure {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "potato_region_site");
    public static final ResourceLocation COLOSSEUM = ID.withPath("potato_colosseum");
    private static final MapCodec<PotatoRegionStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i), Kind.CODEC.fieldOf("kind").forGetter(s -> s.kind)
    ).apply(i, PotatoRegionStructure::new));
    private static final StructureType<PotatoRegionStructure> TYPE = () -> CODEC;
    private static final StructurePieceType.ContextlessType PIECE = Site::new;
    private final Kind kind;

    public enum Kind implements StringRepresentable {
        VILLAGE("village", 23), MINE("mine", 19), PORTATOL("portatol", 12), ARENA("arena", 33), MOAI("moai", 14);

        private static final com.mojang.serialization.Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        private final String key;
        final int radius;

        Kind(String key, int radius) {
            this.key = key;
            this.radius = radius;
        }

        @Override public String getSerializedName() { return key; }
    }

    private PotatoRegionStructure(StructureSettings settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_TYPE, ID, () -> TYPE);
        event.register(Registries.STRUCTURE_PIECE, ID, () -> PIECE);
    }

    @Override public StructureType<?> type() { return TYPE; }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)) return Optional.empty();
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        var region = ((OldWorldBiomeSource) generator.getBiomeSource()).potatoRegion();
        if (region == null || region.sample(x, z).land() < 0.85) return Optional.empty();
        if (conflictsWithPyramid(x, z, kind.radius)) return Optional.empty();

        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        int radius = kind.radius;
        for (int dx = -radius; dx <= radius; dx += radius) {
            for (int dz = -radius; dz <= radius; dz += radius) {
                if (region.sample(x + dx, z + dz).kind() == null) return Optional.empty();
                int height = generator.getBaseHeight(x + dx, z + dz, Heightmap.Types.WORLD_SURFACE_WG,
                        context.heightAccessor(), context.randomState()) - 1;
                min = Math.min(min, height);
                max = Math.max(max, height);
            }
        }
        if (min < generator.getSeaLevel() + 2 || max - min > (kind == Kind.MINE ? 18 : 12)) {
            return Optional.empty();
        }
        int centerHeight = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState()) - 1;
        var center = new BlockPos(x, centerHeight, z);
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new Site(center, kind, seed))));
    }

    private static boolean conflictsWithPyramid(int x, int z, int radius) {
        if (x < -radius || z < -radius) return false;
        for (int regionX = Math.max(0, (x - radius - 64) >> 10); regionX <= (x + radius + 64) >> 10; regionX++) {
            for (int regionZ = Math.max(0, (z - radius - 64) >> 10); regionZ <= (z + radius + 64) >> 10; regionZ++) {
                var pyramid = HistoricalStructures.pyramidCenter(regionX, regionZ);
                if (Math.abs(pyramid.getX() - x) <= radius + 64 && Math.abs(pyramid.getZ() - z) <= radius + 64) return true;
            }
        }
        return false;
    }

    public static final class Site extends StructurePiece {
        private final BlockPos center;
        private final Kind kind;
        private final long seed;
        private final boolean groupedMoai, workshop;

        private Site(BlockPos center, Kind kind, long seed) {
            super(PIECE, 0, new BoundingBox(center.getX() - kind.radius, center.getY() - 18, center.getZ() - kind.radius,
                    center.getX() + kind.radius, center.getY() + (kind == Kind.ARENA ? 32 : 16), center.getZ() + kind.radius));
            this.center = center;
            this.kind = kind;
            this.seed = seed;
            this.groupedMoai = kind == Kind.MOAI;
            this.workshop = kind == Kind.VILLAGE && RandomSource.create(seed ^ 0x57a4deL).nextInt(4) != 0;
        }

        Site(CompoundTag tag) {
            super(PIECE, tag);
            center = BlockPos.of(tag.getLong("Center"));
            kind = Kind.valueOf(tag.getString("Kind"));
            seed = tag.getLong("Seed");
            groupedMoai = tag.getBoolean("GroupedMoai");
            workshop = tag.getBoolean("Workshop");
        }

        public BlockPos center() { return center; }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("Center", center.asLong());
            tag.putString("Kind", kind.name());
            tag.putLong("Seed", seed);
            if(groupedMoai)tag.putBoolean("GroupedMoai",true);
            if(workshop)tag.putBoolean("Workshop",true);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            PotatoAdventureStructures.build(level, clip, center, kind, seed, groupedMoai, workshop);
        }
    }
}
