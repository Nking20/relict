package com.foam.relict.addition.balloon;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class BalloonEntity extends Entity {
    public static final double FENCE_HEIGHT = 2.85;
    public static final double MOB_HEIGHT = 1.47;
    private static final int MISSING_TICKS = 60;
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(BalloonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(BalloonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> FENCE = SynchedEntityData.defineId(BalloonEntity.class,
            EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private BalloonBindings.Anchor anchor;
    private BlockPos lastKnown;
    private int missingTicks;
    private boolean claimed;

    public BalloonEntity(EntityType<? extends BalloonEntity> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COLOR, DyeColor.WHITE.getId()).define(TARGET, -1).define(FENCE, Optional.empty());
    }

    static boolean accepts(Mob mob) {
        return mob.isAlive() && !mob.isPassenger() && !mob.isVehicle() && !mob.isNoGravity()
                && !(mob instanceof FlyingMob) && !(mob instanceof AmbientCreature) && !(mob instanceof WaterAnimal)
                && mob.getBbWidth() <= 2.4F && mob.getBbHeight() <= 3.5F;
    }

    static Vec3 positionAbove(Mob mob) {
        return mob.position().add(0, mob.getBbHeight() + MOB_HEIGHT, 0);
    }

    void tether(BalloonBindings.Anchor target, DyeColor color, Vec3 position, BlockPos anchorPosition) {
        anchor = target;
        claimed = true;
        lastKnown = anchorPosition.immutable();
        entityData.set(COLOR, color.getId());
        entityData.set(FENCE, Optional.ofNullable(anchor.fence()));
        setPos(position.x(), position.y(), position.z());
    }

    public DyeColor color() { return DyeColor.byId(entityData.get(COLOR)); }
    public Optional<BlockPos> fence() { return entityData.get(FENCE); }
    public int targetId() { return entityData.get(TARGET); }

    @Override public boolean isPickable() { return isAlive(); }
    @Override public boolean isPushable() { return false; }
    @Override public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().expandTowards(0, -3, 0).inflate(.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (anchor == null || (!claimed && !BalloonBindings.get(server).claim(anchor, getUUID()))) {
            discard();
            return;
        }
        claimed = true;
        if (anchor.fence() != null) {
            var fence = anchor.fence();
            if (!server.hasChunkAt(fence)) return;
            if (!server.getBlockState(fence).is(BlockTags.FENCES)) {
                burst(server);
                return;
            }
            setPos(fence.getX() + .5, fence.getY() + FENCE_HEIGHT, fence.getZ() + .5);
            return;
        }
        Entity found = server.getEntity(anchor.mob());
        if (!(found instanceof Mob mob)) {
            entityData.set(TARGET, -1);
            // Chunk/section transitions may temporarily hide the target. Never force-load a remote mob.
            if (lastKnown != null && server.hasChunkAt(lastKnown) && ++missingTicks >= MISSING_TICKS) burst(server);
            return;
        }
        if (!mob.isAlive() || mob.isPassenger() || mob.isVehicle() || mob.isNoGravity()) {
            burst(server);
            return;
        }
        missingTicks = 0;
        lastKnown = mob.blockPosition().immutable();
        entityData.set(TARGET, mob.getId());
        Vec3 position = positionAbove(mob);
        setPos(position.x(), position.y(), position.z());
        // Push rather than setting NoGravity. Removing a tether cannot strand a target in altered gravity.
        if (position.y() + 2 < server.getMaxBuildHeight() && !mob.isInWaterOrBubble()
                && server.noCollision(this, getBoundingBox()) && server.noCollision(mob, mob.getBoundingBox().move(0, .16, 0))) {
            Vec3 velocity = mob.getDeltaMovement();
            double lift = .17;
            if (velocity.y() < lift) {
                mob.setDeltaMovement(velocity.x(), lift, velocity.z());
                mob.hurtMarked = true;
            }
            mob.fallDistance = 0;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved() || isInvulnerableTo(source) || !(source.getDirectEntity() instanceof AbstractArrow)) return false;
        if (level() instanceof ServerLevel server) burst(server);
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown() || player.isSpectator()) return InteractionResult.PASS;
        if (level() instanceof ServerLevel server) {
            if (!server.mayInteract(player, blockPosition())) return InteractionResult.FAIL;
            burst(server);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && claimed && anchor != null && level() instanceof ServerLevel server) {
            BalloonBindings.get(server).release(anchor, getUUID());
            claimed = false;
        }
        super.remove(reason);
    }

    private void burst(ServerLevel server) {
        if (isRemoved()) return;
        int color = BalloonPalette.rgb(color());
        var dust = new DustParticleOptions(new Vector3f(((color >> 16) & 255) / 255F,
                ((color >> 8) & 255) / 255F, (color & 255) / 255F), .85F);
        server.sendParticles(dust, getX(), getY() + .4, getZ(), 14, .24, .26, .24, .13);
        server.playSound(null, blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.NEUTRAL, .85F, 1.5F);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (anchor != null) anchor.write(tag);
        if (lastKnown != null) tag.putLong("LastKnown", lastKnown.asLong());
        tag.putInt("Color", color().getId());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        anchor = BalloonBindings.Anchor.read(tag);
        claimed = false;
        missingTicks = 0;
        lastKnown = tag.contains("LastKnown") ? BlockPos.of(tag.getLong("LastKnown")) : blockPosition();
        entityData.set(COLOR, DyeColor.byId(tag.getInt("Color")).getId());
        entityData.set(FENCE, anchor == null ? Optional.empty() : Optional.ofNullable(anchor.fence()));
        entityData.set(TARGET, -1);
    }
}
