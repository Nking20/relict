package com.foam.relict.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class OldWorldDimensionEffects extends DimensionSpecialEffects {
    private static final float CLOUD_HEIGHT = 144.0F;
    private static final float[] EARLY_BRIGHTNESS = new float[16];
    static {
        for (int level = 0; level < EARLY_BRIGHTNESS.length; level++)
            EARLY_BRIGHTNESS[level] = (float)Math.pow(0.8, 15 - level);
    }
    private final float[] sunriseColor = new float[4];

    public OldWorldDimensionEffects() {
        super(CLOUD_HEIGHT, true, SkyType.NORMAL, false, false);
    }

    @Override
    public float getCloudHeight() {
        return Mth.lerp(potatoSkyBlend(), CLOUD_HEIGHT, 112.0F);
    }

    private static float potatoSkyBlend() {
        var client = Minecraft.getInstance();
        return OldWorldFogEvents.potatoBlend(client.level, client.gameRenderer.getMainCamera());
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken,
            float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, Vector3f colors) {
        // Before colored lightmaps, sky and emitted light selected one neutral
        // brightness level, rather than adding warm block light to blue skylight.
        // This hook belongs to the old dimension only. Vanilla applies night
        // vision, darkness and the player's gamma setting after it as usual.
        // ClientLevel's no-argument getSkyDarken() is only initialized at world
        // construction, not refreshed as client time changes. Use the current
        // per-frame brightness supplied by LightTexture instead (day1/night.2).
        colors.set(earlyBrightness(pixelX, pixelY, earlySkyDarken(skyDarken), level.getSkyFlashTime() > 0));
    }

    static float earlySkyDarken(float currentSkyBrightness) {
        return (1.0F - Mth.clamp(currentSkyBrightness, 0.2F, 1.0F)) * 13.75F;
    }

    static float earlyBrightness(int blockLight, int skyLight, float skyDarken, boolean lightning) {
        float sky = lightning ? skyLight : skyLight - Mth.clamp(skyDarken, 0.0F, 15.0F);
        float light = Mth.clamp(Math.max(blockLight, sky), 0.0F, 15.0F);
        int lower = Mth.floor(light);
        // Preserve the old neutral 16-level curve, but interpolate between its
        // samples as time changes. Casting skyDarken to int caused visible jumps
        // at dawn and dusk even though the incoming sky brightness was smooth.
        return Mth.lerp(light - lower, EARLY_BRIGHTNESS[lower], EARLY_BRIGHTNESS[Math.min(15, lower + 1)]);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        float redGreen = brightness * 0.94F + 0.06F;
        float blue = brightness * 0.91F + 0.09F;
        return fogColor.multiply(redGreen, redGreen, blue);
    }

    @Nullable
    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTick) {
        float cosine = Mth.cos(timeOfDay * (float) (Math.PI * 2.0));
        if (cosine < -0.4F || cosine > 0.4F) {
            return null;
        }

        float progress = cosine / 0.4F * 0.5F + 0.5F;
        float alpha = 1.0F - (1.0F - Mth.sin(progress * (float) Math.PI)) * 0.99F;
        alpha *= alpha;
        float potato = potatoSkyBlend();
        sunriseColor[0] = Mth.lerp(potato, progress * 0.3F + 0.7F, progress * progress * 0.3F + 0.35F);
        sunriseColor[1] = Mth.lerp(potato, progress * progress * 0.7F + 0.2F, progress * 0.7F + 0.2F);
        sunriseColor[2] = 0.2F;
        sunriseColor[3] = alpha;
        return sunriseColor;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        // Reference OriginOverworld uses native thick fog; keep our night colors.
        return true;
    }
}
