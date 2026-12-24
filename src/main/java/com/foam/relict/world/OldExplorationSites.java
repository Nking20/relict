package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.block.OldAlbumBlock;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class OldExplorationSites extends Structure {
    private static final int PORTAL = 0, CAMP = 1, STABLE = 2;
    public static final MapCodec<OldExplorationSites> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), Codec.intRange(PORTAL, STABLE).fieldOf("kind").forGetter(site -> site.kind)
    ).apply(instance, OldExplorationSites::new));
    private static final StructureType<OldExplorationSites> TYPE = () -> CODEC;
    private static final StructurePieceType PIECE = (context, tag) -> new SitePiece(tag);
    private final int kind;

    private OldExplorationSites(StructureSettings settings, int kind) {
        super(settings);
        this.kind = kind;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }

    @Override public StructureType<?> type() { return TYPE; }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.STRUCTURE_TYPE, id("old_exploration_site"), () -> TYPE);
        event.register(Registries.STRUCTURE_PIECE, id("old_exploration_site"), () -> PIECE);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)) return Optional.empty();
        int x = context.chunkPos().getMinBlockX(), z = context.chunkPos().getMinBlockZ();
        var area = new BoundingBox(x + 2, 0, z + 2, x + 13, 127, z + 13);
        if (!TutorialRuinStructure.clearOfLandmarks(generator, area)) return Optional.empty();
        int lowest = Integer.MAX_VALUE, highest = Integer.MIN_VALUE;
        for (int dx : new int[]{2, 6, 10, 13}) {
            for (int dz : new int[]{2, 6, 10, 13}) {
                int y = generator.getBaseHeight(x + dx, z + dz, Heightmap.Types.OCEAN_FLOOR_WG,
                        context.heightAccessor(), context.randomState()) - 1;
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }
        }
        if (lowest <= generator.getSeaLevel() || highest - lowest > 4
                || highest + 6 >= context.heightAccessor().getMaxBuildHeight()) return Optional.empty();
        var origin = new BlockPos(x, (lowest + highest) / 2, z);
        var piece = new SitePiece(origin, kind, context.random().nextLong(), context.random().nextInt(4));
        return Optional.of(new GenerationStub(origin.offset(7, 1, 7), builder -> builder.addPiece(piece)));
    }

    public static final class SitePiece extends StructurePiece {
        private final BlockPos origin;
        private final int kind;
        private final long seed;
        private final int turn;
        private int residents;
        private boolean built;

        SitePiece(BlockPos origin, int kind, long seed, int turn) {
            super(PIECE, 0, new BoundingBox(origin.getX() + 2, origin.getY() - 5, origin.getZ() + 2,
                    origin.getX() + 13, origin.getY() + 6, origin.getZ() + 13));
            this.origin = origin.immutable();
            this.kind = kind;
            this.seed = seed;
            this.turn = turn & 3;
        }

        SitePiece(CompoundTag tag) {
            super(PIECE, tag);
            origin = BlockPos.of(tag.getLong("Origin"));
            kind = tag.getInt("Kind");
            seed = tag.getLong("Seed");
            turn = tag.getInt("Turn") & 3;
            residents = tag.getInt("Residents");
            built = tag.getBoolean("Built");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putLong("Origin", origin.asLong());
            tag.putInt("Kind", kind);
            tag.putLong("Seed", seed);
            tag.putInt("Turn", turn);
            tag.putInt("Residents", residents);
            tag.putBoolean("Built", built);
        }

        private BlockPos at(int x, int y, int z) {
            return switch (turn) {
                case 1 -> origin.offset(15 - z, y, x);
                case 2 -> origin.offset(15 - x, y, 15 - z);
                case 3 -> origin.offset(z, y, 15 - x);
                default -> origin.offset(x, y, z);
            };
        }

        private void put(WorldGenLevel level, BoundingBox clip, int x, int y, int z, BlockState state) {
            var pos = at(x, y, z);
            if (clip.isInside(pos) && getBoundingBox().isInside(pos))
                level.setBlock(pos, state.rotate(Rotation.values()[turn]), Block.UPDATE_CLIENTS);
        }

        private void prepareGround(WorldGenLevel level, BoundingBox clip) {
            var cobble = ModBlocks.COBBLESTONE.get().defaultBlockState();
            var moss = ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
            var grass = ModBlocks.GRASS_BLOCK.get().defaultBlockState();
            for (int x = 2; x <= 13; x++) {
                for (int z = 2; z <= 13; z++) {
                    var floor = at(x, 0, z);
                    if (!clip.isInside(floor)) continue;
                    for (int depth = 1; depth <= 5; depth++) {
                        var below = floor.below(depth);
                        var state = level.getBlockState(below);
                        if (!state.isAir() && !state.canBeReplaced() && state.getFluidState().isEmpty()) break;
                        put(level, clip, x, -depth, z, cobble);
                    }
                    boolean path = kind == PORTAL && x >= 4 && x <= 11 && z >= 5 && z <= 11
                            || kind == CAMP && x >= 7 && x <= 8;
                    put(level, clip, x, 0, z, path ? ((x + z) % 3 == 0 ? moss : cobble) : grass);
                    for (int y = 1; y <= 5; y++) put(level, clip, x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }

        private void portal(WorldGenLevel level, BoundingBox clip) {
            var frame = HistoricalContent.GLOWING_OBSIDIAN.get().defaultBlockState();
            var moss = ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
            var cobble = ModBlocks.COBBLESTONE.get().defaultBlockState();
            // Missing frame blocks remain empty so a photograph can restore the usual album gate.
            put(level, clip, 7, 1, 7, ModBlocks.OLD_ALBUM.get().defaultBlockState()
                    .setValue(OldAlbumBlock.FACING, Direction.SOUTH));
            for (int y = 1; y <= 4; y++) put(level, clip, 6, y, 7, frame);
            put(level, clip, 8, 1, 7, frame);
            put(level, clip, 7, 4, 7, frame);
            put(level, clip, 5, 1, 7, moss);
            put(level, clip, 9, 1, 7, cobble);
            put(level, clip, 5, 1, 6, cobble);
            put(level, clip, 10, 1, 6, moss);
            put(level, clip, 10, 2, 6, Blocks.TORCH.defaultBlockState());
            put(level, clip, 5, 1, 10, moss);
            chest(level, clip, 10, 9, "ruined_album_gate");
        }

        private void camp(WorldGenLevel level, BoundingBox clip) {
            var cobble = ModBlocks.COBBLESTONE.get().defaultBlockState();
            var log = ModBlocks.OAK_LOG.get().defaultBlockState();
            var wood = ModBlocks.OAK_PLANKS.get().defaultBlockState();
            var fence = HistoricalContent.OAK_FENCE.get().defaultBlockState();
            for (int x = 2; x <= 13; x++) {
                put(level, clip, x, 1, 2, fence);
                if (x != 7 && x != 8) put(level, clip, x, 1, 13, fence);
            }
            for (int z = 3; z < 13; z++) {
                put(level, clip, 2, 1, z, fence);
                put(level, clip, 13, 1, z, fence);
            }
            for (int x : new int[]{2, 13}) for (int z : new int[]{2, 13}) {
                put(level, clip, x, 1, z, cobble);
                put(level, clip, x, 2, z, Blocks.TORCH.defaultBlockState());
            }
            shelter(level, clip, 3, wood, log, Blocks.BROWN_WOOL.defaultBlockState());
            shelter(level, clip, 9, wood, log, Blocks.GRAY_WOOL.defaultBlockState());
            put(level, clip, 7, 1, 8, Blocks.CAMPFIRE.defaultBlockState());
            put(level, clip, 6, 1, 8, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            put(level, clip, 8, 1, 8, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            put(level, clip, 4, 1, 5, Blocks.CRAFTING_TABLE.defaultBlockState());
            put(level, clip, 11, 1, 5, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
            put(level, clip, 3, 1, 11, Blocks.HAY_BLOCK.defaultBlockState());
            put(level, clip, 4, 1, 11, Blocks.WATER_CAULDRON.defaultBlockState());
            chest(level, clip, 5, 5, "black_steve_camp");
            for (int x = 2; x <= 13; x++) for (int z = 2; z <= 13; z++) {
                var pos = at(x, 1, z);
                if (clip.isInside(pos) && level.getBlockState(pos).is(HistoricalContent.OAK_FENCE.get())) {
                    var state = level.getBlockState(pos);
                    level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_CLIENTS);
                }
            }
        }

        private void stable(WorldGenLevel level, BoundingBox clip) {
            var cobble = ModBlocks.COBBLESTONE.get().defaultBlockState();
            var moss = ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
            var wood = ModBlocks.OAK_PLANKS.get().defaultBlockState();
            var log = ModBlocks.OAK_LOG.get().defaultBlockState();
            var fence = HistoricalContent.OAK_FENCE.get().defaultBlockState();
            for (int x=3; x<=12; x++) for (int z=4; z<=11; z++) {
                put(level,clip,x,0,z,(x+z)%4==0 ? moss : cobble);
                boolean wall = x==3 || x==12 || z==11 || (z==4 && (x<7 || x>9));
                if (wall) {
                    put(level,clip,x,1,z,(x+z)%3==0 ? moss : cobble);
                    if (!(x==12 && z==8)) put(level,clip,x,2,z,wood);
                }
                // The damaged southern roof corner is away from the horse stall.
                if (!(x<=5 && z>=9)) put(level,clip,x,4,z,wood);
                if (x>=6 && x<=9 && z>=5) put(level,clip,x,5,z,wood);
            }
            for (int x : new int[]{3,12}) for (int z : new int[]{4,11}) {
                for (int y=1;y<=4;y++) put(level,clip,x,y,z,log);
            }
            for (int z=5;z<=10;z++) {
                if (z!=7) put(level,clip,6,1,z,fence);
                put(level,clip,10,1,z,fence);
            }
            for (int[] bale : new int[][]{{4,1,8},{4,1,9},{4,2,9},{5,1,10}})
                put(level,clip,bale[0],bale[1],bale[2],Blocks.HAY_BLOCK.defaultBlockState());
            put(level,clip,11,1,8,Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL,1));
            put(level,clip,4,1,11,moss);
            for (int z=2;z<=4;z++) for (int x=7;x<=9;x++) put(level,clip,x,0,z,ModBlocks.GRAVEL.get().defaultBlockState());
            for (int x : new int[]{6,10}) for (int z=5;z<=10;z++) {
                var pos=at(x,1,z);
                if (clip.isInside(pos) && level.getBlockState(pos).is(fence.getBlock()))
                    level.setBlock(pos,Block.updateFromNeighbourShapes(level.getBlockState(pos),level,pos),Block.UPDATE_CLIENTS);
            }
        }

        private void stableHorse(WorldGenLevel level) {
            var home = at(8,1,7);
            var horse = net.minecraft.world.entity.EntityType.ZOMBIE_HORSE.create(level.getLevel());
            if (horse == null) return;
            horse.moveTo(home.getX()+.5, home.getY(), home.getZ()+.5, turn*90f, 0f);
            horse.setPersistenceRequired();
            level.addFreshEntity(horse);
        }

        private void shelter(WorldGenLevel level, BoundingBox clip, int firstX, BlockState wood,
                             BlockState log, BlockState covering) {
            for (int x = firstX; x < firstX + 4; x++) for (int z = 3; z <= 7; z++) {
                put(level, clip, x, 0, z, wood);
                if (z == 3) for (int y = 1; y <= 2; y++) put(level, clip, x, y, z, wood);
                put(level, clip, x, 3 + (z <= 4 ? 1 : 0), z, covering);
            }
            for (int x : new int[]{firstX, firstX + 3}) {
                for (int y = 1; y <= 3; y++) {
                    put(level, clip, x, y, 3, log);
                    put(level, clip, x, y, 7, log);
                }
            }
        }

        private void chest(WorldGenLevel level, BoundingBox clip, int x, int z, String table) {
            var pos = at(x, 1, z);
            if (!clip.isInside(pos)) return;
            put(level, clip, x, 1, z, RestorationContent.CHEST.get().defaultBlockState()
                    .setValue(ChestBlock.FACING, Direction.SOUTH));
            if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                ResourceKey<LootTable> loot = ResourceKey.create(Registries.LOOT_TABLE, id("chests/" + table));
                chest.setLootTable(loot, seed ^ pos.asLong());
            }
        }

        @Override
        public synchronized void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                             RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            if (!built) {
                // This entire piece is inside its start chunk; build it only once so loot remains persistent.
                if (!clip.isInside(at(7, 0, 7))) return;
                prepareGround(level, clip);
                if (kind == PORTAL) portal(level, clip);
                else if (kind == CAMP) camp(level, clip);
                else stable(level, clip);
                // A one-shot structure build, not an occupancy check. Never replace a lost or moved horse.
                built = true;
                if (kind == STABLE) stableHorse(level);
            }
            if (kind != CAMP) return;
            int count = 1 + (int) (seed & 1);
            for (int i = 0; i < count; i++) {
                int bit = 1 << i;
                if ((residents & bit) == 0 && HousePopulation.spawn(level, clip, at(i == 0 ? 5 : 10, 1, 10),
                        at(7, 1, 9), HousePopulation.Occupant.ANOMALY, seed + i * 7919L)) residents |= bit;
            }
        }
    }
}
