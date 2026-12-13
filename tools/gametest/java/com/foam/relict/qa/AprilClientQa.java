package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.april.AprilContent;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyBlock;
import com.foam.relict.prim.ClassicGearBlock;
import com.foam.relict.prim.PrimContent;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Capture actual rendered frames from an explicitly marked disposable dev instance. */
@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class AprilClientQa {
    private static final String[] SHOTS = {"pink-wither-heads", "diamond-chicken",
            "lit-and-burnt-torches", "obsidian-boat", "love-golem", "five-trophy-grades",
            "indev-gear", "indev-quiver", "trophy-stress-60", "quiver-handheld", "inventory-icons"};
    private static final long[] FRAME_TIMES = new long[40];
    private static boolean active;
    private static boolean setup;
    private static int tick;
    private static int shot;
    private static int ground = -60;

    @SubscribeEvent
    public static void title(ScreenEvent.Init.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (active || !(event.getScreen() instanceof TitleScreen)
                || !Files.isRegularFile(minecraft.gameDirectory.toPath().resolve(".prim-april-qa"))) return;
        active = true;
        if (Files.isRegularFile(minecraft.gameDirectory.toPath().resolve("saves/prim-april-showcase/level.dat"))) {
            setup = true;
            minecraft.execute(() -> minecraft.createWorldOpenFlows().openWorld("prim-april-showcase",
                    () -> minecraft.setScreen(event.getScreen())));
            return;
        }
        minecraft.execute(() -> minecraft.createWorldOpenFlows().createFreshLevel("prim-april-showcase",
                new LevelSettings("PRIM April QA", GameType.CREATIVE, false, Difficulty.NORMAL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(2025L, false, false),
                registry -> registry.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                event.getScreen()));
    }

    @SubscribeEvent
    public static void capture(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!active || minecraft.player == null || minecraft.level == null) return;
        if (shot >= SHOTS.length) {
            if (++tick == 25 && Files.isRegularFile(minecraft.gameDirectory.toPath().resolve(".prim-fix-close"))) minecraft.stop();
            return;
        }
        var server = minecraft.getSingleplayerServer();
        if (server == null || (minecraft.screen != null && !(shot == 10 && minecraft.screen instanceof InventoryScreen))) return;
        minecraft.options.hideGui = shot < 9;
        if (!setup) {
            setup = true;
            server.execute(() -> prepare(server.overworld()));
        }
        tick++;
        if (tick == 1) {
            int scene = shot;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
                if (player == null) return;
                player.setGameMode(scene < 9 ? GameType.SPECTATOR : GameType.SURVIVAL);
                if (scene >= 9) {
                    player.getInventory().selected = 0;
                    player.setItemInHand(InteractionHand.MAIN_HAND, PrimContent.QUIVER_ITEM.get().getDefaultInstance());
                    player.getInventory().setItem(1, AprilContent.BOAT_ITEM.get().getDefaultInstance());
                    player.getInventory().setItem(2, TechnicalRelics.BURNT_TORCH_ITEM.get().getDefaultInstance());
                    player.getInventory().setItem(3, PrimContent.GEAR_ITEM.get().getDefaultInstance());
                }
                double x = scene == 5 ? 0 : scene == 6 ? 1.8 : 0;
                double y = ground + (scene == 8 ? 5.1 : scene == 0 ? 2.3 : scene == 2 ? 2.1 : 1.5);
                double z = center(scene) + (scene == 8 ? 10 : scene == 5 ? 5.0 : scene == 0 ? 7.5 : scene == 6 ? 5.2 : 4.2);
                player.teleportTo(server.overworld(), x, y, z, Set.of(), scene == 6 ? 160 : 180, scene == 8 ? 28 : scene == 5 ? 12 : 10);
            });
        }
        if (shot == 10 && tick == 45) minecraft.setScreen(new InventoryScreen(minecraft.player));
        if (tick >= 30 && tick < 70) FRAME_TIMES[tick - 30] = minecraft.getFrameTimeNs();
        if (tick >= 70) {
            if (shot == 5 || shot == 8) {
                long[] sorted = FRAME_TIMES.clone();
                Arrays.sort(sorted);
                Runtime runtime = Runtime.getRuntime();
                System.out.printf("PRIM QA %s frame median %.2f ms, client/server heap used %d MiB%n",
                        SHOTS[shot], sorted[sorted.length / 2] / 1_000_000.0,
                        (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024));
            }
            Screenshot.grab(minecraft.gameDirectory, SHOTS[shot] + ".png", minecraft.getMainRenderTarget(),
                    message -> System.out.println(message.getString())); // Screenshot writes the actual client framebuffer.
            tick = 0;
            shot++;
        }
    }

    private static int center(int scene) { return 6 + scene * 16; }

    private static void prepare(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.setDayTime(6000);
        for (int scene = 0; scene < SHOTS.length; scene++) {
            int z = center(scene);
            level.getChunk(new BlockPos(0, ground, z));
            for (int x = -5; x <= 5; x++) {
                for (int dz = -4; dz <= 4; dz++) {
                    level.setBlockAndUpdate(new BlockPos(x, ground - 1, z + dz), Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
        }
        for (int heads = 1; heads <= 3; heads++) {
            var wither = AprilContent.PINK_WITHER.get().create(level);
            var tag = new CompoundTag();
            tag.putInt("PinkWitherHeads", heads);
            wither.readAdditionalSaveData(tag);
            mount(level, wither, (heads - 2) * 2.6, center(0));
        }
        mount(level, AprilContent.DIAMOND_CHICKEN.get().create(level), 0, center(1));
        level.setBlockAndUpdate(new BlockPos(-1, ground, center(2)), Blocks.TORCH.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(1, ground, center(2)), TechnicalRelics.BURNT_TORCH.get().defaultBlockState());
        var boat = AprilContent.OBSIDIAN_BOAT.get().create(level);
        boat.moveTo(0, ground, center(3), 40, 0);
        level.addFreshEntity(boat);
        mount(level, AprilContent.LOVE_GOLEM.get().create(level), 0, center(4));

        int column = -4;
        for (MobTrophy.Grade grade : MobTrophy.Grade.values()) {
            String subject = grade == MobTrophy.Grade.NETHERITE ? "red_dragon" : "diamond_chicken";
            trophy(level, new BlockPos(column, ground, center(5)), subject, grade, grade == MobTrophy.Grade.NETHERITE);
            column += 2;
        }
        int gearZ = center(6);
        for (int x = -2; x <= 2; x++) {
            level.setBlockAndUpdate(new BlockPos(x, ground + 1, gearZ - 1), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(new BlockPos(x, ground + 1, gearZ), PrimContent.GEAR.get().defaultBlockState()
                    .setValue(ClassicGearBlock.FACING, Direction.SOUTH));
        }
        level.setBlockAndUpdate(new BlockPos(2, ground + 1, gearZ + 1), PrimContent.GEAR.get().defaultBlockState()
                .setValue(ClassicGearBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(new BlockPos(1, ground + 1, gearZ + 1), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(0, ground, gearZ + 1), PrimContent.GEAR.get().defaultBlockState());

        displayQuiver(level, -0.8, false);
        displayQuiver(level, 0.8, true);
        var dropped = new ItemEntity(level, 0, ground + 0.35, center(7) + 0.6,
                PrimContent.QUIVER_ITEM.get().getDefaultInstance());
        dropped.setNoGravity(true);
        dropped.setPickUpDelay(32767);
        level.addFreshEntity(dropped);

        String[] subjects = {"human", "human_npc", "giant", "red_dragon", "living_pigman", "missing_trophy_fixture"};
        for (int row = 0; row < 5; row++) {
            for (int x = 0; x < 12; x++) {
                var grade = MobTrophy.Grade.values()[(row + x) % 5];
                trophy(level, new BlockPos(x - 6, ground, center(8) + 3 - row * 2),
                        subjects[(row + x) % subjects.length], grade, (row + x) % 3 == 0);
            }
        }
    }

    private static void trophy(ServerLevel level, BlockPos pos, String subject, MobTrophy.Grade grade, boolean shiny) {
        level.setBlockAndUpdate(pos, AprilContent.TROPHY.get().defaultBlockState()
                .setValue(MobTrophyBlock.GRADE, grade)
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        var stack = AprilContent.TROPHY_ITEM.get().getDefaultInstance();
        stack.set(AprilContent.TROPHY_DATA.get(), new MobTrophy.Data(AprilContent.id(subject), grade, shiny));
        level.getBlockEntity(pos).applyComponentsFromItemStack(stack);
    }

    private static void mount(ServerLevel level, Mob mob, double x, double z) {
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.moveTo(x, ground, z, 0, 0);
        level.addFreshEntity(mob);
    }

    private static void displayQuiver(ServerLevel level, double x, boolean loaded) {
        var entity = EntityType.ITEM_DISPLAY.create(level);
        ItemStack stack = PrimContent.QUIVER_ITEM.get().getDefaultInstance();
        if (loaded) {
            stack.set(PrimContent.QUIVER_ARROWS.get(), 32);
            stack.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        }
        entity.getSlot(0).set(stack);
        entity.setPos(x, ground + 1.05, center(7));
        level.addFreshEntity(entity);
    }
}
