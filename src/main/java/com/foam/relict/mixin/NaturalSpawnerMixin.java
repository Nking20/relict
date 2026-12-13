package com.foam.relict.mixin;

import com.foam.relict.world.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Redirect(method="spawnForChunk",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/NaturalSpawner$SpawnState;canSpawnForCategory(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/world/level/ChunkPos;)Z"))
    private static boolean prim$oldCaps(NaturalSpawner.SpawnState state,MobCategory category,ChunkPos pos,ServerLevel level,LevelChunk chunk,NaturalSpawner.SpawnState ignored,boolean friends,boolean monsters,boolean persistent){
        return OldWorldSpawnCaps.check(level.dimension().equals(OldWorldKeys.OLD_WORLD),()->((SpawnStateAccessor)state).prim$canSpawn(category,pos));
    }
}
