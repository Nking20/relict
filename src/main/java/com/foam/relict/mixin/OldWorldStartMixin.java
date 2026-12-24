package com.foam.relict.mixin;

import com.foam.relict.world.OldWorldStart;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerList.class)
abstract class OldWorldStartMixin {
    @WrapOperation(method = "placeNewPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;getLevel(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/server/level/ServerLevel;"))
    private ServerLevel relict$firstSpawn(MinecraftServer server, ResourceKey<Level> levelKey,
                                           Operation<ServerLevel> original, @Local Optional<CompoundTag> savedPlayer,
                                           @Local(argsOnly = true) ServerPlayer player) {
        if (savedPlayer.isEmpty()) {
            var old = OldWorldStart.startingLevel(server);
            if (old != null) {
                var spawn = OldWorldStart.findSpawn(old, player);
                if (spawn != null) {
                    player.moveTo(spawn.getBottomCenter(), old.getSharedSpawnAngle(), 0);
                    return old;
                }
            }
        }
        return original.call(server, levelKey);
    }
}
