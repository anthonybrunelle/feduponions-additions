package com.pantzer101.fuoadditions.starfall;

import java.util.UUID;

import javax.annotation.Nullable;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;
import com.pantzer101.fuoadditions.ServerConfig;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One star from a Star Shower (or the comet that ends it). Streaks down in a straight line trailing sparkles, then bursts where it lands,
 * hurting mobs nearby (never its owner or the owner's pets). It doesn't break blocks.
 */
public class FallingStar extends Entity {
    // Damage is in ServerConfig (starDamage, cometDamage)
    public static final double BLAST_RADIUS = 3.25;
    /** The comet that ends every shower hits harder and wider. */
    public static final double COMET_BLAST_RADIUS = 4.5;
    private static final int MAX_LIFE = 100;

    private static final EntityDataAccessor<Boolean> COMET = SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID ownerId;

    public FallingStar(EntityType<? extends FallingStar> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public FallingStar(Level level, Vec3 start, Vec3 velocity, @Nullable Entity owner, boolean comet) {
        this(FedUpOnionsAdditions.FALLING_STAR.get(), level);
        setPos(start);
        setDeltaMovement(velocity);
        if (owner != null) ownerId = owner.getUUID();
        entityData.set(COMET, comet);
    }

    public boolean isComet() {
        return entityData.get(COMET);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COMET, false);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 pos = position();
        Vec3 motion = getDeltaMovement();
        Vec3 next = pos.add(motion);

        if (level().isClientSide) {
            trail(pos, motion);
        } else {
            HitResult ground = level().clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
            var mobs = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(motion).inflate(0.3), this::canHurt);
            if (!mobs.isEmpty()) {
                explode(mobs.get(0).getBoundingBox().getCenter()); // burst right on the mob it hit
                discard();
                return;
            }
            if (ground.getType() != HitResult.Type.MISS || tickCount > MAX_LIFE) {
                explode(ground.getType() != HitResult.Type.MISS ? ground.getLocation() : pos);
                discard();
                return;
            }
        }
        setPos(next);
    }

    /** A bright head and a long tail of sparkles behind it. The comet's is thicker, throws sparks and has two strands spiralling round it. */
    private void trail(Vec3 pos, Vec3 motion) {
        var sparkle = FedUpOnionsAdditions.STAR_SPARKLE.get();
        boolean comet = isComet();
        int count = comet ? 16 : 6;
        double spread = comet ? 0.25 : 0.08;
        for (int i = 0; i < count; i++) {
            Vec3 p = pos.subtract(motion.scale((double) i / count));
            level().addParticle(sparkle, p.x + random.nextGaussian() * spread, p.y + random.nextGaussian() * spread, p.z + random.nextGaussian() * spread,
                    random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
        level().addParticle(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 0, 0, 0);
        if (!comet) return;

        Vec3 dir = motion.normalize();
        Vec3 u = dir.cross(new Vec3(0, 1, 0));
        u = u.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : u.normalize();
        Vec3 v = dir.cross(u);
        for (int strand = 0; strand < 2; strand++) {
            double a = tickCount * 0.9 + strand * Math.PI;
            Vec3 p = pos.add(u.scale(Math.cos(a) * 0.6)).add(v.scale(Math.sin(a) * 0.6));
            level().addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
        }
        for (int i = 0; i < 3; i++) {
            level().addParticle(ParticleTypes.FIREWORK, pos.x, pos.y, pos.z, random.nextGaussian() * 0.15, random.nextGaussian() * 0.15, random.nextGaussian() * 0.15);
        }
        if (tickCount % 2 == 0) level().addParticle(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    private void explode(Vec3 at) {
        if (!(level() instanceof ServerLevel server)) return;
        boolean comet = isComet();
        double radius = comet ? COMET_BLAST_RADIUS : BLAST_RADIUS;
        var sparkle = FedUpOnionsAdditions.STAR_SPARKLE.get();
        server.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        server.sendParticles(sparkle, at.x, at.y + 0.2, at.z, comet ? 120 : 40, 0.3, 0.3, 0.3, comet ? 0.6 : 0.35);
        server.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 0.2, at.z, comet ? 40 : 12, 0.2, 0.2, 0.2, comet ? 0.35 : 0.15);
        // A shockwave rolls out along the ground to the edge of the blast, where a ring lights up the area that was hit.
        // Sparkles slow by x0.88 a tick, so they cover about 6x their starting speed while still bright.
        shockwave(server, at, sparkle, comet ? 48 : 24, radius / 6);
        outline(server, at, sparkle, radius);
        server.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.6, at.z, comet ? 24 : 8, radius * 0.4, 0.5, radius * 0.4, 0.01);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.5f, 0.8f + random.nextFloat() * 0.4f);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.8f, 1.2f);
        if (comet) {
            shockwave(server, at, ParticleTypes.END_ROD, 32, radius * 0.09); // end rods slow by x0.91: they travel ~11x their speed
            server.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 3, 0.6, 0.3, 0.6, 0);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 2.5f, 0.6f);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.8f, 1.4f);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.0f, 0.6f);
        }

        float damage = (float) (comet ? ServerConfig.COMET_DAMAGE.get() : ServerConfig.STAR_DAMAGE.get()).doubleValue();
        Entity owner = owner();
        DamageSource source = server.damageSources().source(DamageTypes.FIREWORKS, this, owner);
        AABB area = new AABB(at, at).inflate(radius);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, area, this::canHurt)) {
            if (target.distanceToSqr(at) <= radius * radius && target.hurt(source, damage) && comet && target.isDeadOrDying()) {
                com.pantzer101.fuoadditions.ModAdvancements.award(owner, com.pantzer101.fuoadditions.ModAdvancements.COMET_KILL);
            }
        }
    }

    /** Particles flung outwards flat along the ground in a ring. */
    private void shockwave(ServerLevel server, Vec3 at, ParticleOptions particle, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            // count 0 makes sendParticles use the offsets as a velocity
            server.sendParticles(particle, at.x, at.y + 0.15, at.z, 0, Math.cos(a), 0, Math.sin(a), speed);
        }
    }

    /** A ring of sparkles standing exactly on the edge of the blast, drifting slowly upwards. */
    private void outline(ServerLevel server, Vec3 at, ParticleOptions particle, double radius) {
        int count = (int) Math.ceil(radius * 9);
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            server.sendParticles(particle, at.x + Math.cos(a) * radius, at.y + 0.15, at.z + Math.sin(a) * radius, 0, 0, 1, 0, 0.03);
        }
    }

    /** Not the shooter, their pets or teammates. */
    private boolean canHurt(LivingEntity target) {
        if (!target.isAlive()) return false;
        Entity owner = owner();
        if (owner == null) return true;
        if (target == owner || target.isAlliedTo(owner)) return false;
        if (target instanceof Player && !ServerConfig.SHOWER_HURTS_PLAYERS.get()) return false;
        return !(target instanceof OwnableEntity pet && owner.equals(pet.getOwner()));
    }

    @Nullable
    private Entity owner() {
        return ownerId != null && level() instanceof ServerLevel server ? server.getEntity(ownerId) : null;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128; // visible from far away
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        entityData.set(COMET, tag.getBoolean("Comet"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putBoolean("Comet", isComet());
    }
}
