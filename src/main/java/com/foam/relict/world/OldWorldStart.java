package com.foam.relict.world;

import com.foam.relict.RelictMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class OldWorldStart {
    public static final ResourceKey<DimensionType> PRESET_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_world_start"));
    private static final int SEARCH_CHUNKS = 16;

    private OldWorldStart() {}

    public static ServerLevel startingLevel(MinecraftServer server) {
        // World presets are expanded into dimension stems on save. This type records the start choice.
        return server.overworld().dimensionTypeRegistration().is(PRESET_TYPE)
                ? server.getLevel(OldWorldKeys.OLD_WORLD) : null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void respawn(PlayerRespawnPositionEvent event) {
        var original = event.getOriginalDimensionTransition();
        var player = (ServerPlayer) event.getEntity();
        if (event.getDimensionTransition() != original
                || (player.getRespawnPosition() != null && !original.missingRespawnBlock())) return;
        var old = startingLevel(player.server);
        if (old == null) return;

        var spawn = findSpawn(old, player);
        event.setDimensionTransition(new DimensionTransition(old, spawn.getBottomCenter(), Vec3.ZERO,
                old.getSharedSpawnAngle(), 0, original.missingRespawnBlock(), original.postDimensionTransition()));
    }

    public static BlockPos findSpawn(ServerLevel level, ServerPlayer player) {
        var home = new ChunkPos(level.getSharedSpawnPos());
        var source = level.getChunkSource();
        var generator = source.getGenerator();
        var random = source.randomState();
        for (int radius = 0; radius <= SEARCH_CHUNKS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    var chunk = new ChunkPos(home.x + dx, home.z + dz);
                    int x = chunk.getMiddleBlockX();
                    int z = chunk.getMiddleBlockZ();
                    if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 64, z))) continue;
                    // The height check skips offshore chunks before synchronously loading terrain.
                    if (generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random)
                            <= generator.getSeaLevel()) continue;
                    var safe = surfaceLanding(level, chunk, player);
                    if (safe != null) return safe;
                }
            }
        }

        // An ocean seed or narrow world border may leave no dry site in range.
        var spawn = level.getSharedSpawnPos();
        return new BlockPos(spawn.getX(), level.getHeight(Heightmap.Types.WORLD_SURFACE, spawn.getX(), spawn.getZ()),
                spawn.getZ());
    }

    private static BlockPos surfaceLanding(ServerLevel level, ChunkPos chunk, ServerPlayer player) {
        level.getChunk(chunk.x, chunk.z);
        for (int radius = 0; radius <= 6; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    int x = chunk.getMiddleBlockX() + dx;
                    int z = chunk.getMiddleBlockZ() + dz;
                    var feet = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                    if (OldWorldTeleporter.isSafeLanding(level, feet, player)) return feet;
                }
            }
        }
        return null;
    }
}
