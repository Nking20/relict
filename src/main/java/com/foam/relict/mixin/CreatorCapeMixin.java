package com.foam.relict.mixin;

import com.foam.relict.client.PrimRenderers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class CreatorCapeMixin {
    @Inject(method="getSkin", at=@At("RETURN"), cancellable=true)
    private void relict$creatorCape(CallbackInfoReturnable<PlayerSkin> cir) {
        var player=(AbstractClientPlayer)(Object)this;
        var cape=PrimRenderers.CAPES.get(player.getUUID());
        if(cape==null)return;
        var skin=cir.getReturnValue();
        cir.setReturnValue(new PlayerSkin(skin.texture(),skin.textureUrl(),cape,
                skin.elytraTexture(),skin.model(),skin.secure()));
    }
}
