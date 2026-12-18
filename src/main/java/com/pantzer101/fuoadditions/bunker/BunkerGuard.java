package com.pantzer101.fuoadditions.bunker;

import java.util.ArrayList;
import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bunker Guard: a rusty robot sentry. Cracking a bunker's lock wakes 2-3 of them inside, so the loot has to be fought for.
 * Slow and tanky, hits hard, shrugs off knockback. Never burns in daylight and never despawns once woken.
 */
public class BunkerGuard extends Monster {
    public BunkerGuard(EntityType<? extends BunkerGuard> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, BunkerGuard.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ------------------------------------------------------------------ waking up in a bunker

    /** How many guards a bunker holds. */
    static final int MIN_GUARDS = 2, MAX_GUARDS = 3;

    /** Wakes guards on free floor inside the bunker's shell (the box around its walls). */
    static List<BunkerGuard> wakeInside(ServerLevel level, List<BlockPos> shell) {
        List<BunkerGuard> guards = new ArrayList<>();
        if (shell.isEmpty()) return guards;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : shell) {
            minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
        }
        // Floor spots inside the walls with room to stand
        List<BlockPos> spots = new ArrayList<>();
        for (int x = minX + 1; x < maxX; x++) {
            for (int z = minZ + 1; z < maxZ; z++) {
                BlockPos feet = new BlockPos(x, minY + 1, z);
                if (isOpen(level, feet) && isOpen(level, feet.above())) {
                    spots.add(feet);
                }
            }
        }
        int count = MIN_GUARDS + level.random.nextInt(MAX_GUARDS - MIN_GUARDS + 1);
        net.minecraft.Util.shuffle(spots, level.random);
        for (BlockPos spot : spots.subList(0, Math.min(count, spots.size()))) {
            BunkerGuard guard = FedUpOnionsAdditions.BUNKER_GUARD.get().create(level);
            if (guard == null) continue;
            guard.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.random.nextFloat() * 360, 0);
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            guard.setPersistenceRequired();
            level.addFreshEntity(guard);
            guards.add(guard);
        }
        if (!guards.isEmpty()) {
            BlockPos first = guards.get(0).blockPosition();
            level.playSound(null, first, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 1.0f, 0.5f);
        }
        return guards;
    }

    /** Room to stand: nothing solid, and not a cobweb. */
    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && !state.is(net.minecraft.world.level.block.Blocks.COBWEB);
    }

    // ------------------------------------------------------------------ sounds: metal

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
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
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.4f, 1.4f);
    }

    @Override
    public float getVoicePitch() {
        return 1.3f + (random.nextFloat() - 0.5f) * 0.1f;
    }
}
