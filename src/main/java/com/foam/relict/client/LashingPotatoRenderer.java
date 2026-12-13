package com.foam.relict.client;

import com.foam.relict.potato.LashingPotatoHook;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class LashingPotatoRenderer extends ThrownItemRenderer<LashingPotatoHook> {
    public LashingPotatoRenderer(EntityRendererProvider.Context context) {
        super(context, 0.75F, false);
    }

    @Override
    public void render(LashingPotatoHook hook, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        super.render(hook, yaw, partialTick, pose, buffers, light);
        Entity owner = hook.getOwner();
        if (owner == null) return;
        Vec3 line = owner.getPosition(partialTick).add(0, owner.getEyeHeight() * 0.78, 0)
                .subtract(hook.getPosition(partialTick));
        if (line.lengthSqr() < 1.0e-6) return;

        Vec3 normal = line.normalize();
        var vertex = buffers.getBuffer(RenderType.lines());
        var transform = pose.last();
        vertex.addVertex(transform, 0, 0, 0).setColor(126, 135, 45, 255)
                .setNormal(transform, (float) normal.x, (float) normal.y, (float) normal.z);
        vertex.addVertex(transform, (float) line.x, (float) line.y, (float) line.z).setColor(126, 135, 45, 255)
                .setNormal(transform, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
