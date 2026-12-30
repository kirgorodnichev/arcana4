package dev.arcana.wands.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class MagicParticle extends TextureSheetParticle {
    private final float baseSize;

    protected MagicParticle(ClientLevel level, double x, double y, double z,
                            double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd);
        this.friction = 0.92f;
        this.gravity = 0.0f;
        this.lifetime = 18 + this.random.nextInt(14);
        this.baseSize = 0.14f + this.random.nextFloat() * 0.14f;
        this.quadSize = this.baseSize;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = (float) this.age / (float) this.lifetime;
        this.alpha = Math.max(0.0f, 1.0f - progress * progress);
        this.quadSize = this.baseSize * (1.0f + (float) Math.sin(progress * Math.PI) * 0.45f);
        this.roll += 0.12f;
        this.oRoll = this.roll;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0; // Always glowing fullbright!
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z, double xd, double yd, double zd) {
            return new MagicParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
