package com.foam.relict.client;

import com.foam.relict.RelictMod;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.SquidRenderer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.SheepFurModel;
import net.minecraft.client.model.SheepModel;
import net.minecraft.client.model.SquidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.SheepFurLayer;
import net.minecraft.world.entity.animal.Squid;

/** Classic-compatible quadruped/chicken meshes, with complete release-1.0 body and fleece textures. */
public final class OldWorldAnimalRenderers {
    private OldWorldAnimalRenderers() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "textures/entity/old_" + name + ".png");
    }

    public static final class ClassicSquid extends SquidRenderer<Squid> {
        private final ResourceLocation skin;

        public ClassicSquid(EntityRendererProvider.Context context) {
            super(context, new SquidModel<>(context.bakeLayer(ModelLayers.SQUID)));
            var historical = texture("squid");
            skin = context.getResourceManager().getResource(historical).isPresent()
                    ? historical : ResourceLocation.withDefaultNamespace("textures/entity/squid/squid.png");
        }

        @Override public ResourceLocation getTextureLocation(Squid squid) { return skin; }
    }

    public static final class Cow extends CowRenderer {
        public Cow(EntityRendererProvider.Context context) {
            super(context);
            model=new BetaCowModel<>(context.bakeLayer(BetaCowModel.LAYER));
        }

        @Override
        public ResourceLocation getTextureLocation(net.minecraft.world.entity.animal.Cow entity) {
            return texture("cow");
        }
    }

    public static final class Pig extends PigRenderer {
        public Pig(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(net.minecraft.world.entity.animal.Pig entity) {
            return texture("pig");
        }
    }

    public static final class Chicken extends ChickenRenderer {
        public Chicken(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(net.minecraft.world.entity.animal.Chicken entity) {
            return texture("chicken");
        }
    }

    public static final class Sheep extends SheepRenderer {
        public Sheep(EntityRendererProvider.Context context) {
            super(context);
            layers.removeIf(layer -> layer instanceof SheepFurLayer);
            addLayer(new ClassicFleece(this, context));
        }

        @Override
        public ResourceLocation getTextureLocation(net.minecraft.world.entity.animal.Sheep entity) {
            return texture("sheep");
        }
    }

    private static final class ClassicFleece extends RenderLayer<net.minecraft.world.entity.animal.Sheep, SheepModel<net.minecraft.world.entity.animal.Sheep>> {
        private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "textures/entity/old_sheep_fur.png");
        // Original fleece palette, not modern Sheep.getColor()'s darkened multiplier.
        private static final int[] COLORS = {
                0xFFFFFFFF, 0xFFD87F33, 0xFFB24CD8, 0xFF6699D8,
                0xFFE5E533, 0xFF7FCC19, 0xFFF27FA5, 0xFF4C4C4C,
                0xFF999999, 0xFF4C7F99, 0xFF7F3FB2, 0xFF334CB2,
                0xFF664C33, 0xFF667F33, 0xFF993333, 0xFF191919
        };
        private final SheepFurModel<net.minecraft.world.entity.animal.Sheep> fleece;

        private ClassicFleece(Sheep renderer, EntityRendererProvider.Context context) {
            super(renderer);
            fleece = new SheepFurModel<>(context.bakeLayer(ModelLayers.SHEEP_FUR));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffer, int light,
                           net.minecraft.world.entity.animal.Sheep entity, float walk, float amount,
                           float partialTick, float age, float yaw, float pitch) {
            if (!entity.isSheared()) {
                coloredCutoutModelCopyLayerRender(getParentModel(), fleece, PotatoAppearanceTextures.fleece(entity, SKIN), pose, buffer, light,
                        entity, walk, amount, age, yaw, pitch, partialTick, COLORS[entity.getColor().getId()]);
            }
        }
    }
}
