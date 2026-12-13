package com.foam.relict.prim;

import com.foam.relict.RelictMod;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class QuiverAmmo {
    private QuiverAmmo() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void select(LivingGetProjectileEvent event) {
        ItemStack weapon = event.getProjectileWeaponItemStack();
        if (!(event.getEntity() instanceof Player player) || player.hasInfiniteMaterials()
                || (!weapon.is(Items.BOW) && !weapon.is(Items.CROSSBOW))) return;

        ItemStack vanillaAmmo = event.getProjectileItemStack();
        // Keep explicitly held ammo and special-ammo integrations.
        if (!vanillaAmmo.isEmpty() && (vanillaAmmo == player.getOffhandItem()
                || !ClassicQuiverItem.isPlainArrow(vanillaAmmo))) return;

        if (!find(player).isEmpty()) {
            ItemStack request = new ItemStack(Items.ARROW);
            // The vanilla draw hook removes this marker before creating a real projectile.
            request.set(PrimContent.QUIVER_ARROWS.get(), 1);
            event.setProjectileItemStack(request);
        }
    }

    public static boolean isRequest(ItemStack stack) {
        return stack.is(Items.ARROW) && stack.has(PrimContent.QUIVER_ARROWS.get());
    }

    public static ItemStack find(Player player) {
        Inventory inventory = player.getInventory();
        ItemStack offhand = inventory.getItem(Inventory.SLOT_OFFHAND);
        if (isAvailable(player, offhand)) return offhand;
        for (ItemStack stack : inventory.items) {
            if (isAvailable(player, stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static boolean isAvailable(Player player, ItemStack stack) {
        return stack.is(PrimContent.QUIVER_ITEM.get()) && stack.getCount() == 1
                && ClassicQuiverItem.arrows(stack) > 0
                && !(player.containerMenu instanceof ClassicQuiverMenu menu && menu.locks(stack));
    }

    public static void commit(Player player, ItemStack quiver, int remaining) {
        ClassicQuiverItem.setArrows(quiver, remaining);
        player.getInventory().setChanged();
    }
}
