package com.foam.relict.world;

import com.foam.relict.block.AlbumGate;
import com.foam.relict.block.OldAlbumBlock;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.mojang.serialization.JsonOps;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_v102_landing_test")
@PrefixGameTestTemplate(false)
public final class OldWorldLandingGameTest {
    private static final int SIDE = 7, HALF = SIDE / 2, STRIDE = 24;
    private record Land(int dry, int connected, int relief, String grid) {}
    private enum Site { OCEAN, ISLAND, HILLS, CONTINENT }

    @GameTest(template = "survival_update", timeoutTicks = 600)
    public static void fixedSeedTerrain(GameTestHelper test) {
        var old = old(test);
        var registry = old.registryAccess();
        var ops = RegistryOps.create(JsonOps.INSTANCE, registry);
        var codec = OldWorldChunkGenerator.CODEC.codec();
        var config = codec.encodeStart(ops, (OldWorldChunkGenerator) old.getChunkSource().getGenerator()).getOrThrow();
        var noise = registry.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolder(FarmsteadStructure.id("old_world")).orElseThrow();
        var border = new WorldBorder();
        var seeds = new long[]{0L, 17L, 721L, 20261220L};
        for (var site : Site.values()) {
            long seed = seeds[site.ordinal()];
            // Recreate the exact live dimension config; never reseed a running ServerLevel.
            var generator = codec.parse(ops, config).getOrThrow();
            var random = RandomState.create(noise.value(), registry.lookupOrThrow(Registries.NOISE), seed);
            var nativeState = generator.createState(registry.lookupOrThrow(Registries.STRUCTURE_SET), random, seed);
            test.assertTrue(nativeState.getLevelSeed() == seed, "Fixture binds its explicit seed");
            OldWorldLandings.ColumnSampler raw = (x, z) -> generator.getBaseHeight(x, z,
                    Heightmap.Types.OCEAN_FLOOR_WG, old, random);
            var sample = OldWorldLandings.terrain(old, generator, random);
            var initial = example(site, generator.getSeaLevel(), raw);
            test.assertTrue(initial != null, "Fixed old world seed has a reproducible " + site + " example");
            var start = survey(initial, raw, generator.getSeaLevel());
            var began = System.nanoTime();
            var plan = OldWorldLandings.plan(initial, border, sample);
            double ms = elapsed(began);
            test.assertTrue(!plan.isEmpty(), "A dry landing can be planned from " + site + " on seed " + seed);
            var top = plan.getFirst();
            var selected = survey(top.center(), raw, generator.getSeaLevel());
            test.assertTrue(border.isWithinBounds(top.center()) && sample.ground(top.center().getX(), top.center().getZ()) != Integer.MIN_VALUE,
                    "Planner's first item is in bounds and judged dry/suitable by the production terrain sampler");
            if (site == Site.OCEAN || site == Site.ISLAND) {
                test.assertTrue(selected.connected() > start.connected(),
                        "Offshore initial point moves to more connected dry terrain: " + start + " -> " + selected);
            }
            if (site == Site.OCEAN) {
                test.assertTrue(plan.equals(OldWorldLandings.plan(initial, border, sample)),
                        "Same seed, starting coordinates and border reproduce the same list");
            }
            System.out.printf(Locale.ROOT, "RELICT_V102_TERRAIN case=%s seed=%d origin=%s dry=%d/49 connected=%d/49 relief=%d candidate=%s dry=%d/49 connected=%d/49 relief=%d side=7 stride=24 planner_ms=%.2f start_grid=%s selected_grid=%s%n",
                    site, seed, initial.toShortString(), start.dry(), start.connected(), start.relief(), top.center().toShortString(),
                    selected.dry(), selected.connected(), selected.relief(), ms, start.grid(), selected.grid());
        }
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 220)
    public static void realizedSpawnAndNarrowOceanBorder(GameTestHelper test) {
        var old = old(test);
        var player = test.makeMockServerPlayerInLevel();
        var border = old.getWorldBorder();
        double previousX = border.getCenterX(), previousZ = border.getCenterZ(), previousSize = border.getSize();
        try {
            var generator = old.getChunkSource().getGenerator();
            var random = old.getChunkSource().randomState();
            long began = System.nanoTime();
            var spawn = OldWorldStart.findSpawn(old, player);
            var actualMs = elapsed(began);
            assertStanding(test, old, spawn, player);
            test.assertTrue(spawn.equals(OldWorldStart.findSpawn(old, player)), "A repeated lookup preserves the safe standing location");
            OldWorldLandings.ColumnSampler raw = (x, z) -> generator.getBaseHeight(x, z,
                    Heightmap.Types.OCEAN_FLOOR_WG, old, random);
            var physical = survey(spawn, raw, generator.getSeaLevel());
            System.out.printf(Locale.ROOT, "RELICT_V102_REAL_SPAWN seed=%d landing=%s floor=%s dry=%d/49 connected=%d/49 find_ms=%.2f grid=%s%n",
                    old.getSeed(),spawn.toShortString(),old.getBlockState(spawn.below()),physical.dry(),physical.connected(),actualMs,physical.grid());
            var ocean = example(Site.OCEAN, generator.getSeaLevel(), raw);
            test.assertTrue(ocean != null, "Live seed provides an open-water border fixture");
            border.setCenter(ocean.getX() + .5, ocean.getZ() + .5);
            border.setSize(9);
            began = System.nanoTime();
            var fallback = OldWorldStart.findSpawn(old, player);
            assertStanding(test, old, fallback, player);
            test.assertTrue(fallback.getY() > generator.getSeaLevel(), "Fallback places the player above water, not on the ocean surface");
            System.out.printf(Locale.ROOT, "RELICT_V102_BORDER seed=%d diameter=9 ocean=%s safe=%s floor=%s find_ms=%.2f%n",
                    old.getSeed(),ocean.toShortString(),fallback.toShortString(),old.getBlockState(fallback.below()),elapsed(began));
            // The last-resort cell still fits the complete player when the neighboring cell
            // centers are outside the border. Their absence must not invalidate the center.
            border.setSize(1.25);
            began = System.nanoTime();
            var oneCell = OldWorldStart.findSpawn(old, player);
            assertStanding(test, old, oneCell, player);
            test.assertTrue(OldWorldLandings.fits(border, oneCell, .31),
                    "Even the 1.25-block border contains the whole standing body");
            System.out.printf(Locale.ROOT, "RELICT_V102_BORDER seed=%d diameter=1.25 ocean=%s safe=%s floor=%s find_ms=%.2f%n",
                    old.getSeed(),ocean.toShortString(),oneCell.toShortString(),old.getBlockState(oneCell.below()),elapsed(began));
        } finally {
            border.setCenter(previousX, previousZ);
            border.setSize(previousSize);
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 1800)
    public static void firstAlbumFromOpenOceanAndReturn(GameTestHelper test) {
        var source = test.getLevel();
        var old = old(test);
        var generator = old.getChunkSource().getGenerator();
        var random = old.getChunkSource().randomState();
        OldWorldLandings.ColumnSampler raw = (x, z) -> generator.getBaseHeight(x, z,
                Heightmap.Types.OCEAN_FLOOR_WG, old, random);
        // Keep this shoreline survey separate from the narrower emergency-spawn fixture.
        var ocean = example(Site.OCEAN, generator.getSeaLevel(), raw, 2304, -2304);
        test.assertTrue(ocean != null, "Live seed provides an offshore unpaired entrance");
        var entrance = ocean.atY(200);
        var outside = new AlbumPortalLinks.Endpoint(source.dimension(), entrance);
        var links = AlbumPortalLinks.get(source.getServer());
        test.assertTrue(links.peer(outside) == null && links.nearby(old.dimension(), entrance, OldWorldTeleporter.LINK_RADIUS).isEmpty(),
                "No pre-existing linked or nearby old-world gate can satisfy this first arrival");
        for (var block : BlockPos.betweenClosed(entrance.offset(-4, -1, -4), entrance.offset(4, 4, 4))) {
            source.setBlockAndUpdate(block, block.getY() == entrance.getY() - 1
                    ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        source.setBlockAndUpdate(entrance, ModBlocks.OLD_ALBUM.get().defaultBlockState()
                .setValue(OldAlbumBlock.FACING, Direction.NORTH));
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        move(player, source, entrance.north(2).getBottomCenter());
        var photo = new ItemStack(ModItems.OLD_PHOTOGRAPH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, photo);
        source.getBlockState(entrance).useItemOn(photo, source, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(entrance), Direction.NORTH, entrance, false));
        var first = AlbumGate.openAt(source, entrance);
        test.assertTrue(first != null && photo.isEmpty(), "Real activation opens the first album and spends one photo");
        move(player, source, first.interior(.5));
        var began = System.nanoTime();
        touch(source, player);
        test.startSequence().thenWaitUntil(() -> {
            if (player.serverLevel() != old) advanceEmbeddedPlayer(player);
            test.assertTrue(player.serverLevel() == old, "Wait for actual queue and generated land in the old world");
        }).thenExecute(() -> {
            var inside = links.peer(outside);
            test.assertTrue(inside != null && outside.equals(links.peer(inside)), "The endpoints form a durable reciprocal pair");
            var gate = AlbumGate.openAt(old, inside.album());
            test.assertTrue(gate != null && gate.touches(player.getBoundingBox()), "Arrival uses the actual newly generated gate");
            test.assertTrue(old.getWorldBorder().isWithinBounds(player.blockPosition()), "Arrival is within the old-world border");
            var near = walkableExit(old, player, gate);
            test.assertTrue(near != null, "The aperture connects by ordinary one-block steps to a dry standing cell");
            assertStanding(test, old, near, player);
            var land = survey(inside.album(), raw, generator.getSeaLevel());
            test.assertTrue(land.connected() > survey(ocean, raw, generator.getSeaLevel()).connected(),
                    "First arrival moved from open ocean to more connected dry terrain");
            System.out.printf(Locale.ROOT, "RELICT_V102_ALBUM seed=%d source=%s arrival=%s dry=%d/49 connected=%d/49 first_travel_ms=%.2f grid=%s%n",
                    old.getSeed(),entrance.toShortString(),inside.album().toShortString(),land.dry(),land.connected(),elapsed(began),land.grid());
            move(player, old, near.getBottomCenter());
            OldWorldTeleporter.tick(new PlayerTickEvent.Post(player));
            player.getCooldowns().removeCooldown(ModItems.OLD_PHOTOGRAPH.get());
            move(player, old, gate.interior(.5));
            touch(old, player);
        }).thenWaitUntil(() -> {
            if (player.serverLevel() != source) advanceEmbeddedPlayer(player);
            test.assertTrue(player.serverLevel() == source, "Reciprocal crossing returns to the source level");
        }).thenExecute(() -> {
            test.assertTrue(first.touches(player.getBoundingBox()) && links.peer(outside) != null,
                    "Return preserves the exact first gate and its link");
            source.getServer().getPlayerList().remove(player);
        }).thenSucceed();
    }

    private static void advanceEmbeddedPlayer(ServerPlayer player) {
        // The mock connection does not fire the normal player tick. Also the GameTest
        // server sprints: pace this real portal wait near a normal 20 TPS test so its
        // ticking timeout cannot outrun the genuine asynchronous world-generation workers.
        java.util.concurrent.locks.LockSupport.parkNanos(45_000_000L);
        OldWorldTeleporter.tick(new PlayerTickEvent.Post(player));
    }

    private static ServerLevel old(GameTestHelper test) {
        return test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
    }

    private static void touch(ServerLevel level, ServerPlayer player) {
        var at = player.blockPosition();
        level.getBlockState(at).entityInside(level, at, player);
    }

    private static void move(ServerPlayer player, ServerLevel level, Vec3 at) {
        player.teleportTo(level, at.x, at.y, at.z, Set.of(), 0, 0);
    }

    private static void assertStanding(GameTestHelper test, ServerLevel level, BlockPos at, ServerPlayer player) {
        test.assertTrue(at != null && level.getWorldBorder().isWithinBounds(at), "Safe point exists within the world border");
        test.assertTrue(level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP), "Real point has a sturdy support");
        test.assertTrue(level.getFluidState(at).isEmpty() && level.getFluidState(at.above()).isEmpty(), "Real feet and head are dry");
        var body = player.getDimensions(Pose.STANDING).makeBoundingBox(at.getBottomCenter());
        test.assertTrue(level.noCollision(player, body), "Real player-sized standing volume is unobstructed");
        test.assertTrue(OldWorldTeleporter.isSafeLanding(level, at, player), "Production hazard, collision and border checks accept the real point");
    }

    private static BlockPos walkableExit(ServerLevel level, ServerPlayer player, AlbumGate gate) {
        var start = player.blockPosition();
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            var current=queue.removeFirst();
            if (!gate.touches(player.getDimensions(Pose.STANDING).makeBoundingBox(current.getBottomCenter()))
                    && OldWorldTeleporter.isSafeLanding(level, current, player)) return current;
            for (var facing:Direction.Plane.HORIZONTAL) for (int dy=-1;dy<=1;dy++) {
                var next=current.relative(facing).offset(0,dy,0);
                if (Math.abs(next.getX()-start.getX()) + Math.abs(next.getZ()-start.getZ()) > 7
                        || Math.abs(next.getY()-start.getY())>3 || !level.hasChunkAt(next)
                        || !level.getWorldBorder().isWithinBounds(next) || seen.contains(next)) continue;
                var shape=player.getDimensions(Pose.STANDING).makeBoundingBox(next.getBottomCenter());
                if (!level.getFluidState(next).isEmpty() || !level.getFluidState(next.above()).isEmpty()
                        || !level.getBlockState(next.below()).isFaceSturdy(level,next.below(),Direction.UP)
                        || !level.noCollision(player,shape)) continue;
                if (dy>0 && !level.getBlockState(current.above(2)).getCollisionShape(level,current.above(2)).isEmpty()) continue;
                seen.add(next);
                queue.addLast(next);
            }
        }
        return null;
    }

    private static double elapsed(long began) {
        return (System.nanoTime() - began) / 1_000_000.0;
    }

    private static BlockPos example(Site site, int sea, OldWorldLandings.ColumnSampler raw) {
        return example(site,sea,raw,0,0);
    }

    private static BlockPos example(Site site, int sea, OldWorldLandings.ColumnSampler raw, int dx, int dz) {
        // Deterministic center survey, with a cheap five-point prefilter before building each 7x7 map.
        for (int range = 0; range <= 12; range++) {
            for (int i = -range; i <= range; i++) for(int j = -range; j <= range; j++) {
                if (Math.max(Math.abs(i), Math.abs(j)) != range) continue;
                int x = dx + i * 144 + 8, z = dz + j * 144 + 8;
                int y = raw.ground(x,z);
                boolean centerDry = y > sea;
                if (centerDry == (site == Site.OCEAN)) continue;
                int dryNeighbors = 0;
                for (var d : Direction.Plane.HORIZONTAL) {
                    if (raw.ground(x + d.getStepX()*HALF*STRIDE, z + d.getStepZ()*HALF*STRIDE) > sea) dryNeighbors++;
                }
                if ((site == Site.OCEAN && dryNeighbors >= 2) || (site == Site.ISLAND && dryNeighbors >= 2)
                        || ((site == Site.HILLS || site == Site.CONTINENT) && dryNeighbors < 3)) continue;
                var pos = new BlockPos(x,y,z);
                var land = survey(pos, raw, sea);
                boolean suitable = switch(site) {
                    case OCEAN -> land.dry() <= 7;
                    case ISLAND -> land.dry() <= 22 && land.connected() <= 13;
                    case HILLS -> land.connected() >= 32 && land.relief() >= 15;
                    case CONTINENT -> land.connected() >= 41 && land.relief() <= 22;
                };
                if(suitable) return pos;
            }
        }
        return null;
    }

    private static Land survey(BlockPos center, OldWorldLandings.ColumnSampler raw, int sea) {
        var dry = new boolean[SIDE][SIDE];
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, land = 0, connected = 0;
        for (int i=0;i<SIDE;i++) for(int j=0;j<SIDE;j++) {
            int height = raw.ground(center.getX()+(i-HALF)*STRIDE, center.getZ()+(j-HALF)*STRIDE);
            if (dry[i][j] = height > sea) { land++; low=Math.min(low,height); high=Math.max(high,height); }
        }
        var queue=new ArrayDeque<Integer>();
        var seen=new boolean[SIDE][SIDE];
        if (dry[HALF][HALF]) { queue.add(HALF*SIDE+HALF); seen[HALF][HALF]=true; }
        while(!queue.isEmpty()){
            int cell=queue.removeFirst(),x=cell/SIDE,z=cell%SIDE;
            connected++;
            for(var d:Direction.Plane.HORIZONTAL){
                int i=x+d.getStepX(),j=z+d.getStepZ();
                if(i>=0&&i<SIDE&&j>=0&&j<SIDE&&dry[i][j]&&!seen[i][j]){
                    seen[i][j]=true; queue.addLast(i*SIDE+j);
                }
            }
        }
        var map = new StringBuilder();
        for (int z=0;z<SIDE;z++) {
            if(z>0)map.append('/');
            for(int x=0;x<SIDE;x++)map.append(seen[x][z] ? 'C' : dry[x][z] ? 'L' : 'W');
        }
        return new Land(land, connected, land == 0 ? 0 : high-low, map.toString());
    }
}
