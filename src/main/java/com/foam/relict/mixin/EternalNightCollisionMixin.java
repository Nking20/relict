package com.foam.relict.mixin;

import com.foam.relict.world.EternalNight;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Include the biome wall in ordinary collision and step-up calculations instead of correcting each move. */
@Mixin(Entity.class)
abstract class EternalNightCollisionMixin {
    @Inject(method = "collectColliders", at = @At("RETURN"), cancellable = true)
    private static void relict$nightBoundary(Entity entity, Level level, List<VoxelShape> entityCollisions,
                                             AABB sweep, CallbackInfoReturnable<List<VoxelShape>> callback) {
        var walls = EternalNight.boundaryCollisions(entity, level, sweep);
        if (walls.isEmpty()) return;
        var collisions = new ArrayList<>(callback.getReturnValue());
        collisions.addAll(walls);
        callback.setReturnValue(collisions);
    }
}
