package com.foam.relict.potato;

import com.foam.relict.RelictMod;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegion;
import com.mojang.serialization.Codec;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class PotatoAppearance {
    private static final Set<EntityType<?>> TYPES = Set.of(EntityType.ARMADILLO, EntityType.BEE, EntityType.BOGGED,
            EntityType.CHICKEN, EntityType.CREEPER, EntityType.ENDERMAN, EntityType.GIANT,
            EntityType.HUSK, EntityType.PIG, EntityType.SHEEP, EntityType.SKELETON, EntityType.SPIDER,
            EntityType.STRAY, EntityType.VILLAGER, EntityType.ZOMBIE, EntityType.WOLF, EntityType.CAVE_SPIDER);
    private static final Set<String> CLASSIC_TYPES = Set.of("old_chicken", "old_cow", "old_pig", "old_sheep",
            "old_skeleton", "old_zombie", "classic_spider", "classic_cave_spider", "classic_wolf", "giant");
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RelictMod.MODID);
    private static final Supplier<AttachmentType<Boolean>> APPEARANCE = ATTACHMENTS.register("potato_appearance",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL, marked -> marked).sync(ByteBufCodecs.BOOL).build());

    private PotatoAppearance() {}

    static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
    }

    public static boolean isMarked(Entity entity) {
        return entity.getExistingData(APPEARANCE.get()).orElse(false);
    }

    private static boolean supports(Entity entity) {
        var id = EntityType.getKey(entity.getType());
        return TYPES.contains(entity.getType())
                || id.getNamespace().equals(RelictMod.MODID) && CLASSIC_TYPES.contains(id.getPath());
    }

    public static void mark(Entity entity) {
        if (supports(entity) && !isMarked(entity)) entity.setData(APPEARANCE.get(), true);
    }

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent event) {
        var reason = event.getSpawnType();
        var pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (!isPotatoArea(event.getLevel(), pos)) return;
        var entity = event.getEntity();
        boolean ambient = reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION
                || reason == MobSpawnType.PATROL || reason == MobSpawnType.REINFORCEMENT || reason == MobSpawnType.EVENT;
        if (ambient && !EntityType.getKey(entity.getType()).getNamespace().equals(RelictMod.MODID)) {
            // Nearby biomes and non-biome spawners can supply candidates outside the local table.
            event.setSpawnCancelled(true);
        } else if (ambient || reason == MobSpawnType.STRUCTURE || reason == MobSpawnType.SPAWN_EGG
                || reason == MobSpawnType.BREEDING || MobSpawnType.isSpawner(reason)) {
            mark(entity);
        }
    }

    @SubscribeEvent
    public static void onBirth(BabyEntitySpawnEvent event) {
        if (event.getChild() != null && event.getParentA().level() instanceof ServerLevelAccessor level) {
            markAt(event.getChild(), level, event.getParentA().blockPosition());
        }
    }

    private static void markAt(Entity entity, ServerLevelAccessor level, BlockPos pos) {
        if (isPotatoArea(level, pos)) mark(entity);
    }

    private static boolean isPotatoArea(ServerLevelAccessor level, BlockPos pos) {
        return level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD) && PotatoRegion.contains(level.getBiome(pos));
    }
}
