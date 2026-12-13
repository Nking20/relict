import com.foam.relict.world.legacy.LegacyBetaTerrain;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Raw/surface independent of the launcher; true world-coordinate sample boundaries. */
class History020TerrainProbe {
    static final int EDGE = 8192, CELL = EDGE / 4, CHUNK = EDGE / 16, SEA = 63;
    static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    static LegacyBetaTerrain terrain(long seed) { return new LegacyBetaTerrain(seed, 3, SEA, EDGE); }

    static void boundary(LegacyBetaTerrain world, int x, int z, boolean xAxis) {
        double[] a = world.density(x, z), b = world.density(xAxis ? x + 4 : x, xAxis ? z : z + 4);
        for (int lateral = 0; lateral < 5; lateral++) for (int y = 0; y < 17; y++) {
            double p = a[(xAxis ? 20 + lateral : 5 * lateral + 4) * 17 + y];
            double q = b[(xAxis ? lateral : 5 * lateral) * 17 + y];
            double scale = Math.max(1, Math.max(Math.abs(p), Math.abs(q)));
            check(Double.isFinite(p) && Double.isFinite(q) && Math.abs(p - q) / scale < 1e-6,
                    "shared density lattice differs at " + x + "," + z + "/" + lateral + "," + y);
        }
    }

    static int holes(byte[] raw) {
        int columns = 0;
        for (int column = 0; column < 256; column++) {
            int base = column * 128, bottom = 0, top = 127;
            while (bottom < 128 && raw[base + bottom] != 1) bottom++;
            while (top > bottom && raw[base + top] != 1) top--;
            boolean hasHole = false;
            for (int y = bottom + 1; y < top; y++) {
                check(raw[base + y] != 9, "generated water under a Far Lands roof");
                hasHole |= raw[base + y] == 0;
            }
            if (hasHole) columns++;
        }
        return columns;
    }

    static int rock(int id) {
        return switch (id) {
            case 0 -> 0xa3c4ee; case 2 -> 0x5b8648; case 3 -> 0x77513a;
            case 7 -> 0x2c2c32; case 9 -> 0x416dba; case 12 -> 0xcbba82; case 13 -> 0x8f8279;
            default -> 0x74747e;
        };
    }

    static void crossSection(LegacyBetaTerrain world, BufferedImage out, int index, int farX, int farZ, boolean eastWest) {
        int width = 208;
        // Look along the border. The axial coordinate is 24 blocks beyond the overflow.
        for (int lateral = 0; lateral < width; lateral++) {
            int x = farX + (eastWest ? 0 : lateral - width / 2);
            int z = farZ + (eastWest ? lateral - width / 2 : 0);
            byte[] c = world.surfaced(x >> 4, z >> 4);
            for (int y = 0; y < 128; y++) out.setRGB(index * width + lateral, 127 - y,
                    rock(c[((x & 15) * 16 + (z & 15)) * 128 + y] & 255));
        }
    }

    public static void main(String[] args) throws Exception {
        int sum = 0;
        for (long seed : new long[]{42, 1030, -26821}) {
            var ordinary = new LegacyBetaTerrain(seed, 3, SEA);
            var far = terrain(seed);
            for (int[] local : new int[][]{{0, 0}, {12, -5}, {-95, 310}, {510, 0}, {-510, 0}}) {
                check(Arrays.equals(ordinary.raw(local[0], local[1]), far.raw(local[0], local[1])), "normal terrain unchanged");
            }
            for (int[] edge : new int[][]{{CHUNK, 4}, {-CHUNK - 1, 4}, {4, CHUNK}, {4, -CHUNK - 1},
                    {CHUNK, CHUNK}, {-CHUNK - 1, CHUNK}, {CHUNK, -CHUNK - 1}, {-CHUNK - 1, -CHUNK - 1}}) {
                byte[] first = far.raw(edge[0], edge[1]).clone();
                check(!Arrays.equals(first, ordinary.raw(edge[0], edge[1])), "edge must differ from ordinary terrain");
                check(Arrays.equals(first, terrain(seed).raw(edge[0], edge[1])), "seed deterministic after cache discard");
                int columns = holes(first);
                sum += columns;
                check(columns > 0, "vertical holes at " + Arrays.toString(edge) + " seed " + seed);
            }
            boundary(far, CELL - 4, 16, true);
            boundary(far, -CELL - 4, 16, true);
            boundary(far, 16, CELL - 4, false);
            boundary(far, 16, -CELL - 4, false);
            boundary(far, CELL, CELL - 4, false);
            boundary(far, -CELL, -CELL - 4, true);
            for (double d : far.density(7_499_984, -7_499_984)) check(Double.isFinite(d), "outer world finite");
        }
        check(!Arrays.equals(terrain(42).raw(CHUNK, CHUNK), terrain(1030).raw(CHUNK, CHUNK)), "seed affects corner");
        var original = new LegacyBetaTerrain(42, 3, SEA, 12_550_821);
        check(holes(original.raw((12_550_821 >> 4) + 1, 4)) > 0, "historical distance retains openings");
        var world = terrain(1030);
        var preview = new BufferedImage(1040, 128, BufferedImage.TYPE_INT_RGB);
        crossSection(world, preview, 0, EDGE + 24, 32, true);
        crossSection(world, preview, 1, -EDGE - 24, 32, true);
        crossSection(world, preview, 2, 32, EDGE + 24, false);
        crossSection(world, preview, 3, 32, -EDGE - 24, false);
        crossSection(world, preview, 4, EDGE + 24, EDGE + 128, true);
        var file = Path.of("build/tmp/prim-020-far-lands.png");
        Files.createDirectories(file.getParent());
        ImageIO.write(preview, "png", file.toFile());
        System.out.println("TERRAIN PASS: 3 seeds, four edges and four corners, " + sum
                + " honeycombed sampled columns; no roofed water, shared lattice, deterministic after cache discard, finite at border.");
    }
}
