package com.foam.relict.mixin;

import com.foam.relict.prim.ClassicQuiverItem;
import com.foam.relict.prim.QuiverAmmo;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ProjectileWeaponItem.class)
abstract class ProjectileWeaponItemMixin {
    @WrapMethod(method = "draw")
    private static List<ItemStack> relict$drawFromQuiver(ItemStack weapon, ItemStack ammo, LivingEntity shooter,
                                                       Operation<List<ItemStack>> original) {
        if (!(shooter instanceof Player player) || !QuiverAmmo.isRequest(ammo)) {
            return original.call(weapon, ammo, shooter);
        }

        ItemStack quiver = QuiverAmmo.find(player);
        if (quiver.isEmpty()) return List.of();
        int count = ClassicQuiverItem.arrows(quiver);
        ItemStack loose = new ItemStack(Items.ARROW, count);
        // The original handles Infinity, enchantments and intangible extra projectiles.
        List<ItemStack> projectiles = original.call(weapon, loose, shooter);
        if (shooter.level() instanceof ServerLevel && !projectiles.isEmpty() && loose.getCount() != count) {
            QuiverAmmo.commit(player, quiver, loose.getCount());
        }
        return projectiles;
    }
}
