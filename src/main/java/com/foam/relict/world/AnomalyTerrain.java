package com.foam.relict.world;

import com.foam.relict.historical.HistoricalStructures;
import net.minecraft.util.Mth;

final class AnomalyTerrain {
    private static final int CELL_SIZE = 256;
    private static final int EDGE_BLEND = 18;

    enum Kind { CLASSIC, INFDEV, FAULT }

    record Region(Kind kind, int centerX, int centerZ, int radius) {
        double distance(int x, int z) {
            double dx = x - centerX;
            double dz = z - centerZ;
            return Math.hypot(dx, dz) + 5 * Math.sin(dx / 17) * Math.cos(dz / 19);
        }

        Column column(int x, int z, int oldTop, int seaLevel) {
            double blend = Mth.clamp((radius - distance(x, z)) / EDGE_BLEND, 0, 1);
            blend = blend * blend * (3 - 2 * blend);
            int dx = x - centerX;
            int dz = z - centerZ;
            int top;
            int islandBottom = 0;
            int islandTop = -1;
            int ore = 0;

            switch (kind) {
                case CLASSIC -> top = seaLevel + 7;
                case INFDEV -> {
                    top = seaLevel + 9 + (int) (5 * Math.sin(dx / 12.0) + 4 * Math.cos(dz / 15.0));
                    double shape = Math.hypot(dx / 32.0, (dz + dx * 0.22) / 20.0);
                    shape += 0.09 * Math.sin(dx / 5.0) * Math.cos(dz / 4.0);
                    int underside = seaLevel + 43 - (int) Math.round(13 * Math.max(0, 1 - shape));
                    if (shape < 1 && oldTop + 5 < underside) {
                        islandBottom = underside;
                        islandTop = seaLevel + 44 + (dx > 3 ? 4 : 0) - (int) (shape * 3);
                    }
                }
                case FAULT -> {
                    double fault = dx - 5 * Math.sin(dz / 12.0);
                    top = seaLevel + (fault < 0 ? 25 : 11);
                    if (Math.abs(fault) < 2.5) top = seaLevel + 2;
                    long hash = Mth.getSeed(x, 0, z);
                    if (blend > .7 && Math.abs(fault) < 8 && (hash & 7) == 0) {
                        ore = (hash & 64) == 0 ? COAL : IRON;
                    }
                }
                default -> throw new IllegalStateException("Unhandled anomaly biome " + kind);
            }

            int blendedTop = (int) Math.round(Mth.lerp(blend, oldTop, top));
            return new Column(oldTop, blendedTop, islandBottom, islandTop, seaLevel, ore);
        }
    }

    static final int COAL = 100;
    static final int IRON = 101;

    record Column(int oldTop, int groundTop, int islandBottom, int islandTop, int seaLevel, int ore) {
        int block(int y, int original) {
            if (y >= islandBottom && y <= islandTop) return surface(y, islandTop, 0);
            if (y > groundTop) return y < seaLevel ? 9 : 0;
            if (y > groundTop - 4) return surface(y, groundTop, ore);
            return y > oldTop ? 1 : original;
        }

        private int surface(int y, int top, int exposedOre) {
            if (top < seaLevel) return y == top ? 12 : 1;
            if (y == top) return exposedOre == 0 ? 2 : exposedOre;
            return y > top - 3 ? 3 : 1;
        }
    }

    private AnomalyTerrain() {}

    static Region regionAt(long seed, int x, int z, int wallRadius, int farLandsStart) {
        int cellX = Math.floorDiv(x, CELL_SIZE);
        int cellZ = Math.floorDiv(z, CELL_SIZE);
        // Hash the larger cell so adjacent chunks reference the same biome center.
        long hash = seed ^ Mth.getSeed(cellX, 37, cellZ);
        hash = (hash ^ (hash >>> 30)) * 0xbf58476d1ce4e5b9L;
        hash = (hash ^ (hash >>> 27)) * 0x94d049bb133111ebL;
        hash ^= hash >>> 31;
        if ((hash & 7) != 0) return null;

        int centerX = cellX * CELL_SIZE + 100 + (int) ((hash >>> 8) & 63);
        int centerZ = cellZ * CELL_SIZE + 100 + (int) ((hash >>> 14) & 63);
        int radius = 51 + (int) ((hash >>> 20) & 15);
        if (Math.abs(x - centerX) > radius + 5 || Math.abs(z - centerZ) > radius + 5) return null;
        if (farLandsStart > 0 && (Math.abs(x) >= farLandsStart - 16 || Math.abs(z) >= farLandsStart - 16)) return null;
        if (wallRadius > 0 && (Math.abs(x) < 16 && Math.abs(z) <= wallRadius + 16
                || Math.abs(z) < 16 && Math.abs(x) <= wallRadius + 16)) return null;
        if (x >= 0 && z >= 0) {
            var pyramid = HistoricalStructures.pyramidCenter(x / 1024, z / 1024);
            if (Math.abs(x - pyramid.getX()) <= 133 && Math.abs(z - pyramid.getZ()) <= 133) return null;
        }
        var region = new Region(Kind.values()[(int) ((hash >>> 24) % 3)], centerX, centerZ, radius);
        return region.distance(x, z) < radius ? region : null;
    }
}
