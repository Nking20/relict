package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.potato.MegaSpud;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.potato.PotatoRelics;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegion;
import com.foam.relict.world.PotatoRegionStructure;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class Prim040ClientQa {
    private static boolean active;
    private static CompletableFuture<List<Shot>> shots;
    private static CompletableFuture<Boolean> ready;
    private static int index, ticks, budget;
    private static boolean reloadRequested;
    private static boolean environmentOnly;
    private static int reloadTicks;
    private static CompletableFuture<Boolean> reload;

    private Prim040ClientQa() {}

    @SubscribeEvent
    public static void start(ScreenEvent.Init.Post event) {
        var mc = Minecraft.getInstance();
        reloadRequested = Files.exists(mc.gameDirectory.toPath().resolve(".relict-potato-reload-qa"));
        if (active || !(event.getScreen() instanceof TitleScreen)
                || reloadRequested || !Files.exists(mc.gameDirectory.toPath().resolve(".relict-potato-qa"))) return;
        active = true;
        environmentOnly = Files.exists(mc.gameDirectory.toPath().resolve(".relict-potato-sky-only"));
        mc.execute(() -> mc.createWorldOpenFlows().createFreshLevel("relict-potato-regions-qa",
                new LevelSettings("Relict 0.4.0 Region QA", GameType.SPECTATOR, false, Difficulty.NORMAL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1030L, true, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                event.getScreen()));
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (reloadRequested) {
            checkReload(mc);
            return;
        }
        if (!active || mc.player == null || mc.level == null || mc.screen != null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        if (shots == null) shots = server.submit(() -> prepare(server));
        if (++budget > 12000 || shots.isCompletedExceptionally() || (ready != null && ready.isCompletedExceptionally())) {
            shots.exceptionally(e -> { e.printStackTrace(); return null; });
            if (ready != null) ready.exceptionally(e -> { e.printStackTrace(); return null; });
            System.err.printf("Relict QA client QA failed or timed out at shot %d tick %d%n", index, ticks);
            mc.stop();
            return;
        }
        if (!shots.isDone()) return;
        var scenes = shots.join();
        if (index == scenes.size()) {
            if (++ticks == 20) mc.stop();
            return;
        }
        var shot = scenes.get(index);
        if (ticks == 0) {
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.teleportTo(shot.level, shot.eye.getX() + 0.5, shot.eye.getY() + 0.05, shot.eye.getZ() + 0.5,
                        Set.of(), shot.yaw(), shot.pitch());
                player.setGameMode(shot.mode);
                shot.level.setDayTime(shot.name.equals("08-region-night") ? 18000 : 6000);
                boolean raining = shot.name.equals("09-region-rain");
                shot.level.setWeatherParameters(raining ? 0 : 6000, raining ? 6000 : 0, raining, false);
                player.removeEffect(MobEffects.NIGHT_VISION);
                if (shot.name.equals("11-mine")) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 5000, 0, false, false));
                }
            });
            mc.options.hideGui = shot.stage < 0;
            ticks = 1;
            return;
        }
        if (!mc.level.dimension().equals(shot.level.dimension())) return;
        if (mc.player.blockPosition().distSqr(shot.eye) > 5 || ++ticks < 120) return;
        if (!mc.level.hasChunk(shot.target.getX() >> 4, shot.target.getZ() >> 4)
                || !mc.levelRenderer.hasRenderedAllSections() && ticks < 240) return;
        if (shot.stage >= 0) {
            if (ready == null || ready.isDone() && !ready.join()) {
                if (ticks % 8 != 0) return;
                var uuid = mc.player.getUUID();
                ready = server.submit(() -> bossStage(shot, server.getPlayerList().getPlayer(uuid)));
                return;
            }
            if (!ready.isDone() || ticks < 78) return;
        }
        Screenshot.grab(mc.gameDirectory, shot.name + ".png", mc.getMainRenderTarget(),
                message -> System.out.println(message.getString()));
        index++;
        ticks = 0;
        budget = 0;
        ready = null;
    }

    private static List<Shot> prepare(MinecraftServer server) {
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        old.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        old.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        var region = new PotatoRegion(old.getSeed());
        var frames = new ArrayList<Shot>();
        frames.add(landscape("01-old-world", old, 140, 140));
        BlockPos fields = null;
        for (var biome : PotatoRegion.BiomeKind.values()) {
            BlockPos point = biomePoint(region, biome);
            if (biome == PotatoRegion.BiomeKind.FIELDS) fields = point;
            frames.add(landscape(String.format("%02d-%s", biome.ordinal() + 2, biome.name().toLowerCase(java.util.Locale.ROOT)),
                    old, point.getX(), point.getZ()));
        }
        if (fields == null) throw new IllegalStateException("No Fields sample");
        int edge = fields.getX();
        while (region.sample(edge, fields.getZ()).kind() != null) edge--;
        frames.add(landscape("07-region-boundary", old, edge - 2, fields.getZ()));
        frames.add(landscape("08-region-night", old, fields.getX(), fields.getZ()));
        frames.add(landscape("09-region-rain", old, fields.getX(), fields.getZ()));
        if (environmentOnly) return List.copyOf(frames);

        var village = locate(old, "potato_village", fields);
        var mine = locate(old, "potato_mineshaft", fields);
        var portal = locate(old, "ruined_portatol", fields);
        var arena = PotatoRelics.locate(old, fields);
        if (arena == null) throw new IllegalStateException("Potato Eye found no natural colosseum");
        for (var center : List.of(village, mine, portal, arena)) {
            long started = System.nanoTime();
            old.getChunkAt(center);
            System.out.printf("Relict client natural site=%s fullChunkMs=%.2f%n", center, (System.nanoTime() - started) / 1e6);
        }
        frames.add(new Shot("10-village", old, village.offset(23, 19, 25), village, GameType.SPECTATOR));
        frames.add(new Shot("11-mine", old, mine.offset(0, -10, 4), mine.offset(0, -9, 12), GameType.SPECTATOR));
        frames.add(new Shot("12-portatol", old, portal.offset(11, 12, 16), portal.above(3), GameType.SPECTATOR));
        frames.add(new Shot("13-colosseum", old, arena.offset(53, 35, 58), arena, GameType.SPECTATOR));
        frames.add(new Shot("14-colosseum-interior", old, arena.offset(-22, 7, -21), arena.above(3), GameType.SPECTATOR));
        frames.add(new Shot("15-spud-initial", old, arena.offset(0, 1, -18), arena.above(2), GameType.CREATIVE, 0));
        frames.add(new Shot("16-spud-middle", old, arena.offset(0, 1, -12), arena.above(2), GameType.CREATIVE, 5));
        frames.add(new Shot("17-spud-final", old, arena.offset(-2, 1, -7), arena.above(2), GameType.CREATIVE, 10));
        frames.add(new Shot("18-spud-rewards", old, arena.offset(0, 1, -7), arena.above(2), GameType.CREATIVE, 11));
        return List.copyOf(frames);
    }

    private static BlockPos biomePoint(PotatoRegion region, PotatoRegion.BiomeKind kind) {
        for (int x = -2144; x < -1088; x += 64) {
            for (int z = -2144; z < -1088; z += 64) {
                var at = region.sample(x, z);
                if (at.kind() == kind && at.land() > 0.97) return new BlockPos(x, 0, z);
            }
        }
        throw new IllegalStateException("No regional sample for " + kind);
    }

    private static Shot landscape(String name, ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        var eye = new BlockPos(x, y + 14, z);
        return new Shot(name, level, eye, eye.offset(55, -13, 11), GameType.SPECTATOR);
    }

    private static void checkReload(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (mc.player == null || mc.level == null || mc.screen != null || server == null || ++reloadTicks < 100) return;
        if (reload == null) {
            var position = mc.player.blockPosition();
            reload = server.submit(() -> {
                var old = server.getLevel(OldWorldKeys.OLD_WORLD);
                var center = PotatoRelics.locate(old, position);
                if (center == null) return false;
                old.getChunkAt(center);
                var anchor = old.getBlockEntity(center.above(2));
                if (anchor == null) return false;
                var tag = anchor.saveWithFullMetadata(old.registryAccess());
                boolean bossAbsent = old.getEntitiesOfClass(MegaSpud.class, new AABB(center).inflate(45, 25, 45)).isEmpty();
                return tag.getBoolean("Populated") && tag.getBoolean("Defeated") && bossAbsent;
            });
            return;
        }
        if (!reload.isDone()) return;
        boolean verified = !reload.isCompletedExceptionally() && reload.join();
        System.out.println("Relict client arena defeated state and no Boss respawn after world reload: " + verified);
        if (verified) Screenshot.grab(mc.gameDirectory, "19-arena-reopened.png", mc.getMainRenderTarget(),
                message -> System.out.println(message.getString()));
        mc.stop();
    }

    private static BlockPos locate(ServerLevel level, String id, BlockPos origin) {
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolder(PotatoAdventure.id(id)).orElseThrow();
        var generator = level.getChunkSource().getGenerator();
        var result = generator.findNearestMapStructure(level, HolderSet.direct(structure), origin, 16, false);
        if (result == null) throw new IllegalStateException("No natural site " + id);
        var found = result.getFirst();
        var start = level.getChunk(found.getX() >> 4, found.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
                .getStartForStructure(structure.value());
        if (start == null || !start.isValid()) throw new IllegalStateException("Invalid located site " + id);
        return ((PotatoRegionStructure.Site)start.getPieces().getFirst()).center();
    }

    private static boolean bossStage(Shot shot, ServerPlayer player) {
        var level = shot.level;
        var scale = new AABB(shot.target).inflate(38, 25, 38);
        var mobs = level.getEntitiesOfClass(MegaSpud.class, scale, Entity::isAlive);
        if (mobs.isEmpty()) return shot.stage == 11 && !level.getEntitiesOfClass(ItemEntity.class, scale,
                item -> item.getItem().is(PotatoAdventure.STAFF.get())).isEmpty();
        if (mobs.size() != 1) throw new IllegalStateException("Multiple natural arena bosses");
        var spud = mobs.getFirst();
        var damage = level.damageSources().playerAttack(player);
        if (shot.stage == 0) {
            var eye = new ItemStack(PotatoAdventure.EYE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, eye);
            eye.getItem().use(level, player, InteractionHand.MAIN_HAND);
        }
        while (spud.stage() < Math.min(10, shot.stage)) {
            if (spud.shielded()) {
                for (var id : spud.summons()) {
                    var entity = level.getEntity(id);
                    if (entity != null && entity.isAlive()) entity.hurt(level.damageSources().genericKill(), 100000);
                }
                if (spud.shielded()) return false;
            }
            spud.invulnerableTime = 0;
            if (!spud.hurt(damage, 100000)) return false;
        }
        if (shot.stage != 11) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            var at = shot.target;
            spud.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            spud.setYRot(180);
            spud.setYHeadRot(180);
            System.out.printf("Relict QA live stage=%d size=%d shield=%s summons=%d%n",
                    spud.stage(), spud.getSize(), spud.shielded(), spud.summons().size());
            return true;
        }
        if (spud.shielded()) {
            for (var id : spud.summons()) {
                var entity = level.getEntity(id);
                if (entity != null && entity.isAlive()) entity.hurt(level.damageSources().genericKill(), 100000);
            }
            if (spud.shielded()) return false;
        }
        spud.invulnerableTime = 0;
        spud.hurt(damage, 100000);
        var rewards = level.getEntitiesOfClass(ItemEntity.class, scale,
                item -> item.getItem().is(PotatoAdventure.STAFF.get()) || item.getItem().is(PotatoAdventure.MEDAL.get()));
        if (rewards.size() != 2) throw new IllegalStateException("Expected two natural arena rewards, got " + rewards.size());
        player.setItemInHand(InteractionHand.MAIN_HAND, rewards.stream().filter(i -> i.getItem().is(PotatoAdventure.STAFF.get()))
                .findFirst().orElseThrow().getItem().copy());
        System.out.println("Relict QA live natural boss defeated, staff and medal dropped");
        return true;
    }

    private record Shot(String name, ServerLevel level, BlockPos eye, BlockPos target, GameType mode, int stage) {
        Shot(String name, ServerLevel level, BlockPos eye, BlockPos target, GameType mode) {
            this(name, level, eye, target, mode, -1);
        }
        float yaw() { return (float) Math.toDegrees(Math.atan2(eye.getX() - target.getX(), target.getZ() - eye.getZ())); }
        float pitch() { return (float) Math.toDegrees(Math.atan2(eye.getY() + 1.6 - target.getY(),
                Math.hypot(eye.getX() - target.getX(), eye.getZ() - target.getZ()))); }
    }
}
