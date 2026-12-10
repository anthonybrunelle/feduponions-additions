package com.pantzer101.fuoadditions.starfall;

import java.util.UUID;

import javax.annotation.Nullable;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A Star Shower in progress. It stands invisibly on the ground where the arrow landed and runs the show:
 * <ol>
 *   <li>Charge-up: a turning circle with a star drawn in it lights up on the ground, a swirling rift opens in the sky
 *       and a beam of starlight points down at the target.</li>
 *   <li>The rift fires its stars one after another at random spots in the circle.</li>
 *   <li>Last, a big comet comes down on the center and the rift closes.</li>
 * </ol>
 * The visuals are drawn on each client from the synced sky angle and rift distance; the server only launches the stars.
 */
public class StarShower extends Entity {
    public static final int STARS = 8;
    /** Radius of the circle the stars land in. */
    public static final double SPREAD = 5.0;
    /** Ticks of charge-up before the first star. */
    public static final int CHARGE = 20;
    private static final int LAUNCH_EVERY = 4;
    public static final int COMET_AT = CHARGE + STARS * LAUNCH_EVERY + 6;
    /** The rift closes and the circle fades this long after the comet launches. */
    public static final int LIFE = COMET_AT + 22;
    private static final double SKY_HEIGHT = 18;
    private static final double RIFT_RADIUS = 2.4;
    private static final double STAR_SPEED = 1.5;
    private static final double COMET_SPEED = 1.1;

    private static final EntityDataAccessor<Float> SIDE = SynchedEntityData.defineId(StarShower.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SKY = SynchedEntityData.defineId(StarShower.class, EntityDataSerializers.FLOAT);

    @Nullable
    private UUID ownerId;

    public StarShower(EntityType<? extends StarShower> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Starts a Star Shower over {@code at} (snapped down to the ground below it). */
    public static void call(ServerLevel level, Vec3 at, @Nullable Entity owner) {
        StarShower shower = new StarShower(FedUpOnionsAdditions.STAR_SHOWER.get(), level);
        BlockHitResult ground = level.clip(new ClipContext(at.add(0, 0.25, 0), at.subtract(0, 8, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
        Vec3 center = ground.getType() == HitResult.Type.MISS ? at : ground.getLocation();
        shower.setPos(center);
        if (owner != null) shower.ownerId = owner.getUUID();

        // Everything comes in from one side of the sky, at a slant. Under a roof the rift opens just below the ceiling.
        float side = level.getRandom().nextFloat() * Mth.TWO_PI;
        Vec3 up = upFrom(side);
        BlockHitResult roof = level.clip(new ClipContext(center.add(0, 0.5, 0), center.add(up.scale(SKY_HEIGHT)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        double sky = roof.getType() == HitResult.Type.MISS ? SKY_HEIGHT : Math.max(2.0, roof.getLocation().distanceTo(center) - 0.75);
        shower.entityData.set(SIDE, side);
        shower.entityData.set(SKY, (float) sky);
        level.addFreshEntity(shower);
        com.pantzer101.fuoadditions.ModAdvancements.award(owner, com.pantzer101.fuoadditions.ModAdvancements.STAR_SHOWER);

        level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0f, 0.6f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.8f);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.35f, 1.9f);
    }

    /** Unit vector from the ground up to the rift. */
    private static Vec3 upFrom(float side) {
        return new Vec3(-Math.cos(side) * 0.45, 1.0, -Math.sin(side) * 0.45).normalize();
    }

    private Vec3 riftCenter() {
        return position().add(upFrom(entityData.get(SIDE)).scale(entityData.get(SKY)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIDE, 0.0f);
        builder.define(SKY, (float) SKY_HEIGHT);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            drawCircle();
            drawRift();
            if (tickCount >= CHARGE / 2 && tickCount < CHARGE) drawBeam();
            return;
        }
        if (!(level() instanceof ServerLevel server)) return;

        int sinceCharge = tickCount - CHARGE;
        if (sinceCharge >= 0 && sinceCharge < STARS * LAUNCH_EVERY && sinceCharge % LAUNCH_EVERY == 0) launchStar(server);
        if (tickCount == COMET_AT) launchComet(server);
        if (tickCount >= LIFE) discard();
    }

    private void launchStar(ServerLevel server) {
        Vec3 rift = riftCenter();
        Vec3 from = rift.add(pointInDisk(RIFT_RADIUS * 0.6));
        double angle = random.nextDouble() * Mth.TWO_PI;
        double distance = Math.sqrt(random.nextDouble()) * SPREAD;
        Vec3 target = position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        server.addFreshEntity(new FallingStar(server, from, target.subtract(from).normalize().scale(STAR_SPEED), owner(), false));
        server.sendParticles(FedUpOnionsAdditions.STAR_SPARKLE.get(), from.x, from.y, from.z, 12, 0.2, 0.2, 0.2, 0.2);
        server.playSound(null, rift.x, rift.y, rift.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2.0f, 1.3f + random.nextFloat() * 0.4f);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 0.8f + random.nextFloat() * 0.8f);
    }

    private void launchComet(ServerLevel server) {
        Vec3 rift = riftCenter();
        server.addFreshEntity(new FallingStar(server, rift, position().subtract(rift).normalize().scale(COMET_SPEED), owner(), true));
        server.sendParticles(ParticleTypes.FLASH, rift.x, rift.y, rift.z, 1, 0, 0, 0, 0);
        server.sendParticles(FedUpOnionsAdditions.STAR_SPARKLE.get(), rift.x, rift.y, rift.z, 60, 0.6, 0.6, 0.6, 0.4);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0f, 0.7f);
        server.playSound(null, rift.x, rift.y, rift.z, SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.PLAYERS, 1.5f, 1.5f);
    }

    private Vec3 pointInDisk(double radius) {
        double angle = random.nextDouble() * Mth.TWO_PI;
        double r = Math.sqrt(random.nextDouble()) * radius;
        return new Vec3(Math.cos(angle) * r, 0, Math.sin(angle) * r);
    }

    // ---- Client visuals ----

    /** 0 → 1 over the charge-up, 1 → 0 as the shower ends. */
    private float strength() {
        float in = Math.min(1.0f, tickCount / (float) CHARGE);
        float out = Mth.clamp((LIFE - tickCount) / 12.0f, 0.0f, 1.0f);
        return Math.min(in, out);
    }

    /** A turning ring with a five-pointed star in it, lights running along the star's lines, and a counter-turning inner ring. */
    private void drawCircle() {
        float strength = strength();
        if (strength <= 0) return;
        Vec3 c = position().add(0, 0.08, 0);
        double turn = tickCount * 0.05;

        int ringPoints = Math.max(1, Math.round(26 * strength));
        for (int i = 0; i < ringPoints; i++) {
            double a = turn + (i + random.nextDouble()) * Mth.TWO_PI / ringPoints;
            spark(c.add(Math.cos(a) * SPREAD, 0, Math.sin(a) * SPREAD), -Math.sin(a) * 0.04, 0.005, Math.cos(a) * 0.04);
        }
        for (int i = 0; i < Math.max(1, Math.round(8 * strength)); i++) {
            double a = -turn * 1.6 + (i + random.nextDouble()) * Mth.TWO_PI / 8;
            spark(c.add(Math.cos(a) * SPREAD * 0.45, 0, Math.sin(a) * SPREAD * 0.45), 0, 0.01, 0);
        }

        // The star: point i joins point i+2. While charging, its lines draw themselves outwards from each point.
        float drawn = Math.min(1.0f, tickCount / (CHARGE * 0.75f));
        for (int i = 0; i < 5; i++) {
            Vec3 from = starPoint(c, turn, i);
            Vec3 to = starPoint(c, turn, i + 2);
            for (int k = 0; k < 2; k++) {
                spark(from.lerp(to, random.nextDouble() * drawn), 0, 0.01, 0);
            }
            // A bright light runs along each line
            double run = (tickCount * 0.06 + i * 0.2) % 1.0;
            if (run <= drawn) level().addParticle(ParticleTypes.END_ROD, from.lerp(to, run).x, c.y + 0.05, from.lerp(to, run).z, 0, 0.01, 0);
        }

        // Motes rise from the circle
        if (random.nextFloat() < strength) {
            Vec3 p = c.add(pointInDisk(SPREAD));
            level().addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0.04 + random.nextDouble() * 0.04, 0);
        }
    }

    private static Vec3 starPoint(Vec3 center, double turn, int i) {
        double a = turn + i * Mth.TWO_PI / 5 - Mth.HALF_PI;
        return center.add(Math.cos(a) * SPREAD, 0, Math.sin(a) * SPREAD);
    }

    /** A swirling ring with spiral arms in the sky, tilted to face the target. Grows open during the charge, shrinks shut at the end. */
    private void drawRift() {
        float strength = strength();
        if (strength <= 0) return;
        Vec3 center = riftCenter();
        Vec3 axis = upFrom(entityData.get(SIDE));
        Vec3 u = axis.cross(new Vec3(0, 0, 1)).normalize();
        if (u.lengthSqr() < 1.0e-4) u = new Vec3(1, 0, 0);
        Vec3 v = axis.cross(u).normalize();
        double radius = RIFT_RADIUS * strength;
        double spin = tickCount * 0.25;

        for (int i = 0; i < 16; i++) {
            double a = spin + (i + random.nextDouble()) * Mth.TWO_PI / 16;
            Vec3 dir = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            Vec3 tangent = u.scale(-Math.sin(a)).add(v.scale(Math.cos(a)));
            Vec3 p = center.add(dir.scale(radius));
            spark(p, tangent.x * 0.12, tangent.y * 0.12, tangent.z * 0.12);
        }
        // Three spiral arms winding into the middle
        for (int arm = 0; arm < 3; arm++) {
            for (int k = 1; k <= 3; k++) {
                double f = (k + random.nextDouble()) / 4.0;
                double a = spin * 1.5 + arm * Mth.TWO_PI / 3 + f * 2.5;
                Vec3 p = center.add(u.scale(Math.cos(a) * radius * f)).add(v.scale(Math.sin(a) * radius * f));
                spark(p, 0, 0, 0);
            }
        }
        if (tickCount % 3 == 0) level().addParticle(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z,
                (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3);
    }

    /** A thin line of light from the rift to the center: a warning of where the comet will fall. */
    private void drawBeam() {
        Vec3 from = riftCenter();
        Vec3 to = position();
        for (int i = 0; i < 6; i++) {
            Vec3 p = from.lerp(to, random.nextDouble());
            level().addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
        }
    }

    private void spark(Vec3 at, double xd, double yd, double zd) {
        ParticleOptions sparkle = FedUpOnionsAdditions.STAR_SPARKLE.get();
        level().addParticle(sparkle, at.x, at.y, at.z, xd, yd, zd);
    }

    @Nullable
    private Entity owner() {
        return ownerId != null && level() instanceof ServerLevel server ? server.getEntity(ownerId) : null;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public boolean shouldBeSaved() {
        return false; // a shower doesn't outlive a reload
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
