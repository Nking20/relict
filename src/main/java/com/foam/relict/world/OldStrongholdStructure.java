package com.foam.relict.world;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;

/** Plans old-world connections locally, then delegates room construction to native pieces. */
public final class OldStrongholdStructure extends Structure {
    public static final MapCodec<OldStrongholdStructure> CODEC = simpleCodec(OldStrongholdStructure::new);
    public static final StructureType<OldStrongholdStructure> TYPE = () -> CODEC;
    private static final int MAX_ATTEMPTS = 8;
    private static final int MIN_ROOMS = 24;
    private static final int MAX_ROOMS = 112;
    private static final int MAX_DEPTH = 50;
    private static final int MAX_REACH = 112;
    private static final int DOOR_ATTEMPTS = 5;
    private static final int ROCK_COVER = 6;

    public OldStrongholdStructure(StructureSettings settings) {
        super(settings);
    }

    @Override public StructureType<?> type() {
        return TYPE;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)) return Optional.empty();
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getBlockX(2), z = chunk.getBlockZ(2);
        var random = context.random();
        var sampler = context.randomState().sampler();
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(
                QuartPos.fromBlock(x + 2), QuartPos.fromBlock(generator.getSeaLevel()), QuartPos.fromBlock(z + 2), sampler))) {
            return Optional.empty();
        }
        Map<Long, Integer> ground = new HashMap<>();
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            random.setLargeFeatureSeed(context.seed() + attempt, chunk.x, chunk.z);
            var layout = new Layout(random, x, z);
            List<StructurePiece> rooms = layout.build();
            if (rooms.size() < MIN_ROOMS || layout.used[Room.CROSSING.ordinal()] == 0) continue;
            int bottom = context.heightAccessor().getMinBuildHeight() + ROCK_COVER;
            int top = Math.min(generator.getSeaLevel() - 10, context.heightAccessor().getMaxBuildHeight() - 1);
            int minOffset = Integer.MIN_VALUE, maxOffset = Integer.MAX_VALUE;
            for (var room : rooms) {
                var box = room.getBoundingBox();
                minOffset = Math.max(minOffset, bottom - box.minY());
                maxOffset = Math.min(maxOffset, Math.min(top, roofHeight(context, box, ground) - ROCK_COVER - 1) - box.maxY());
                if (minOffset > maxOffset) break;
            }
            if (minOffset > maxOffset) continue;

            int offset = minOffset + random.nextInt(maxOffset - minOffset + 1);
            rooms.forEach(room -> room.move(0, offset, 0));
            BlockPos entrance = rooms.getFirst().getLocatorPosition();
            return Optional.of(new GenerationStub(entrance,
                    builder -> rooms.forEach(room -> builder.addPiece(new OldStrongholdPiece(room)))));
        }
        return Optional.empty();
    }

    private static int roofHeight(GenerationContext context, BoundingBox box, Map<Long, Integer> ground) {
        int min = groundHeight(context, ground, box.getCenter().getX(), box.getCenter().getZ());
        for (int x : new int[] {box.minX(), box.maxX()}) {
            for (int z : new int[] {box.minZ(), box.maxZ()}) {
                min = Math.min(min, groundHeight(context, ground, x, z));
            }
        }
        return min;
    }

    private static int groundHeight(GenerationContext context, Map<Long, Integer> ground, int x, int z) {
        return ground.computeIfAbsent(ChunkPos.asLong(x, z), key -> context.chunkGenerator().getBaseHeight(
                x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState()));
    }

    @FunctionalInterface
    private interface Factory {
        StructurePiece create(StructurePieceAccessor pieces, RandomSource random,
                              int x, int y, int z, Direction direction, int depth);
    }

    /** Beta 1.8.1 room weights and limits. Crossing variants provide the storeroom chest. */
    private enum Room {
        STRAIGHT(StrongholdPieces.Straight::createPiece, 40, 0, 1),
        PRISON(StrongholdPieces.PrisonHall::createPiece, 5, 5, 1),
        LEFT(StrongholdPieces.LeftTurn::createPiece, 20, 0, 1),
        RIGHT(StrongholdPieces.RightTurn::createPiece, 20, 0, 1),
        CROSSING(StrongholdPieces.RoomCrossing::createPiece, 10, 6, 1),
        LONG_STAIRS(StrongholdPieces.StraightStairsDown::createPiece, 5, 10, 1),
        STAIRS(StrongholdPieces.StairsDown::createPiece, 5, 10, 1),
        FIVE_WAY(StrongholdPieces.FiveCrossing::createPiece, 5, 4, 1),
        LIBRARY(StrongholdPieces.Library::createPiece, 10, 1, 5);

        private final Factory factory;
        private final int weight;
        private final int limit;
        private final int minDepth;

        Room(Factory factory, int weight, int limit, int minDepth) {
            this.factory = factory;
            this.weight = weight;
            this.limit = limit;
            this.minDepth = minDepth;
        }
    }

    private static final class Layout {
        private final RandomSource random;
        private final StructurePiecesBuilder pieces = new StructurePiecesBuilder();
        private final List<StructurePiece> pending = new ArrayList<>();
        private final StrongholdPieces.StartPiece start;
        private final int[] used = new int[Room.values().length];
        private Room previous;
        private int size = 1;

        Layout(RandomSource random, int x, int z) {
            this.random = random;
            start = new StrongholdPieces.StartPiece(random, x, z);
        }

        List<StructurePiece> build() {
            pieces.addPiece(start);
            attach(start, start.getOrientation(), 1, 1, Room.FIVE_WAY);
            while (!pending.isEmpty() && size < MAX_ROOMS) {
                expand(pending.remove(random.nextInt(pending.size())));
            }
            return pieces.build().pieces();
        }

        private void expand(StructurePiece piece) {
            Direction forward = piece.getOrientation();
            boolean xAxis = forward.getAxis() == Direction.Axis.X;
            Direction lowSide = xAxis ? Direction.NORTH : Direction.WEST;
            Direction highSide = xAxis ? Direction.SOUTH : Direction.EAST;
            switch (piece) {
                case StrongholdPieces.Library ignored -> { }
                case StrongholdPieces.LeftTurn ignored ->
                        attach(piece, forward == Direction.NORTH || forward == Direction.EAST ? lowSide : highSide, 1, 1, null);
                case StrongholdPieces.RightTurn ignored ->
                        attach(piece, forward == Direction.NORTH || forward == Direction.EAST ? highSide : lowSide, 1, 1, null);
                case StrongholdPieces.RoomCrossing ignored -> {
                    attach(piece, forward, 4, 1, null);
                    attach(piece, lowSide, 4, 1, null);
                    attach(piece, highSide, 4, 1, null);
                }
                case StrongholdPieces.FiveCrossing ignored -> {
                    var doors = piece.createTag(null);
                    boolean flipped = forward == Direction.WEST || forward == Direction.NORTH;
                    int low = flipped ? 5 : 3, high = flipped ? 3 : 5;
                    attach(piece, forward, 5, 1, null);
                    if (doors.getBoolean("leftLow")) attach(piece, lowSide, 1, low, null);
                    if (doors.getBoolean("leftHigh")) attach(piece, lowSide, 7, high, null);
                    if (doors.getBoolean("rightLow")) attach(piece, highSide, 1, low, null);
                    if (doors.getBoolean("rightHigh")) attach(piece, highSide, 7, high, null);
                }
                case StrongholdPieces.Straight ignored -> {
                    var doors = piece.createTag(null);
                    attach(piece, forward, 1, 1, null);
                    if (doors.getBoolean("Left")) attach(piece, lowSide, 2, 1, null);
                    if (doors.getBoolean("Right")) attach(piece, highSide, 2, 1, null);
                }
                default -> attach(piece, forward, 1, 1, null);
            }
        }

        private void attach(StructurePiece parent, Direction direction, int along, int rise, Room first) {
            int depth = parent.getGenDepth() + 1;
            if (depth > MAX_DEPTH || size >= MAX_ROOMS) return;
            BoundingBox box = parent.getBoundingBox();
            int x = switch (direction) {
                case WEST -> box.minX() - 1;
                case EAST -> box.maxX() + 1;
                default -> box.minX() + along;
            };
            int z = switch (direction) {
                case NORTH -> box.minZ() - 1;
                case SOUTH -> box.maxZ() + 1;
                default -> box.minZ() + along;
            };
            if (Math.abs(x - start.getBoundingBox().minX()) > MAX_REACH
                    || Math.abs(z - start.getBoundingBox().minZ()) > MAX_REACH) return;
            int y = box.minY() + rise;
            if (first != null && add(first, x, y, z, direction, depth)) return;

            var candidates = EnumSet.allOf(Room.class);
            candidates.removeIf(room -> room == previous || depth < room.minDepth
                    || (room.limit > 0 && used[room.ordinal()] >= room.limit));
            for (int attempt = 0; attempt < DOOR_ATTEMPTS && !candidates.isEmpty(); attempt++) {
                int roll = random.nextInt(candidates.stream().mapToInt(room -> room.weight).sum());
                Room chosen = null;
                for (Room room : candidates) {
                    roll -= room.weight;
                    if (roll < 0) {
                        chosen = room;
                        break;
                    }
                }
                if (add(chosen, x, y, z, direction, depth)) return;
                candidates.remove(chosen);
            }
        }

        private boolean add(Room type, int x, int y, int z, Direction direction, int depth) {
            StructurePiece child = type.factory.create(pieces, random, x, y, z, direction, depth);
            // Limit the planning profile so branching stairs can still fit below old terrain.
            if (child == null || child.getBoundingBox().minY() < 40 || child.getBoundingBox().maxY() > 80) return false;
            pieces.addPiece(child);
            pending.add(child);
            used[type.ordinal()]++;
            size++;
            previous = type;
            return true;
        }
    }
}
