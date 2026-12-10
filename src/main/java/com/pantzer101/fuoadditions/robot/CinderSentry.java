package com.pantzer101.fuoadditions.robot;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Cinder Sentry: a scorched robot that roams the Nether. Keeps its distance and fires blaze-style fireballs.
 * Fire immune (set on its entity type). Rare natural spawn in every Nether biome.
 */
public class CinderSentry extends Monster implements RangedAttackMob {
    /** Ticks between shots, at the shortest and longest. */
    static final int MIN_SHOT_DELAY = 30, MAX_SHOT_DELAY = 50;
    /** Starts shooting from this far away. */
    static final float RANGE = 16.0f;

    public CinderSentry(EntityType<? extends CinderSentry> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, MIN_SHOT_DELAY, MAX_SHOT_DELAY, RANGE));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, CinderSentry.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ------------------------------------------------------------------ charging up a shot

    /** Ticks of wind-up before each shot: arms up, flames gather, lights brighten. Shorter than MIN_SHOT_DELAY. */
    static final int CHARGE_TICKS = 20;
    /** Ticks left on the current charge; 0 when not charging. Synced so clients can animate it. */
    private static final EntityDataAccessor<Integer> CHARGE = SynchedEntityData.defineId(CinderSentry.class, EntityDataSerializers.INT);
    @Nullable
    private LivingEntity chargeTarget;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGE, 0);
    }

    public boolean isCharging() {
        return entityData.get(CHARGE) > 0;
    }

    /** 0 when idle, rising to 1 as the shot is about to go. */
    public float chargeProgress(float partialTick) {
        int left = entityData.get(CHARGE);
        if (left <= 0) return 0;
        return Mth.clamp((CHARGE_TICKS - left + partialTick) / CHARGE_TICKS, 0, 1);
    }

    /** The attack goal decides to shoot: start charging; the fireball goes when the charge is full. */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (isCharging()) return;
        chargeTarget = target;
        entityData.set(CHARGE, CHARGE_TICKS);
        playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0f, 1.5f);
    }

    @Override
    public void tick() {
        super.tick();
        int left = entityData.get(CHARGE);
        if (left <= 0) return;
        if (level().isClientSide) {
            gatherFlames(chargeProgress(0));
            return;
        }
        if (isDeadOrDying()) {
            entityData.set(CHARGE, 0);
            return;
        }
        if (chargeTarget != null) getLookControl().setLookAt(chargeTarget, 30, 30);
        entityData.set(CHARGE, --left);
        if (left == 0) {
            LivingEntity target = chargeTarget;
            chargeTarget = null;
            if (target != null && target.isAlive() && hasLineOfSight(target)) {
                shoot(target);
            } else {
                playSound(SoundEvents.FIRE_EXTINGUISH, 0.6f, 1.4f); // lost its target: the shot fizzles
            }
        }
    }

    /** Client: flames drawn in toward the chest, more of them as the charge builds. */
    private void gatherFlames(float progress) {
        Vec3 look = Vec3.directionFromRotation(0, yBodyRot);
        double cx = getX() + look.x * 0.35, cy = getY(0.6), cz = getZ() + look.z * 0.35;
        int count = 1 + (int) (progress * 3);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2, radius = 0.6 + random.nextDouble() * 0.4;
            double px = cx + Math.cos(angle) * radius, py = cy + (random.nextDouble() - 0.5) * 0.8, pz = cz + Math.sin(angle) * radius;
            level().addParticle(random.nextFloat() < 0.3f ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME,
                    px, py, pz, (cx - px) * 0.12, (cy - py) * 0.12, (cz - pz) * 0.12);
        }
    }

    /** One fireball from the chest, aimed at the target's middle with a little spread. */
    void shoot(LivingEntity target) {
        double startY = getY(0.6);
        double dx = target.getX() - getX();
        double dy = target.getY(0.5) - startY;
        double dz = target.getZ() - getZ();
        double spread = Math.sqrt(Math.sqrt(dx * dx + dz * dz)) * 0.1;
        Vec3 aim = new Vec3(random.triangle(dx, spread), dy, random.triangle(dz, spread)).normalize();
        SmallFireball fireball = new SmallFireball(level(), this, aim);
        fireball.setPos(getX() + aim.x * 0.6, startY, getZ() + aim.z * 0.6);
        level().addFreshEntity(fireball);
        playSound(SoundEvents.BLAZE_SHOOT, 1.0f, 0.8f + random.nextFloat() * 0.2f);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    // ------------------------------------------------------------------ sounds: hot metal

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_BURN;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.4f, 1.2f);
    }

    @Override
    public float getVoicePitch() {
        return 1.1f + (random.nextFloat() - 0.5f) * 0.1f;
    }
}
