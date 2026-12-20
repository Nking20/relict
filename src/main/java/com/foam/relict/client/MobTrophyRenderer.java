package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import com.mojang.math.Axis;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class MobTrophyRenderer implements BlockEntityRenderer<MobTrophyBlockEntity> {
    private static final int MAX_DISPLAY_TYPES = 32;
    private final Map<ResourceLocation, Optional<Entity>> displays = new LinkedHashMap<>(16, 0.75F, true);
    private final EntityRenderDispatcher renderer;
    private ClientLevel cachedLevel;
    private static MobTrophyRenderer wornRenderer;

    public MobTrophyRenderer(BlockEntityRendererProvider.Context context) {
        renderer = context.getEntityRenderer();
        // The dispatcher replaces this renderer on resource reload. Lifecycle
        // cleanup is handled when the active client level changes.
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AprilContent.TROPHY_ENTITY.get(), context -> {
            wornRenderer = new MobTrophyRenderer(context);
            return wornRenderer;
        });
    }

    @SubscribeEvent
    public static void itemModel(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(AprilContent.TROPHY_ITEM.get(), AprilContent.id("grade"),
                (stack, level, entity, seed) -> {
                    var data = MobTrophy.displayData(stack);
                    return data == null ? 0 : data.grade().ordinal();
                }));
        NeoForge.EVENT_BUS.addListener(MobTrophyRenderer::onLogout);
        NeoForge.EVENT_BUS.addListener(MobTrophyRenderer::onClientTick);
    }

    private static final Map<MobTrophyRenderer, Boolean> ACTIVE_RENDERERS = new java.util.WeakHashMap<>();

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> level == null || pos == null
                ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(level, pos), AprilContent.TROPHY.get());
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> GrassColor.getDefaultColor(), AprilContent.TROPHY_ITEM.get());
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        var level = Minecraft.getInstance().level;
        for (MobTrophyRenderer active : ACTIVE_RENDERERS.keySet()) {
            if (active.cachedLevel != level) active.clear();
        }
    }

    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE_RENDERERS.keySet().forEach(MobTrophyRenderer::clear);
    }

    private void clear() {
        displays.clear();
        cachedLevel = null;
    }

    @Override
    public int getViewDistance() { return 32; }

    @Override
    public void render(MobTrophyBlockEntity trophy, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!(trophy.getLevel() instanceof ClientLevel level) || trophy.data() == null) return;
        pose.pushPose();
        pose.translate(0.5, 0.255, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-trophy.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        var pos = trophy.getBlockPos();
        renderFigure(trophy.data(), level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, pose, buffers, light);
        pose.popPose();
    }

    /** Called after vanilla has positioned the head item relative to the animated head. */
    public static void renderWorn(LivingEntity wearer, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(wearer.level() instanceof ClientLevel level)) return;
        pose.pushPose();
        pose.translate(0, 0.4, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, level, wearer.getId());
        pose.popPose();
        var data = MobTrophy.displayData(stack);
        if (data != null && wornRenderer != null) {
            pose.translate(0, 0.255, 0);
            wornRenderer.renderFigure(data, level, wearer.getX(), wearer.getY(), wearer.getZ(), pose, buffers, light);
        }
        pose.popPose();
    }

    private void renderFigure(MobTrophy.Data data, ClientLevel level, double x, double y, double z,
                              PoseStack pose, MultiBufferSource buffers, int light) {
        if (cachedLevel != level) {
            clear();
            cachedLevel = level;
            ACTIVE_RENDERERS.put(this, Boolean.TRUE);
        }
        Entity entity = displays.computeIfAbsent(data.subject(), id -> createDisplay(level, id)).orElse(null);
        if (displays.size() > MAX_DISPLAY_TYPES) displays.remove(displays.keySet().iterator().next());

        pose.pushPose();
        if (entity == null) {
            pose.translate(0, 0.3, 0);
            pose.scale(0.45F, 0.45F, 0.45F);
            Minecraft.getInstance().getItemRenderer().renderStatic(Items.BARRIER.getDefaultInstance(), ItemDisplayContext.FIXED,
                    light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        } else {
            entity.setPos(x, y, z);
            float scale = Math.min(0.68F / Math.max(0.2F, entity.getBbWidth()),
                    0.7F / Math.max(0.2F, entity.getBbHeight()));
            if (data.subject().getPath().equals("red_dragon")) scale *= 0.7F;
            scale = Math.min(scale, 0.9F);
            pose.scale(scale, scale, scale);
            MultiBufferSource displayBuffers = !data.shiny() ? buffers : type ->
                    VertexMultiConsumer.create(buffers.getBuffer(RenderType.entityGlint()), buffers.getBuffer(type));
            renderer.getRenderer(entity).render(entity, 0, 0, pose, displayBuffers, light);
        }
        pose.popPose();
    }

    static Optional<Entity> createDisplay(ClientLevel level, ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                .filter(type -> type.is(MobTrophy.SUBJECTS)).<Entity>map(type -> type.create(level))
                .filter(entity -> entity instanceof Mob);
    }
}
