package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.restoration.RestorationContent;
import com.foam.relict.restoration.RestorationContent.GiftChestEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HolidayChestRenderers {
    private HolidayChestRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RestorationContent.GIFT_ENTITY.get(), GiftRenderer::new);
    }

    @SubscribeEvent
    public static void items(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    var client = Minecraft.getInstance();
                    var dispatcher = client.getBlockEntityRenderDispatcher();
                    renderer = new BlockEntityWithoutLevelRenderer(dispatcher, client.getEntityModels()) {
                        private final GiftChestEntity red = new GiftChestEntity(BlockPos.ZERO,
                                RestorationContent.RED_GIFT.get().defaultBlockState());

                        @Override
                        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                                 MultiBufferSource buffer, int light, int overlay) {
                            dispatcher.renderItem(red, pose, buffer, light, overlay);
                        }
                    };
                }
                return renderer;
            }
        }, RestorationContent.RED_GIFT.get().asItem());
    }

    private static final class GiftRenderer extends ChestRenderer<GiftChestEntity> {
        private GiftRenderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected Material getMaterial(GiftChestEntity entity, ChestType type) {
            return Sheets.chooseMaterial(entity, type, true);
        }
    }
}
