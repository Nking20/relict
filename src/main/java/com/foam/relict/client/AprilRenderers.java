package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.april.AprilContent;
import com.foam.relict.april.DiamondChicken;
import com.foam.relict.april.LoveGolem;
import com.foam.relict.april.LoveArrow;
import com.foam.relict.april.ObsidianBoat;
import com.foam.relict.april.PinkWither;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class AprilRenderers {
    private static final ResourceLocation PINK_TEXTURE = AprilContent.id("textures/entity/pink_wither.png");
    private static final ResourceLocation GOLEM_TEXTURE = AprilContent.id("textures/entity/love_golem.png");
    private static final ResourceLocation BOAT_TEXTURE = AprilContent.id("textures/entity/obsidian_boat.png");
    private static final ResourceLocation OBSIDIAN_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/obsidian.png");

    private AprilRenderers() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AprilContent.PINK_WITHER.get(), PinkRenderer::new);
        event.registerEntityRenderer(AprilContent.DIAMOND_CHICKEN.get(), ChickenRenderer::new);
        event.registerEntityRenderer(AprilContent.LOVE_GOLEM.get(), GolemRenderer::new);
        event.registerEntityRenderer(AprilContent.LOVE_ARROW.get(), context -> new ArrowRenderer<LoveArrow>(context) {
            private final ResourceLocation original = AprilContent.id("textures/entity/love_arrow.png");
            private final ResourceLocation fallback = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/spectral_arrow.png");

            @Override public ResourceLocation getTextureLocation(LoveArrow arrow) {
                return Minecraft.getInstance().getResourceManager().getResource(original).isPresent() ? original : fallback;
            }
        });
        event.registerEntityRenderer(AprilContent.OBSIDIAN_BOAT.get(), BoatRenderer::new);
    }

    private static final class PinkRenderer extends MobRenderer<PinkWither, PinkModel> {
        PinkRenderer(EntityRendererProvider.Context context) {
            super(context, new PinkModel(context.bakeLayer(ModelLayers.WITHER)), 0.5F);
        }

        @Override
        protected void scale(PinkWither mob, PoseStack pose, float partialTick) {
            pose.scale(2.0F, 2.0F, 2.0F);
        }

        @Override
        public ResourceLocation getTextureLocation(PinkWither mob) {
            return PINK_TEXTURE;
        }
    }

    private static final class PinkModel extends HierarchicalModel<PinkWither> {
        private final ModelPart root;
        private final ModelPart center;
        private final ModelPart right;
        private final ModelPart left;
        private final ModelPart ribs;
        private final ModelPart tail;

        PinkModel(ModelPart root) {
            this.root = root;
            center = root.getChild("center_head");
            right = root.getChild("right_head");
            left = root.getChild("left_head");
            ribs = root.getChild("ribcage");
            tail = root.getChild("tail");
        }

        @Override
        public ModelPart root() { return root; }

        @Override
        public void setupAnim(PinkWither mob, float walk, float amount, float age, float yaw, float pitch) {
            right.visible = mob.heads() >= 2;
            left.visible = mob.heads() >= 3;
            center.yRot = yaw * Mth.DEG_TO_RAD;
            center.xRot = pitch * Mth.DEG_TO_RAD;
            right.yRot = center.yRot + Mth.sin(age * 0.11F) * 0.24F;
            left.yRot = center.yRot - Mth.sin(age * 0.13F) * 0.24F;
            right.xRot = left.xRot = center.xRot * 0.5F;
            ribs.xRot = 0.10F + Mth.cos(age * 0.12F) * 0.06F;
            tail.xRot = 0.17F + Mth.cos(age * 0.12F) * 0.14F;
            tail.y = 6.9F + Mth.cos(ribs.xRot) * 10.0F;
            tail.z = -0.5F + Mth.sin(ribs.xRot) * 10.0F;
        }
    }

    private static final class ChickenRenderer extends MobRenderer<DiamondChicken, ChickenModel<DiamondChicken>> {
        ChickenRenderer(EntityRendererProvider.Context context) {
            super(context, new ChickenModel<>(context.bakeLayer(ModelLayers.CHICKEN)) {
                @Override
                public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay, int color) {
                    super.renderToBuffer(pose, vertices, light, overlay, FastColor.ARGB32.multiply(color, 0xff50d9ed));
                }
            }, 0.3F);
        }

        @Override
        protected float getBob(DiamondChicken chicken, float partial) {
            float flap = Mth.lerp(partial, chicken.oFlap, chicken.flap);
            float speed = Mth.lerp(partial, chicken.oFlapSpeed, chicken.flapSpeed);
            return (Mth.sin(flap) + 1.0F) * speed;
        }

        @Override
        public ResourceLocation getTextureLocation(DiamondChicken mob) {
            return ResourceLocation.withDefaultNamespace("textures/entity/chicken.png");
        }
    }

    private static final class GolemRenderer extends MobRenderer<LoveGolem, IronGolemModel<LoveGolem>> {
        GolemRenderer(EntityRendererProvider.Context context) {
            super(context, new IronGolemModel<>(context.bakeLayer(ModelLayers.IRON_GOLEM)), 0.7F);
        }

        @Override
        public ResourceLocation getTextureLocation(LoveGolem mob) {
            return GOLEM_TEXTURE;
        }
    }

    private static final class BoatRenderer extends EntityRenderer<ObsidianBoat> {
        private final ModelPart hull;

        BoatRenderer(EntityRendererProvider.Context context) {
            super(context);
            hull = context.bakeLayer(AdditionRenderers.BOAT_LAYER);
            shadowRadius = 0.5F;
        }

        @Override
        public ResourceLocation getTextureLocation(ObsidianBoat boat) {
            return Minecraft.getInstance().getResourceManager().getResource(BOAT_TEXTURE).isPresent()
                    ? BOAT_TEXTURE : OBSIDIAN_TEXTURE;
        }

        @Override
        public void render(ObsidianBoat boat, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0, 0.375, 0);
            pose.mulPose(Axis.YP.rotationDegrees(90 - yaw));
            float hurt = boat.getHurtTime() - partial;
            if (hurt > 0) pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt) * hurt
                    * Math.max(0, boat.getDamage() - partial) / 10 * boat.getHurtDir()));
            var texture = getTextureLocation(boat);
            if (texture.equals(BOAT_TEXTURE)) {
                pose.scale(-1, -1, 1);
                hull.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY);
            } else {
                obsidianSlab(pose, buffers, light, -0.69, -0.24, -0.5, 1.38F, 0.18F, 1.0F);
                obsidianSlab(pose, buffers, light, -0.72, -0.14, -0.58, 0.12F, 0.34F, 1.16F);
                obsidianSlab(pose, buffers, light, 0.60, -0.14, -0.58, 0.12F, 0.34F, 1.16F);
                obsidianSlab(pose, buffers, light, -0.60, -0.14, -0.58, 1.20F, 0.34F, 0.12F);
                obsidianSlab(pose, buffers, light, -0.60, -0.14, 0.46, 1.20F, 0.34F, 0.12F);
            }
            pose.popPose();
            super.render(boat, yaw, partial, pose, buffers, light);
        }

        private static void obsidianSlab(PoseStack pose, MultiBufferSource buffers, int light,
                                         double x, double y, double z, float width, float height, float depth) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.scale(width, height, depth);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    Blocks.OBSIDIAN.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
