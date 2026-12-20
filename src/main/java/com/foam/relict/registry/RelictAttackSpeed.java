package com.foam.relict.registry;

import com.foam.relict.RelictMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

@EventBusSubscriber(modid=RelictMod.MODID)
public final class RelictAttackSpeed {
    private static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"tool_attack_speed");

    private RelictAttackSpeed() {}

    @SubscribeEvent
    public static void normalize(ItemAttributeModifierEvent event) {
        var stack=event.getItemStack();
        if(!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(RelictMod.MODID))return;
        var prototype=stack.getItem().components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
        if(prototype.modifiers().stream().noneMatch(RelictAttackSpeed::mainHandSpeed)
                && event.getModifiers().stream().noneMatch(RelictAttackSpeed::mainHandSpeed))return;
        event.removeIf(RelictAttackSpeed::mainHandSpeed);
        event.addModifier(Attributes.ATTACK_SPEED,new AttributeModifier(ID,16,AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND);
    }

    private static boolean mainHandSpeed(ItemAttributeModifiers.Entry e) {
        return e.attribute().equals(Attributes.ATTACK_SPEED) && e.slot().test(EquipmentSlot.MAINHAND);
    }
}
