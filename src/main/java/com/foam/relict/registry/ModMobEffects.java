package com.foam.relict.registry;

import com.foam.relict.RelictMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Historical apple effects, isolated from vanilla foods and potions. */
public final class ModMobEffects {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, RelictMod.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> CLASSIC_REGENERATION =
            EFFECTS.register("classic_regeneration", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 13458603) {
                @Override
                public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
                    // Minecraft 1.0 abg: 25 >> amplifier, not the modern 50.
                    int interval = 25 >> amplifier;
                    return interval <= 0 || duration % interval == 0;
                }

                @Override
                public boolean applyEffectTick(LivingEntity entity, int amplifier) {
                    // A later god apple must not stack two independent regeneration pulses.
                    var modern = entity.getEffect(MobEffects.REGENERATION);
                    if ((modern == null || modern.getAmplifier() == 0) && entity.getHealth() < entity.getMaxHealth()) {
                        entity.heal(1.0F);
                    }
                    return true;
                }
            });

    public static final DeferredHolder<MobEffect, MobEffect> CLASSIC_ABSORPTION =
            EFFECTS.register("classic_absorption", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 2445989) {
                @Override
                public void onEffectStarted(LivingEntity entity, int amplifier) {
                    super.onEffectStarted(entity, amplifier);
                    refill(entity, amplifier);
                }

                @Override
                public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
                    // 13w25a checks remaining duration AFTER its decrement. Modern
                    // effect callbacks run before decrement, hence the one-tick offset.
                    return duration > 1 && (duration - 1) % 600 == 0;
                }

                @Override
                public boolean applyEffectTick(LivingEntity entity, int amplifier) {
                    refill(entity, amplifier);
                    // Keep the timer even at zero hearts so the historical refill can occur.
                    return true;
                }

                private void refill(LivingEntity entity, int amplifier) {
                    entity.setAbsorptionAmount(Math.max(entity.getAbsorptionAmount(), 4.0F * (amplifier + 1)));
                }
            }.addAttributeModifier(Attributes.MAX_ABSORPTION,
                    ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "classic_absorption"),
                    4.0, AttributeModifier.Operation.ADD_VALUE));

    private ModMobEffects() {}

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
    }
}
