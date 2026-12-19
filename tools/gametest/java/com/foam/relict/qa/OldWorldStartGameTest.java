package com.foam.relict.qa;

import com.foam.relict.block.AlbumPortalBlock;
import com.foam.relict.block.AlbumGate;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.OldWorldStart;
import com.foam.relict.world.OldWorldTeleporter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.WorldPresetTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_old_start_test")
@PrefixGameTestTemplate(false)
public final class OldWorldStartGameTest {
    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void startPresetAndFirstSpawn(GameTestHelper test) {
        var overworld = test.getLevel();
        var server = overworld.getServer();
        var registry = overworld.registryAccess().registryOrThrow(Registries.WORLD_PRESET);
        var id = ResourceLocation.fromNamespaceAndPath("relict", "old_world_start");
        var preset = registry.getHolder(id).orElseThrow();
        test.assertTrue(preset.is(WorldPresetTags.NORMAL), "The preset is listed among normal world types");
        test.assertTrue(preset.value().overworld().orElseThrow().type().is(OldWorldStart.PRESET_TYPE),
                "The preset writes its marker into the overworld dimension stem");
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        test.assertTrue(old != null && old.getHeight() == 256 && server.getLevel(Level.NETHER) != null
                && server.getLevel(Level.END) != null, "All four dimensions exist with the legacy height intact");
        var player = test.makeMockServerPlayerInLevel();
        try {
            if (OldWorldStart.startingLevel(server) == null) {
                test.assertTrue(player.serverLevel() == overworld, "Other presets still start in the overworld");
            } else {
                test.assertTrue(player.serverLevel() == old && OldWorldTeleporter.isSafeLanding(old, player.blockPosition(), player),
                        "The first login packet spawns the player in the old world on dry ground");
                var fallback = NeoForge.EVENT_BUS.post(new PlayerRespawnPositionEvent(player,
                        player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING), false));
                test.assertTrue(fallback.getDimensionTransition().newLevel() == old, "Bedless respawn returns to the old world");
            }

            var album = test.absolutePos(new BlockPos(16, 170, 16));
            prepareGateFixture(old, album);
            prepareGateFixture(overworld, album);
            old.setBlockAndUpdate(album, ModBlocks.OLD_ALBUM.get().defaultBlockState());
            player.teleportTo(old, album.south().getX() + .5, album.getY(), album.south().getZ() + .5, 0, 0);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.OLD_PHOTOGRAPH.get()));
            old.getBlockState(album).useItemOn(player.getMainHandItem(), old, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(album), Direction.NORTH, album, false));
            test.assertTrue(AlbumPortalBlock.isOpen(old, album) && !AlbumPortalBlock.isOpen(overworld, album),
                    "Activating an album lights only the original gate");
            var portal = album.above();
            player.teleportTo(old, portal.getX() + .5, portal.getY(), portal.getZ() + .5, 0, 0);
            enterPortal(old, portal, player);
            test.assertTrue(player.serverLevel() == overworld && AlbumPortalBlock.isOpen(overworld, album)
                            && overworld.getBlockState(album.east()).is(HistoricalContent.GLOWING_OBSIDIAN.get()),
                    "The new link takes players to a glowing-obsidian gate in the modern overworld");

            var bed = album.south(3);
            var bedState = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
            overworld.setBlockAndUpdate(bed.west(), bedState.setValue(BedBlock.PART, BedPart.FOOT));
            overworld.setBlockAndUpdate(bed, bedState.setValue(BedBlock.PART, BedPart.HEAD));
            player.setRespawnPosition(Level.OVERWORLD, bed, 0, false, false);
            var withBed = NeoForge.EVENT_BUS.post(new PlayerRespawnPositionEvent(player,
                    player.findRespawnPositionAndUseSpawnBlock(false, DimensionTransition.DO_NOTHING), false));
            test.assertTrue(withBed.getDimensionTransition().newLevel() == overworld
                            && !withBed.getDimensionTransition().missingRespawnBlock(),
                    "An existing bed overrides the preset fallback");

            player.getCooldowns().removeCooldown(ModItems.OLD_PHOTOGRAPH.get());
            player.teleportTo(overworld, album.south().getX() + .5, album.getY(), album.south().getZ() + .5, 0, 0);
            OldWorldTeleporter.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            player.teleportTo(overworld, portal.getX() + .5, portal.getY(), portal.getZ() + .5, 0, 0);
            enterPortal(overworld, portal, player);
            test.assertTrue(player.serverLevel() == old, "The paired album can travel back to the old world");
        } finally {
            server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    private static void enterPortal(ServerLevel level, BlockPos portal, net.minecraft.server.level.ServerPlayer player) {
        level.getBlockState(portal).entityInside(level, portal, player);
        for (int i = 0; i < OldWorldTeleporter.PORTAL_WAIT_TICKS; i++) {
            OldWorldTeleporter.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
        }
    }

    private static void prepareGateFixture(ServerLevel level, BlockPos center) {
        int margin = OldWorldTeleporter.SEARCH_RADIUS + AlbumGate.MAX_WIDTH + 2;
        for (int x = (center.getX() - margin) >> 4; x <= (center.getX() + margin) >> 4; x++) {
            for (int z = (center.getZ() - margin) >> 4; z <= (center.getZ() + margin) >> 4; z++) {
                level.getChunk(x, z);
            }
        }
        for (var pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 4, 4))) {
            level.setBlock(pos, pos.getY() == center.getY() - 1
                    ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
