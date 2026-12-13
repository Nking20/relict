package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.CraftmineGear;
import com.foam.relict.item.ChargedStaffItem;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.OldWorldBiomeSource;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.FoliageColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class RelictClientEvents {
    // ClientLevel's tint cache is keyed by the registered resolver instance.
    private static final ColorResolver OAK_LEAF_TINT = (biome, x, z) ->
            biome.getSpecialEffects().getFoliageColorOverride().orElse(-1)
                    == OldWorldBiomeSource.RAINFOREST_FOLIAGE ? 0xcaf0a9
                    : net.minecraft.util.FastColor.ARGB32.lerp(.20F, 0xffffffff, biome.getFoliageColor() | 0xff000000);

    private RelictClientEvents() {
    }

    @SubscribeEvent
    public static void registerDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(
                ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_world"),
                new OldWorldDimensionEffects()
        );
    }

    @SubscribeEvent
    public static void registerColorResolvers(RegisterColorHandlersEvent.ColorResolvers event) {
        event.register(OAK_LEAF_TINT);
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(
                (state, level, pos, tintIndex) -> level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos)
                        : GrassColor.getDefaultColor(),
                ModBlocks.GRASS_BLOCK.get(), ModBlocks.GRASS_SLAB.get(), ModBlocks.SHORT_GRASS.get()
        );
        event.register(
                (state, level, pos, tintIndex) -> level != null && pos != null
                        ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor(),
                com.foam.relict.restoration.BetaContent.VINE.get()
        );
        event.register((state,level,pos,tint)->level!=null&&pos!=null?BiomeColors.getAverageFoliageColor(level,pos):FoliageColor.getDefaultColor(),
                com.foam.relict.ecology.ClassicJungleWood.LEAVES.get());
        event.register((state, level, pos, tintIndex) -> level == null || pos == null ? 0xffffff
                        : level.getBlockTint(pos, OAK_LEAF_TINT),
                ModBlocks.OAK_LEAVES.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> GrassColor.getDefaultColor(), ModItems.GRASS_BLOCK.get(),
                ModItems.GRASS_SLAB.get(), ModItems.SHORT_GRASS.get());
        event.register((stack, tintIndex) -> 0xffffff, ModItems.OAK_LEAVES.get());
        event.register((stack, tintIndex) -> FoliageColor.getDefaultColor(), com.foam.relict.restoration.BetaContent.VINE.get());
        event.register((stack,tint)->FoliageColor.getDefaultColor(),com.foam.relict.ecology.ClassicJungleWood.LEAVES.get());
    }

    @SubscribeEvent
    public static void registerStaffCharges(RegisterItemDecorationsEvent event) {
        for (var staff : List.of(CraftmineGear.FIRE_WAND, CraftmineGear.WIND_WAND,
                CraftmineGear.DISPLACEMENT_WAND, PotatoAdventure.STAFF)) {
            event.register(staff.get(), (graphics, font, stack, x, y) -> {
                var level = Minecraft.getInstance().level;
                if (level == null || !(stack.getItem() instanceof ChargedStaffItem item)) return false;
                int ready = item.charges(stack, level.getGameTime());
                graphics.fill(x + 1, y + 1, x + 10, y + 5, 0xCC1B1D21);
                for (int i = 0; i < ChargedStaffItem.CAPACITY; i++) {
                    int left = x + 2 + i * 4;
                    graphics.fill(left, y + 2, left + 3, y + 4, i < ready ? 0xFFF1CB67 : 0xFF5A5962);
                }
                return true;
            });
        }
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(MineSpriteRenderer.LAYER_LOCATION, MineSpriteRenderer::createBodyLayer);
        event.registerLayerDefinition(ClassicHumanoidModels.ZOMBIE, ClassicHumanoidModels::zombieLayer);
        event.registerLayerDefinition(BetaCowModel.LAYER, BetaCowModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        History020Renderers.renderers(event);
        event.registerEntityRenderer(EntityType.ITEM, OldWorldItemEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.MINE_SPRITE.get(), MineSpriteRenderer::new);
        event.registerEntityRenderer(ModEntities.OLD_COW.get(), OldWorldAnimalRenderers.Cow::new);
        event.registerEntityRenderer(ModEntities.OLD_PIG.get(), OldWorldAnimalRenderers.Pig::new);
        event.registerEntityRenderer(ModEntities.OLD_CHICKEN.get(), OldWorldAnimalRenderers.Chicken::new);
        event.registerEntityRenderer(ModEntities.OLD_SHEEP.get(), OldWorldAnimalRenderers.Sheep::new);
        event.registerEntityRenderer(ModEntities.OLD_SQUID.get(), OldWorldAnimalRenderers.ClassicSquid::new);
        event.registerEntityRenderer(ModEntities.OLD_ZOMBIE.get(), OldWorldHostileRenderers.Zombie::new);
        event.registerEntityRenderer(ModEntities.OLD_SKELETON.get(), OldWorldHostileRenderers.Skeleton::new);
    }
}
