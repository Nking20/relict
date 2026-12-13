package com.foam.relict.mixin;

import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(NaturalSpawner.SpawnState.class)
public interface SpawnStateAccessor {
    @Invoker("canSpawnForCategory") boolean prim$canSpawn(MobCategory category,ChunkPos pos);
}
