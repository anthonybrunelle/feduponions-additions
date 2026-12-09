package com.pantzer101.fuoadditions.starfall;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * A glowing, twinkling star sparkle in white, gold, pale blue or lavender.
 * Fully bright (glows in the dark), shrinks through 4 frames from a 4-point star down to a dot.
 */
public class StarSparkleParticle extends TextureSheetParticle {
    private static final int[] COLORS = { 0xFFFFFF, 0xFFE680, 0x9FD8FF, 0xD9B8FF, 0xFFFFFF };
    private static final int FULL_BRIGHT = 0xF000F0;

    private final SpriteSet sprites;
    private final float baseSize;
    private final float twinklePhase;

    protected StarSparkleParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.friction = 0.88f;
        this.gravity = 0.0f;
        this.hasPhysics = false;
        this.lifetime = 14 + random.nextInt(12);
        this.baseSize = 0.07f + random.nextFloat() * 0.07f;
        this.quadSize = baseSize;
        this.twinklePhase = random.nextFloat() * Mth.TWO_PI;
        int color = COLORS[random.nextInt(COLORS.length)];
        setColor(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        setSpriteFromAge(sprites);
        // Twinkle: flicker brightness while fading out
        float life = (float) age / lifetime;
        alpha = (1.0f - life * life) * (0.75f + 0.25f * Mth.sin(age * 1.3f + twinklePhase));
    }

    @Override
    public float getQuadSize(float partialTicks) {
        float life = (age + partialTicks) / lifetime;
        return baseSize * (1.0f - life * 0.5f);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return FULL_BRIGHT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new StarSparkleParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
