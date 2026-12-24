package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyBlock;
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
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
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
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class MobTrophyRenderer implements BlockEntityRenderer<MobTrophyBlockEntity> {
    private static final int MAX_DISPLAY_TYPES = 64;
    private static final Map<ResourceLocation, Optional<Display>> DISPLAYS = new LinkedHashMap<>(32, 0.75F, true);
    private static ClientLevel cachedLevel;
    private static final TrophyFigureLayout.Frame EMPTY_THUMBNAIL = TrophyFigureLayout.emptyFrame(true);
    private static final TrophyFigureLayout.Frame EMPTY_OBJECT = TrophyFigureLayout.emptyFrame(false);

    private record Display(Entity entity, float minY, TrophyFigureLayout.Frame thumbnailWithBase,
                           TrophyFigureLayout.Frame thumbnailWithoutBase, TrophyFigureLayout.Frame objectWithBase,
                           TrophyFigureLayout.Frame objectWithoutBase) {
        TrophyFigureLayout.Frame frame(boolean showBase, boolean thumbnail) {
            return thumbnail ? (showBase ? thumbnailWithBase : thumbnailWithoutBase)
                    : (showBase ? objectWithBase : objectWithoutBase);
        }
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AprilContent.TROPHY_ENTITY.get(), context -> new MobTrophyRenderer());
    }

    @SubscribeEvent
    public static void registerItemRenderer(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    Minecraft client = Minecraft.getInstance();
                    renderer = new BlockEntityWithoutLevelRenderer(client.getBlockEntityRenderDispatcher(), client.getEntityModels()) {
                        @Override
                        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                                 MultiBufferSource buffers, int light, int overlay) {
                            renderTrophyItem(stack, context, pose, buffers, light, overlay);
                        }
                    };
                }
                return renderer;
            }
        }, AprilContent.TROPHY_ITEM.get());
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(MobTrophyRenderer::onLogout);
        NeoForge.EVENT_BUS.addListener(MobTrophyRenderer::onClientTick);
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> clear());
    }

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
        if (cachedLevel != null && cachedLevel != Minecraft.getInstance().level) clear();
    }

    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }

    private static void clear() {
        DISPLAYS.clear();
        cachedLevel = null;
    }

    @Override
    public int getViewDistance() { return 32; }

    @Override
    public void render(MobTrophyBlockEntity trophy, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!(trophy.getLevel() instanceof ClientLevel level) || trophy.data() == null) return;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-trophy.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        var pos = trophy.getBlockPos();
        renderPlacedFigure(trophy.data(), level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, pose, buffers, light);
        pose.popPose();
    }

    /** Called after vanilla has positioned the head item relative to the animated head. */
    public static void renderWorn(LivingEntity wearer, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(wearer.level() instanceof ClientLevel level)) return;
        MobTrophy.Data data = MobTrophy.displayData(stack);
        pose.pushPose();
        pose.translate(0, 0.4, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        if (data == null || data.showBase())
            renderBase(stack, data == null ? MobTrophy.Grade.GRASS : data.grade(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        if (data != null)
            renderPlacedFigure(data, level, wearer.getX(), wearer.getY(), wearer.getZ(), pose, buffers, light);
        pose.popPose();
    }

    private static void renderTrophyItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                         MultiBufferSource buffers, int light, int overlay) {
        Minecraft client = Minecraft.getInstance();
        MobTrophy.Data data = MobTrophy.displayData(stack);
        Display display = data == null || client.level == null || client.getCameraEntity() == null
                ? null : display(client.level, data.subject());
        // An empty trophy still renders a recognizable pedestal, including in menus without a level.
        // A hidden subject that cannot be drawn retains its hidden state and uses the missing-model marker.
        boolean showBase = data == null || data.showBase();
        if (display == null && !showBase) {
            renderUnavailable(pose, buffers, light, client.level);
            return;
        }
        boolean thumbnail = context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED;
        TrophyFigureLayout.Frame frame = display == null ? (thumbnail ? EMPTY_THUMBNAIL : EMPTY_OBJECT)
                : display.frame(showBase, thumbnail);
        int displayLight = context == ItemDisplayContext.GUI ? LightTexture.FULL_BRIGHT : light;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(frame.groupScale(), frame.groupScale(), frame.groupScale());
        pose.translate(-frame.centerX(), -frame.centerY(), -frame.centerZ());
        if (thumbnail) {
            pose.mulPose(Axis.XP.rotationDegrees(frame.pitch()));
            pose.mulPose(Axis.YP.rotationDegrees(frame.yaw()));
        }
        if (showBase)
            renderBase(stack, data == null ? MobTrophy.Grade.GRASS : data.grade(), pose, buffers, displayLight, overlay);
        if (display != null) {
            var viewer = client.getCameraEntity();
            if (viewer != null) display.entity().setPos(viewer.getX(), viewer.getY(), viewer.getZ());
            pose.translate(frame.modelX(), frame.modelY(), frame.modelZ());
            pose.scale(frame.modelScale(), frame.modelScale(), frame.modelScale());
            paintFigure(data, display.entity(), pose, buffers, displayLight);
        }
        pose.popPose();
    }

    /** This grade's baked BLOCK model bypasses the trophy ITEM's custom renderer. */
    private static void renderBase(ItemStack stack, MobTrophy.Grade grade, PoseStack pose,
                                   MultiBufferSource buffers, int light, int overlay) {
        Minecraft client = Minecraft.getInstance();
        var state = AprilContent.TROPHY.get().defaultBlockState().setValue(MobTrophyBlock.GRADE, grade);
        var model = client.getBlockRenderer().getBlockModel(state);
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        client.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model);
        pose.popPose();
    }

    private static void renderUnavailable(PoseStack pose, MultiBufferSource buffers, int light, ClientLevel level) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.scale(0.65F, 0.65F, 0.65F);
        Minecraft.getInstance().getItemRenderer().renderStatic(Items.BARRIER.getDefaultInstance(), ItemDisplayContext.FIXED,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
        pose.popPose();
    }

    /** Placed and worn copies keep the old proportions; only the support height follows the saved toggle. */
    private static void renderPlacedFigure(MobTrophy.Data data, ClientLevel level, double x, double y, double z,
                                           PoseStack pose, MultiBufferSource buffers, int light) {
        Display display = display(level, data.subject());
        if (display == null) {
            pose.pushPose();
            pose.translate(-0.5, -0.15, -0.5);
            renderUnavailable(pose, buffers, light, level);
            pose.popPose();
            return;
        }
        Entity entity = display.entity();
        entity.setPos(x, y, z);
        float scale = Math.min(0.68F / Math.max(0.2F, entity.getBbWidth()),
                0.7F / Math.max(0.2F, entity.getBbHeight()));
        if (data.subject().getPath().equals("red_dragon")) scale *= 0.7F;
        scale = Math.min(scale, 0.9F);
        pose.pushPose();
        pose.translate(0, data.showBase() ? 0.255F : 0.005F - display.minY() * scale, 0);
        pose.scale(scale, scale, scale);
        paintFigure(data, entity, pose, buffers, light);
        pose.popPose();
    }

    private static void paintFigure(MobTrophy.Data data, Entity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        MultiBufferSource displayBuffers = !data.shiny() ? buffers : type -> type == RenderType.entityGlint()
                ? buffers.getBuffer(type)
                : VertexMultiConsumer.create(buffers.getBuffer(RenderType.entityGlint()), buffers.getBuffer(type));
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).render(entity, 0, 0, pose, displayBuffers, light);
    }

    private static Display display(ClientLevel level, ResourceLocation id) {
        if (cachedLevel != level) {
            clear();
            cachedLevel = level;
        }
        Optional<Display> display = DISPLAYS.computeIfAbsent(id, subject -> createDisplay(level, subject).map(entity -> {
            var layout = new TrophyFigureLayout();
            // Read the resident renderer's submitted model vertices once. Nothing is drawn, ticked or added to the level.
            var vertices = layout.measure();
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity)
                    .render(entity, 0, 0, new PoseStack(), type -> vertices, LightTexture.FULL_BRIGHT);
            if (!layout.usable()) layout.approximate(entity.getBbWidth(), entity.getBbHeight());
            return new Display(entity, layout.minY(), layout.frame(true, true), layout.frame(false, true),
                    layout.frame(true, false), layout.frame(false, false));
        }));
        if (DISPLAYS.size() > MAX_DISPLAY_TYPES) DISPLAYS.remove(DISPLAYS.keySet().iterator().next());
        return display.orElse(null);
    }

    static Optional<Entity> createDisplay(ClientLevel level, ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                .filter(type -> type.is(MobTrophy.SUBJECTS)).<Entity>map(type -> type.create(level))
                .filter(Mob.class::isInstance).map(entity -> {
                    Mob mob = (Mob) entity;
                    mob.setNoAi(true);
                    mob.setYRot(0);
                    mob.yRotO = 0;
                    mob.setXRot(0);
                    mob.xRotO = 0;
                    mob.yBodyRot = mob.yBodyRotO = 0;
                    mob.yHeadRot = mob.yHeadRotO = 0;
                    return entity;
                });
    }
}
