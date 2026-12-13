package com.foam.relict.world;

import com.foam.relict.RelictMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class OldWorldKeys {
    public static final ResourceKey<Level> OLD_WORLD = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_world")
    );

    private OldWorldKeys() {
    }
}
