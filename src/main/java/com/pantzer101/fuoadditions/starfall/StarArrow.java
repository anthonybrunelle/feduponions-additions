package com.pantzer101.fuoadditions.starfall;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * An arrow of starlight from the Starfall Bow. Glows, leaves a sparkle trail, flies flatter than a normal
 * arrow, bursts on impact and never lies around to be picked up. A "shower" arrow calls a star shower where it lands.
 */
public class StarArrow extends AbstractArrow {
    private static final EntityDataAccessor<Boolean> SHOWER = SynchedEntityData.defineId(StarArrow.class, EntityDataSerializers.BOOLEAN);
    private static final int MAX_FLIGHT_TICKS = 200;
    /** Vanilla arrows: 0.05. The bow's landing marker follows the same curve. */
    static final double GRAVITY = 0.02;

    public StarArrow(EntityType<? extends StarArrow> type, Level level) {
        super(type, level);
    }

    public StarArrow(Level level, LivingEntity owner, ItemStack bow, boolean shower) {
        super(FedUpOnionsAdditions.STAR_ARROW.get(), owner, level, new ItemStack(Items.ARROW), bow);
        this.pickup = Pickup.DISALLOWED;
        this.entityData.set(SHOWER, shower);
    }

    public boolean callsShower() {
        return entityData.get(SHOWER);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHOWER, false);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!inGround) trail();
        } else if (tickCount > MAX_FLIGHT_TICKS) {
            discard();
        }
    }

    private void trail() {
        var sparkle = FedUpOnionsAdditions.STAR_SPARKLE.get();
        Vec3 motion = getDeltaMovement();
        int count = callsShower() ? 4 : 2;
        for (int i = 0; i < count; i++) {
            double t = (double) i / count;
            double spread = callsShower() ? 0.12 : 0.06;
            level().addParticle(sparkle,
                    getX() - motion.x * t + random.nextGaussian() * spread,
                    getY() - motion.y * t + random.nextGaussian() * spread,
                    getZ() - motion.z * t + random.nextGaussian() * spread,
                    random.nextGaussian() * 0.01, random.nextGaussian() * 0.01, random.nextGaussian() * 0.01);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        impact(result.getLocation());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        impact(result.getLocation());
        discard(); // starlight doesn't stick around
    }

    private void impact(Vec3 at) {
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(FedUpOnionsAdditions.STAR_SPARKLE.get(), at.x, at.y, at.z, 20, 0.15, 0.15, 0.15, 0.15);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.0f, 1.4f);
        if (callsShower()) {
            entityData.set(SHOWER, false); // only once, even if it pierces
            StarShower.call(server, at, getOwner());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Shower", callsShower());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SHOWER, tag.getBoolean("Shower"));
    }
}
