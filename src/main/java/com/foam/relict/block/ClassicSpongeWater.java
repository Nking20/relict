package com.foam.relict.block;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.RelictExtras;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** A persistent chunk index keeps flow checks local, including across an unloaded boundary. */
@EventBusSubscriber(modid = RelictMod.MODID)
public final class ClassicSpongeWater extends SavedData {
    public static final int RADIUS = 2;
    private static final int REFILL_RADIUS = RADIUS + 1;
    private static final Factory<ClassicSpongeWater> FACTORY = new Factory<>(ClassicSpongeWater::new, ClassicSpongeWater::load);
    private final Set<BlockPos> centers = new HashSet<>();
    private final Map<Long, Set<BlockPos>> coverage = new HashMap<>();
    private final Map<Long, Set<BlockPos>> refills = new HashMap<>();
    private final Set<Long> queuedChunks = new HashSet<>();

    private static ClassicSpongeWater get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "relict_classic_sponges");
    }

    public static boolean blocksWater(BlockGetter level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !server.getServer().isSameThread()) return false;
        var nearby = get(server).coverage.get(ChunkPos.asLong(pos));
        if (nearby == null) return false;
        for (var center : nearby) {
            if (!within(pos, center, RADIUS)) continue;
            var origin = server.getChunkSource().getChunkNow(center.getX() >> 4, center.getZ() >> 4);
            if (origin == null || origin.getBlockState(center).is(RelictExtras.CLASSIC_SPONGE.get())) return true;
        }
        return false;
    }

    /** Null means that this water-containing block cannot be safely dried here. */
    public static BlockState dried(BlockState state) {
        if (!state.getFluidState().is(FluidTags.WATER)) return null;
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            return state.setValue(BlockStateProperties.WATERLOGGED, false);
        }
        if (state.getBlock() instanceof LiquidBlock || state.is(Blocks.BUBBLE_COLUMN)
                || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT)
                || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)) return Blocks.AIR.defaultBlockState();
        return null;
    }

    static void placed(ServerLevel level, BlockPos pos) {
        var index = get(level);
        index.add(pos.immutable());
        visitChunks(pos, RADIUS, (x, z) -> {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk != null) absorb(level, chunk, pos);
        });
    }

    static void removed(ServerLevel level, BlockPos pos) {
        var index = get(level);
        if (!index.centers.remove(pos)) return;
        visitChunks(pos, RADIUS, (x, z) -> {
            long key = ChunkPos.asLong(x, z);
            var entries = index.coverage.get(key);
            if (entries != null && entries.remove(pos) && entries.isEmpty()) index.coverage.remove(key);
        });
        visitChunks(pos, REFILL_RADIUS, (x, z) -> {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk != null) refill(level, chunk, pos);
            else index.refills.computeIfAbsent(ChunkPos.asLong(x, z), key -> new HashSet<>()).add(pos.immutable());
        });
        index.setDirty();
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        var index = get(level);
        long key = chunk.getPos().toLong();
        if (index.coverage.containsKey(key) || index.refills.containsKey(key) || hasSponge(chunk)) index.queuedChunks.add(key);
    }

    @SubscribeEvent
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) get(level).queuedChunks.remove(event.getChunk().getPos().toLong());
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var index = get(level);
        if (index.queuedChunks.isEmpty()) return;
        for (long key : List.copyOf(index.queuedChunks)) {
            var chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
            if (chunk == null) continue;
            index.queuedChunks.remove(key);
            index.reconcile(level, chunk);
        }
    }

    private void reconcile(ServerLevel level, LevelChunk chunk) {
        long key = chunk.getPos().toLong();
        var known = coverage.get(key);
        if (known != null) {
            for (var center : List.copyOf(known)) {
                if (ChunkPos.asLong(center) == key && !chunk.getBlockState(center).is(RelictExtras.CLASSIC_SPONGE.get())) {
                    removed(level, center);
                }
            }
        }
        var pos = new BlockPos.MutableBlockPos();
        var sponge = RelictExtras.CLASSIC_SPONGE.get();
        var sections = chunk.getSections();
        for (int section = 0; section < sections.length; section++) {
            var palette = sections[section];
            if (!palette.maybeHas(state -> state.is(sponge))) continue;
            int minY = chunk.getSectionYFromSectionIndex(section) << 4;
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                if (palette.getBlockState(x, y, z).is(sponge)) {
                    pos.set(chunk.getPos().getBlockX(x), minY + y, chunk.getPos().getBlockZ(z));
                    if (!centers.contains(pos)) placed(level, pos.immutable());
                }
            }
        }
        var active = coverage.get(key);
        if (active != null) for (var center : active) absorb(level, chunk, center);
        var pending = refills.remove(key);
        if (pending != null) {
            for (var center : pending) refill(level, chunk, center);
            setDirty();
        }
    }

    private static boolean hasSponge(LevelChunk chunk) {
        var sponge = RelictExtras.CLASSIC_SPONGE.get();
        for (var section : chunk.getSections()) {
            if (section.maybeHas(state -> state.is(sponge))) return true;
        }
        return false;
    }

    private void add(BlockPos center) {
        if (!centers.add(center)) return;
        visitChunks(center, RADIUS, (x, z) -> coverage.computeIfAbsent(ChunkPos.asLong(x, z), key -> new HashSet<>()).add(center));
        setDirty();
    }

    private static void absorb(ServerLevel level, LevelChunk chunk, BlockPos center) {
        visitBlocks(chunk, center, RADIUS, pos -> {
            var dry = dried(chunk.getBlockState(pos));
            if (dry != null) level.setBlock(pos, dry, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE, 0);
        });
    }

    private static void refill(ServerLevel level, LevelChunk chunk, BlockPos center) {
        visitBlocks(chunk, center, REFILL_RADIUS, pos -> {
            var water = chunk.getFluidState(pos);
            if (water.is(FluidTags.WATER) && !blocksWater(level, pos)) {
                level.scheduleTick(pos, water.getType(), water.getType().getTickDelay(level));
            }
        });
    }

    private static void visitBlocks(LevelChunk chunk, BlockPos center, int radius, java.util.function.Consumer<BlockPos> visit) {
        var bounds = chunk.getPos();
        var pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(bounds.getMinBlockX(), center.getX() - radius); x <= Math.min(bounds.getMaxBlockX(), center.getX() + radius); x++)
            for (int y = Math.max(chunk.getMinBuildHeight(), center.getY() - radius); y < Math.min(chunk.getMaxBuildHeight(), center.getY() + radius + 1); y++)
                for (int z = Math.max(bounds.getMinBlockZ(), center.getZ() - radius); z <= Math.min(bounds.getMaxBlockZ(), center.getZ() + radius); z++)
                    visit.accept(pos.set(x, y, z));
    }

    private static boolean within(BlockPos pos, BlockPos center, int radius) {
        return Math.abs(pos.getX() - center.getX()) <= radius && Math.abs(pos.getY() - center.getY()) <= radius
                && Math.abs(pos.getZ() - center.getZ()) <= radius;
    }

    private static void visitChunks(BlockPos pos, int radius, java.util.function.BiConsumer<Integer, Integer> visit) {
        for (int x = (pos.getX() - radius) >> 4; x <= (pos.getX() + radius) >> 4; x++) {
            for (int z = (pos.getZ() - radius) >> 4; z <= (pos.getZ() + radius) >> 4; z++) visit.accept(x, z);
        }
    }

    private static ClassicSpongeWater load(CompoundTag tag, HolderLookup.Provider registries) {
        var index = new ClassicSpongeWater();
        for (long center : tag.getLongArray("Centers")) index.add(BlockPos.of(center));
        for (var item : tag.getList("Refills", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) item;
            var positions = new HashSet<BlockPos>();
            for (long pos : entry.getLongArray("Positions")) positions.add(BlockPos.of(pos));
            if (!positions.isEmpty()) index.refills.put(entry.getLong("Chunk"), positions);
        }
        return index;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Centers", centers.stream().mapToLong(BlockPos::asLong).toArray());
        var pending = new net.minecraft.nbt.ListTag();
        refills.forEach((key, positions) -> {
            var entry = new CompoundTag();
            entry.putLong("Chunk", key);
            entry.putLongArray("Positions", positions.stream().mapToLong(BlockPos::asLong).toArray());
            pending.add(entry);
        });
        tag.put("Refills", pending);
        return tag;
    }
}
