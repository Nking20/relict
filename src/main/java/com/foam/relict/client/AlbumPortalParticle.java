package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.PortalParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Portal-shaped swirl using the album portal's teal palette instead of vanilla purple. */
@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class AlbumPortalParticle extends PortalParticle {
    private AlbumPortalParticle(ClientLevel level, double x, double y, double z,
                                double xSpeed, double ySpeed, double zSpeed) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        float f = this.random.nextFloat() * 0.35F + 0.65F;
        this.rCol = f * 0.29F;
        this.gCol = f * 0.82F;
        this.bCol = f * 0.75F;
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.ALBUM_PORTAL.get(), Provider::new);
    }

    private static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        private Provider(SpriteSet sprite) {
            this.sprite = sprite;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            var particle = new AlbumPortalParticle(level, x, y, z, xSpeed, ySpeed, zSpeed);
            particle.pickSprite(sprite);
            return particle;
        }
    }
}
