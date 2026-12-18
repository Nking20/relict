package com.foam.relict.mixin;

import com.foam.relict.client.AlbumPortalTransition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
abstract class AlbumPortalOverlayMixin {
    @Shadow @Final private Minecraft minecraft;

    @Redirect(method = "renderPortalOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockModelShaper;getParticleIcon(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite relict$albumPortalOverlay(BlockModelShaper shaper, BlockState portalState) {
        if (AlbumPortalTransition.usesAlbumTexture(minecraft.player)) {
            return minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(ResourceLocation.fromNamespaceAndPath("relict", "block/album_portal"));
        }
        return shaper.getParticleIcon(portalState);
    }
}
