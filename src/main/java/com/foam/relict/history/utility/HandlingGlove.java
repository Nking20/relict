package com.foam.relict.history.utility;

import com.foam.relict.RelictMod;
import com.foam.relict.april.PinkWither;
import com.foam.relict.historical.RedDragon;
import com.foam.relict.potato.MegaSpud;
import net.minecraft.ChatFormatting;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class HandlingGlove extends Item {
    private static final int DURABILITY = 192;
    private static final int ATTACK_COOLDOWN = 20;
    private static final int PASSIVE_WEAR_INTERVAL = 80;
    private static final float MAX_WIDTH = 1.5F;
    private static final float MAX_HEIGHT = 3.0F;
    private static final int RELEASE_SEARCH = 4;
    private static final double CARRY_GAP = 0.1;
    private static final double THROW_SPEED = 1.1;
    private static final double CHICKEN_FALL = -0.09;
    private static final double CHICKEN_LIFT = 0.29;
    private static final double SPIDER_CLIMB = 0.18;
    private static final double BEE_VERTICAL_LIMIT = 0.14;
    private static final int PIG_CEILING_RANGE = 4;
    private static final int ENDERMAN_RANGE = 8;
    private static final int ENDERMAN_CHANCE = 160;

    // Accessed by the logical server thread only. The relationship itself is vanilla riding.
    private static final Map<ServerPlayer, Carry> CARRIED = new HashMap<>();

    public HandlingGlove() {
        super(new Properties().durability(DURABILITY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flags) {
        lines.add(Component.translatable("tooltip.relict.handling_glove.use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.relict.handling_glove.throw").withStyle(ChatFormatting.GRAY));
    }

    private static final class Carry {
        final Mob mob;
        final InteractionHand hand;
        final ItemStack stack;
        final int slot;
        final double beeVerticalSpeed;
        int attackCooldown;
        int passiveTicks;
        final long pickedUpAt;

        Carry(ServerPlayer player, Mob mob, InteractionHand hand) {
            this.mob = mob;
            this.hand = hand;
            this.stack = player.getItemInHand(hand);
            this.slot = player.getInventory().selected;
            this.beeVerticalSpeed = beeVerticalSpeed(player);
            this.pickedUpAt = player.level().getGameTime();
        }

        boolean holdsOriginalGlove(ServerPlayer player) {
            return (hand != InteractionHand.MAIN_HAND || slot == player.getInventory().selected)
                    && stack == player.getItemInHand(hand) && isGlove(stack);
        }
    }

    private static boolean isGlove(ItemStack stack) {
        return stack.is(HistoricalUtilities.HANDLING_GLOVE.get());
    }

    public static boolean isCarriedPassenger(Entity carrier, Entity passenger) {
        if (!(carrier instanceof Player player) || !(passenger instanceof Mob) || passenger.getVehicle() != carrier) return false;
        if (carrier instanceof ServerPlayer serverPlayer) {
            Carry carry = CARRIED.get(serverPlayer);
            return carry != null && carry.mob == passenger;
        }
        return carrier.level().isClientSide && (isGlove(player.getMainHandItem()) || isGlove(player.getOffhandItem()));
    }

    public static Vec3 carryPosition(Entity carrier) {
        return carrier.position().add(0, carrier.getBbHeight() + CARRY_GAP, 0);
    }

    public static double beeVerticalSpeed(Player player) {
        return Math.clamp(player.getDeltaMovement().y * 0.45, -BEE_VERTICAL_LIMIT, BEE_VERTICAL_LIMIT);
    }

    public static boolean isBeeSupported(ServerPlayer player) {
        Carry carry = CARRIED.get(player);
        return carry != null && carry.mob instanceof Bee && carry.mob.isAlive()
                && carry.mob.getVehicle() == player && carry.holdsOriginalGlove(player)
                && usesCarryMotion(player) && (!player.onGround() || carry.beeVerticalSpeed > 0);
    }

    @SubscribeEvent
    public static void interactMob(PlayerInteractEvent.EntityInteractSpecific event) {
        InteractionResult result = interact(event.getEntity(), event.getHand(), event.getTarget());
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void interactMob(PlayerInteractEvent.EntityInteract event) {
        InteractionResult result = interact(event.getEntity(), event.getHand(), event.getTarget());
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void interactBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        InteractionResult result = useCarried(player, event.getHand());
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    private static InteractionResult interact(Player player, InteractionHand hand, Entity target) {
        if (!isGlove(player.getItemInHand(hand)) || player.isSpectator()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer && CARRIED.containsKey(serverPlayer)) {
            return useCarried(serverPlayer, hand);
        }
        if (!(target instanceof Mob mob) || !canLift(player, mob)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer && !capture(serverPlayer, hand, mob)) return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    private static boolean canLift(Player player, Mob mob) {
        return mob.isAlive() && !mob.isPassenger() && !mob.isVehicle() && !mob.isLeashed()
                && !player.isPassenger() && !player.isVehicle() && !player.isSpectator()
                && !(mob instanceof EnderDragon || mob instanceof WitherBoss || mob instanceof Warden
                        || mob instanceof MegaSpud || mob instanceof PinkWither || mob instanceof RedDragon)
                && !mob.isMultipartEntity() && mob.canChangeDimensions(player.level(), player.level())
                && mob.getBbWidth() <= MAX_WIDTH && mob.getBbHeight() <= MAX_HEIGHT
                && player.level() == mob.level();
    }

    public static boolean capture(ServerPlayer player, InteractionHand hand, Mob mob) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isGlove(stack) || CARRIED.containsKey(player) || !canLift(player, mob)) return false;
        Vec3 position = carryPosition(player);
        Vec3 attachment = mob.getVehicleAttachmentPoint(player);
        if (!spaceFor(mob, position.subtract(attachment))) {
            player.displayClientMessage(Component.translatable("message.relict.handling_glove.no_space"), true);
            return false;
        }
        Carry carry = new Carry(player, mob, hand);
        if (!mob.startRiding(player, true)) return false;
        CARRIED.put(player, carry);
        mob.getNavigation().stop();
        mob.setTarget(null);
        player.positionRider(mob);
        syncCarrier(player);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResult result = player instanceof ServerPlayer serverPlayer
                ? useCarried(serverPlayer, hand)
                : player.isVehicle() ? InteractionResult.SUCCESS : InteractionResult.PASS;
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    private static InteractionResult useCarried(ServerPlayer player, InteractionHand hand) {
        Carry carry = CARRIED.get(player);
        if (carry == null || carry.hand != hand || !carry.holdsOriginalGlove(player)) return InteractionResult.PASS;
        boolean throwing = player.isShiftKeyDown();
        if (release(player, carry, throwing, false) && throwing) spend(player, carry);
        return InteractionResult.CONSUME;
    }

    private static void spend(ServerPlayer player, Carry carry) {
        carry.stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(carry.hand));
        if (carry.stack.isEmpty() && CARRIED.get(player) == carry) release(player, carry, false, true);
    }

    private static boolean release(ServerPlayer player, Carry carry, boolean throwing, boolean forced) {
        Mob mob = carry.mob;
        if (mob.getVehicle() != player || mob.isRemoved()) {
            if (CARRIED.remove(player, carry)) syncCarrier(player);
            return false;
        }
        Vec3 direction = player.getLookAngle();
        Vec3 launch = player.getEyePosition().add(direction.scale(0.9)).add(0, 0.2, 0);
        Vec3 position = throwing && spaceFor(mob, launch) ? launch : safeReleasePos(player, mob);
        if (position == null && !forced) return false;
        mob.stopRiding();
        if (mob.getVehicle() == player) return false;
        CARRIED.remove(player, carry);
        if (position != null) mob.setPos(position);
        mob.fallDistance = 0;
        if (throwing) {
            mob.setDeltaMovement(direction.scale(THROW_SPEED).add(0, 0.15, 0));
            if (mob instanceof Sheep sheep && sheep.readyForShearing()) sheep.shear(SoundSource.PLAYERS);
        } else {
            mob.setDeltaMovement(Vec3.ZERO);
        }
        mob.hurtMarked = true;
        syncCarrier(player);
        return true;
    }

    private static void syncCarrier(ServerPlayer player) {
        // ServerEntity sends player-vehicle changes to tracking clients, excluding the player themself.
        if (player.connection != null) player.connection.send(new ClientboundSetPassengersPacket(player));
    }

    @Nullable
    private static Vec3 safeReleasePos(ServerPlayer player, Mob mob) {
        Vec3 playerPos = player.position();
        Vec3 horizontal = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z).normalize();
        Vec3 front = playerPos.add(horizontal.scale((player.getBbWidth() + mob.getBbWidth()) / 2 + 0.35));
        if (safeGround(mob, front)) return front;
        double clearance = (player.getBbWidth() + mob.getBbWidth()) / 2D;
        for (BlockPos pos : BlockPos.withinManhattan(BlockPos.containing(front), RELEASE_SEARCH, 2, RELEASE_SEARCH)) {
            Vec3 candidate = Vec3.atBottomCenterOf(pos);
            double dx = candidate.x - playerPos.x;
            double dz = candidate.z - playerPos.z;
            if (dx * dx + dz * dz < clearance * clearance) continue;
            if (safeGround(mob, candidate)) return candidate;
        }
        return spaceFor(mob, mob.position()) ? mob.position() : null;
    }

    private static boolean safeGround(Mob mob, Vec3 position) {
        if (!spaceFor(mob, position)) return false;
        Level level = mob.level();
        if (!level.getEntityCollisions(mob, mob.getBoundingBox().move(position.subtract(mob.position()))).isEmpty()) return false;
        BlockPos feet = BlockPos.containing(position);
        BlockPos floor = feet.below();
        BlockState state = level.getBlockState(floor);
        return level.getFluidState(feet).isEmpty() && state.isFaceSturdy(level, floor, Direction.UP)
                && !state.is(BlockTags.FIRE) && !level.getBlockState(feet).is(BlockTags.FIRE);
    }

    private static boolean spaceFor(Mob mob, Vec3 position) {
        Level level = mob.level();
        AABB box = mob.getBoundingBox().move(position.subtract(mob.position()));
        return level.getWorldBorder().isWithinBounds(box)
                && box.minY >= level.getMinBuildHeight() && box.maxY <= level.getMaxBuildHeight()
                && level.hasChunkAt(BlockPos.containing(box.minX, box.minY, box.minZ))
                && level.hasChunkAt(BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                && !level.getBlockCollisions(mob, box).iterator().hasNext();
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Carry carry = CARRIED.get(player);
        if (carry == null) return;
        if (!carry.mob.isAlive() || !player.isAlive() || player.isSpectator() || player.isPassenger()
                || carry.mob.level() != player.level() || carry.mob.getVehicle() != player || !carry.holdsOriginalGlove(player)
                || !spaceFor(carry.mob, carryPosition(player).subtract(carry.mob.getVehicleAttachmentPoint(player)))) {
            release(player, carry, false, true);
            return;
        }
        if (carry.attackCooldown > 0) carry.attackCooldown--;
        if (usePassivePower(player, carry) && ++carry.passiveTicks >= PASSIVE_WEAR_INTERVAL) {
            carry.passiveTicks = 0;
            spend(player, carry);
        }
    }

    private static boolean usePassivePower(ServerPlayer player, Carry carry) {
        Mob mob = carry.mob;
        if (mob instanceof MagmaCube) {
            boolean burning = player.isOnFire();
            if (burning) player.clearFire();
            return burning;
        }
        if (mob instanceof EnderMan) {
            if (player.getRandom().nextInt(ENDERMAN_CHANCE) != 0) return false;
            double x = player.getX() + (player.getRandom().nextDouble() - 0.5) * ENDERMAN_RANGE * 2;
            double z = player.getZ() + (player.getRandom().nextDouble() - 0.5) * ENDERMAN_RANGE * 2;
            Vec3 candidate = new Vec3(x, player.getY(), z);
            if (!spaceFor(mob, candidate.add(0, player.getBbHeight() + CARRY_GAP, 0))) return false;
            if (!player.randomTeleport(x, player.getY(), z, true)) return false;
            if (mob.getVehicle() == player) player.positionRider(mob);
            return true;
        }
        return applyCarryMotion(player, mob, carry.beeVerticalSpeed);
    }

    private static boolean usesCarryMotion(Player player) {
        return !player.getAbilities().flying && !player.isFallFlying() && !player.isInWaterOrBubble()
                && !player.isSpectator() && player.isAlive();
    }

    public static boolean applyCarryMotion(Player player, Mob mob, double beeSpeed) {
        if (!usesCarryMotion(player)) return false;
        double speed = player.getDeltaMovement().y;
        if (mob instanceof Chicken && !player.onGround() && speed < CHICKEN_FALL) {
            setVerticalMotion(player, CHICKEN_FALL);
        } else if (mob instanceof Spider && player.horizontalCollision && !player.isShiftKeyDown()) {
            setVerticalMotion(player, SPIDER_CLIMB);
        } else if (mob instanceof Bee && (!player.onGround() || beeSpeed > 0)) {
            setVerticalMotion(player, beeSpeed);
        } else if (mob instanceof Pig && hasPigCeiling(player, mob)) {
            setVerticalMotion(player, spaceFor(mob, mob.position().add(0, 0.22, 0)) ? 0.22 : -0.09);
        } else {
            return false;
        }
        return true;
    }

    private static boolean hasPigCeiling(Player player, Mob mob) {
        BlockPos head = BlockPos.containing(mob.getX(), mob.getBoundingBox().maxY, mob.getZ());
        for (int y = 1; y <= PIG_CEILING_RANGE; y++) {
            BlockPos pos = head.above(y);
            if (!player.level().getBlockState(pos).getCollisionShape(player.level(), pos).isEmpty()) return true;
        }
        return false;
    }

    private static void setVerticalMotion(Player player, double y) {
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, y, motion.z);
        player.fallDistance = 0;
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
        if (entity instanceof ServerPlayer player) tryAimedPower(player);
        return false;
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && tryAimedPower(player)) event.setCanceled(true);
    }

    private static boolean tryAimedPower(ServerPlayer player) {
        Carry carry = CARRIED.get(player);
        if (carry == null || !carry.holdsOriginalGlove(player) || !carry.mob.isAlive()
                || player.level().getGameTime() - carry.pickedUpAt <= 1) return false;
        Mob mob = carry.mob;
        boolean arrows = mob instanceof Skeleton || mob instanceof Stray;
        if (!arrows && !(mob instanceof Witch) && !(mob instanceof Chicken)) return false;
        if (carry.attackCooldown != 0) return true;
        if (mob instanceof Chicken) {
            if (player.onGround() || player.getAbilities().flying || player.isInWaterOrBubble()) return false;
            setVerticalMotion(player, CHICKEN_LIFT);
            player.hurtMarked = true;
        } else {
            if (!shoot(player, mob, arrows)) return true;
        }
        carry.attackCooldown = ATTACK_COOLDOWN;
        spend(player, carry);
        return true;
    }

    private static boolean shoot(ServerPlayer player, Mob mob, boolean arrows) {
        ServerLevel level = player.serverLevel();
        Vec3 aim = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(aim.scale(0.9));
        if (!level.getBlockState(BlockPos.containing(origin)).getCollisionShape(level, BlockPos.containing(origin)).isEmpty()) {
            return false;
        }
        Projectile projectile;
        if (arrows) {
            ItemStack ammunition = new ItemStack(mob instanceof Stray ? Items.TIPPED_ARROW : Items.ARROW);
            if (mob instanceof Stray) ammunition.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.SLOWNESS));
            Arrow arrow = new Arrow(level, player, ammunition, null);
            arrow.pickup = Arrow.Pickup.DISALLOWED;
            projectile = arrow;
        } else {
            ThrownPotion potion = new ThrownPotion(level, player);
            potion.setItem(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HARMING));
            projectile = potion;
        }
        projectile.setPos(origin);
        projectile.shoot(aim.x, aim.y, aim.z, arrows ? 1.6F : 0.75F, 0);
        if (!level.addFreshEntity(projectile)) return false;
        level.playSound(null, mob, arrows ? SoundEvents.SKELETON_SHOOT : SoundEvents.WITCH_THROW, SoundSource.PLAYERS, 1, 1);
        return true;
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Carry carry = CARRIED.get(player);
        if (carry != null && carry.mob instanceof MagmaCube && carry.holdsOriginalGlove(player)
                && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
            if (++carry.passiveTicks >= PASSIVE_WEAR_INTERVAL) {
                carry.passiveTicks = 0;
                spend(player, carry);
            }
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Carry carry = CARRIED.get(player);
        if (carry != null && carry.holdsOriginalGlove(player)
                && (carry.mob instanceof Chicken || carry.mob instanceof Bee)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void dying(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) releasePlayer(player);
        else if (event.getEntity().getVehicle() instanceof ServerPlayer carrier) releasePlayer(carrier);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void changingDimension(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) releasePlayer(player);
        else if (event.getEntity().getVehicle() instanceof ServerPlayer carrier) releasePlayer(carrier);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) releasePlayer(player);
    }

    @SubscribeEvent
    public static void leaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) releasePlayer(player);
        else if (event.getEntity().getVehicle() instanceof ServerPlayer carrier) releasePlayer(carrier);
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        for (ServerPlayer player : List.copyOf(CARRIED.keySet())) {
            if (player.server == event.getServer()) releasePlayer(player);
        }
    }

    private static void releasePlayer(ServerPlayer player) {
        Carry carry = CARRIED.get(player);
        if (carry != null) release(player, carry, false, true);
    }
}
