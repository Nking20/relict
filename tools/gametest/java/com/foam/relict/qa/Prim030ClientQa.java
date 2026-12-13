package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyMenu;
import com.foam.relict.client.MobTrophyScreen;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Captures the framebuffer from a marked, disposable developer instance. */
@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class Prim030ClientQa {
    private static final long SEED = 1030L;
    private static final MobTrophy.Data EDITED =
            new MobTrophy.Data(AprilContent.id("red_dragon"), MobTrophy.Grade.DIAMOND, true);
    private static boolean active;
    private static CompletableFuture<List<View>> future;
    private static int scene, ticks, wait;

    private Prim030ClientQa() {}

    @SubscribeEvent
    public static void title(ScreenEvent.Init.Post event) {
        var mc = Minecraft.getInstance();
        if (active || !(event.getScreen() instanceof TitleScreen)
                || !Files.isRegularFile(mc.gameDirectory.toPath().resolve(".prim030-qa"))) return;
        active = true;
        try {
            var resource = mc.getResourceManager().getResource(AprilContent.id("textures/entity/love_golem.png")).orElseThrow();
            try (var stream = resource.open()) {
                String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));
                System.out.printf("PRIM030 live golem pack=%s sha256=%s%n", resource.sourcePackId(), hash);
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Could not read the in-use golem skin", failure);
        }
        mc.execute(() -> mc.createWorldOpenFlows().createFreshLevel("prim030-showcase",
                new LevelSettings("PRIM 0.3.0 QA", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(SEED, true, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                event.getScreen()));
    }

    @SubscribeEvent
    public static void capture(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!active || mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        if (future == null) {
            if (mc.screen != null) return;
            future = server.submit(() -> prepare(server));
        }
        if (++wait > 460 || future.isCompletedExceptionally()) {
            if (future.isCompletedExceptionally()) future.exceptionally(error -> { error.printStackTrace(); return null; });
            System.err.println("PRIM030 client QA stalled at scene " + scene + ", tick " + ticks);
            mc.options.keyJump.setDown(false);
            mc.stop();
            return;
        }
        if (!future.isDone()) return;
        var views = future.join();
        if (scene == views.size()) {
            if (++ticks == 20) mc.stop();
            return;
        }
        var view = views.get(scene);
        if (ticks == 0) {
            var playerId = mc.player.getUUID();
            mc.options.hideGui = !view.name.equals("trophy-editor");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                player.setGameMode(view.mode);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0, false, false));
                player.teleportTo(view.level, view.eye.getX() + 0.5, view.eye.getY() + 0.05, view.eye.getZ() + 0.5,
                        Set.of(), view.yaw(), view.pitch());
                if (view.name.equals("trophy-editor")) {
                    var stack = MobTrophy.stack(new MobTrophy.Data(EDITED.subject(), MobTrophy.Grade.GRASS, false));
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    player.setShiftKeyDown(true);
                    stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
                    player.setShiftKeyDown(false);
                }
            });
            ticks = 1;
            return;
        }
        if (view.name.equals("trophy-editor")) {
            editAndCapture(mc, view);
            return;
        }
        if (mc.screen != null || !mc.level.dimension().equals(view.level.dimension())) return;
        if (mc.player.blockPosition().distSqr(view.eye) > 4 || ++ticks < 65) return;
        save(mc, view.name);
        advance();
    }

    private static void editAndCapture(Minecraft mc, View view) {
        if (!(mc.screen instanceof MobTrophyScreen screen)) return;
        MobTrophyMenu menu = screen.getMenu();
        if (++ticks == 5) {
            mc.gameMode.handleInventoryButtonClick(menu.containerId, MobTrophyMenu.SUBJECT_START + menu.subjects().indexOf(EDITED.subject()));
            mc.gameMode.handleInventoryButtonClick(menu.containerId, EDITED.grade().ordinal());
            mc.gameMode.handleInventoryButtonClick(menu.containerId, MobTrophyMenu.TOGGLE_SHINY);
        }
        if (ticks >= 24 && EDITED.equals(menu.data())) {
            if (ticks == 24) {
                save(mc, view.name);
                mc.gameMode.handleInventoryButtonClick(menu.containerId, MobTrophyMenu.APPLY);
            }
            if (EDITED.equals(mc.player.getMainHandItem().get(AprilContent.TROPHY_DATA.get()))) {
                System.out.println("PRIM030 live editor selection and held component synchronized: " + EDITED);
                mc.player.closeContainer();
                advance();
            }
        }
    }

    private static void save(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                message -> System.out.println(message.getString()));
    }

    private static void advance() { scene++; ticks = 0; wait = 0; }

    private static List<View> prepare(MinecraftServer server) {
        var flat = server.overworld();
        flat.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        flat.setDayTime(6000);
        int ground = flat.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                flat.setBlock(new BlockPos(x, ground - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
            }
        }
        var golem = AprilContent.LOVE_GOLEM.get().create(flat);
        golem.setNoAi(true);
        golem.moveTo(0.5, ground, 0.5, 0, 0);
        flat.addFreshEntity(golem);

        return List.of(
                new View("love-golem-original", flat, new BlockPos(1, ground, 4), new BlockPos(0, ground + 1, 0), GameType.SPECTATOR),
                new View("trophy-editor", flat, new BlockPos(3, ground + 1, 4), new BlockPos(0, ground + 1, 0), GameType.CREATIVE));
    }

    private record View(String name, ServerLevel level, BlockPos eye, BlockPos target, GameType mode) {
        float yaw() {
            return (float) Math.toDegrees(Math.atan2(eye.getX() - target.getX(), target.getZ() - eye.getZ()));
        }

        float pitch() {
            return (float) Math.toDegrees(Math.atan2(eye.getY() + 1.6 - target.getY(),
                    Math.hypot(eye.getX() - target.getX(), eye.getZ() - target.getZ())));
        }
    }
}
