package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.RelictExtras;
import com.foam.relict.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class LegacyRiverAndForestFeatures extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation FALLEN_LOG = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_fallen_log");
    private static final ResourceLocation STONE_SCATTER = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_stone_scatter");
    private static final ResourceLocation SMALL_LANDMARKS = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_small_landmarks");

    private LegacyRiverAndForestFeatures() { super(NoneFeatureConfiguration.CODEC); }

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.FEATURE, FALLEN_LOG, LegacyRiverAndForestFeatures::new);
        event.register(Registries.FEATURE, STONE_SCATTER, StoneScatter::new);
        event.register(Registries.FEATURE, SMALL_LANDMARKS, SmallLandmarks::new);
        event.register(Registries.FEATURE, OldTrailSites.ID, OldTrailSites::new);
    }

    static void placeSnowTrailMarker(WorldGenLevel level, BlockPos column, Direction toward) {
        var heights = level instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
        var start = SmallLandmarks.surface(level, column, heights);
        var armColumn = start.relative(toward);
        int armHeight = Math.max(start.getY() + 1, SmallLandmarks.surface(level, armColumn, heights).getY() + 1);
        if (Math.abs(start.getY() - column.getY()) > 2 || armHeight > start.getY() + 3) return;
        var ground = level.getBlockState(start.below());
        if (!ground.is(ModBlocks.GRASS_BLOCK.get()) && !ground.is(ModBlocks.DIRT.get()) && !ground.is(ModBlocks.STONE.get())) return;
        var arm = armColumn.atY(armHeight);
        if (!SmallLandmarks.canPlace(level, arm, SmallLandmarks.Terrain.SNOW)) return;
        for (int y = start.getY(); y <= armHeight; y++) {
            if (!SmallLandmarks.canPlace(level, start.atY(y), SmallLandmarks.Terrain.SNOW)) return;
        }
        var spruce = ClassicExpansion.SPRUCE_LOG.get().defaultBlockState();
        level.setBlock(start, ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(), 2);
        for (int y = start.getY() + 1; y <= armHeight; y++) level.setBlock(start.atY(y), spruce, 2);
        level.setBlock(arm, spruce.setValue(RotatedPillarBlock.AXIS, toward.getAxis()), 2);
    }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var start = context.origin();
        var random = context.random();
        var biome = level.getBiome(start);
        boolean birch = biome.is(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_birch_forest"));
        boolean woods = biome.is(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "indev_woods"));
        var log = (birch ? ClassicExpansion.BIRCH_LOG.get() : ModBlocks.OAK_LOG.get()).defaultBlockState();
        var direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int length = woods ? 5 + random.nextInt(3) : 3 + random.nextInt(3);
        var trunk = new ArrayList<BlockPos>(length + 1);
        trunk.add(start);
        for (int offset = 2; offset < length + 2; offset++) trunk.add(start.relative(direction, offset));

        for (var pos : trunk) {
            var below = pos.below();
            if (!level.ensureCanWrite(pos) || level.isOutsideBuildHeight(below) || !level.isEmptyBlock(pos)
                    || !level.getFluidState(below).isEmpty() || !level.getBlockState(below).is(BlockTags.DIRT)
                    || !level.getChunk(pos).getAllReferences().isEmpty()) return false;
        }
        level.setBlock(start, log, 2);
        var horizontal = log.setValue(RotatedPillarBlock.AXIS, direction.getAxis());
        for (int index = 1; index < trunk.size(); index++) level.setBlock(trunk.get(index), horizontal, 2);
        if (random.nextInt(4) == 0) {
            var top = trunk.get(1 + random.nextInt(length)).above();
            var mushroom = RelictExtras.BROWN_MUSHROOM.get().defaultBlockState();
            if (level.ensureCanWrite(top) && level.isEmptyBlock(top) && mushroom.canSurvive(level, top)) {
                level.setBlock(top, mushroom, 2);
            }
        }
        return true;
    }

    private static final class StoneScatter extends Feature<NoneFeatureConfiguration> {
        private StoneScatter() { super(NoneFeatureConfiguration.CODEC); }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator)) return false;
            var level = context.level();
            var random = context.random();
            var origin = context.origin();
            int placed = 0;
            for (int attempt = 0; attempt < 8 && placed < 4; attempt++) {
                int x = origin.getX() + random.nextInt(5) - 2;
                int z = origin.getZ() + random.nextInt(5) - 2;
                var column = new BlockPos(x, origin.getY(), z);
                if (!level.ensureCanWrite(column) || !level.getChunk(column).getAllReferences().isEmpty()) continue;
                int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x, z);
                if (Math.abs(y - origin.getY()) > 2) continue;
                var top = column.atY(y);
                var floor = top.below();
                if (!level.isEmptyBlock(top) || level.isOutsideBuildHeight(floor) || !level.ensureCanWrite(floor)) continue;
                var state = level.getBlockState(floor);
                if (!state.is(ModBlocks.GRASS_BLOCK.get()) && !state.is(ModBlocks.DIRT.get())) continue;
                var stone = (random.nextInt(4) == 0 ? ModBlocks.MOSSY_COBBLESTONE : ModBlocks.COBBLESTONE)
                        .get().defaultBlockState();
                if (level.setBlock(placed == 0 ? top : floor, stone, 2)) {
                    if (placed == 0 && random.nextInt(3) == 0) {
                        var extra = top.above();
                        if (level.ensureCanWrite(extra) && level.isEmptyBlock(extra)) level.setBlock(extra, stone, 2);
                    }
                    placed++;
                }
            }
            return placed > 0;
        }
    }

    private static final class SmallLandmarks extends Feature<NoneFeatureConfiguration> {
        private static final int TERRAIN_ATTEMPTS = 4;
        private static final int FOOTPRINT_RADIUS = 2;
        private static final ResourceLocation SNOWY_PLAINS = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_snowy_plains");
        private static final ResourceLocation OLD_DESERT = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_desert");
        private static final List<String> BURIED_RUINS = List.of("tutorial_trapdoor_cellar", "hillside_spawner_room");
        private static final List<Column> WALL = List.of(new Column(-2, 0, 1), new Column(-1, 0, 2),
                new Column(0, 0, 1), new Column(1, 0, 1), new Column(1, 1, 1));
        private static final List<Column> CAIRN = List.of(new Column(0, 0, 2),
                new Column(-1, 0, 1), new Column(0, 1, 1));
        private static final List<Column> FOUNDATION = List.of(new Column(-1, -1, 2), new Column(-1, 0, 1),
                new Column(-1, 1, 1), new Column(0, 1, 1), new Column(1, 1, 1), new Column(0, 0, 1));
        private static final List<Column> BROKEN_ARCH = List.of(new Column(-1, 0, 3), new Column(1, 0, 2),
                new Column(1, 1, 1));
        private static final List<Column> SNOW_MARKER = List.of(new Column(0, 0, 2), new Column(1, 0, 1),
                new Column(0, 1, 1));

        private SmallLandmarks() { super(NoneFeatureConfiguration.CODEC); }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)) return false;
            var level = context.level();
            var origin = context.origin();
            var random = context.random();
            if (!level.ensureCanWrite(origin)) return false;

            var biome = level.getBiome(origin);
            var top = level.getBlockState(heightmap(level, origin).below());
            var terrain = biome.is(SNOWY_PLAINS) || thinSnow(top) ? Terrain.SNOW
                    : biome.is(OLD_DESERT) || isSand(top) ? Terrain.DESERT : Terrain.GRASS;
            var chunk = level.getChunk(origin);
            boolean hasReferences = !chunk.getAllReferences().isEmpty();
            BoundingBox ruin = hasReferences && terrain != Terrain.GRASS ? nearbyRuin(level, chunk) : null;
            if (hasReferences && (ruin == null || random.nextInt(3) != 0)) return false;

            var layout = switch (terrain) {
                case GRASS -> random.nextBoolean() ? WALL : CAIRN;
                case DESERT -> ruin != null || random.nextBoolean() ? BROKEN_ARCH : FOUNDATION;
                case SNOW -> SNOW_MARKER;
            };
            int attempts = terrain == Terrain.GRASS ? 1 : TERRAIN_ATTEMPTS;
            for (int attempt = 0; attempt < attempts; attempt++) {
                var candidate = attempt == 0 ? origin : origin.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                if (terrain != Terrain.GRASS) candidate = inset(candidate, chunk.getPos());
                var start = surface(level, candidate);
                var footprint = BoundingBox.fromCorners(start.offset(-FOOTPRINT_RADIUS, 0, -FOOTPRINT_RADIUS),
                        start.offset(FOOTPRINT_RADIUS, 3, FOOTPRINT_RADIUS));
                if (!TutorialRuinStructure.clearOfLandmarks(generator, footprint)
                        || ruin != null && ruin.inflatedBy(1).intersects(footprint.minX(), footprint.minZ(),
                                footprint.maxX(), footprint.maxZ())) continue;
                var axis = ruin == null ? Direction.Plane.HORIZONTAL.getRandomDirection(random) : directionTo(start, ruin.getCenter());
                if (placeAt(level, start, layout, terrain, axis, random)) return true;
            }
            return false;
        }

        private static boolean placeAt(WorldGenLevel level, BlockPos start, List<Column> layout, Terrain terrain,
                                       Direction axis, RandomSource random) {
            var cross = axis.getClockWise();
            var planned = new ArrayList<BlockPos>(layout.size());
            for (var column : layout) {
                var point = start.relative(axis, column.x()).relative(cross, column.z());
                if (ChunkPos.asLong(point) != ChunkPos.asLong(start)) return false;
                var top = terrain == Terrain.SNOW ? surface(level, point) : heightmap(level, point);
                if (Math.abs(top.getY() - start.getY()) > (terrain == Terrain.GRASS ? 1 : 2)) return false;
                var floor = top.below();
                if (level.isOutsideBuildHeight(floor) || PotatoRegion.contains(level.getBiome(top))) return false;
                var ground = level.getBlockState(floor);
                if (terrain == Terrain.DESERT ? !isSand(ground)
                        : !ground.is(ModBlocks.GRASS_BLOCK.get()) && !ground.is(ModBlocks.DIRT.get())) return false;
                for (int y = 0; y < column.height(); y++) {
                    if (!canPlace(level, top.above(y), terrain)) return false;
                }
                planned.add(top);
            }

            BlockPos overhang = null;
            if (layout == BROKEN_ARCH || layout == SNOW_MARKER) {
                overhang = planned.getFirst().above(layout.getFirst().height() - 1).relative(axis);
                if (!canPlace(level, overhang, terrain) || PotatoRegion.contains(level.getBiome(overhang))) return false;
                if (overhang.getY() <= surface(level, overhang).getY()) return false;
            }

            var stone = ModBlocks.COBBLESTONE.get().defaultBlockState();
            var mossy = ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
            var sandstone = ClassicExpansion.SANDSTONE.get().defaultBlockState();
            var slab = ClassicExpansion.SANDSTONE_SLAB.get().defaultBlockState();
            var spruce = ClassicExpansion.SPRUCE_LOG.get().defaultBlockState();
            for (int i = 0; i < planned.size(); i++) {
                int height = layout.get(i).height();
                for (int y = 0; y < height; y++) {
                    var state = switch (terrain) {
                        case DESERT -> y == height - 1 ? slab : sandstone;
                        case SNOW -> i == 0 && y == 1 ? spruce : mossy;
                        case GRASS -> (layout == CAIRN && y == 0) || random.nextInt(5) == 0 ? mossy : stone;
                    };
                    level.setBlock(planned.get(i).above(y), state, 2);
                }
            }
            if (overhang != null) level.setBlock(overhang,
                    layout == BROKEN_ARCH ? slab : spruce.setValue(RotatedPillarBlock.AXIS, axis.getAxis()), 2);
            int tallest = layout.stream().mapToInt(Column::height).max().orElse(0);
            for (int i = 0; i < layout.size(); i++) {
                if (layout.get(i).height() != tallest) continue;
                var capAt = planned.get(i).above(tallest);
                if (!canPlace(level, capAt, terrain)) continue;
                var cap = switch (terrain) {
                    case GRASS -> (layout == CAIRN ? Blocks.MOSSY_COBBLESTONE_SLAB : Blocks.COBBLESTONE_SLAB)
                            .defaultBlockState();
                    case DESERT -> slab;
                    case SNOW -> Blocks.SPRUCE_SLAB.defaultBlockState();
                };
                level.setBlock(capAt, cap, 2);
            }
            if (terrain == Terrain.DESERT) {
                if (layout == BROKEN_ARCH) {
                    var capstone = start.above(3);
                    if (canPlace(level, capstone, terrain)) {
                        level.setBlock(capstone, Blocks.CHISELED_SANDSTONE.defaultBlockState(), 2);
                    }
                } else if (layout == FOUNDATION) {
                    var pier = start.above(1);
                    if (canPlace(level, pier, terrain)) {
                        level.setBlock(pier, Blocks.CHISELED_SANDSTONE.defaultBlockState(), 2);
                    }
                }
            }
            return true;
        }

        private static BoundingBox nearbyRuin(WorldGenLevel level, ChunkAccess chunk) {
            var references = chunk.getAllReferences();
            if (references.size() != 1) return null;
            var entry = references.entrySet().iterator().next();
            if (entry.getValue().size() != 1 || !entry.getValue().contains(chunk.getPos().toLong())) return null;
            var id = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(entry.getKey());
            if (id == null || !id.getNamespace().equals(RelictMod.MODID) || !BURIED_RUINS.contains(id.getPath())) return null;
            var start = chunk.getStartForStructure(entry.getKey());
            return start != null && start.isValid() ? start.getBoundingBox() : null;
        }

        private static Direction directionTo(BlockPos start, BlockPos target) {
            int dx = target.getX() - start.getX();
            int dz = target.getZ() - start.getZ();
            return Math.abs(dx) > Math.abs(dz) ? (dx < 0 ? Direction.WEST : Direction.EAST)
                    : (dz < 0 ? Direction.NORTH : Direction.SOUTH);
        }

        private static BlockPos inset(BlockPos pos, ChunkPos chunk) {
            return new BlockPos(Mth.clamp(pos.getX(), chunk.getMinBlockX() + FOOTPRINT_RADIUS, chunk.getMaxBlockX() - FOOTPRINT_RADIUS),
                    pos.getY(), Mth.clamp(pos.getZ(), chunk.getMinBlockZ() + FOOTPRINT_RADIUS, chunk.getMaxBlockZ() - FOOTPRINT_RADIUS));
        }

        private static BlockPos heightmap(WorldGenLevel level, BlockPos column) {
            return column.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, column.getX(), column.getZ()));
        }

        private static BlockPos surface(WorldGenLevel level, BlockPos column) {
            return surface(level, column, Heightmap.Types.WORLD_SURFACE_WG);
        }

        private static BlockPos surface(WorldGenLevel level, BlockPos column, Heightmap.Types heightmap) {
            var top = column.atY(level.getHeight(heightmap, column.getX(), column.getZ()));
            return thinSnow(level.getBlockState(top.below())) ? top.below() : top;
        }

        private static boolean thinSnow(BlockState state) {
            return state.getBlock() instanceof SnowLayerBlock && state.getValue(SnowLayerBlock.LAYERS) <= 2;
        }

        private static boolean canPlace(WorldGenLevel level, BlockPos pos, Terrain terrain) {
            return !level.isOutsideBuildHeight(pos) && level.ensureCanWrite(pos)
                    && (level.isEmptyBlock(pos) || terrain == Terrain.SNOW && thinSnow(level.getBlockState(pos)));
        }

        private static boolean isSand(BlockState state) {
            return state.is(ModBlocks.SAND.get()) || state.is(Blocks.SAND);
        }

        private enum Terrain { GRASS, SNOW, DESERT }
        private record Column(int x, int z, int height) {}
    }
}
