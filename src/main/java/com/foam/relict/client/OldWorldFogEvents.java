package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegion;
import com.mojang.blaze3d.shaders.FogShape;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Old-style linear distance haze, without changing other worlds or status-effect fog. */
@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT)
public final class OldWorldFogEvents {
    // A six-chunk horizon keeps distant silhouettes inside the haze even
    // when the client renders much farther. Do not change global video options.
    private static final float MAX_AIR_FOG_DISTANCE = 96.0F;
    private static final ResourceLocation OLD_OCEAN = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_ocean");
    private static final List<Particle> VOID_PARTICLES = new ArrayList<>(6);

    private OldWorldFogEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderFog(ViewportEvent.RenderFog event) {
        var level = Minecraft.getInstance().level;
        if (event.isCanceled() || event.getType() != FogType.NONE || !usesAirFog(level, event.getCamera())) return;
        float potato = potatoBlend(level, event.getCamera());
        float sky = Math.max(skyVisibility(level, event.getCamera()), potato);
        float originalEnd = event.getFarPlaneDistance();
        // The dimension's native thick-fog branch halves the configured viewing range.
        float skyEnd = Float.isFinite(originalEnd) ? Math.min(192.0F, 2.0F * originalEnd) : 192.0F;
        float end = Mth.lerp(sky, legacyEnd(originalEnd), skyEnd);
        if (end <= 0) return;
        float depth = depthStrength(level, event.getCamera());
        end = Mth.lerp(depth, end, Math.min(end, 22.0F));
        float limit = com.foam.relict.world.OldSky.fogLimit(level.getDayTime());
        if (limit < 192) end = Mth.lerp(potato, Math.min(end, limit), end);
        // The sky must fade into the same horizon, not sit sharp behind fogged
        // terrain. Sky geometry starts blending immediately; nearby blocks do not.
        boolean skyGeometry = event.getMode() == FogMode.FOG_SKY;
        event.setNearPlaneDistance(skyGeometry ? Mth.lerp(potato, 0.0F, 512.0F)
                : Mth.lerp(sky, legacyStart(event.getNearPlaneDistance(), end), end * 0.55F));
        event.setFarPlaneDistance(skyGeometry ? Mth.lerp(potato, end, 768.0F) : end);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fogColor(ViewportEvent.ComputeFogColor event) {
        var level = Minecraft.getInstance().level;
        if (!usesAirFog(level, event.getCamera())) return;
        // A slightly greyer air layer, not a white overlay: retain the incoming
        // luminance so night, underground darkness, rain and night vision survive.
        float gray = event.getRed() * 0.299F + event.getGreen() * 0.587F + event.getBlue() * 0.114F;
        float depth = depthStrength(level, event.getCamera());
        float potato = potatoBlend(level, event.getCamera());
        float blue = com.foam.relict.world.OldSky.blue(level) ? (1-potato)*(1-depth) : 0;
        event.setRed(voidChannel(Mth.lerp(potato, hazeChannel(event.getRed(), gray), event.getRed()), gray, depth)*(1-.22F*blue));
        event.setGreen(voidChannel(Mth.lerp(potato, hazeChannel(event.getGreen(), gray), event.getGreen()), gray, depth));
        event.setBlue(Math.min(1,voidChannel(Mth.lerp(potato, hazeChannel(event.getBlue(), gray), event.getBlue()), gray, depth)*(1+.22F*blue)));
    }

    @SubscribeEvent
    public static void particles(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        var camera = minecraft.gameRenderer.getMainCamera();
        float depth = usesAirFog(level, camera) ? depthStrength(level, camera) : 0.0F;
        var setting = minecraft.options.particles().get();
        if (depth <= 0.2F || !VoidFogConfig.PARTICLES.get() || setting == ParticleStatus.MINIMAL) {
            VOID_PARTICLES.forEach(Particle::remove);
            VOID_PARTICLES.clear();
            return;
        }
        VOID_PARTICLES.removeIf(particle -> !particle.isAlive());
        int interval = setting == ParticleStatus.DECREASED ? 24 : 12;
        if (minecraft.isPaused() || minecraft.player == null || minecraft.player.tickCount % interval != 0
                || VOID_PARTICLES.size() >= 6 || level.random.nextFloat() > depth) return;
        var origin = camera.getPosition();
        double x = origin.x + (level.random.nextDouble() - 0.5) * 12;
        double y = origin.y + (level.random.nextDouble() - 0.5) * 6;
        double z = origin.z + (level.random.nextDouble() - 0.5) * 12;
        var pos = BlockPos.containing(x, y, z);
        if (!level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && level.getBlockState(pos).isAir()) {
            var particle = minecraft.particleEngine.createParticle(ParticleTypes.ASH, x, y, z, 0, 0, 0);
            if (particle != null) VOID_PARTICLES.add(particle);
        }
    }

    private static boolean usesAirFog(ClientLevel level, Camera camera) {
        if (level == null || !level.dimension().equals(OldWorldKeys.OLD_WORLD)
                || !camera.isInitialized() || camera.getFluidInCamera() != FogType.NONE) return false;
        return !(camera.getEntity() instanceof LivingEntity living)
                || !(living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
    }

    private static float depthStrength(ClientLevel level, Camera camera) {
        if (!VoidFogConfig.SPEC.isLoaded() || !VoidFogConfig.ENABLED.get()) return 0;
        int distance = Math.min(level.getHeight(), VoidFogConfig.START_DISTANCE.get());
        return depthCurve(camera.getPosition().y - level.getMinBuildHeight(), distance)
                * VoidFogConfig.INTENSITY.get().floatValue();
    }

    private static float skyVisibility(ClientLevel level, Camera camera) {
        double y = camera.getPosition().y;
        float high = (float) Mth.clamp((y - 124) / 16, 0, 1);
        if (y < level.getSeaLevel() - 1 || camera.getXRot() >= -10) return high;
        if (!level.getBiome(camera.getBlockPosition()).is(OLD_OCEAN)) return high;
        return Math.max(high, Mth.clamp((-camera.getXRot() - 10) / 25, 0, 1));
    }

    public static float potatoBlend(ClientLevel level, Camera camera) {
        if (level == null || !level.dimension().equals(OldWorldKeys.OLD_WORLD) || !camera.isInitialized()) return 0;
        var position = camera.getPosition();
        int x = Mth.floor(position.x / 16) * 16;
        int z = Mth.floor(position.z / 16) * 16;
        int y = Mth.floor(position.y);
        float dx = (float)((position.x - x) / 16);
        float dz = (float)((position.z - z) / 16);
        float north = Mth.lerp(dx, potatoAt(level, x, y, z), potatoAt(level, x + 16, y, z));
        float south = Mth.lerp(dx, potatoAt(level, x, y, z + 16), potatoAt(level, x + 16, y, z + 16));
        return Mth.lerp(dz, north, south);
    }

    private static float potatoAt(ClientLevel level, int x, int y, int z) {
        return PotatoRegion.contains(level.getBiome(new BlockPos(x, y, z))) ? 1 : 0;
    }

    static float depthCurve(double heightAboveBottom, int startDistance) {
        float depth = (float) Mth.clamp(1 - heightAboveBottom / startDistance, 0, 1);
        return depth * depth * (3 - 2 * depth);
    }

    private static float voidChannel(float color, float gray, float depth) {
        return Mth.lerp(depth, color, gray * 0.16F);
    }

    static float hazeChannel(float color, float gray) {
        return color * 0.75F + gray * 0.25F;
    }

    static float legacyEnd(float vanillaEnd) {
        return Float.isFinite(vanillaEnd) ? Math.max(0, Math.min(MAX_AIR_FOG_DISTANCE, vanillaEnd)) : MAX_AIR_FOG_DISTANCE;
    }

    static float legacyStart(float vanillaNear, float end) {
        float candidate = Float.isFinite(vanillaNear) ? vanillaNear : end * 0.05F;
        return Math.max(0, Math.min(candidate, end * 0.05F));
    }
}
