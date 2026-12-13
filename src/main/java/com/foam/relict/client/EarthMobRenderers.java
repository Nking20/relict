package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.client.EarthMobAssets.Mesh;
import com.foam.relict.client.EarthMobAssets.Motion;
import com.foam.relict.earth.EarthMobs;
import com.foam.relict.earth.MelonGolem;
import com.foam.relict.earth.MelonSeed;
import com.foam.relict.earth.SkeletonWolf;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.SnowGolemModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class EarthMobRenderers {
    private EarthMobRenderers() {}

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) EarthMobAssets::reload);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EarthMobs.SKELETON_WOLF.get(), EarthMobRenderers::wolf);
        event.registerEntityRenderer(EarthMobs.MELON_GOLEM.get(), EarthMobRenderers::golem);
        event.registerEntityRenderer(EarthMobs.MELON_SEED.get(), SeedRenderer::new);
    }

    private static MobRenderer<SkeletonWolf, EarthModel<SkeletonWolf>> wolf(EntityRendererProvider.Context context) {
        var model = new EarthModel<SkeletonWolf>("skeleton_wolf", new WolfModel<>(context.bakeLayer(ModelLayers.WOLF)));
        return new MobRenderer<>(context, model, 0.46F) {
            @Override
            public ResourceLocation getTextureLocation(SkeletonWolf wolf) {
                String mood = wolf.isAggressive() || wolf.isHowling() ? "_angry" : "";
                return EarthMobAssets.model("skeleton_wolf") == null
                        ? ResourceLocation.withDefaultNamespace("textures/entity/wolf/wolf_ashen" + mood + ".png")
                        : EarthMobAssets.texture("skeleton_wolf" + mood);
            }
        };
    }

    private static MobRenderer<MelonGolem, EarthModel<MelonGolem>> golem(EntityRendererProvider.Context context) {
        var fallback = new SnowGolemModel<MelonGolem>(context.bakeLayer(ModelLayers.SNOW_GOLEM));
        var model = new EarthModel<>("melon_golem", fallback);
        return new MobRenderer<>(context, model, 0.5F) {
            {
                addLayer(new MelonHeadLayer(this, fallback, context.getBlockRenderDispatcher()));
            }

            @Override
            public ResourceLocation getTextureLocation(MelonGolem golem) {
                return EarthMobAssets.model("melon_golem") == null
                        ? ResourceLocation.withDefaultNamespace("textures/entity/snow_golem.png")
                        : EarthMobAssets.texture("melon_golem");
            }
        };
    }

    private static final class EarthModel<T extends LivingEntity> extends EntityModel<T> {
        private final String name;
        private final EntityModel<T> fallback;
        private Mesh mesh;
        private float animationTime;
        private float walk;
        private float headYaw;
        private float headPitch;
        private boolean wolf;
        private boolean attack;
        private boolean blink;

        EarthModel(String name, EntityModel<T> fallback) {
            super(RenderType::entityCutoutNoCull);
            this.name = name;
            this.fallback = fallback;
        }

        @Override
        public void prepareMobModel(T mob, float limb, float amplitude, float partialTick) {
            mesh = EarthMobAssets.model(name);
            if (mesh == null) {
                fallback.attackTime = attackTime;
                fallback.riding = riding;
                fallback.young = young;
                fallback.prepareMobModel(mob, limb, amplitude, partialTick);
            }
        }

        @Override
        public void setupAnim(T mob, float limb, float amplitude, float age, float yaw, float pitch) {
            if (mesh == null) {
                fallback.setupAnim(mob, limb, amplitude, age, yaw, pitch);
                return;
            }
            float partialTick = age - mob.tickCount;
            headYaw = yaw;
            headPitch = pitch;
            walk = Mth.cos(limb * 0.6662F) * 65 * amplitude;
            blink = Math.floorMod(mob.tickCount + mob.getId() * 7, 109) < 3;
            wolf = mob instanceof SkeletonWolf;
            if (mob instanceof SkeletonWolf skeletonWolf) {
                attack = skeletonWolf.isHowling();
                animationTime = skeletonWolf.howlAnimationTime(partialTick);
            } else if (mob instanceof MelonGolem golem) {
                animationTime = golem.shotAnimationTime(partialTick);
                attack = animationTime < 0.15F;
            }
        }

        private boolean visible(String part) {
            return switch (part) {
                case "face_blink" -> blink && (wolf || !attack);
                case "face_attack" -> attack;
                case "face" -> !blink && (wolf || !attack);
                default -> true;
            };
        }

        private Motion pose(String part) {
            if (wolf && attack) {
                return mesh.animate(part, animationTime);
            }
            if (part.equals("head")) {
                Motion clip = attack ? mesh.animate(part, animationTime) : Motion.STILL;
                return new Motion(clip.offset(), clip.rotation().plus(new EarthMobAssets.Vec(-headPitch, headYaw, 0)));
            }
            if (wolf) {
                return switch (part) {
                    case "leg0", "leg3" -> Motion.rotation(walk, 0, 0);
                    case "leg1", "leg2" -> Motion.rotation(-walk, 0, 0);
                    default -> Motion.STILL;
                };
            }
            return attack ? mesh.animate(part, animationTime) : Motion.STILL;
        }

        @Override
        public void renderToBuffer(PoseStack stack, VertexConsumer vertices, int light, int overlay, int color) {
            if (mesh == null) {
                fallback.renderToBuffer(stack, vertices, light, overlay, color);
                return;
            }
            stack.pushPose();
            stack.translate(0, 1.5F, 0);
            mesh.render(stack, vertices, light, overlay, color, this::pose, this::visible);
            stack.popPose();
        }
    }

    private static final class MelonHeadLayer extends RenderLayer<MelonGolem, EarthModel<MelonGolem>> {
        private final SnowGolemModel<MelonGolem> fallback;
        private final BlockRenderDispatcher blocks;

        MelonHeadLayer(MobRenderer<MelonGolem, EarthModel<MelonGolem>> renderer,
                       SnowGolemModel<MelonGolem> fallback, BlockRenderDispatcher blocks) {
            super(renderer);
            this.fallback = fallback;
            this.blocks = blocks;
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffer, int light, MelonGolem golem,
                           float limb, float amplitude, float partialTick, float age, float yaw, float pitch) {
            if (EarthMobAssets.model("melon_golem") != null || golem.isInvisible()) {
                return;
            }
            stack.pushPose();
            fallback.getHead().translateAndRotate(stack);
            stack.translate(0, -0.34375F, 0);
            stack.mulPose(Axis.YP.rotationDegrees(180));
            stack.scale(0.625F, -0.625F, -0.625F);
            stack.translate(-0.5F, -0.5F, -0.5F);
            blocks.renderSingleBlock(Blocks.MELON.defaultBlockState(), stack, buffer, light,
                    LivingEntityRenderer.getOverlayCoords(golem, 0));
            stack.popPose();
        }
    }

    private static final class SeedRenderer extends ThrownItemRenderer<MelonSeed> {
        SeedRenderer(EntityRendererProvider.Context context) {
            super(context, 0.45F, false);
        }

        @Override
        public void render(MelonSeed seed, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffer, int light) {
            Mesh mesh = EarthMobAssets.model("melon_seed");
            if (mesh == null) {
                super.render(seed, yaw, partialTick, stack, buffer, light);
                return;
            }
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, seed.yRotO, seed.getYRot())));
            stack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, seed.xRotO, seed.getXRot())));
            stack.scale(-1, -1, 1);
            var vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(EarthMobAssets.texture("melon_seed")));
            mesh.render(stack, vertices, light, OverlayTexture.NO_OVERLAY, 0xffffffff, part -> Motion.STILL, part -> true);
            stack.popPose();
        }
    }
}
