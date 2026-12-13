package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.potato.PotatoAdventure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class LashingPotatoInput {
    private static LocalPlayer handledPlayer;

    private LashingPotatoInput() {}

    @SubscribeEvent public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (!event.isUseItem() || player == null
                || !player.getItemInHand(event.getHand()).is(PotatoAdventure.LASHING_POTATO.get())) return;
        if (handledPlayer == player) {
            event.setSwingHand(false);
            event.setCanceled(true);
        } else {
            handledPlayer = player;
        }
    }

    @SubscribeEvent public static void releaseMouse(InputEvent.MouseButton.Post event) {
        if (event.getAction() == GLFW.GLFW_RELEASE && Minecraft.getInstance().options.keyUse.matchesMouse(event.getButton())) {
            handledPlayer = null;
        }
    }

    @SubscribeEvent public static void releaseKey(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_RELEASE
                && Minecraft.getInstance().options.keyUse.matches(event.getKey(), event.getScanCode())) {
            handledPlayer = null;
        }
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Pre event) {
        if (handledPlayer != null && !Minecraft.getInstance().options.keyUse.isDown()) handledPlayer = null;
    }
}
