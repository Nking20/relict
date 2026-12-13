package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.CraftmineGear;
import com.foam.relict.historical.Springstep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class SpringstepClient {
    private static LocalPlayer previousPlayer;
    private static boolean airborneWithJumpHeld;
    private static boolean charging;

    private SpringstepClient() {}

    @SubscribeEvent public static void update(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        if (player != previousPlayer) {
            previousPlayer = player;
            airborneWithJumpHeld = false;
            charging = false;
        }
        var input = event.getInput();
        boolean eligible = Minecraft.getInstance().screen == null && Springstep.canCharge(player);
        boolean grounded = player.onGround();
        boolean jumpHeld = input.jumping;
        if (charging && (!eligible || !grounded || !jumpHeld)) {
            PacketDistributor.sendToServer(new Springstep.Input(eligible && grounded && !jumpHeld
                    ? Springstep.RELEASE : Springstep.CANCEL));
            charging = false;
        }
        if (!eligible || !jumpHeld) {
            airborneWithJumpHeld = false;
            return;
        }
        if (!grounded) {
            airborneWithJumpHeld = true;
            return;
        }
        // The first press stays a vanilla jump. A continuous hold can charge after landing.
        if (!airborneWithJumpHeld) return;
        if (!charging && (input.forwardImpulse != 0 || input.leftImpulse != 0)) {
            charging = true;
            PacketDistributor.sendToServer(new Springstep.Input(Springstep.START));
        }
        if (charging) input.jumping = false;
    }

    @EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Renderers {
        private static final ModelLayerLocation BOOTS_LAYER = new ModelLayerLocation(
                ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "springstep_boots"), "main");

        @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(CraftmineGear.WANDFIRE.get(), context -> new ThrownItemRenderer<>(context, 1.9F, true));
        }

        @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(BOOTS_LAYER, () -> {
                var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
                var root = mesh.getRoot();
                root.addOrReplaceChild("right_leg", boot(false), PartPose.offset(-1.9F, 12, 0));
                root.addOrReplaceChild("left_leg", boot(true), PartPose.offset(1.9F, 12, 0));
                return LayerDefinition.create(mesh, 32, 32);
            });
        }

        @SubscribeEvent public static void items(RegisterClientExtensionsEvent event) {
            event.registerItem(new IClientItemExtensions() {
                private HumanoidModel<LivingEntity> boots;

                @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                        EquipmentSlot slot, HumanoidModel<?> original) {
                    if (boots == null) {
                        boots = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(BOOTS_LAYER));
                    }
                    return boots;
                }
            }, CraftmineGear.BOOTS.get());
        }

        private static CubeListBuilder boot(boolean mirror) {
            return CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 0).addBox(-2, 6.5F, -2, 4, 4, 4, new CubeDeformation(.18F))
                    .texOffs(0, 8).addBox(-2, 8.75F, -3, 4, 3, 5, new CubeDeformation(.20F))
                    .texOffs(0, 16).addBox(-2, 11, -3, 4, 1, 5, new CubeDeformation(.24F));
        }
    }
}
