package com.foam.relict.mixin;

import com.foam.relict.historical.CraftmineGear;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(WindCharge.class)
public abstract class WandWindChargeMixin {
    @ModifyConstant(method = "explode", constant = @Constant(floatValue = 1.2F))
    private float relict$wandBurstRadius(float radius) {
        var charge = (WindCharge) (Object) this;
        return charge.getPersistentData().getBoolean(CraftmineGear.WAND_WIND_CHARGE) ? CraftmineGear.WAND_WIND_RADIUS : radius;
    }
}
