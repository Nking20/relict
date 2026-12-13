package com.foam.relict.history.utility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class IceBomb extends ThrowableItemProjectile {
    private static final int FREEZE_RADIUS = 1;
    private static final double FROST_RADIUS = 2.5;
    private static final float FROST_DAMAGE = 2;
    private static final float THROW_SPEED = 1.5F;

    public IceBomb(EntityType<? extends IceBomb> type, Level level) {
        super(type, level);
    }

    IceBomb(Level level, LivingEntity owner) {
        super(HistoricalUtilities.ICE_BOMB_PROJECTILE.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return HistoricalUtilities.ICE_BOMB.get();
    }

    @Override
    public void tick() {
        Vec3 start = position();
        super.tick();
        if (!isRemoved() && level() instanceof ServerLevel server) {
            BlockHitResult water = server.clip(new ClipContext(start, position(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
            if (water.getType() != HitResult.Type.MISS && server.getBlockState(water.getBlockPos()).is(Blocks.WATER)) {
                burst(server, water.getBlockPos(), water.getLocation());
            } else if (server.getBlockState(blockPosition()).is(Blocks.WATER)) {
                burst(server, blockPosition(), position());
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!isRemoved() && level() instanceof ServerLevel server) {
            Vec3 impact = hit.getLocation();
            if (hit instanceof BlockHitResult blockHit) {
                Vec3 outside = impact.add(Vec3.atLowerCornerOf(blockHit.getDirection().getNormal()).scale(0.05));
                burst(server, blockHit.getBlockPos(), outside);
            } else {
                burst(server, BlockPos.containing(impact), impact);
            }
        }
    }

    private void burst(ServerLevel level, BlockPos center, Vec3 impact) {
        damageNearby(level, impact);
        freeze(level, center);
        level.sendParticles(ParticleTypes.SNOWFLAKE, impact.x, impact.y, impact.z, 12, 0.25, 0.25, 0.25, 0.03);
        level.playSound(null, center, SoundEvents.GLASS_PLACE, SoundSource.NEUTRAL, 0.7F, 1.35F);
        discard();
    }

    private void damageNearby(ServerLevel level, Vec3 impact) {
        var owner = getOwner();
        var type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.FREEZE);
        var frost = new DamageSource(type, this, owner);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(FROST_RADIUS),
                entity -> entity != owner && entity.isAlive() && entity.canFreeze() && !entity.isSpectator())) {
            var bounds = target.getBoundingBox();
            if (bounds.distanceToSqr(impact) > FROST_RADIUS * FROST_RADIUS) continue;
            Vec3 body = new Vec3(target.getX(), target.getY(0.5), target.getZ());
            if (bounds.contains(impact) || level.clip(new ClipContext(impact, body,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                target.hurt(frost, FROST_DAMAGE);
            }
        }
    }

    public static void freeze(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-FREEZE_RADIUS, -FREEZE_RADIUS, -FREEZE_RADIUS),
                center.offset(FREEZE_RADIUS, FREEZE_RADIUS, FREEZE_RADIUS))) {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.WATER)) {
                level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
            }
        }
    }

    public static final class BombItem extends Item {
        BombItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide) {
                IceBomb bomb = new IceBomb(level, player);
                bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, THROW_SPEED, 1);
                if (!level.addFreshEntity(bomb)) return InteractionResultHolder.fail(stack);
                level.playSound(null, player, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 1);
                stack.consume(1, player);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
