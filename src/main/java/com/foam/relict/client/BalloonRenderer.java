package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.addition.balloon.BalloonEntity;
import com.foam.relict.addition.balloon.BalloonPalette;
import com.foam.relict.addition.balloon.RelictBalloons;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class BalloonRenderer extends EntityRenderer<BalloonEntity> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "textures/entity/balloon/body.png");
    private static final ResourceLocation GEOMETRY = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "models/entity/balloon.geo.json");
    private final ModelPart model;

    public BalloonRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
        model = loadModel(context.getResourceManager());
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RelictBalloons.BALLOON.get(), BalloonRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(BalloonEntity entity) { return BODY; }

    @Override
    public Vec3 getRenderOffset(BalloonEntity entity, float partialTick) {
        Vec3 origin = renderPosition(entity, partialTick);
        Vec3 tiedAt = entity.fence().map(Vec3::atBottomCenterOf).orElse(null);
        if (tiedAt != null) {
            float time = (entity.tickCount + partialTick) * .12F;
            return tiedAt.add(.065 * Mth.sin(time), BalloonEntity.FENCE_HEIGHT + .05 * Mth.cos(time), 0).subtract(origin);
        }
        Entity target = entity.level().getEntity(entity.targetId());
        if (target == null) return Vec3.ZERO;
        return renderPosition(target, partialTick).add(0, target.getBbHeight() + BalloonEntity.MOB_HEIGHT, 0).subtract(origin);
    }

    @Override
    public void render(BalloonEntity entity, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers,
                       int light) {
        Vec3 anchor = anchor(entity, partialTick);
        if (anchor != null) {
            Vec3 origin = renderPosition(entity, partialTick).add(getRenderOffset(entity, partialTick));
            string(buffers.getBuffer(RenderType.leash()), poses.last(), anchor.subtract(origin), light);
        }
        poses.pushPose();
        poses.scale(-1.45F, -1.45F, 1.45F);
        model.render(poses, buffers.getBuffer(RenderType.entityCutout(BODY)), light,
                OverlayTexture.NO_OVERLAY, 0xff000000 | BalloonPalette.rgb(entity.color()));
        poses.popPose();
        super.render(entity, yaw, partialTick, poses, buffers, light);
    }

    private static Vec3 renderPosition(Entity entity, float partialTick) {
        return new Vec3(Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ()));
    }

    private static Vec3 anchor(BalloonEntity balloon, float partialTick) {
        var fence = balloon.fence();
        if (fence.isPresent()) return Vec3.atBottomCenterOf(fence.get()).add(0, .96, 0);
        var target = balloon.level().getEntity(balloon.targetId());
        return target == null ? null : renderPosition(target, partialTick).add(0, target.getBbHeight() * .74, 0);
    }

    /** Bake the supplied Education geometry with its atlas UVs and bone pivots. */
    private static ModelPart loadModel(ResourceManager resources) {
        try (var reader = resources.openAsReader(GEOMETRY)) {
            var geometry = GsonHelper.parse(reader).getAsJsonObject("geometry.balloon");
            var mesh = new MeshDefinition();
            for (JsonElement element : geometry.getAsJsonArray("bones")) {
                var bone = element.getAsJsonObject();
                var pivot = bone.getAsJsonArray("pivot");
                var rotation = bone.getAsJsonArray("rotation");
                float px = component(pivot, 0), py = component(pivot, 1), pz = component(pivot, 2);
                var boxes = CubeListBuilder.create();
                for (JsonElement part : bone.getAsJsonArray("cubes")) {
                    var cube = part.getAsJsonObject();
                    var start = cube.getAsJsonArray("origin");
                    var size = cube.getAsJsonArray("size");
                    var uv = cube.getAsJsonArray("uv");
                    float w = component(size, 0), h = component(size, 1), d = component(size, 2);
                    boxes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).addBox(
                            px - component(start, 0) - w, py - component(start, 1) - h, component(start, 2) - pz, w, h, d);
                }
                mesh.getRoot().addOrReplaceChild(GsonHelper.getAsString(bone, "name"), boxes,
                        PartPose.offsetAndRotation(-px, -py, pz, component(rotation, 0) * Mth.DEG_TO_RAD,
                                component(rotation, 1) * Mth.DEG_TO_RAD, component(rotation, 2) * Mth.DEG_TO_RAD));
            }
            return LayerDefinition.create(mesh, GsonHelper.getAsInt(geometry, "texturewidth"),
                    GsonHelper.getAsInt(geometry, "textureheight")).bakeRoot();
        } catch (IOException e) {
            throw new IllegalStateException("Could not load Relict balloon geometry", e);
        }
    }

    private static float component(JsonArray values, int index) {
        return values.get(index).getAsFloat();
    }

    /** A solid narrow tether avoids crossed transparent faces and remains visible from either side. */
    private static void string(VertexConsumer out, PoseStack.Pose pose, Vec3 end, int light) {
        Vec3 start = new Vec3(0, .042, 0);
        Vec3 axis = end.subtract(start).normalize();
        if (axis.lengthSqr() == 0) return;
        Vec3 side = axis.cross(new Vec3(1, 0, 0)).normalize().scale(.023);
        Vec3 depth = axis.cross(side).normalize().scale(.023);
        Vec3[] corners = {side.add(depth), side.subtract(depth), side.reverse().subtract(depth), depth.subtract(side)};
        for (int i = 0; i < corners.length; i++) {
            Vec3 a = corners[i], b = corners[(i + 1) % corners.length];
            ropeVertex(out, pose, start.add(a), light);
            ropeVertex(out, pose, start.add(b), light);
            ropeVertex(out, pose, end.add(b), light);
            ropeVertex(out, pose, end.add(a), light);
        }
    }

    private static void ropeVertex(VertexConsumer out, PoseStack.Pose pose, Vec3 point, int light) {
        out.addVertex(pose.pose(), (float) point.x, (float) point.y, (float) point.z)
                .setColor(0xffdfc393).setLight(light);
    }
}
