package com.foam.relict.world;

import com.foam.relict.RelictMod;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class OldWorldStart {
    public static final ResourceKey<DimensionType> PRESET_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_world_start"));
    private static final Set<MinecraftServer> NEW_WORLDS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final SavedData.Factory<SpawnChoice> CHOICE =
            new SavedData.Factory<>(SpawnChoice::new, SpawnChoice::load);

    private static final class SpawnChoice extends SavedData {
        private BlockPos anchor;
        private BlockPos landing;

        private static SpawnChoice load(CompoundTag tag, HolderLookup.Provider registries) {
            var data = new SpawnChoice();
            if (tag.contains("Anchor", Tag.TAG_LONG) && tag.contains("Landing", Tag.TAG_LONG)) {
                data.anchor = BlockPos.of(tag.getLong("Anchor"));
                data.landing = BlockPos.of(tag.getLong("Landing"));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (landing != null) {
                tag.putLong("Anchor", anchor.asLong());
                tag.putLong("Landing", landing.asLong());
            }
            return tag;
        }

        private BlockPos remember(MinecraftServer server, BlockPos anchor, BlockPos landing) {
            // Blueprint-first is only for the first selection; a later intentional shared spawn
            // change on this same server should be treated just like one on an established world.
            NEW_WORLDS.remove(server);
            this.anchor = anchor.immutable();
            this.landing = landing.immutable();
            setDirty();
            return landing;
        }
    }

    private OldWorldStart() {}

    @SubscribeEvent
    public static void beforeWorldLoad(ServerAboutToStartEvent event) {
        var server = event.getServer();
        // The NeoForge hook runs before loadLevel, which sets Initialized while choosing
        // the original overworld spawn. Read it here, not on login after initialization.
        if (!server.getWorldData().overworldData().isInitialized()) NEW_WORLDS.add(server);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        NEW_WORLDS.remove(event.getServer());
    }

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
        if (spawn == null) return;
        event.setDimensionTransition(new DimensionTransition(old, spawn.getBottomCenter(), Vec3.ZERO,
                old.getSharedSpawnAngle(), 0, original.missingRespawnBlock(), original.postDimensionTransition()));
    }

    /** Returns null only when the old world's border/terrain cannot fit even an emergency landing. */
    public static BlockPos findSpawn(ServerLevel level, ServerPlayer player) {
        var home = level.getSharedSpawnPos();
        var border = level.getWorldBorder();
        var save = level.getDataStorage().computeIfAbsent(CHOICE, "relict_safe_old_spawn");
        if (home.equals(save.anchor) && save.landing != null && OldWorldLandings.fits(border, save.landing, .31)) {
            OldWorldLandings.loadStandingNeighborhood(level, save.landing);
            if (!EternalNight.inside(level, save.landing.getBottomCenter()) && level.canSeeSky(save.landing)
                    && OldWorldTeleporter.isSafeLanding(level, save.landing, player)) return save.landing;
        }

        // Honor an already safe shared spawn in an established save. Player save/bed data continues
        // to bypass this fallback through the original login/respawn paths.
        if (!NEW_WORLDS.contains(level.getServer()) && OldWorldLandings.fits(border, home, .31)) {
            OldWorldLandings.loadStandingNeighborhood(level, home);
            if (OldWorldLandings.exteriorLanding(level, home, player)) return save.remember(level.getServer(), home, home);
        }
        for (var site : OldWorldLandings.plan(level, home)) {
            var safe = OldWorldLandings.materialize(level, site.center(), player);
            if (safe != null) return save.remember(level.getServer(), home, safe);
        }
        var fallback = OldWorldLandings.emergency(level, home, player);
        return fallback == null ? null : save.remember(level.getServer(), home, fallback);
    }
}
