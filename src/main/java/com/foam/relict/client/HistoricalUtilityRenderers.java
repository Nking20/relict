package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.history.utility.HandlingGlove;
import com.foam.relict.history.utility.HistoricalUtilities;
import com.foam.relict.history.utility.SurvivalScatterArrow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HistoricalUtilityRenderers {
    private HistoricalUtilityRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HistoricalUtilities.ICE_BOMB_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(HistoricalUtilities.SCATTER_ARROW.get(), ScatterArrowRenderer::new);
        event.registerBlockEntityRenderer(TechnicalRelics.END_PORTAL_ENTITY.get(), TheEndPortalRenderer::new);
        event.registerBlockEntityRenderer(TechnicalRelics.GATEWAY_ENTITY.get(), context -> new TheEndPortalRenderer<>(context) {
            @Override protected float getOffsetUp() { return 1.0F; }
            @Override protected float getOffsetDown() { return 0.0F; }
            @Override protected RenderType renderType() { return RenderType.endGateway(); }
        });
    }

    private static final class ScatterArrowRenderer extends ArrowRenderer<SurvivalScatterArrow> {
        private static final ResourceLocation SCATTER_TEXTURE = HistoricalUtilities.id("textures/entity/projectiles/survival_scatter_arrow.png");
        private static final ResourceLocation BOW_TEXTURE = HistoricalUtilities.id("textures/entity/projectiles/survival_skeleton_arrow.png");

        private ScatterArrowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(SurvivalScatterArrow arrow) {
            return arrow.isDeathScatter() ? SCATTER_TEXTURE : BOW_TEXTURE;
        }
    }

    @EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
    public static final class Movement {
        private static Mob passenger;
        private static double beeSpeed;

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            var player = Minecraft.getInstance().player;
            if (player == null || !(player.getFirstPassenger() instanceof Mob mob)
                    || !HandlingGlove.isCarriedPassenger(player, mob)) {
                passenger = null;
                return;
            }
            if (passenger != mob) {
                passenger = mob;
                beeSpeed = HandlingGlove.beeVerticalSpeed(player);
            }
            HandlingGlove.applyCarryMotion(player, mob, beeSpeed);
        }
    }
}
