package com.foam.relict.world;

import com.foam.relict.historical.HistoricalStructures;
import com.foam.relict.world.legacy.LegacyBetaTerrain;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/** A bounded adaptation of the early density inversion and its flooded underside. */
final class InfdevMonoliths {
    static final int CELL_SIZE = 1024;
    static final int CELL_MARGIN = 96;
    private static final int CHANCE = 3;
    private static final int MIN_RADIUS = 24;
    private static final int MAX_RADIUS = 39;
    private static final int MIN_PILLARS = 3;
    private static final int MIN_SIDE_RADIUS = 16;
    private static final int MAX_SIDE_RADIUS = 25;
    private static final int PILLAR_GAP = 10;
    private static final int FIELD_MARGIN = 12;
    private static final int[] SIDE_SPACING = {76, 104};
    private static final int[][] SIDE_DIRECTIONS = {
            {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}
    };
    static final int TOP = LegacyBetaTerrain.HEIGHT - 1;
    private static final int STONE_RIM = 5;
    private static final int PYRAMID_CLEARANCE = 143;
    private static final long SALT = 0x1FDE710A17011A5L;

    private final long seed;
    private final int seaLevel;
    private final int coordinateWallRadius;
    private final int farLandsStart;
    private final LegacyBetaTerrain terrain;
    private final PotatoRegion potatoRegion;
    private final ChunkGeneratorStructureState structureState;
    private final List<ReservedSite> reservedSites;
    private final Map<Long, Optional<Field>> cells = new LinkedHashMap<>(128, .75F, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<Long, Optional<Field>> entry) {
                    return size() > 512;
                }
            };

    InfdevMonoliths(long seed, int seaLevel, int coordinateWallRadius, int farLandsStart,
                   LegacyBetaTerrain terrain, PotatoRegion potatoRegion,
                   ChunkGeneratorStructureState structureState, List<ReservedSite> reservedSites) {
        this.seed = seed;
        this.seaLevel = seaLevel;
        this.coordinateWallRadius = coordinateWallRadius;
        this.farLandsStart = farLandsStart;
        this.terrain = terrain;
        this.potatoRegion = potatoRegion;
        this.structureState = structureState;
        this.reservedSites = List.copyOf(reservedSites);
    }

    Field at(int x, int z) {
        int cellX = Math.floorDiv(x, CELL_SIZE);
        int cellZ = Math.floorDiv(z, CELL_SIZE);
        long key = ChunkPos.asLong(cellX, cellZ);
        var cached = cached(x, z);
        if (cached != null) return cached.orElse(null);
        // Never hold the cache lock while sampling terrain or structure placement.
        var planned = Optional.ofNullable(candidate(cellX, cellZ));
        synchronized (cells) {
            return cells.computeIfAbsent(key, ignored -> planned).orElse(null);
        }
    }

    /** Null means the cell has not been sampled. Empty means it was sampled and has no field. */
    @javax.annotation.Nullable
    Optional<Field> cached(int x, int z) {
        long key = ChunkPos.asLong(Math.floorDiv(x, CELL_SIZE), Math.floorDiv(z, CELL_SIZE));
        synchronized (cells) {
            return cells.get(key);
        }
    }

    private Field candidate(int cellX, int cellZ) {
        var random = RandomSource.create(seed ^ SALT ^ ((long) cellX * 341873128712L) ^ ((long) cellZ * 132897987541L));
        if (random.nextInt(CHANCE) != 0) return null;
        for(int attempt=0;attempt<6;attempt++){
            var field=tryField(cellX,cellZ,random);
            if(field!=null)return field;
        }
        return null;
    }

    private Field tryField(int cellX,int cellZ,RandomSource random) {
        int startX = cellX * CELL_SIZE;
        int startZ = cellZ * CELL_SIZE;
        int x = startX + CELL_MARGIN + random.nextInt(CELL_SIZE - CELL_MARGIN * 2);
        int z = startZ + CELL_MARGIN + random.nextInt(CELL_SIZE - CELL_MARGIN * 2);
        var primary = footprint(random, x, z, MIN_RADIUS, MAX_RADIUS);
        if (!validTerrain(primary)) return null;

        int targetCount = MIN_PILLARS + random.nextInt(2);
        int firstDirection = random.nextInt(SIDE_DIRECTIONS.length);
        var pillars = new ArrayList<Footprint>(targetCount);
        pillars.add(primary);
        for (int spacing : SIDE_SPACING) {
            for (int i = 0; i < SIDE_DIRECTIONS.length; i++) {
                var direction = SIDE_DIRECTIONS[(firstDirection + 3 * i) % SIDE_DIRECTIONS.length];
                var side = footprint(random, x + direction[0] * spacing, z + direction[1] * spacing,
                        MIN_SIDE_RADIUS, MAX_SIDE_RADIUS);
                if (side.x - side.radiusX < startX + FIELD_MARGIN || side.x + side.radiusX >= startX + CELL_SIZE - FIELD_MARGIN
                        || side.z - side.radiusZ < startZ + FIELD_MARGIN || side.z + side.radiusZ >= startZ + CELL_SIZE - FIELD_MARGIN
                        || pillars.stream().anyMatch(pillar -> pillar.tooCloseTo(side)) || !validTerrain(side)) continue;
                pillars.add(side);
                if (pillars.size() == targetCount) return new Field(pillars);
            }
        }
        return pillars.size() >= MIN_PILLARS ? new Field(pillars) : null;
    }

    private Footprint footprint(RandomSource random, int x, int z, int minimumRadius, int maximumRadius) {
        int range = maximumRadius - minimumRadius + 1;
        return new Footprint(x, z, minimumRadius + random.nextInt(range), minimumRadius + random.nextInt(range),
                seaLevel, seaLevel + 16 + random.nextInt(13));
    }

    private boolean validTerrain(Footprint shape) {
        int x = shape.x;
        int z = shape.z;
        if (farLandsStart > 0 && (Math.abs((long) x) + shape.radiusX + 16 >= farLandsStart
                || Math.abs((long) z) + shape.radiusZ + 16 >= farLandsStart)) return false;
        if (coordinateWallRadius > 0 && ((Math.abs(x) <= shape.radiusX + 8 && Math.abs(z) <= coordinateWallRadius + shape.radiusZ)
                || (Math.abs(z) <= shape.radiusZ + 8 && Math.abs(x) <= coordinateWallRadius + shape.radiusX))) return false;
        return !nearPyramid(shape) && onLowLand(shape) && !nearReservedSite(shape) && !meetsPotatoRegion(shape);
    }

    private static boolean nearPyramid(Footprint shape) {
        int marginX = shape.radiusX + PYRAMID_CLEARANCE;
        int marginZ = shape.radiusZ + PYRAMID_CLEARANCE;
        for (int cellX = Math.max(0, (shape.x - marginX) >> 10); cellX <= (shape.x + marginX) >> 10; cellX++) {
            for (int cellZ = Math.max(0, (shape.z - marginZ) >> 10); cellZ <= (shape.z + marginZ) >> 10; cellZ++) {
                var pyramid = HistoricalStructures.pyramidCenter(cellX, cellZ);
                if (Math.abs(pyramid.getX() - shape.x) <= marginX && Math.abs(pyramid.getZ() - shape.z) <= marginZ) return true;
            }
        }
        return false;
    }

    private boolean onLowLand(Footprint shape) {
        int min = TOP;
        int max = 0;
        for (int dx : new int[]{-shape.radiusX, 0, shape.radiusX}) {
            for (int dz : new int[]{-shape.radiusZ, 0, shape.radiusZ}) {
                int x = shape.x + dx, z = shape.z + dz;
                var raw = terrain.raw(x >> 4, z >> 4);
                int offset = ((x & 15) * 16 + (z & 15)) * LegacyBetaTerrain.HEIGHT;
                int y = TOP;
                while (y > 0 && raw[offset + y] != 1) y--;
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
        }
        return min >= seaLevel - 4 && max <= seaLevel + 27 && max - min <= 23;
    }

    private boolean nearReservedSite(Footprint shape) {
        if (structureState == null) return false;
        for (var site : reservedSites) {
            int dx = shape.radiusX + site.clearance;
            int dz = shape.radiusZ + site.clearance;
            for (int x = (shape.x - dx) >> 4; x <= (shape.x + dx) >> 4; x++) {
                for (int z = (shape.z - dz) >> 4; z <= (shape.z + dz) >> 4; z++) {
                    if (site.placement.isStructureChunk(structureState, x, z)&&site.eligible.test(x,z)) return true;
                }
            }
        }
        return false;
    }

    private boolean meetsPotatoRegion(Footprint shape) {
        if (potatoRegion == null) return false;
        for (int x = shape.x - shape.radiusX - 4; x <= shape.x + shape.radiusX + 4; x++) {
            for (int z = shape.z - shape.radiusZ - 4; z <= shape.z + shape.radiusZ + 4; z++) {
                if (potatoRegion.sample(x, z).kind() != null) return true;
            }
        }
        return false;
    }

    record Field(List<Footprint> pillars) {
        Field {
            pillars = List.copyOf(pillars);
        }

        Footprint primary() { return pillars.getFirst(); }

        Footprint covering(int x, int z) {
            for (var pillar : pillars) {
                if (pillar.depth(x, z) >= 0) return pillar;
            }
            return null;
        }
    }

    record Footprint(int x, int z, int radiusX, int radiusZ, int seaLevel, int ceiling) {
        boolean tooCloseTo(Footprint other) {
            return Math.abs(x - other.x) <= radiusX + other.radiusX + PILLAR_GAP
                    && Math.abs(z - other.z) <= radiusZ + other.radiusZ + PILLAR_GAP;
        }

        int depth(int blockX, int blockZ) {
            int dx = Math.abs(blockX - x);
            int dz = Math.abs(blockZ - z);
            int corner = radiusX + radiusZ - 9 - dx - dz;
            return Math.min(Math.min(radiusX - dx, radiusZ - dz), corner);
        }

        int block(int depth, int blockX, int blockZ, int y) {
            if (y == 0) return 7;
            if (y == TOP) return 2;
            if (y >= TOP - 3) return 3;
            int roof = ceiling + (Math.floorMod((blockX >> 3) * 5 + (blockZ >> 3) * 3, 9) - 4);
            if (depth >= STONE_RIM && y < roof) return y < seaLevel ? 9 : 0;
            return 1;
        }
    }

    record ReservedSite(StructurePlacement placement, int clearance, java.util.function.BiPredicate<Integer,Integer> eligible) {}
}
