package com.foam.relict.april;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.neoforged.neoforge.event.EventHooks;

public final class PinkWither extends PathfinderMob {
    private static final EntityDataAccessor<Integer> HEADS =
            SynchedEntityData.defineId(PinkWither.class, EntityDataSerializers.INT);

    public PinkWither(EntityType<? extends PinkWither> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.MOVEMENT_SPEED, 0.24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEADS, 1);
    }

    public int heads() {
        return entityData.get(HEADS);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TemptGoal(this, 1.15, Ingredient.of(Items.SUGAR), false));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(Items.SUGAR) || heads() == 3) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel server) {
            stack.consume(1, player);
            entityData.set(HEADS, heads() + 1);
            server.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.7, getZ(), 6, 0.35, 0.25, 0.35, 0.02);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 100 != 0) return;
        int radius = 2 + heads();
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 2, radius),
                entity -> entity != this && entity.isAlive() && entity.getHealth() < entity.getMaxHealth()
                        && distanceToSqr(entity) <= radius * radius && hasLineOfSight(entity))) {
            entity.heal(1.0F);
        }
        if (!(level() instanceof ServerLevel server) || !EventHooks.canEntityGrief(server, this)) return;
        // Sample a few loaded blocks per pulse. Bone meal may update adjacent vegetation.
        for (int i = 0; i < heads(); i++) {
            BlockPos pos = blockPosition().offset(random.nextIntBetweenInclusive(-radius, radius),
                    random.nextIntBetweenInclusive(-2, 0), random.nextIntBetweenInclusive(-radius, radius));
            if (!server.hasChunkAt(pos)) continue;
            var state = server.getBlockState(pos);
            if (state.getBlock() instanceof BonemealableBlock plant
                    && plant.isValidBonemealTarget(server, pos, state)
                    && plant.isBonemealSuccess(server, random, pos, state)) {
                plant.performBonemeal(server, random, pos, state);
                server.levelEvent(1505, pos, 0);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PinkWitherHeads", heads());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(HEADS, Mth.clamp(tag.getInt("PinkWitherHeads"), 1, 3));
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.WITHER_AMBIENT; }
    @Override
    protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) { return SoundEvents.WITHER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.WITHER_DEATH; }
}
