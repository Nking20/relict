package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.potato.MegaSpud;
import com.foam.relict.potato.PotatoAdventure;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.BatModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.GuardianRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PotatoAdventureRenderers {
    private PotatoAdventureRenderers() {}

    private static ResourceLocation skin(String name, ResourceLocation fallback) {
        var original = PotatoAdventure.id("textures/entity/potato_adventure/" + name + ".png");
        return Minecraft.getInstance().getResourceManager().getResource(original).isPresent() ? original : fallback;
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PotatoMobModels.BATATO, PotatoMobModels::batato);
        event.registerLayerDefinition(PotatoMobModels.SLAB, PotatoMobModels::slab);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PotatoAdventure.BATATO.get(), context -> new BatRenderer(context) {
            private final BatModel originalModel = model;
            private final BatModel potatoModel = new BatModel(context.bakeLayer(PotatoMobModels.BATATO));

            @Override public ResourceLocation getTextureLocation(Bat bat) { return skin("batato", super.getTextureLocation(bat)); }

            @Override public void render(Bat bat, float yaw, float partial, PoseStack pose,
                                         MultiBufferSource buffers, int light) {
                model = getTextureLocation(bat).getNamespace().equals(RelictMod.MODID) ? potatoModel : originalModel;
                super.render(bat, yaw, partial, pose, buffers, light);
            }
        });
        event.registerEntityRenderer(PotatoAdventure.ZOMBIE.get(), context -> new ZombieRenderer(context) {
            @Override public ResourceLocation getTextureLocation(Zombie zombie) {
                return skin("poisonous_potato_zombie", ResourceLocation.withDefaultNamespace("textures/entity/zombie/husk.png"));
            }
        });
        event.registerEntityRenderer(PotatoAdventure.TOXIFIN.get(), context -> new SlabRenderer(context, false));
        event.registerEntityRenderer(PotatoAdventure.PLAGUEWHALE.get(), context -> new SlabRenderer(context, true));
        event.registerEntityRenderer(PotatoAdventure.MEGA_SPUD.get(), SpudRenderer::new);
        event.registerEntityRenderer(PotatoAdventure.LASHING_HOOK.get(), LashingPotatoRenderer::new);
    }

    private static final class SlabRenderer extends GuardianRenderer {
        private final net.minecraft.client.model.GuardianModel originalModel = model;
        private final PotatoMobModels.SlabModel potatoModel;
        private final boolean elder;

        SlabRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context context, boolean elder) {
            super(context, elder ? 1.2F : .5F, elder ? ModelLayers.ELDER_GUARDIAN : ModelLayers.GUARDIAN);
            potatoModel = new PotatoMobModels.SlabModel(context.bakeLayer(PotatoMobModels.SLAB));
            this.elder = elder;
        }

        @Override public ResourceLocation getTextureLocation(Guardian fish) {
            var fallback = elder ? ResourceLocation.withDefaultNamespace("textures/entity/guardian_elder.png") : super.getTextureLocation(fish);
            return skin(elder ? "plaguewhale" : "toxifin", fallback);
        }

        @Override public void render(Guardian fish, float yaw, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light) {
            model = getTextureLocation(fish).getNamespace().equals(RelictMod.MODID) ? potatoModel : originalModel;
            super.render(fish, yaw, partial, pose, buffers, light);
        }

        @Override protected void scale(Guardian fish, PoseStack pose, float partial) {
            float size = elder ? 2.35F : 1;
            pose.scale(size, model == originalModel ? size * .5F : size, size);
        }
    }

    private static final class SpudRenderer extends SlimeRenderer {
        private static final ResourceLocation ARMOR = ResourceLocation.withDefaultNamespace("textures/entity/wither/wither_armor.png");

        SpudRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context context) {
            super(context);
            var armor = new SlimeModel<Slime>(context.bakeLayer(ModelLayers.SLIME_OUTER));
            addLayer(new RenderLayer<Slime, SlimeModel<Slime>>(this) {
                @Override
                public void render(PoseStack pose, MultiBufferSource buffers, int light, Slime slime,
                                   float swing, float amount, float partial, float age, float yaw, float pitch) {
                    if (!(slime instanceof MegaSpud spud) || !spud.shielded()) return;
                    getParentModel().copyPropertiesTo(armor);
                    var texture = skin("mega_spud_armor", ARMOR);
                    var layer = RenderType.energySwirl(texture, Mth.cos(age * 0.02F) * 3 % 1,
                            (slime.tickCount + partial) * 0.01F % 1);
                    armor.renderToBuffer(pose, buffers.getBuffer(layer), light, OverlayTexture.NO_OVERLAY, 0xff808080);
                }
            });
        }

        @Override public ResourceLocation getTextureLocation(Slime spud) { return skin("mega_spud", super.getTextureLocation(spud)); }

        @Override protected void scale(Slime slime, PoseStack pose, float partial) {
            super.scale(slime, pose, partial);
            pose.scale(1, 1.5F, 1);
        }
    }
}
