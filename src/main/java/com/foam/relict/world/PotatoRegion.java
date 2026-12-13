package com.foam.relict.world;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

/** Seeded regions shared by biome selection and terrain placement. */
public final class PotatoRegion {
    public enum BiomeKind {
        FIELDS, ARBORETUM, CORRUPTION, HASH, WASTELAND
    }

    public static final int SPACING = 3200;
    private static final int HALF_SPACING = SPACING / 2;
    private static final BiomeKind[] KINDS = BiomeKind.values();
    private final long seed;
    private final ImprovedNoise warpX;
    private final ImprovedNoise warpZ;
    private final ImprovedNoise relief;

    public PotatoRegion(long seed) {
        this.seed = seed;
        var random = RandomSource.create(seed ^ 0x24A14F0C1A07048BL);
        warpX = new ImprovedNoise(random);
        warpZ = new ImprovedNoise(random);
        relief = new ImprovedNoise(random);
    }

    public static boolean contains(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> isPotatoBiome(key.location())).orElse(false);
    }

    public static boolean isPotatoBiome(ResourceLocation id) {
        return id.getNamespace().equals("relict") && switch (id.getPath()) {
            case "potato_fields", "potato_arboretum", "potato_corruption",
                    "potato_hash", "potato_wasteland" -> true;
            default -> false;
        };
    }

    public Sample sample(int x, int z) {
        int cellX = Math.floorDiv(x, SPACING);
        int cellZ = Math.floorDiv(z, SPACING);
        double dx = Math.floorMod(x, SPACING) - HALF_SPACING;
        double dz = Math.floorMod(z, SPACING) - HALF_SPACING;
        if (Math.abs(dx) > 1220 || Math.abs(dz) > 1220) return Sample.OUTSIDE;
        long hash = Mth.getSeed(cellX, 0, cellZ) ^ seed;
        hash = mix(hash);
        dx -= Math.floorMod(hash, 701) - 350;
        dz -= Math.floorMod(hash >>> 22, 701) - 350;
        if (Math.abs(dx) > 880 || Math.abs(dz) > 880) return Sample.OUTSIDE;

        dx += warpX.noise(x / 185.0, 0, z / 185.0) * 150;
        dz += warpZ.noise(x / 211.0, 0, z / 211.0) * 150;
        double radius = 540 + (hash >>> 44 & 127);
        double distance = Math.sqrt(dx * dx + dz * dz * 1.1) / radius;
        if (distance >= 1.0) return Sample.OUTSIDE;

        double rotation = (hash >>> 52) / 4096.0;
        double position = Math.atan2(dz, dx) / (2.0 * Math.PI) + 0.5 + rotation;
        var kind = KINDS[Mth.floor(position * KINDS.length) % KINDS.length];
        double land = Mth.clamp((1.0 - distance) / 0.23, 0, 1);
        land = land * land * (3 - 2 * land);
        return new Sample(kind, land);
    }

    public int terrainFloor(int x, int z, int sea, int actualSurface, Sample sample) {
        double land = sample.land();
        if (land == 0) return actualSurface;
        double height = sea + 15 + relief.noise(x / 106.0, 0, z / 106.0) * 9;
        return Math.max(actualSurface, Mth.floor(Mth.lerp(land, actualSurface, height)));
    }

    Block wastelandSurface(int x, int z) {
        double color = relief.noise(x / 47.0, 20, z / 47.0);
        if (color > 0.24) return PotatoIslandBlocks.CORRUPTED.get();
        if (color > 0.12) return PotatoIslandBlocks.GREEN_PEELS.get();
        if (color > 0) return PotatoIslandBlocks.GRAY_PEELS.get();
        if (color > -0.12) return PotatoIslandBlocks.LIME_PEELS.get();
        return PotatoIslandBlocks.TERRE.get();
    }

    private static long mix(long value) {
        value = (value ^ value >>> 30) * 0xbf58476d1ce4e5b9L;
        value = (value ^ value >>> 27) * 0x94d049bb133111ebL;
        return value ^ value >>> 31;
    }

    public record Sample(BiomeKind kind, double land) {
        private static final Sample OUTSIDE = new Sample(null, 0);
    }
}
