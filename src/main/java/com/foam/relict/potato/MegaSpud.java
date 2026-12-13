package com.foam.relict.potato;

import com.foam.relict.registry.ModItems;
import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.History020Mobs;
import com.foam.relict.registry.ModEntities;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class MegaSpud extends Slime {
    public static final int LAST_STAGE = 10;
    private static final int INITIAL_SIZE = 10;
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(MegaSpud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHIELD = SynchedEntityData.defineId(MegaSpud.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent healthBar = new ServerBossEvent(getType().getDescription(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);
    private final LinkedHashMap<UUID, Integer> wave = new LinkedHashMap<>();
    private BlockPos arena;
    private int warmup = 40;
    private int fireballDelay = 45;
    private int awaitingSummons;
    private int retries;
    private boolean rewardClaimed;

    public MegaSpud(EntityType<? extends Slime> type, Level level) {
        super(type, level);
        setSize(INITIAL_SIZE, true);
        setPersistenceRequired();
        xpReward = 100;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ARMOR, 5)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.62).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    public void bindArena(BlockPos pos) {
        arena = pos.immutable();
        restrictTo(arena, 28);
    }

    public int stage() { return entityData.get(STAGE); }
    public boolean shielded() { return entityData.get(SHIELD); }
    public List<UUID> summons() { return List.copyOf(wave.keySet()); }
    public float nextThreshold() { return getMaxHealth() * (LAST_STAGE - stage()) / LAST_STAGE; }

    public static EntityType<?> summonedType(int stage) {
        return switch (stage) {
            case 1 -> ModEntities.OLD_CHICKEN.get();
            case 2 -> EntityType.ARMADILLO;
            case 3 -> PotatoAdventure.ZOMBIE.get();
            case 4 -> HistoricalContent.CLASSIC_SPIDER.get();
            case 5 -> ModEntities.OLD_SKELETON.get();
            case 6 -> EntityType.CREEPER;
            case 7 -> HistoricalContent.PIGMAN.get();
            case 8 -> EntityType.GHAST;
            case 9 -> PotatoAdventure.PLAGUEWHALE.get();
            case 10 -> History020Mobs.GIANT.get();
            default -> throw new IllegalArgumentException("No wave at stage " + stage);
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, 0);
        builder.define(SHIELD, false);
    }

    @Override
    public void setSize(int size, boolean resetHealth) {
        float oldHealth = getHealth();
        super.setSize(size, false);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024 * multiplier(PotatoAdventure.HEALTH));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.2);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Math.max(2, size) * multiplier(PotatoAdventure.DAMAGE));
        setHealth(resetHealth ? getMaxHealth() : oldHealth);
    }

    private static double multiplier(net.neoforged.neoforge.common.ModConfigSpec.DoubleValue value) {
        return PotatoAdventure.CONFIG.isLoaded() ? value.get() : 1;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty,
                                         MobSpawnType type, SpawnGroupData data) {
        var initialized = super.finalizeSpawn(level, difficulty, type, data);
        setSize(INITIAL_SIZE, true);
        return initialized;
    }

    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected boolean isDealsDamage() { return isEffectiveAi() && level().getDifficulty() != Difficulty.PEACEFUL; }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (level() instanceof ServerLevel server) {
            if (server.getDifficulty() == Difficulty.PEACEFUL || shielded()) return false;
            boolean hit = super.hurt(source, damage);
            if (hit && stage() < LAST_STAGE && getHealth() < nextThreshold()) startWave(server);
            return hit;
        }
        return false;
    }

    @SubscribeEvent
    public static void damageLimit(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof MegaSpud spud) || spud.stage() == LAST_STAGE) return;
        float cap = spud.getHealth() - Math.nextDown(spud.nextThreshold());
        event.setNewDamage(Math.min(event.getNewDamage(), Math.max(0, cap)));
    }

    private void startWave(ServerLevel level) {
        int stage = stage() + 1;
        entityData.set(STAGE, stage);
        entityData.set(SHIELD, true);
        float health = Math.nextDown(getMaxHealth() * (LAST_STAGE - stage + 1) / LAST_STAGE);
        setHealth(health);
        setSize(Math.max(1, INITIAL_SIZE - stage), false);
        BlockPos center = arena == null ? blockPosition() : arena;
        awaitingSummons = (1 << stage) - 1;
        retries = 0;
        summonWave(level, center);
        healthBar.setName(stageName());
        playSound(PotatoAdventure.SPUD_SUMMON.get(), 2, 1);
    }

    private void summonWave(ServerLevel level, BlockPos center) {
        int stage = stage();
        EntityType<?> type = summonedType(stage);
        for (int i = 0; i < stage; i++) {
            if ((awaitingSummons & (1 << i)) == 0) continue;
            var entity = type.create(level);
            if (!(entity instanceof Mob mob)) continue;
            var spawn = findWavePosition(level, mob, center, stage, i);
            if (spawn == null) continue;
            mob.moveTo(spawn.x, spawn.y, spawn.z, i * 37, 0);
            if (type == ModEntities.OLD_SKELETON.get()) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            }
            mob.setPersistenceRequired();
            mob.addTag(PotatoAdventure.WAVE_TAG);
            PotatoAppearance.mark(mob);
            mob.getPersistentData().putUUID("Spud", getUUID());
            mob.getPersistentData().putLong("SpudArena", center.asLong());
            if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) piglin.setImmuneToZombification(true);
            if (level.addFreshEntity(mob)) {
                wave.put(mob.getUUID(), 0);
                awaitingSummons &= ~(1 << i);
            }
        }
        updateShield();
    }

    private Vec3 findWavePosition(ServerLevel level, Mob mob, BlockPos center, int stage, int index) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int count = Math.max(stage, 6);
            double angle = (index / (double)count + attempt * 0.073) * Math.PI * 2;
            double radius = (stage == 9 ? 8 : 20) + (attempt % 3 - 1) * (stage == 9 ? 0.7 : 3);
            if (arena == null) radius = 5 + attempt % 4 * 2;
            var here = BlockPos.containing(center.getX() + Math.cos(angle) * radius, center.getY(),
                    center.getZ() + Math.sin(angle) * radius);
            if (!level.hasChunkAt(here)) continue;
            int y = arena == null ? center.getY() + (stage == 8 ? 5 : 0)
                    : center.getY() + (stage == 8 ? 8 + index % 3 * 3 : stage == 9 ? -4 : -1);
            if (arena == null && stage != 8 && stage != 9) {
                for (int n = 0; n < 8 && level.getBlockState(here.atY(y - 1)).isAir(); n++) y--;
            }
            var target = Vec3.atBottomCenterOf(here.atY(y));
            AABB box = mob.getDimensions(mob.getPose()).makeBoundingBox(target);
            if (box.intersects(getBoundingBox()) || !level.noCollision(mob, box)
                    || !level.getEntities(mob, box, Entity::isAlive).isEmpty()) continue;
            if (arena != null && stage == 9 && !level.getFluidState(here.atY(y)).is(net.minecraft.tags.FluidTags.WATER)) continue;
            return target;
        }
        return null;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (arena != null && (getY() < arena.getY() - 8 || distanceToSqr(Vec3.atCenterOf(arena)) > 36 * 36)) {
            teleportTo(arena.getX() + 0.5, arena.getY(), arena.getZ() + 0.5);
            setDeltaMovement(Vec3.ZERO);
        }
        var area = arena == null ? getBoundingBox().inflate(44) : new AABB(arena).inflate(45, 25, 45);
        var players = server.getEntitiesOfClass(ServerPlayer.class, area, player -> player.isAlive() && !player.isSpectator());
        if (server.getDifficulty() == Difficulty.PEACEFUL) players = List.of();
        if (tickCount % 10 == 0) {
            var nearby = players;
            List.copyOf(healthBar.getPlayers()).stream().filter(player -> !nearby.contains(player)).forEach(healthBar::removePlayer);
            nearby.forEach(healthBar::addPlayer);
            healthBar.setName(stageName());
        }
        healthBar.setProgress(getHealth() / getMaxHealth());
        if (warmup > 0) warmup--;
        if (warmup == 0 && shielded()) trackWave(server);
        if (players.isEmpty()) return;
        if (--fireballDelay > 0 || getTarget() == null || !hasLineOfSight(getTarget())) return;
        fireballDelay = 75;
        var target = getTarget();
        Vec3 direction = new Vec3(target.getX() - getX(), target.getY(0.5) - getEyeY(), target.getZ() - getZ()).normalize();
        var fireball = new LargeFireball(server, this, direction, 2);
        Vec3 muzzle = getEyePosition().add(direction.scale(getBbWidth() * 0.6 + 0.4));
        fireball.setPos(muzzle);
        server.addFreshEntity(fireball);
        playSound(PotatoAdventure.SPUD_FIREBALL.get(), 2, 1);
    }

    private void trackWave(ServerLevel level) {
        if (awaitingSummons != 0 && tickCount % 20 == 0) {
            if (++retries >= 10) awaitingSummons = 0;
            else summonWave(level, arena == null ? blockPosition() : arena);
        }
        var iterator = wave.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var entity = level.getEntity(entry.getKey());
            if (entity instanceof Mob mob && mob.isAlive()) {
                entry.setValue(0);
                if (tickCount % 10 == 0 && arena != null
                        && (mob.getY() < arena.getY() - 8 || mob.distanceToSqr(Vec3.atCenterOf(arena)) > 43 * 43)) {
                    var target = findWavePosition(level, mob, arena, stage(), mob.getId());
                    if (target != null) {
                        mob.teleportTo(target.x, target.y, target.z);
                        mob.setDeltaMovement(Vec3.ZERO);
                        mob.resetFallDistance();
                    } else {
                        mob.discard();
                        iterator.remove();
                    }
                }
            } else if (entity != null || entry.getValue() >= 160) {
                iterator.remove();
            } else {
                entry.setValue(entry.getValue() + 1);
            }
        }
        updateShield();
    }

    private void updateShield() {
        entityData.set(SHIELD, awaitingSummons != 0 || !wave.isEmpty());
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void waveDeath(LivingDeathEvent event) {
        var mob = event.getEntity();
        if (event.isCanceled() || !(mob.level() instanceof ServerLevel level) || !mob.getTags().contains(PotatoAdventure.WAVE_TAG)
                || !mob.getPersistentData().hasUUID("Spud")) return;
        if (level.getEntity(mob.getPersistentData().getUUID("Spud")) instanceof MegaSpud owner) {
            owner.wave.remove(mob.getUUID());
            owner.updateShield();
        }
    }

    @SubscribeEvent
    public static void clearObsoleteSummon(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || mob.tickCount % 20 != 0 || !mob.getTags().contains(PotatoAdventure.WAVE_TAG)) return;
        var tag = mob.getPersistentData();
        if (!tag.hasUUID("Spud")) return;
        var ownerId = tag.getUUID("Spud");
        if (level.getEntity(ownerId) instanceof MegaSpud owner) {
            if (!owner.isAlive() || !owner.wave.containsKey(mob.getUUID())) mob.discard();
        } else if (tag.contains("SpudArena", Tag.TAG_LONG)) {
            var arena = BlockPos.of(tag.getLong("SpudArena"));
            if (level.hasChunkAt(arena) && level.getBlockEntity(arena) instanceof ArenaAnchor.State anchor
                    && anchor.defeated(ownerId)) mob.discard();
        }
    }

    private Component stageName() {
        return stage() == 0 ? getType().getDescription() : Component.translatable("entity.relict.mega_spud.stage_" + stage());
    }

    @Override public Component getName() { return hasCustomName() ? super.getName() : stageName(); }
    @Override protected SoundEvent getAmbientSound() { return PotatoAdventure.SPUD_IDLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return PotatoAdventure.SPUD_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return PotatoAdventure.SPUD_DEATH.get(); }

    @Override
    public void remove(RemovalReason reason) {
        healthBar.removeAllPlayers();
        if (reason.shouldDestroy() && level() instanceof ServerLevel level) discardWave(level);
        super.remove(reason);
    }

    private void discardWave(ServerLevel level) {
        for (UUID id : wave.keySet()) {
            if (level.getEntity(id) instanceof Mob mob) mob.discard();
        }
        wave.clear();
        awaitingSummons = 0;
        updateShield();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        if (rewardClaimed || !killedByPlayer) return;
        if (arena != null && (!(level.getBlockEntity(arena) instanceof ArenaAnchor.State anchor) || !anchor.finish(getUUID()))) return;
        rewardClaimed = true;
        spawnAtLocation(new ItemStack(PotatoAdventure.STAFF.get()));
        spawnAtLocation(new ItemStack(PotatoAdventure.MEDAL.get()));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && level() instanceof ServerLevel level) {
            if (arena != null && level.getBlockEntity(arena) instanceof ArenaAnchor.State anchor) anchor.finish(getUUID());
            discardWave(level);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Stage", stage());
        tag.putBoolean("Shield", shielded());
        tag.putBoolean("RewardClaimed", rewardClaimed);
        tag.putInt("AwaitingSummons", awaitingSummons);
        tag.putInt("SummonRetries", retries);
        if (arena != null) tag.putLong("Arena", arena.asLong());
        var summons = new ListTag();
        for (UUID id : wave.keySet()) {
            var saved = new CompoundTag();
            saved.putUUID("Summon", id);
            summons.add(saved);
        }
        tag.put("Summons", summons);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(STAGE, Mth.clamp(tag.getInt("Stage"), 0, LAST_STAGE));
        if (tag.contains("Arena")) bindArena(BlockPos.of(tag.getLong("Arena")));
        rewardClaimed = tag.getBoolean("RewardClaimed");
        awaitingSummons = tag.getInt("AwaitingSummons") & ((1 << stage()) - 1);
        retries = Mth.clamp(tag.getInt("SummonRetries"), 0, 10);
        wave.clear();
        for (Tag entry : tag.getList("Summons", Tag.TAG_COMPOUND)) {
            var saved = (CompoundTag) entry;
            if (saved.hasUUID("Summon")) wave.put(saved.getUUID("Summon"), 0);
        }
        updateShield();
        warmup = 40;
    }

    @SubscribeEvent
    public static void preventSlimeSplit(MobSplitEvent event) {
        if (event.getParent() instanceof MegaSpud) event.setCanceled(true);
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void summonedLoot(LivingDropsEvent event) {
        var mob = event.getEntity();
        if (!mob.getTags().contains(PotatoAdventure.WAVE_TAG) || !event.isRecentlyHit() || !event.getDrops().isEmpty()) return;
        // Some historical combatants, such as the Giant, have no ordinary item drops.
        event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(mob.level(), mob.getX(), mob.getY(),
                mob.getZ(), new ItemStack(ModItems.POISONOUS_POTATO.get())));
    }

    @SubscribeEvent
    public static void protectArena(ExplosionEvent.Detonate event) {
        var explosion = event.getExplosion();
        var source = explosion.getIndirectSourceEntity();
        var direct = explosion.getDirectSourceEntity();
        if (source == null && direct instanceof Projectile projectile) source = (projectile.getOwner() instanceof LivingEntity living) ? living : null;
        if (!(source instanceof MegaSpud) && (source == null || !source.getTags().contains(PotatoAdventure.WAVE_TAG))) return;
        if (!PotatoAdventure.TERRAIN_DAMAGE.get()) {
            event.getAffectedBlocks().clear();
        } else {
            event.getAffectedBlocks().removeIf(pos -> event.getLevel().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.OBSIDIAN)
                    || event.getLevel().getBlockState(pos).is(ClassicExpansion.OBSIDIAN.get())
                    || event.getLevel().getBlockState(pos).is(PotatoAdventure.ARENA_MARKER.get()));
        }
    }
}
