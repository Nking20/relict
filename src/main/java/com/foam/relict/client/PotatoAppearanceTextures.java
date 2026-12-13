package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.potato.PotatoAppearance;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PotatoAppearanceTextures {
    private static final String ROOT = "textures/entity/potato_variants";
    private static final Map<String, String> BASE = Map.ofEntries(
            Map.entry("armadillo.png", "armadillo_potato.png"),
            Map.entry("bee/bee.png", "bee/bee_potato.png"),
            Map.entry("bee/bee_angry.png", "bee/bee_angry_potato.png"),
            Map.entry("bee/bee_nectar.png", "bee/bee_nectar_potato.png"),
            Map.entry("bee/bee_angry_nectar.png", "bee/bee_angry_nectar_potato.png"),
            Map.entry("chicken.png", "chicken_potato.png"),
            Map.entry("creeper/creeper.png", "creeper/creeper_potato.png"),
            Map.entry("enderman/enderman.png", "enderman/enderman_potato.png"),
            Map.entry("pig/pig.png", "pig/pig_potato.png"),
            Map.entry("sheep/sheep.png", "sheep/sheep_potato.png"),
            Map.entry("skeleton/skeleton.png", "skeleton/skeleton_potato.png"),
            Map.entry("skeleton/bogged.png", "skeleton/skeleton_potato.png"),
            Map.entry("skeleton/stray.png", "skeleton/skeleton_potato.png"),
            Map.entry("spider/spider.png", "spider/spider_potato.png"),
            Map.entry("spider/cave_spider.png", "spider/spider_potato.png"),
            Map.entry("villager/villager.png", "villager/villager_potato.png"),
            Map.entry("zombie/husk.png", "zombie/husk_potato.png"),
            Map.entry("zombie/zombie.png", "zombie/zombie_potato.png"));
    private static final Map<String, String> CLASSIC = Map.ofEntries(
            Map.entry("old_chicken.png", "chicken_potato.png"),
            Map.entry("old_cow.png", "cow/cow_potato.png"),
            Map.entry("old_pig.png", "pig/pig_potato.png"),
            Map.entry("old_sheep.png", "sheep/sheep_potato.png"),
            Map.entry("old_skeleton.png", "skeleton/skeleton_potato.png"),
            Map.entry("old_zombie.png", "zombie/classic_zombie_potato.png"),
            Map.entry("classic_spider.png", "spider/spider_potato.png"),
            Map.entry("classic_cave_spider.png", "spider/spider_potato.png"),
            Map.entry("giant.png", "zombie/zombie_potato.png"),
            Map.entry("classic_wolf.png", "wolf/potato.png"),
            Map.entry("classic_wolf_tame.png", "wolf/potato_tame.png"),
            Map.entry("classic_wolf_angry.png", "wolf/potato_angry.png"));
    private static volatile Map<String, ResourceLocation> textures = Map.of();

    private PotatoAppearanceTextures() {}

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            var index = new java.util.HashMap<String, ResourceLocation>();
            for (var id : manager.listResources(ROOT, path -> path.getNamespace().equals(RelictMod.MODID)
                    && path.getPath().endsWith(".png")).keySet()) {
                index.put(id.getPath().substring(ROOT.length() + 1), id);
            }
            textures = Map.copyOf(index);
        });
    }

    public static ResourceLocation body(Entity entity, ResourceLocation original) {
        if (!PotatoAppearance.isMarked(entity)) return original;
        String path = original.getPath();
        String prefix = "textures/entity/";
        if (!path.startsWith(prefix)) return original;
        String name = path.substring(prefix.length());
        String replacement = switch (original.getNamespace()) {
            case "minecraft" -> BASE.get(name);
            case RelictMod.MODID -> CLASSIC.get(name);
            default -> null;
        };
        if (entity.getType() == EntityType.WOLF && original.getNamespace().equals("minecraft") && name.startsWith("wolf/")) {
            replacement = name.endsWith("_tame.png") ? "wolf/potato_tame.png"
                    : name.endsWith("_angry.png") ? "wolf/potato_angry.png" : "wolf/potato.png";
        }
        return replacement == null ? original : textures.getOrDefault(replacement, original);
    }

    public static ResourceLocation fleece(Entity sheep, ResourceLocation original) {
        return PotatoAppearance.isMarked(sheep) ? textures.getOrDefault("sheep/sheep_fur_potato.png", original) : original;
    }

    public static ResourceLocation villagerLayer(Entity villager, ResourceLocation original) {
        if (villager.getType() != EntityType.VILLAGER || !PotatoAppearance.isMarked(villager)
                || !original.getNamespace().equals("minecraft")) return original;
        String name = original.getPath();
        if (name.startsWith("textures/entity/villager/type/")) {
            return textures.getOrDefault("villager/type/potato.png", original);
        }
        if (!name.startsWith("textures/entity/villager/profession/")) return original;
        String profession = name.substring(name.lastIndexOf('/') + 1, name.length() - 4);
        String stem = profession.equals("shepherd") ? "shepard" : profession;
        return textures.getOrDefault("villager/profession/" + stem + "_potato.png", original);
    }
}
