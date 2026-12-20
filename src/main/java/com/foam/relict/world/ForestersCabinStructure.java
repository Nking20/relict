package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import com.mojang.serialization.MapCodec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ForestersCabinStructure extends Structure {
    private static final ResourceLocation ID = id("foresters_cabin");
    private static final StructureType<ForestersCabinStructure> TYPE = () -> simpleCodec(ForestersCabinStructure::new);
    private static final StructurePieceType PIECE = (context, tag) -> new CabinPiece(tag);
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, id("chests/foresters_cabin"));

    private ForestersCabinStructure(StructureSettings settings) { super(settings); }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, name);
    }

    @Override public StructureType<?> type() { return TYPE; }

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_TYPE, ID, () -> TYPE);
        event.register(Registries.STRUCTURE_PIECE, ID, () -> PIECE);
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator)) return Optional.empty();
        int x = context.chunkPos().getMinBlockX();
        int z = context.chunkPos().getMinBlockZ();
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int dx = 2; dx <= 14; dx += 4) {
            for (int dz = 2; dz <= 14; dz += 4) {
                int height = context.chunkGenerator().getBaseHeight(x + dx, z + dz,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()) - 1;
                min = Math.min(min, height);
                max = Math.max(max, height);
            }
        }
        int floor = (min + max) / 2;
        if (min <= context.chunkGenerator().getSeaLevel() || max - min > 3
                || floor - 4 < context.heightAccessor().getMinBuildHeight()
                || floor + 7 >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        var origin = new BlockPos(x, floor, z);
        var piece = new CabinPiece(origin, context.random().nextLong(), context.random().nextInt(4));
        return Optional.of(new GenerationStub(origin.offset(7, 1, 7), builder -> builder.addPiece(piece)));
    }

    private static final class CabinPiece extends StructurePiece {
        private final BlockPos origin;
        private final long seed;
        private final Rotation turn;
        private int residents;

        CabinPiece(BlockPos origin, long seed, int turn) {
            super(PIECE, 0, new BoundingBox(origin.getX(), origin.getY() - 4, origin.getZ(),
                    origin.getX() + 15, origin.getY() + 7, origin.getZ() + 15));
            this.origin = origin;
            this.seed = seed;
            this.turn = Rotation.values()[turn];
        }

        CabinPiece(CompoundTag tag) {
            super(PIECE, tag);
            origin = BlockPos.of(tag.getLong("CabinOrigin"));
            seed = tag.getLong("CabinSeed");
            turn = Rotation.values()[tag.getInt("CabinRotation") & 3];
            residents = tag.getInt("CabinResidents") & 7;
        }

        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("CabinOrigin", origin.asLong());
            tag.putLong("CabinSeed", seed);
            tag.putInt("CabinRotation", turn.ordinal());
            tag.putInt("CabinResidents", residents);
        }

        private BlockPos at(BlockPos pos) {
            int x = pos.getX();
            int z = pos.getZ();
            int y = pos.getY();
            return switch (turn) {
                case NONE -> origin.offset(x, y, z);
                case CLOCKWISE_90 -> origin.offset(15 - z, y, x);
                case CLOCKWISE_180 -> origin.offset(15 - x, y, 15 - z);
                case COUNTERCLOCKWISE_90 -> origin.offset(z, y, 15 - x);
            };
        }

        @Override public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                           RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            for (var entry : blueprint().entrySet()) {
                var pos = at(entry.getKey());
                if (!clip.isInside(pos)) continue;
                var state = entry.getValue().rotate(turn);
                level.setBlock(pos, state, 2);
                if (state.is(RestorationContent.CHEST.get())
                        && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                    chest.setLootTable(LOOT, seed ^ pos.asLong());
                }
            }
            if (!level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)) return;
            for (int index = 0; index < 3; index++) spawnResident(level, clip, index);
        }

        private void spawnResident(WorldGenLevel level, BoundingBox clip, int index) {
            int bit = 1 << index;
            var at = at(index == 0 ? new BlockPos(7, 1, 6) : new BlockPos(11, 1, 4 + index));
            if ((residents & bit) != 0 || !clip.isInside(at) || !level.isEmptyBlock(at)
                    || !level.isEmptyBlock(at.above())) return;
            if (index == 0 && com.foam.relict.history.HousePopulation.choosesWanderer(seed, 15)) {
                var bed = at(new BlockPos(4, 1, 5));
                if (com.foam.relict.history.HousePopulation.spawn(level, clip, at, bed,
                        com.foam.relict.history.HousePopulation.Occupant.WANDERER, seed)) residents |= bit;
                return;
            }
            PathfinderMob mob = index == 0 ? HistoricalContent.HUMAN_NPC.get().create(level.getLevel())
                    : HistoricalContent.CLASSIC_WOLF.get().create(level.getLevel());
            if (mob == null) return;
            var random = RandomSource.create(seed ^ at.asLong());
            mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, random.nextFloat() * 360, 0);
            mob.setPersistenceRequired();
            if (mob instanceof com.foam.relict.historical.HistoricalMobs.Human human) {
                var bed = at(new BlockPos(4, 1, 5));
                human.settle(bed, true, random);
                human.rememberBed(bed);
                human.setCustomName(Component.translatable("entity.relict.forester"));
            }
            if (level.noCollision(mob) && level.addFreshEntity(mob)) residents |= bit;
        }
    }

    static Map<BlockPos, BlockState> blueprint() {
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        var oak = ModBlocks.OAK_PLANKS.get().defaultBlockState();
        var log = ModBlocks.OAK_LOG.get().defaultBlockState();
        var stone = ModBlocks.COBBLESTONE.get().defaultBlockState();
        var air = Blocks.CAVE_AIR.defaultBlockState();
        for (int x = 3; x <= 12; x++) for (int z = 4; z <= 10; z++) {
            for (int y = 1; y <= 5; y++) blocks.put(new BlockPos(x, y, z), air);
            for (int y = -4; y < 0; y++) blocks.put(new BlockPos(x, y, z), stone);
            blocks.put(new BlockPos(x, 0, z), x <= 9 ? oak : stone);
            if (x > 9) continue;
            if (x == 3 || x == 9 || z == 4 || z == 10) {
                for (int y = 1; y <= 3; y++) {
                    boolean corner = (x == 3 || x == 9) && (z == 4 || z == 10);
                    blocks.put(new BlockPos(x, y, z), corner ? log : y == 1 ? stone : oak);
                }
            }
        }
        for (int x = 2; x <= 10; x++) for (int z = 3; z <= 11; z++) {
            int height = z <= 6 ? 5 : 4;
            blocks.put(new BlockPos(x, height, z), oak);
            if (z == 6 || z == 4) blocks.put(new BlockPos(x, 4, z), oak);
        }
        for (int y = 1; y <= 2; y++) {
            blocks.put(new BlockPos(7, y, 10), HistoricalContent.OAK_DOOR.get().defaultBlockState()
                    .setValue(DoorBlock.FACING, Direction.SOUTH)
                    .setValue(DoorBlock.HALF, y == 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER));
        }
        // Work yard behind the wolf positions: three salvageable logs and a shaded growing bed.
        var piledLog = log.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z);
        blocks.put(new BlockPos(12, 1, 7), piledLog);
        blocks.put(new BlockPos(12, 1, 8), piledLog);
        blocks.put(new BlockPos(12, 2, 8), piledLog);
        for (int z = 9; z <= 10; z++) {
            blocks.put(new BlockPos(12, 0, z), Blocks.PODZOL.defaultBlockState());
            blocks.put(new BlockPos(12, 1, z), Blocks.BROWN_MUSHROOM.defaultBlockState());
        }
        blocks.put(new BlockPos(5, 2, 10), ModBlocks.GLASS.get().defaultBlockState());
        blocks.put(new BlockPos(9, 2, 6), ModBlocks.GLASS.get().defaultBlockState());
        var bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        blocks.put(new BlockPos(4, 1, 5), bed.setValue(BedBlock.PART, BedPart.HEAD));
        blocks.put(new BlockPos(4, 1, 6), bed.setValue(BedBlock.PART, BedPart.FOOT));
        blocks.put(new BlockPos(8, 1, 5), Blocks.CRAFTING_TABLE.defaultBlockState());
        blocks.put(new BlockPos(7, 1, 5), Blocks.TORCH.defaultBlockState());

        for (int x = 6; x <= 8; x++) for (int z = 7; z <= 9; z++) {
            blocks.put(new BlockPos(x, -3, z), air);
            blocks.put(new BlockPos(x, -2, z), air);
        }
        blocks.put(new BlockPos(5, 0, 8), Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, Direction.SOUTH).setValue(TrapDoorBlock.HALF, Half.TOP));
        for (int y = -3; y <= -1; y++) {
            blocks.put(new BlockPos(5, y, 8), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        blocks.put(new BlockPos(8, -3, 7), RestorationContent.CHEST.get().defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.SOUTH));
        blocks.put(new BlockPos(7, -3, 7), Blocks.TORCH.defaultBlockState());
        return blocks;
    }
}
