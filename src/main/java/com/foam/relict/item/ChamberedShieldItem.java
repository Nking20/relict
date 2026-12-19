package com.foam.relict.item;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class ChamberedShieldItem extends Item {
    public ChamberedShieldItem(Properties properties) {
        super(properties);
    }

    @SubscribeEvent
    public static void reduceDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity().getOffhandItem().is(ModItems.IRON_SHIELD.get())) {
            event.setNewDamage(event.getNewDamage() * 0.8F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.relict.iron_shield.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
