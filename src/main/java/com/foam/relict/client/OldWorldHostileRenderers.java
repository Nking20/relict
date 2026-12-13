package com.foam.relict.client;

import com.foam.relict.RelictMod;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;

public final class OldWorldHostileRenderers {
    private OldWorldHostileRenderers() {
    }

    public static final class Zombie extends ZombieRenderer {
        private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "textures/entity/old_zombie.png");

        public Zombie(EntityRendererProvider.Context context) {
            super(context);
            model = new ClassicHumanoidModels.Zombie(context.bakeLayer(ClassicHumanoidModels.ZOMBIE));
        }

        @Override
        public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Zombie entity) {
            return SKIN;
        }
    }

    public static final class Skeleton extends SkeletonRenderer<net.minecraft.world.entity.monster.Skeleton> {
        private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "textures/entity/old_skeleton.png");

        public Skeleton(EntityRendererProvider.Context context) {
            super(context);
            model = new ClassicHumanoidModels.Skeleton(context.bakeLayer(ModelLayers.SKELETON));
        }

        @Override
        public ResourceLocation getTextureLocation(net.minecraft.world.entity.monster.Skeleton entity) {
            return SKIN;
        }
    }
}
