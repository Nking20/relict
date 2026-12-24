package com.foam.relict.world;

import com.foam.relict.RelictMod;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** QA source set only. No artificial terrain or structure start is installed by this fixture. */
@EventBusSubscriber(modid = RelictMod.MODID)
@GameTestHolder("relict_stable_natural_test")
@PrefixGameTestTemplate(false)
public final class NaturalStableGameTest {
    private static final String ENABLE = "relict.qa.enableNaturalStable";

    @SubscribeEvent
    public static void enableNormalGeneration(ServerAboutToStartEvent event) {
        if (!Boolean.getBoolean(ENABLE)) return;
        var data = event.getServer().getWorldData();
        if (!(data instanceof PrimaryLevelData)) throw new IllegalStateException("No test primary world data");
        if (!data.worldGenOptions().generateStructures()) {
            // NeoForge GameTest starts with generateStructures=false; restore only the usual world option
            // on this disposable GameTest server, before any chunk generator starts.
            try {
                var options = PrimaryLevelData.class.getDeclaredField("worldOptions");
                options.setAccessible(true);
                options.set(data, data.worldGenOptions().withStructures(true));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not enable natural test structure generation", e);
            }
        }
        if (!data.worldGenOptions().generateStructures()) throw new IllegalStateException("Structure generation off");
        System.out.println("RELICT_V105_NATIVE_WORLDGEN: before chunks, generateStructures=true");
    }

    @GameTest(template="survival_update", timeoutTicks=520)
    public static void actualLocateAndNaturalChunk(GameTestHelper test) throws Exception {
        var server = test.getLevel().getServer();
        var level = server.getLevel(OldWorldKeys.OLD_WORLD);
        test.assertTrue(Boolean.getBoolean(ENABLE) && server.getWorldData().worldGenOptions().generateStructures(),
                "Run with -D" + ENABLE + "=true to use native structure generation");
        var id = ResourceLocation.parse("relict:abandoned_stable");
        var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id).orElseThrow();
        var origin = new BlockPos(0,80,0);
        // Exercise the actual player command, from the same point as the read-only native locator.
        var command = server.createCommandSourceStack().withLevel(level).withPosition(Vec3.atCenterOf(origin));
        int distance = server.getCommands().getDispatcher().execute("locate structure " + id, command);
        var located = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holder), origin, 100, false);
        test.assertTrue(located != null && distance >= 0, "The actual /locate command found the stable");
        var cp = new ChunkPos(located.getFirst());
        level.setChunkForced(cp.x,cp.z,true);
        var chunk = level.getChunk(cp.x, cp.z);
        var start = chunk.getStartForStructure(holder.value());
        test.assertTrue(start != null && start.isValid(), "FULL chunk has a genuine start without injection");
        var box = start.getBoundingBox();
        var zone = new AABB(box.minX(),box.minY(),box.minZ(),box.maxX()+1,box.maxY()+1,box.maxZ()+1);
        var tag = start.getPieces().getFirst().createTag(StructurePieceSerializationContext.fromLevel(level));
        test.assertTrue(tag.getBoolean("Built"), "The standard decoration pipeline put down the piece");
        long bales = java.util.stream.StreamSupport.stream(BlockPos
                .betweenClosed(box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ()).spliterator(),false)
                .filter(p -> level.getBlockState(p).is(Blocks.HAY_BLOCK)).count();
        test.assertTrue(bales == 4, "All four hay bales were naturally placed");
        var emitted = new AtomicBoolean();
        test.succeedWhen(() -> {
            var horses = level.getEntitiesOfClass(Mob.class,zone,e -> e.getType() == EntityType.ZOMBIE_HORSE);
            if (horses.isEmpty()) java.util.concurrent.locks.LockSupport.parkNanos(28_000_000L);
            test.assertTrue(horses.size() == 1 && horses.getFirst().isPersistenceRequired(),
                    "Naturally generated stable has exactly one persistent zombie horse");
            if (emitted.getAndSet(true)) return;
            var horse = horses.getFirst();
            System.out.printf("RELICT_V105_NATURAL_STABLE seed=%d locate=%d block=%s chunk=%s horse=%s horsePos=%s bales=%d%n",
                    level.getSeed(),distance,located.getFirst().toShortString(),cp,horse.getUUID(),horse.blockPosition().toShortString(),bales);
            var source = BlockPos.of(tag.getLong("Origin"));
            for (int y=0;y<=5;y++) {
                for (int z=2;z<=13;z++) {
                    var row = new StringBuilder();
                    for (int x=2;x<=13;x++) {
                        var p = source.offset(x,y,z);
                        var state = level.getBlockState(p);
                        var blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        char tile = state.isAir() ? '.' : switch(blockId) {
                            case "grass_block", "old_grass_block" -> 'g';
                            case "cobblestone", "old_cobblestone" -> 's';
                            case "mossy_cobblestone", "old_mossy_cobblestone" -> 'm';
                            case "oak_planks", "old_oak_planks" -> 'p';
                            case "oak_log", "old_oak_log" -> 'l';
                            case "oak_fence", "old_oak_fence" -> 'f';
                            case "gravel", "old_gravel" -> 'r';
                            case "hay_block" -> 'h';
                            case "water_cauldron" -> 'w';
                            default -> '?';
                        };
                        row.append(tile);
                    }
                    System.out.printf("RELICT_V105_STABLE_SECTION y=%d z=%d %s%n",y,z,row);
                }
            }
        });
    }
}
