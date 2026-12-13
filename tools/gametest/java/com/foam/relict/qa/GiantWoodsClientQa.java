package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWorldBiomeSource;
import com.foam.relict.world.OldWorldKeys;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Opt-in test harness, compiled only with primJungleGameTest. Captures natural terrain from the game's framebuffer. */
@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class GiantWoodsClientQa {
    private static boolean active;
    private static int frame, ticks, budget;
    private static CompletableFuture<List<Shot>> work;

    @SubscribeEvent
    public static void start(ScreenEvent.Init.Post event) {
        var mc = Minecraft.getInstance();
        if (active || !(event.getScreen() instanceof TitleScreen)
                || !Files.exists(mc.gameDirectory.toPath().resolve(".relict-giant-woods-qa"))) return;
        active = true;
        mc.execute(() -> mc.createWorldOpenFlows().createFreshLevel("relict-giant-woods-qa",
                new LevelSettings("Relict Giant Woods QA", GameType.SPECTATOR, false, Difficulty.NORMAL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1030L, true, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                event.getScreen()));
    }

    @SubscribeEvent
    public static void capture(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!active || mc.player == null || mc.level == null || mc.screen != null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        if (work == null) work = server.submit(() -> plan(server.getLevel(OldWorldKeys.OLD_WORLD)));
        if (++budget > 4200 || work.isCompletedExceptionally()) {
            work.exceptionally(error -> { error.printStackTrace(); return null; });
            System.err.println("Giant Woods capture failed or timed out, frame " + frame);
            mc.stop(); active = false; return;
        }
        if (!work.isDone()) return;
        var shots = work.join();
        if (frame == shots.size()) {
            if (++ticks == 35) { mc.stop(); active = false; }
            return;
        }
        var shot = shots.get(frame);
        if (ticks == 0) {
            var uuid = mc.player.getUUID();
            mc.options.hideGui = true;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var d = shot.target.subtract(shot.eye);
                float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
                player.teleportTo(shot.level, shot.eye.x, shot.eye.y - player.getEyeHeight(), shot.eye.z, Set.of(), yaw, pitch);
                System.out.println("Giant Woods QA camera " + shot);
            });
            ticks = 1; return;
        }
        if (!mc.level.dimension().equals(shot.level.dimension()) || mc.player.getEyePosition().distanceToSqr(shot.eye) > 1) return;
        if (++ticks < 65 || !mc.levelRenderer.hasRenderedAllSections() && ticks < 170) return;
        Screenshot.grab(mc.gameDirectory, shot.name + ".png", mc.getMainRenderTarget(), m -> System.out.println(m.getString()));
        frame++; ticks = 0; budget = 0;
    }

    private static List<Shot> plan(ServerLevel level) {
        var server = level.getServer();
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        level.setDayTime(2600);
        level.setWeatherParameters(12000, 0, false, false);
        var survey = GiantWoodsGameTest.survey(level, null);
        var center = survey.woodsCenter();
        var stats = GiantWoodsGameTest.inspectArea(level, center, 3);
        System.out.println("Giant Woods QA client seed=" + level.getSeed() + " " + survey + " " + stats);
        var giant = stats.tallTrees().stream().min(Comparator.comparingDouble(p -> p.atY(0).distSqr(center))).orElseThrow();
        var small = stats.trunks().stream().filter(p -> !stats.tallTrees().contains(p) && p.distSqr(giant) >= 30)
                .min(Comparator.comparingDouble(giant::distSqr)).orElseThrow();
        var mushroom = stats.fungi().stream().filter(p -> level.getBlockState(p).canSurvive(level, p))
                .min(Comparator.comparingDouble(giant::distSqr)).orElseThrow();
        var source = (OldWorldBiomeSource) level.getChunkSource().getGenerator().getBiomeSource();
        Border border = border(level, source, center);
        var mid = Vec3.atBottomCenterOf(giant).lerp(Vec3.atBottomCenterOf(small), .38);
        var side = Vec3.atBottomCenterOf(small).subtract(Vec3.atBottomCenterOf(giant));
        var perpendicular = new Vec3(-side.z, 0, side.x).normalize();
        var edgeMid = Vec3.atBottomCenterOf(border.forest).lerp(Vec3.atBottomCenterOf(border.woods), .5);
        var edgeLine = Vec3.atBottomCenterOf(border.woods).subtract(Vec3.atBottomCenterOf(border.forest)).normalize();
        var edgeEye = edgeMid.add(-edgeLine.z * 23, 27, edgeLine.x * 23);
        var floor = openEye(level, small, giant, 1.65, 7);
        var edgeShot = new Shot(level, "05-biome-boundary", edgeEye, edgeMid.add(0, 3, 0));
        if (Files.exists(Minecraft.getInstance().gameDirectory.toPath().resolve(".relict-giant-woods-edge-only"))) return List.of(edgeShot);
        return List.of(
                new Shot(level, "01-woods-canopy", new Vec3(giant.getX() - 23, giant.getY() + 28, giant.getZ() + 25), Vec3.atBottomCenterOf(giant).add(0, 10, 0)),
                new Shot(level, "02-forest-floor", floor, Vec3.atBottomCenterOf(giant).add(0, 2.3, 0)),
                new Shot(level, "03-giant-oak", openEye(level, giant, giant.above(10), 8.0, 14), Vec3.atBottomCenterOf(giant).add(0, 10.5, 0)),
                new Shot(level, "04-two-oaks", mid.add(perpendicular.scale(24)).add(0, 16, 0), mid.add(0, 8, 0)),
                edgeShot,
                new Shot(level, "06-mushrooms", openEye(level, mushroom, mushroom, .9, 2), Vec3.atCenterOf(mushroom).add(0, -.22, 0)));
    }

    private static Vec3 openEye(ServerLevel level, BlockPos center, BlockPos subject, double height, int radius) {
        Vec3 target = Vec3.atBottomCenterOf(subject).add(0, subject.equals(center) ? .3 : 1.5, 0);
        Vec3 best = null;
        double bestScore = -1;
        for (int step = 0; step < 24; step++) {
            double angle = step * Math.PI / 12;
            var eye = Vec3.atBottomCenterOf(center).add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
            if (!level.getBlockState(BlockPos.containing(eye)).isAir()) continue;
            double score = 1;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++)
                if (!level.getBlockState(BlockPos.containing(eye.add(i * .48, 0, j * .48))).isAir()) score -= .15;
            for (int i = 1; i <= 16; i++) {
                var p = BlockPos.containing(eye.lerp(target, i / 18.0));
                if (!level.getBlockState(p).isAir()) score -= level.getBlockState(p).is(ModBlocks.OAK_LEAVES.get()) ? .07 : .1;
            }
            if (score > bestScore) { best = eye; bestScore = score; }
        }
        return best != null ? best : Vec3.atBottomCenterOf(center).add(radius, height + 2, 0);
    }

    private static Border border(ServerLevel level, OldWorldBiomeSource source, BlockPos center) {
        var prev = level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        for (int radius = 16; radius <= 768; radius += 8) {
            for (int t = -radius; t <= radius; t += 8) {
                for (var p : List.of(center.offset(radius, 0, t), center.offset(-radius, 0, t),
                        center.offset(t, 0, radius), center.offset(t, 0, -radius))) {
                    if (Math.abs(p.getX()) < 40 || Math.abs(p.getZ()) < 40 || !GiantWoodsGameTest.biome(level, source, p).is(GiantWoodsGameTest.FOREST)) continue;
                    for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                        var q = p.relative(direction, 16);
                        if (!GiantWoodsGameTest.biome(level, source, q).is(GiantWoodsGameTest.WOODS)) continue;
                        int a = prev.getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                        int b = prev.getBaseHeight(q.getX(), q.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                        if (Math.abs(a - b) <= 5 && Math.min(a, b) >= level.getSeaLevel() + 3)
                            return new Border(p.atY(a), q.atY(b));
                    }
                }
            }
        }
        throw new IllegalStateException("No dry old forest / woods border found");
    }
    record Border(BlockPos forest, BlockPos woods) {}

    record Shot(ServerLevel level, String name, Vec3 eye, Vec3 target) {}
}
