package com.foam.relict.april;

import com.foam.relict.mixin.BoatSubmersionAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ObsidianBoat extends Boat {
    public ObsidianBoat(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    @Override
    public Item getDropItem() { return AprilContent.BOAT_ITEM.get(); }

    @Override
    protected SoundEvent getPaddleSound() { return null; }

    @Override
    protected int getMaxPassengers() { return 1; }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < getMaxPassengers();
    }

    @Override
    public void tick() {
        // Submersion is normal for this hull, including while boarding at the bottom.
        ((BoatSubmersionAccessor) (Boat) this).relict$setOutOfControlTicks(0);
        super.tick();
    }

    @Override
    public float maxUpStep() { return 0.5F; }

    @Override
    public void move(MoverType type, Vec3 movement) {
        if (type == MoverType.SELF && level().getFluidState(blockPosition()).is(FluidTags.WATER)) {
            movement = new Vec3(movement.x, Math.min(movement.y, -0.085), movement.z);
            setDeltaMovement(movement);
        }
        super.move(type, movement);
    }

    @Override
    protected void checkFallDamage(double movement, boolean onGround, BlockState state, BlockPos pos) {
        // The historic obsidian hull survived hard landings. Skip the modern
        // wooden boat breakage path, which would drop planks and sticks.
        resetFallDistance();
    }

    public static final class BoatItem extends Item {
        public BoatItem(Properties properties) { super(properties); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
            for (var entity : level.getEntities(player, player.getBoundingBox().expandTowards(player.getViewVector(1).scale(5)).inflate(1),
                    entity -> !entity.isSpectator() && entity.isPickable())) {
                if (entity.getBoundingBox().inflate(entity.getPickRadius()).contains(player.getEyePosition())) {
                    return InteractionResultHolder.pass(stack);
                }
            }
            var boat = AprilContent.OBSIDIAN_BOAT.get().create(level);
            if (boat == null) return InteractionResultHolder.fail(stack);
            var pos = hit.getLocation();
            boat.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0);
            if (!level.noCollision(boat, boat.getBoundingBox())) return InteractionResultHolder.fail(stack);
            if (!level.isClientSide) {
                if (!level.addFreshEntity(boat)) return InteractionResultHolder.fail(stack);
                stack.consume(1, player);
                level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
