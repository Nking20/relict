package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.world.ClassicJungleTemple;
import com.foam.relict.world.OldWorldKeys;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Takes unmodified framebuffer captures in a marked, disposable game directory. */
@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class OldStructuresClientQa {
    private static boolean active;
    private static CompletableFuture<List<View>> views;
    private static int shot, ticks;

    private OldStructuresClientQa() {}

    @SubscribeEvent
    public static void title(ScreenEvent.Init.Post event) {
        var mc = Minecraft.getInstance();
        if (active || !(event.getScreen() instanceof TitleScreen)
                || !Files.isRegularFile(mc.gameDirectory.toPath().resolve(".prim-structures-qa"))) return;
        active = true;
        mc.execute(() -> mc.createWorldOpenFlows().createFreshLevel("prim-structures-showcase",
                new LevelSettings("PRIM Structures QA", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(1030L, true, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                event.getScreen()));
    }

    @SubscribeEvent
    public static void capture(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!active || mc.player == null || mc.level == null || mc.screen != null) return;
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        if (views == null) views = server.submit(() -> prepare(server));
        if (!views.isDone()) return;
        if (views.isCompletedExceptionally()) {
            views.exceptionally(error -> { error.printStackTrace(); return null; });
            mc.stop();
            return;
        }
        var scenes = views.join();
        if (shot == scenes.size()) {
            if (++ticks >= 20) mc.stop();
            return;
        }
        View view = scenes.get(shot);
        if (ticks == 0) {
            mc.options.hideGui = true;
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                player.setGameMode(GameType.SPECTATOR);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0, false, false));
                player.teleportTo(view.level(), view.pos().getX() + 0.5, view.pos().getY() + 0.05, view.pos().getZ() + 0.5,
                        Set.of(), view.yaw(), view.pitch());
            });
            ticks = 1;
            return;
        }
        if (!mc.level.dimension().equals(view.level().dimension()) || mc.player.blockPosition().distSqr(view.pos()) > 4) return;
        if (++ticks < 55) return;
        Screenshot.grab(mc.gameDirectory, view.name() + ".png", mc.getMainRenderTarget(),
                message -> System.out.println(message.getString()));
        shot++;
        ticks = 0;
    }

    private static List<View> prepare(MinecraftServer server) {
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        old.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        old.setDayTime(6000);
        var stronghold = find(old, "old_stronghold", BlockPos.ZERO);
        if (stronghold.getPieces().stream().noneMatch(p -> is(p, StructurePieceType.STRONGHOLD_LIBRARY))) {
            stronghold = find(old, "old_stronghold", new BlockPos(1200, 0, 1200));
        }
        var corridor = room(stronghold, StructurePieceType.STRONGHOLD_STRAIGHT);
        var library = room(stronghold, StructurePieceType.STRONGHOLD_LIBRARY);
        var junction = room(stronghold, StructurePieceType.STRONGHOLD_FIVE_CROSSING);
        var temple = (ClassicJungleTemple.Piece) find(old, "classic_jungle_temple", new BlockPos(-4393, 71, 2137))
                .getPieces().getFirst();
        clearTempleForeground(old, temple);
        var plan = makePlan(server.overworld(), stronghold);
        System.out.printf("PRIM screenshot seed=%d stronghold=%s rooms=%d temple=%s orientation=%s%n",
                old.getSeed(), stronghold.getChunkPos(), stronghold.getPieces().size(), temple.getBoundingBox(), temple.getOrientation());
        return List.of(
                new View("stronghold-corridor", old, local(corridor, 2, 1, 1), yaw(corridor), 1),
                new View("stronghold-library", old, local(library, 5, 1, 1), yaw(library), -5),
                new View("stronghold-junction", old, local(junction, 4, 3, 1), yaw(junction), 4),
                new View("stronghold-layout", server.overworld(), plan, 0, 90),
                new View("jungle-temple-front", old, temple.local(5, 5, -13), yaw(temple), 11),
                new View("jungle-temple-tripwire-1", old, temple.local(3, -3, 10), yaw(temple) + 150, 35),
                new View("jungle-temple-tripwire-2", old, temple.local(5, -3, 3), yaw(temple) - 90, 23),
                new View("jungle-temple-hidden-levers", old, temple.local(5, -3, 13), yaw(temple) - 104, 10));
    }

    private static void clearTempleForeground(ServerLevel level, ClassicJungleTemple.Piece temple) {
        for (int x = -1; x <= 12; x++) {
            for (int y = 1; y <= 12; y++) {
                for (int z = -13; z < 0; z++) {
                    var pos = temple.local(x, y, z);
                    var state = level.getBlockState(pos);
                    if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.VINE)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static StructureStart find(ServerLevel level, String name, BlockPos origin) {
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getHolder(ResourceLocation.fromNamespaceAndPath("relict", name)).orElseThrow();
        var located = level.getChunkSource().getGenerator().findNearestMapStructure(
                level, HolderSet.direct(structure), origin, 20, false);
        if (located == null) throw new IllegalStateException("Could not locate " + name);
        var start = level.getChunkAt(located.getFirst()).getStartForStructure(structure.value());
        if (start == null || !start.isValid()) throw new IllegalStateException("Invalid start for " + name);
        return start;
    }

    private static StructurePiece room(StructureStart start, StructurePieceType type) {
        return start.getPieces().stream().filter(p -> is(p, type)).findFirst().orElseThrow();
    }

    private static boolean is(StructurePiece piece, StructurePieceType type) {
        return piece.createTag(null).getCompound("Original").getString("id")
                .equals(BuiltInRegistries.STRUCTURE_PIECE.getKey(type).toString());
    }

    private static BlockPos local(StructurePiece piece, int x, int y, int z) {
        var box = piece.getBoundingBox();
        return switch (piece.getOrientation()) {
            case NORTH -> new BlockPos(box.minX() + x, box.minY() + y, box.maxZ() - z);
            case WEST -> new BlockPos(box.maxX() - z, box.minY() + y, box.minZ() + x);
            case EAST -> new BlockPos(box.minX() + z, box.minY() + y, box.minZ() + x);
            default -> new BlockPos(box.minX() + x, box.minY() + y, box.minZ() + z);
        };
    }

    private static float yaw(StructurePiece piece) {
        Direction facing = piece.getOrientation();
        return facing.toYRot();
    }

    /** Projects every real piece bound in-game, with height and room type encoded in the blocks. */
    private static BlockPos makePlan(ServerLevel flat, StructureStart start) {
        var center = start.getBoundingBox().getCenter();
        flat.setDayTime(6000);
        for (var room : start.getPieces()) {
            var box = room.getBoundingBox();
            var material = room.getGenDepth() == 0 ? Blocks.RED_WOOL
                    : is(room, StructurePieceType.STRONGHOLD_LIBRARY) ? Blocks.YELLOW_WOOL
                    : is(room, StructurePieceType.STRONGHOLD_ROOM_CROSSING) ? Blocks.CYAN_WOOL
                    : Blocks.LIGHT_GRAY_WOOL;
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    boolean edge = x == box.minX() || x == box.maxX() || z == box.minZ() || z == box.maxZ();
                    flat.setBlock(new BlockPos(x - center.getX(), 62 + box.minY() / 4, z - center.getZ()),
                            (edge ? Blocks.GRAY_WOOL : material).defaultBlockState(), 2);
                }
            }
        }
        return new BlockPos(0, 168, 0);
    }

    private record View(String name, ServerLevel level, BlockPos pos, float yaw, float pitch) {}
}
