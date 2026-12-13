package com.foam.relict.client;

import com.foam.relict.world.OldWorldKeys;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Release-1.0-style flat dropped icons, without changing item entities or other dimensions. */
public final class OldWorldItemEntityRenderer extends EntityRenderer<ItemEntity> {
    private final ItemEntityRenderer vanilla;
    private final ItemRenderer items;
    private final RandomSource random = RandomSource.create(187L);

    public OldWorldItemEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        vanilla = new ItemEntityRenderer(context);
        items = context.getItemRenderer();
        shadowRadius = 0.15F;
        shadowStrength = 0.75F;
    }

    @Override
    public ResourceLocation getTextureLocation(ItemEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(ItemEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        if (!entity.level().dimension().equals(OldWorldKeys.OLD_WORLD)) {
            vanilla.render(entity, yaw, partialTick, pose, buffer, light);
            return;
        }
        ItemStack stack = entity.getItem();
        BakedModel model = items.getModel(stack, entity.level(), null, entity.getId());
        // Cubic blocks and special built-in renderers must not be flattened into a missing/incorrect sprite.
        if (model.isGui3d() || model.isCustomRenderer()) {
            vanilla.render(entity, yaw, partialTick, pose, buffer, light);
            return;
        }
        List<BakedQuad> fronts = new ArrayList<>();
        for (BakedModel pass : model.getRenderPasses(stack, false)) {
            for (Direction side : new Direction[]{null, Direction.SOUTH}) {
                random.setSeed(42L);
                for (BakedQuad quad : pass.getQuads(null, side, random)) {
                    if (quad.getDirection() == Direction.SOUTH) {
                        fronts.add(quad);
                    }
                }
            }
        }
        if (fronts.isEmpty()) {
            vanilla.render(entity, yaw, partialTick, pose, buffer, light);
            return;
        }
        float bob = Mth.sin((entity.getAge() + partialTick) / 10.0F + entity.bobOffs) * 0.1F + 0.1F;
        pose.pushPose();
        pose.translate(0, bob + 0.25F, 0);
        // Classic icons turn around Y only, rather than spinning/extruding like modern dropped items.
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - Minecraft.getInstance().gameRenderer.getMainCamera().getYRot()));
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        var vertices = ItemRenderer.getFoilBufferDirect(buffer,
                RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS), true, stack.hasFoil());
        random.setSeed(187L);
        for (int i = 0; i < classicCopyCount(stack.getCount()); i++) {
            pose.pushPose();
            if (i > 0) {
                pose.translate((random.nextFloat() * 2 - 1) * 0.3F,
                        (random.nextFloat() * 2 - 1) * 0.3F, (random.nextFloat() * 2 - 1) * 0.3F);
            }
            // Front quads retain every layer, item tint and enchantment foil, but have no extruded side faces.
            items.renderQuadList(pose, vertices, fronts, stack, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    static int classicCopyCount(int count) {
        return count > 20 ? 4 : count > 5 ? 3 : count > 1 ? 2 : 1;
    }
}
