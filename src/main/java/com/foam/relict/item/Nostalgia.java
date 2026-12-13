package com.foam.relict.item;

import com.foam.relict.RelictMod;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class Nostalgia {
    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT, id("nostalgia"));
    public static final TagKey<Item> WEAPONS = ItemTags.create(id("nostalgia_weapons"));
    public static final int GUARD_DURATION = 72000;

    private Nostalgia() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }

    public static int level(RegistryAccess registries, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return registries.registryOrThrow(Registries.ENCHANTMENT).getHolder(KEY)
                .map(enchantment -> Math.min(2, EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack))).orElse(0);
    }

    public static int activeLevel(LivingEntity owner, ItemStack stack) {
        return owner.level().dimension().equals(OldWorldKeys.OLD_WORLD) ? level(owner.registryAccess(), stack) : 0;
    }

    public static boolean canGuard(LivingEntity owner, ItemStack stack) {
        return owner instanceof Player && stack.is(ItemTags.SWORDS) && activeLevel(owner, stack) > 0;
    }

    public static boolean isGuarding(LivingEntity entity) {
        return entity.isUsingItem() && canGuard(entity, entity.getUseItem());
    }

    @SubscribeEvent
    public static void startGuard(PlayerInteractEvent.RightClickItem event) {
        var player = event.getEntity();
        var stack = event.getItemStack();
        if (player.isSpectator() || player.isUsingItem() || player.getCooldowns().isOnCooldown(stack.getItem())
                || !canGuard(player, stack)) return;
        player.startUsingItem(event.getHand());
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void endGuard(PlayerEvent.PlayerChangedDimensionEvent event) {
        var player = event.getEntity();
        if (event.getFrom().equals(OldWorldKeys.OLD_WORLD) && player.isUsingItem()
                && player.getUseItem().is(ItemTags.SWORDS) && level(player.registryAccess(), player.getUseItem()) > 0) {
            player.stopUsingItem();
        }
    }

    @SubscribeEvent
    public static void guardDamage(LivingIncomingDamageEvent event) {
        var user = event.getEntity();
        if (!isGuarding(user) || !canBlock(event.getSource())) return;
        event.setAmount(event.getAmount() * (1F - 0.25F * activeLevel(user, user.getUseItem())));
    }

    private static boolean canBlock(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_SHIELD)) return false;
        return source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)
                || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || source.is(DamageTypes.STING);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void disableShieldOverlap(LivingShieldBlockEvent event) {
        if (isGuarding(event.getEntity())) event.setBlocked(false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void armorProtection(LivingDamageEvent.Pre event) {
        var owner = event.getEntity();
        if (!owner.level().dimension().equals(OldWorldKeys.OLD_WORLD)) return;
        int total = 0;
        for (var armor : owner.getArmorSlots()) total += level(owner.registryAccess(), armor);
        if (total != 0) event.setNewDamage(event.getNewDamage() * (1F - 0.01F * total));
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var player = event.getEntity();
        if (player == null) return;
        var enchantment = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(KEY);
        if (enchantment.isPresent() && EnchantmentHelper.getEnchantmentsForCrafting(event.getItemStack())
                .getLevel(enchantment.get()) > 0) {
            event.getToolTip().add(Component.translatable("enchantment.relict.nostalgia.desc")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
