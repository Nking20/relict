package com.foam.relict.potato;

import com.foam.relict.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class LashingPotatoHook extends ThrowableItemProjectile {
    static final double RANGE = 48;
    private static final int MAX_AGE = 160;
    private static final int STALL_TICKS = 10;
    private static final double FLIGHT_SPEED = 3.2;
    private static final double RETURN_SPEED = 4.5;
    private static final double RELEASE_LIFT = 0.42;

    private InteractionHand hand;
    private ItemStack tool = ItemStack.EMPTY;
    private int hotbarSlot;
    private Vec3 heading = Vec3.ZERO;
    private double travelled;
    private boolean returning;
    private BlockPos anchorBlock;
    private Vec3 pullTarget;
    private double bestDistance = Double.POSITIVE_INFINITY;
    private int stalledTicks;

    public LashingPotatoHook(EntityType<? extends LashingPotatoHook> type, Level level) {
        super(type, level);
    }

    void launch(Player owner, InteractionHand hand, ItemStack tool) {
        setOwner(owner);
        this.hand = hand;
        this.tool = tool;
        this.hotbarSlot = owner.getInventory().selected;
        heading = owner.getLookAngle();
        setPos(owner.getEyePosition());
    }

    private void attach(Player owner, BlockHitResult hit) {
        this.anchorBlock = hit.getBlockPos().immutable();
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        setPos(hit.getLocation().add(normal.scale(0.04)));
        double clearance = hit.getDirection().getAxis().isVertical() ? owner.getBbHeight() * 0.5 + 0.12
                : owner.getBbWidth() * 0.5 + 0.35;
        pullTarget = hit.getLocation().add(normal.scale(clearance));
        tool = owner.getItemInHand(hand);
        tool.hurtAndBreak(1, owner, LivingEntity.getSlotForHand(hand));
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.POISONOUS_POTATO.get();
    }

    @Override
    public void tick() {
        if (level().isClientSide) return;
        if (!(getOwner() instanceof Player owner) || owner.level() != level() || !LashingPotato.canUse(owner)
                || tickCount >= MAX_AGE || !isStillHeld(owner)) {
            discard();
            return;
        }
        if (returning) {
            Vec3 toward = owner.getEyePosition().subtract(position());
            if (toward.lengthSqr() <= RETURN_SPEED * RETURN_SPEED) discard();
            else setPos(position().add(toward.normalize().scale(RETURN_SPEED)));
        } else if (owner.getEyePosition().distanceToSqr(position()) > (RANGE + 2) * (RANGE + 2)) {
            retract(owner, false);
        } else if (anchorBlock == null) {
            fly(owner);
        } else if (!level().hasChunkAt(anchorBlock)
                || level().getBlockState(anchorBlock).getCollisionShape(level(), anchorBlock).isEmpty()) {
            retract(owner, false);
        } else {
            pull(owner);
        }
    }

    private void fly(Player owner) {
        double step = Math.min(FLIGHT_SPEED, RANGE - travelled);
        var next = position().add(heading.scale(step));
        var hit = trace(owner, position(), next);
        if (hit != null) {
            if (hit.getType() == HitResult.Type.BLOCK && level().mayInteract(owner, hit.getBlockPos())) attach(owner, hit);
            else retract(owner, false);
            return;
        }
        setPos(next);
        travelled += step;
        if (travelled >= RANGE) retract(owner, false);
    }

    void retract(Player owner, boolean bounce) {
        if (returning) return;
        if (bounce && anchorBlock != null) {
            var velocity = owner.getDeltaMovement();
            owner.setDeltaMovement(velocity.x * .85, Math.max(velocity.y, RELEASE_LIFT), velocity.z * .85);
            owner.hurtMarked = true;
            owner.fallDistance = 0;
        }
        returning = true;
        if (level() instanceof ServerLevel server) {
            server.playSound(null, owner.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE,
                    SoundSource.PLAYERS, 0.6F, 1.0F);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && getOwner() instanceof Player owner
                && owner.getData(PotatoAdventure.ACTIVE_LASH.get()) == getId()) {
            owner.removeData(PotatoAdventure.ACTIVE_LASH.get());
        }
        super.remove(reason);
    }

    private boolean isStillHeld(Player owner) {
        if (hand == InteractionHand.MAIN_HAND && owner.getInventory().selected != hotbarSlot) return false;
        ItemStack held = owner.getItemInHand(hand);
        // A tool that broke on this cast still completes its final pull.
        return tool.isEmpty() ? held.isEmpty() : held.is(PotatoAdventure.LASHING_POTATO.get());
    }

    private void pull(Player owner) {
        BlockHitResult obstruction = trace(owner, owner.getEyePosition(), position());
        if (obstruction != null && (obstruction.getType() == HitResult.Type.MISS
                || !obstruction.getBlockPos().equals(anchorBlock))) {
            retract(owner, false);
            return;
        }

        Vec3 center = new Vec3(owner.getX(), owner.getY(0.5), owner.getZ());
        Vec3 offset = pullTarget.subtract(center);
        double distance = offset.length();
        if (distance < 0.35) {
            retract(owner, true);
            return;
        }
        if (distance < bestDistance - 0.06) {
            bestDistance = distance;
            stalledTicks = 0;
        } else if (++stalledTicks >= STALL_TICKS) {
            retract(owner, distance < 1.5);
            return;
        }

        Vec3 velocity = offset.scale(Math.min(1.15, distance * 0.48) / distance).add(0, 0.08, 0);
        owner.setDeltaMovement(velocity);
        owner.hurtMarked = true;
        owner.fallDistance = 0;
    }

    // Null means the path is clear. A miss marks a boundary the rope cannot cross.
    @Nullable
    static BlockHitResult trace(Player owner, Vec3 from, Vec3 to) {
        Level level = owner.level();
        var context = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner);
        Vec3 direction = to.subtract(from);
        var forward = Direction.getNearest(direction.x, direction.y, direction.z);
        return BlockGetter.traverseBlocks(from, to, context, (ray, pos) -> {
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
                return BlockHitResult.miss(Vec3.atCenterOf(pos), forward, pos);
            }
            var state = level.getBlockState(pos);
            return ray.getBlockShape(state, level, pos).clip(from, to, pos);
        }, ray -> null);
    }
}
