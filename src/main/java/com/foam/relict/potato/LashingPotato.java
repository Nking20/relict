package com.foam.relict.potato;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class LashingPotato extends Item {
    public LashingPotato(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canUse(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel server) {
            if (cutLine(server, player)) return InteractionResultHolder.consume(stack);

            var hook = new LashingPotatoHook(PotatoAdventure.LASHING_HOOK.get(), server);
            hook.launch(player, hand, stack);
            if (!server.addFreshEntity(hook)) return InteractionResultHolder.fail(stack);
            player.setData(PotatoAdventure.ACTIVE_LASH.get(), hook.getId());
            server.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW,
                    SoundSource.PLAYERS, 0.7F, 0.8F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var player = context.getPlayer();
        if (context.getLevel() instanceof ServerLevel server && player != null
                && cutLine(server, player)) return InteractionResult.CONSUME;
        return InteractionResult.PASS;
    }

    private boolean cutLine(ServerLevel level, Player player) {
        int activeId = player.getData(PotatoAdventure.ACTIVE_LASH.get());
        if (!(level.getEntity(activeId) instanceof LashingPotatoHook active) || active.isRemoved()
                || active.getOwner() != player) return false;

        active.retract(player, true);
        player.getCooldowns().addCooldown(this, 6);
        return true;
    }

    static boolean canUse(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && !player.isFallFlying();
    }
}
