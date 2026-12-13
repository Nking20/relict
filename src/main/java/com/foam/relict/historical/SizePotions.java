package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class SizePotions {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, RelictMod.MODID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, RelictMod.MODID);
    public static final DeferredHolder<MobEffect, MobEffect> SMALL = EFFECTS.register("small", () ->
            new SizeEffect(0x8C5BBD).addAttributeModifier(Attributes.SCALE, CraftmineGear.id("small"),
                    -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> BIG = EFFECTS.register("big", () ->
            new SizeEffect(0x9AAC50).addAttributeModifier(Attributes.SCALE, CraftmineGear.id("big"),
                    .6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, CraftmineGear.id("big_resistance"),
                            .15, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<Potion, Potion> SMALL_POTION = POTIONS.register("small", () ->
            new Potion("relict_small", new MobEffectInstance(SMALL, 20 * 90)));
    public static final DeferredHolder<Potion, Potion> BIG_POTION = POTIONS.register("big", () ->
            new Potion("relict_big", new MobEffectInstance(BIG, 20 * 90)));

    private SizePotions() {}

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
        POTIONS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
                event.accept(PotionContents.createItemStack(Items.POTION, SMALL_POTION));
                event.accept(PotionContents.createItemStack(Items.POTION, BIG_POTION));
            }
        });
    }

    @SubscribeEvent public static void brew(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, Items.RABBIT_HIDE, SMALL_POTION);
        event.getBuilder().addMix(Potions.AWKWARD, Items.EXPERIENCE_BOTTLE, BIG_POTION);
    }

    @SubscribeEvent public static void replaceOpposite(MobEffectEvent.Added event) {
        var entity = event.getEntity();
        if (entity.level().isClientSide) return;
        var effect = event.getEffectInstance().getEffect();
        if (effect.is(SMALL.getKey())) entity.removeEffect(BIG);
        else if (effect.is(BIG.getKey())) entity.removeEffect(SMALL);
    }

    @SubscribeEvent public static void waitForClearance(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() == null || !event.getEffectInstance().getEffect().is(SMALL.getKey())
                || event.getEntity().level().isClientSide) return;
        if (!hasRoomToGrow(event.getEntity(), 2)) event.setCanceled(true);
    }

    @SubscribeEvent public static void rejectBlockedGrowth(MobEffectEvent.Applicable event) {
        var entity = event.getEntity();
        if (entity.level().isClientSide || !event.getEffectInstance().getEffect().is(BIG.getKey())
                || entity.hasEffect(BIG)) return;
        if (!hasRoomToGrow(entity, entity.hasEffect(SMALL) ? 3.2 : 1.6)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static boolean hasRoomToGrow(LivingEntity entity, double ratio) {
        double halfWidth = entity.getBbWidth() * ratio * .5;
        var feet = entity.position();
        var enlarged = new AABB(feet.x - halfWidth, feet.y, feet.z - halfWidth,
                feet.x + halfWidth, feet.y + entity.getBbHeight() * ratio, feet.z + halfWidth);
        return entity.level().noCollision(entity, enlarged);
    }

    private static final class SizeEffect extends MobEffect {
        private SizeEffect(int color) { super(MobEffectCategory.BENEFICIAL, color); }
    }
}
