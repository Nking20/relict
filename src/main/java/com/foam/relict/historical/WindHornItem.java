package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class WindHornItem extends Item {
    private static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "wind_horn_immune"));

    WindHornItem(Properties properties) { super(properties); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel server) {
            for (var mob : server.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(5),
                    mob -> mob.isAlive() && mob instanceof Enemy && !(mob instanceof HistoricalMobs.LivingPigman)
                            && (!(mob instanceof NeutralMob) || mob.getTarget() == player)
                            && !mob.getType().is(IMMUNE) && mob.distanceToSqr(player) <= 25
                            && player.hasLineOfSight(mob))) {
                mob.knockback(1.65, player.getX() - mob.getX(), player.getZ() - mob.getZ());
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0), player);
            }
            var position = player.position();
            server.sendParticles(ParticleTypes.CLOUD, position.x, position.y + .7, position.z, 18, .8, .15, .8, .12);
            server.playSound(null, player.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.getFirst().value(),
                    SoundSource.PLAYERS, .8F, .8F);
            player.getCooldowns().addCooldown(this, 20 * 8);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
