package com.foam.relict.entity;

import com.foam.relict.registry.ModItems;
import com.foam.relict.registry.ModBlocks;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class MineSpriteEntity extends PathfinderMob {
    private static final String ACTIVE_SPRITE_KEY = "relictMineSprite";
    private static final String FIND_COUNT_KEY = "relictMineSpriteFinds";
    private static final String NEXT_FIND_KEY = "relictMineSpriteNextFind";
    private static final String COOLDOWN_KEY = "relictMineSpriteCooldown";
    private static final long FIND_DELAY_TICKS = 80L;
    private static final long REWARD_COOLDOWN_TICKS = 20L * 60L * 5L;
    private static final String TRUST_KEY = "MineSpriteTrust";
    private static final int MAX_TRUST = 5;
    private static final int SEARCH_BUDGET = 32768;
    private static final long GUIDE_TIMEOUT_TICKS = 20L * 30L;
    private int trust;
    private BlockPos guideTarget;
    private BlockPos guideOre;
    private UUID guidePlayer;
    private ItemStack guidePayment = ItemStack.EMPTY;
    private long guideDeadline;
    private long nextInteractionTime;
    private long nextFragmentTime;
    private long nextDustTime;

    public MineSpriteEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.FOLLOW_RANGE, 18.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Goal() {
            {
                setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
            }

            @Override
            public boolean canUse() {
                return guideTarget != null;
            }

            @Override
            public void tick() {
                if (guideTarget != null) {
                    getLookControl().setLookAt(guideTarget.getX() + 0.5, guideTarget.getY() + 0.5, guideTarget.getZ() + 0.5);
                }
            }
        });
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 6.0F, 1.1, 1.45) {
            @Override
            public boolean canUse() {
                return guideTarget == null && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return guideTarget == null && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.85));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        ItemStack heldItem = player.getItemInHand(hand);
        boolean offering = heldItem.is(Items.TORCH) || heldItem.is(Items.COAL)
                || heldItem.is(ModItems.ANCESTRAL_COAL.get()) || heldItem.is(Items.IRON_INGOT)
                || heldItem.is(ModItems.IRON_INGOT.get())
                || heldItem.is(Items.DIAMOND) || heldItem.is(ModItems.DIAMOND.get());
        if (!heldItem.isEmpty() && !offering) {
            return super.mobInteract(player, hand);
        }
        long gameTime = level().getGameTime();
        if (guideTarget != null || gameTime < nextInteractionTime) {
            return InteractionResult.CONSUME;
        }
        nextInteractionTime = gameTime + 20L;
        if (heldItem.is(Items.TORCH)) {
            if (!player.getAbilities().instabuild) {
                heldItem.shrink(1);
            }
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 45, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 15, 0));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 8, 0));
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.1F);
            fleeFrom(player);
            return InteractionResult.CONSUME;
        }

        if (heldItem.is(Items.COAL) || heldItem.is(ModItems.ANCESTRAL_COAL.get())) {
            if (trust == MAX_TRUST && getHealth() >= getMaxHealth()) {
                player.displayClientMessage(Component.translatable("message.relict.mine_sprite.trust", trust, MAX_TRUST), true);
                return InteractionResult.CONSUME;
            }
            consumeHeldItem(player, heldItem);
            trust = Math.min(MAX_TRUST, trust + 1);
            heal(4.0F);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.45F);
            player.displayClientMessage(Component.translatable("message.relict.mine_sprite.trust", trust, MAX_TRUST), true);
            return InteractionResult.CONSUME;
        }

        if (heldItem.is(Items.IRON_INGOT) || heldItem.is(ModItems.IRON_INGOT.get())) {
            return beginOreGuide(player, heldItem, ModBlocks.IRON_ORE.get(), 1,
                    "message.relict.mine_sprite.guide_iron", false);
        }

        if (heldItem.is(Items.DIAMOND) || heldItem.is(ModItems.DIAMOND.get())) {
            if (trust < 4) {
                player.displayClientMessage(Component.translatable("message.relict.mine_sprite.distrust", 4), true);
                fleeFrom(player);
                return InteractionResult.CONSUME;
            }
            if (random.nextInt(3) == 0) {
                player.displayClientMessage(Component.translatable("message.relict.mine_sprite.diamond_refused"), true);
                fleeFrom(player);
                return InteractionResult.CONSUME;
            }
            return beginOreGuide(player, heldItem, ModBlocks.DIAMOND_ORE.get(), 4,
                    "message.relict.mine_sprite.guide_diamond", true);
        }

        CompoundTag data = player.getPersistentData();
        long now = level().getGameTime();
        long cooldownUntil = data.getLong(COOLDOWN_KEY);
        if (cooldownUntil > now) {
            long seconds = (cooldownUntil - now + 19L) / 20L;
            player.displayClientMessage(Component.translatable("message.relict.mine_sprite.cooldown", seconds), true);
            return InteractionResult.CONSUME;
        }

        boolean sameSprite = data.hasUUID(ACTIVE_SPRITE_KEY) && data.getUUID(ACTIVE_SPRITE_KEY).equals(getUUID());
        if (sameSprite && data.getLong(NEXT_FIND_KEY) > now) {
            fleeFrom(player);
            return InteractionResult.CONSUME;
        }

        int finds = sameSprite ? data.getInt(FIND_COUNT_KEY) + 1 : 1;
        data.putUUID(ACTIVE_SPRITE_KEY, getUUID());
        data.putInt(FIND_COUNT_KEY, finds);
        data.putLong(NEXT_FIND_KEY, now + FIND_DELAY_TICKS);

        var server = (ServerLevel) level();
        if (finds < 3) {
            server.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getEyeY() + .2, getZ(), 3, .18, .12, .18, 0);
            fleeFrom(player);
            return InteractionResult.CONSUME;
        }

        giveReward(player);
        data.remove(ACTIVE_SPRITE_KEY);
        data.remove(FIND_COUNT_KEY);
        data.remove(NEXT_FIND_KEY);
        data.putLong(COOLDOWN_KEY, now + REWARD_COOLDOWN_TICKS);
        server.sendParticles(ParticleTypes.HEART, getX(), getEyeY() + .2, getZ(), 5, .24, .17, .24, 0);
        fleeFrom(player);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof Player player && !level().isClientSide) {
            trust = Math.max(0, trust - 2);
            fleeFrom(player);
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || guideTarget == null) {
            return;
        }
        Player player = guidePlayer == null ? null : level().getPlayerByUUID(guidePlayer);
        if (!isAlive() || player == null || !player.isAlive() || distanceToSqr(player) > 48.0 * 48.0
                || level().getGameTime() >= guideDeadline || guideOre == null || !level().hasChunkAt(guideOre)
                || level().getBlockState(guideOre).isAir()) {
            cancelGuide(true);
            return;
        }
        if (distanceToSqr(Vec3.atCenterOf(guideTarget)) <= 2.25 && distanceToSqr(player) <= 64.0) {
            finishGuide();
            return;
        }
        if (tickCount % 20 == 0) {
            getNavigation().moveTo(guideTarget.getX() + 0.5, guideTarget.getY(), guideTarget.getZ() + 0.5, 1.2);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TRUST_KEY, trust);
        tag.putLong("NextFragmentTime", nextFragmentTime);
        tag.putLong("NextTemporalDustTime",nextDustTime);
        tag.putLong("NextInteractionTime",nextInteractionTime);
        if (guideTarget != null && guideOre != null && guidePlayer != null) {
            tag.putLong("GuideTarget", guideTarget.asLong());
            tag.putLong("GuideOre", guideOre.asLong());
            tag.putUUID("GuidePlayer", guidePlayer);
            tag.putLong("GuideDeadline", guideDeadline);
            if (!guidePayment.isEmpty()) {
                tag.put("GuidePayment", guidePayment.save(registryAccess()));
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trust = Math.max(0, Math.min(MAX_TRUST, tag.getInt(TRUST_KEY)));
        nextFragmentTime = tag.getLong("NextFragmentTime");
        nextDustTime=tag.getLong("NextTemporalDustTime");
        nextInteractionTime=tag.getLong("NextInteractionTime");
        if (tag.contains("GuideTarget") && tag.contains("GuideOre") && tag.hasUUID("GuidePlayer")) {
            guideTarget = BlockPos.of(tag.getLong("GuideTarget"));
            guideOre = BlockPos.of(tag.getLong("GuideOre"));
            guidePlayer = tag.getUUID("GuidePlayer");
            guideDeadline = tag.getLong("GuideDeadline");
            guidePayment = ItemStack.parseOptional(registryAccess(), tag.getCompound("GuidePayment"));
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        cancelGuide(true);
        spawnAtLocation(new ItemStack(com.foam.relict.ecology.EcologyContent.DUST.get(), 1 + random.nextInt(2)));
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    private void fleeFrom(Player player) {
        cancelGuide(true);
        Vec3 away = position().subtract(player.position());
        if (away.horizontalDistanceSqr() < 0.01) {
            away = new Vec3(random.nextDouble() - 0.5, 0.0, random.nextDouble() - 0.5);
        }
        away = away.normalize().scale(12.0);
        getNavigation().moveTo(getX() + away.x, getY(), getZ() + away.z, 1.45);
    }

    private InteractionResult beginOreGuide(Player player, ItemStack payment, Block targetBlock, int requiredTrust,
                                            String messageKey, boolean rareTarget) {
        if (trust < requiredTrust) {
            player.displayClientMessage(Component.translatable("message.relict.mine_sprite.distrust", requiredTrust), true);
            fleeFrom(player);
            return InteractionResult.CONSUME;
        }

        int horizontalRange = rareTarget ? 28 : 20;
        Path route = findReachableOre(targetBlock, horizontalRange);
        if (route == null) {
            player.displayClientMessage(Component.translatable("message.relict.mine_sprite.no_ore"), true);
            playSound(SoundEvents.ALLAY_HURT, 0.6F, 1.4F);
            return InteractionResult.CONSUME;
        }

        guidePayment = player.getAbilities().instabuild ? ItemStack.EMPTY : payment.copyWithCount(1);
        consumeHeldItem(player, payment);
        guideTarget = route.getTarget().immutable();
        guidePlayer = player.getUUID();
        guideDeadline = level().getGameTime() + GUIDE_TIMEOUT_TICKS;
        getNavigation().stop();
        getNavigation().moveTo(route, 1.2);
        addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 45, 0));
        int distance = (int)Math.round(Math.sqrt(blockPosition().distSqr(guideTarget)));
        player.displayClientMessage(Component.translatable(messageKey, distance), true);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.1F);
        return InteractionResult.CONSUME;
    }

    private Path findReachableOre(Block targetBlock, int range) {
        int checked = 0;
        int paths = 0;
        for (BlockPos ore : BlockPos.withinManhattan(blockPosition(), range, 12, range)) {
            if (++checked > SEARCH_BUDGET) {
                break;
            }
            if (!level().hasChunkAt(ore) || !level().getBlockState(ore).is(targetBlock)) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos approach = ore.relative(side);
                if (!level().hasChunkAt(approach) || !level().getBlockState(approach).isAir()
                        || !level().getBlockState(approach.above()).isAir()
                        || !level().getBlockState(approach.below()).isFaceSturdy(level(), approach.below(), Direction.UP)) {
                    continue;
                }
                if (++paths > 12) {
                    return null;
                }
                Path route = getNavigation().createPath(approach, 0);
                if (route != null && route.canReach()) {
                    guideOre = ore.immutable();
                    return route;
                }
            }
        }
        return null;
    }

    private void cancelGuide(boolean refund) {
        if (refund && !guidePayment.isEmpty()) {
            Player player = guidePlayer == null ? null : level().getPlayerByUUID(guidePlayer);
            if (player != null) {
                giveItem(player, guidePayment.copy());
                player.displayClientMessage(Component.translatable("message.relict.mine_sprite.no_ore"), true);
            } else {
                spawnAtLocation(guidePayment.copy());
            }
        }
        guidePayment = ItemStack.EMPTY;
        guideTarget = null;
        guideOre = null;
        guidePlayer = null;
        getNavigation().stop();
    }

    private void finishGuide() {
        Player player = guidePlayer == null ? null : level().getPlayerByUUID(guidePlayer);
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.relict.mine_sprite.arrived"), true);
            if (trust >= 4 && level().getGameTime() >= nextFragmentTime && random.nextInt(4) == 0) {
                nextFragmentTime = level().getGameTime() + REWARD_COOLDOWN_TICKS;
                giveItem(player, new ItemStack(ModItems.PHOTOGRAPH_FRAGMENT.get()));
                player.displayClientMessage(Component.translatable("message.relict.mine_sprite.fragment"), true);
            }
            if(trust>=1)tryDustReward(player);
        }
        playSound(SoundEvents.PLAYER_LEVELUP, 0.55F, 1.55F);
        cancelGuide(false);
    }

    private static void consumeHeldItem(Player player, ItemStack heldItem) {
        if (!player.getAbilities().instabuild) {
            heldItem.shrink(1);
        }
    }

    private void giveReward(Player player) {
        giveItem(player, new ItemStack(Items.TORCH, 8 + random.nextInt(5)));
        ItemStack bonus = switch (random.nextInt(8)) {
            case 0 -> new ItemStack(ModItems.IRON_PICKAXE.get());
            case 1 -> new ItemStack(ModItems.GOLD_INGOT.get(), 1 + random.nextInt(2));
            case 2, 3 -> new ItemStack(ModItems.IRON_INGOT.get(), 2 + random.nextInt(3));
            case 4 -> new ItemStack(Items.GLOW_BERRIES, 3 + random.nextInt(4));
            default -> new ItemStack(ModItems.ANCESTRAL_COAL.get(), 4 + random.nextInt(5));
        };
        giveItem(player, bonus);
        if (random.nextInt(16) == 0) {
            giveItem(player, new ItemStack(ModItems.GOLD_INGOT.get()));
        }
        if (trust >= 3 && level().getGameTime() >= nextFragmentTime && random.nextInt(5) == 0) {
            nextFragmentTime = level().getGameTime() + REWARD_COOLDOWN_TICKS;
            giveItem(player, new ItemStack(ModItems.PHOTOGRAPH_FRAGMENT.get()));
        }
        tryDustReward(player);
    }

    private void tryDustReward(Player player){
        if(level().getGameTime()<nextDustTime||random.nextInt(10)>=3)return;
        nextDustTime=level().getGameTime()+REWARD_COOLDOWN_TICKS;
        giveItem(player,new ItemStack(com.foam.relict.ecology.EcologyContent.DUST.get(),1+random.nextInt(2)));
    }

    private static void giveItem(Player player, ItemStack stack) {
        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }
    }
}
