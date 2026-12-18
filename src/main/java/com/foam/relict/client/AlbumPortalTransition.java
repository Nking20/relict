package com.foam.relict.client;

import com.foam.relict.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "relict", value = Dist.CLIENT)
public final class AlbumPortalTransition {
    private static LocalPlayer arrivingPlayer;

    private AlbumPortalTransition() {}

    public static boolean usesAlbumTexture(LocalPlayer player) {
        if (player == null) return false;
        var portal = player.portalProcess;
        return portal == null ? player == arrivingPlayer : portal.isSamePortal(ModBlocks.ALBUM_PORTAL.get());
    }

    @SubscribeEvent
    public static void copyOverlayOnArrival(ClientPlayerNetworkEvent.Clone event) {
        LocalPlayer previous = event.getOldPlayer();
        LocalPlayer current = event.getNewPlayer();
        boolean crossing = previous.level() != current.level();
        boolean fading = previous.spinningEffectIntensity > 0 || previous.oSpinningEffectIntensity > 0;
        // Vanilla copies both intensities later in the respawn handler, but loses the portal identity.
        arrivingPlayer = crossing && fading && usesAlbumTexture(previous) ? current : null;
    }

    @SubscribeEvent
    public static void clearFinishedFade(ClientTickEvent.Post event) {
        var player = arrivingPlayer;
        if (player != null && (player != Minecraft.getInstance().player || player.portalProcess != null
                || player.spinningEffectIntensity <= 0 && player.oSpinningEffectIntensity <= 0)) {
            arrivingPlayer = null;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        arrivingPlayer = null;
    }
}
