package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ClassicJungleTemple extends Structure {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "classic_jungle_temple");
    private static final ResourceLocation BIOME_ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "classic_jungle");
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, ID.withPrefix("chests/"));
    public static final MapCodec<ClassicJungleTemple> CODEC = simpleCodec(ClassicJungleTemple::new);
    private static final StructureType<ClassicJungleTemple> TYPE = () -> CODEC;
    private static final StructurePieceType.ContextlessType PIECE = Piece::new;

    public ClassicJungleTemple(StructureSettings settings) { super(settings); }

    @Override public StructureType<?> type() { return TYPE; }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_TYPE, ID, () -> TYPE);
        event.register(Registries.STRUCTURE_PIECE, ID, () -> PIECE);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)) return Optional.empty();
        var piece = new Piece(context.random(), context.chunkPos().getBlockX(2), context.chunkPos().getBlockZ(2));
        var footprint = piece.getBoundingBox();
        var sampler = context.randomState().sampler();
        var center = piece.local(5, 1, 7);
        if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX()), 16,
                QuartPos.fromBlock(center.getZ()), sampler).is(BIOME_ID)) return Optional.empty();
        for (int x : new int[] {footprint.minX(), footprint.maxX()}) {
            for (int z : new int[] {footprint.minZ(), footprint.maxZ()}) {
                if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), 16,
                        QuartPos.fromBlock(z), sampler).is(BIOME_ID)) return Optional.empty();
            }
        }
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        // Sample deterministic noise columns, not live chunks: safe from /locate and parallel worldgen.
        for (int x = footprint.minX(); x <= footprint.maxX(); x++) {
            for (int z = footprint.minZ(); z <= footprint.maxZ(); z++) {
                int y = ground(context, x, z);
                if (y < generator.getSeaLevel() || y != generator.getBaseHeight(
                        x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState())) return Optional.empty();
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (max - min > 9) return Optional.empty();
            }
        }
        var door = piece.local(5, 0, -1);
        var otherDoor = piece.local(6, 0, -1);
        int doorHeight = ground(context, door.getX(), door.getZ());
        int otherHeight = ground(context, otherDoor.getX(), otherDoor.getZ());
        int base = Math.max(doorHeight, otherHeight) - 1;
        if (Math.min(doorHeight, otherHeight) < generator.getSeaLevel() || Math.abs(doorHeight - otherHeight) > 2
                || base - min > 4 || max - base > 5
                || base - 4 < context.heightAccessor().getMinBuildHeight()
                || base + 9 >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        piece.setGround(base);
        return Optional.of(new GenerationStub(piece.local(5, 1, 7), builder -> builder.addPiece(piece)));
    }

    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(
                x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
    }

    public static final class Piece extends JungleTemplePiece {
        public Piece(RandomSource random, int x, int z) { super(random, x, z); }
        public Piece(CompoundTag tag) { super(tag); }
        @Override public StructurePieceType getType() { return PIECE; }

        public void setGround(int base) {
            var b = getBoundingBox();
            // Include the actual underground corridor in the structure bounds and persist its fixed height.
            boundingBox = new BoundingBox(b.minX(), base - 4, b.minZ(), b.maxX(), base + 9, b.maxZ());
            heightPosition = base;
        }

        @Override protected int getWorldY(int y) { return super.getWorldY(heightPosition < 0 ? y : y + 4); }
        public BlockPos local(int x, int y, int z) { return getWorldPos(x, y, z).immutable(); }

        @Override
        protected void placeBlock(WorldGenLevel level, BlockState state, int x, int y, int z, BoundingBox clip) {
            if (state.is(Blocks.MOSSY_COBBLESTONE)) state = ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
            else if (state.is(Blocks.COBBLESTONE)) state = ModBlocks.COBBLESTONE.get().defaultBlockState();
            else if (state.is(Blocks.COBBLESTONE_STAIRS)) state = HistoricalContent.COBBLE_STAIRS.get().withPropertiesOf(state);
            super.placeBlock(level, state, x, y, z, clip);
        }

        @Override
        protected void generateBox(WorldGenLevel level, BoundingBox clip, int x0, int y0, int z0,
                                   int x1, int y1, int z1, boolean existingOnly, RandomSource random, BlockSelector vanillaSelector) {
            // The stock selector is mutable and shared. Use a per-call selector for parallel chunk placement.
            super.generateBox(level, clip, x0, y0, z0, x1, y1, z1, existingOnly, random, new BlockSelector() {
                @Override public void next(RandomSource rng, int x, int y, int z, boolean edge) {
                    next = (rng.nextFloat() < 0.4F ? ModBlocks.COBBLESTONE.get() : ModBlocks.MOSSY_COBBLESTONE.get()).defaultBlockState();
                }
            });
        }

        @Override
        protected boolean createChest(WorldGenLevel level, BoundingBox clip, RandomSource random,
                                      int x, int y, int z, ResourceKey<LootTable> original) {
            return super.createChest(level, clip, random, x, y, z, LOOT);
        }
    }
}
