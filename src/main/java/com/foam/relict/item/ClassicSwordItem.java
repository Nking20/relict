package com.foam.relict.item;

import com.foam.relict.RelictMod;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Independent PRIM sword stance; never grants the modern SHIELD_BLOCK ability. */
@EventBusSubscriber(modid = RelictMod.MODID)
public class ClassicSwordItem extends SwordItem {
    public ClassicSwordItem(Tier tier, Properties properties) { super(tier, properties); }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BLOCK; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
    @SubscribeEvent public static void blockDamage(LivingIncomingDamageEvent event) {
        var user=event.getEntity();var source=event.getSource();
        if (!user.isUsingItem() || !(user.getUseItem().getItem() instanceof ClassicSwordItem)
                || Nostalgia.isGuarding(user)
                || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel()>0) return;
        var from=source.getSourcePosition();
        if (from==null) return; // Fire, drowning, falls and other non-directional damage.
        var toward=from.subtract(user.position()).multiply(1,0,1).normalize();
        var facing=user.getViewVector(1).multiply(1,0,1).normalize();
        if (toward.dot(facing)>0) event.setAmount(event.getAmount()*0.5F);
    }
}
