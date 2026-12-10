package com.pantzer101.fuoadditions.sprinkler;

import com.pantzer101.fuoadditions.ServerConfig;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import java.util.UUID;

import org.joml.Vector3f;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.FarmlandWaterManager;
import net.neoforged.neoforge.common.ticket.AABBTicket;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class SprinklerBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4000;
    /** Crops the spray speeds up: every crop, plus Farmer's Delight rice (which isn't in minecraft:crops). */
    public static final TagKey<net.minecraft.world.level.block.Block> BOOSTED = TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "sprinkler_boosted"));

    final FluidTank tank = new FluidTank(CAPACITY, fluid -> fluid.is(FluidTags.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level != null && !level.isClientSide) {
                // Keep comparators up to date
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    };

    private int cooldown;
    private AABBTicket waterTicket;
    private int ticketRadius;

    public SprinklerBlockEntity(BlockPos pos, BlockState state) {
        super(FedUpOnionsAdditions.SPRINKLER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Lets pipes (including Create's) fill the tank from any side. */
    public static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, FedUpOnionsAdditions.SPRINKLER_BLOCK_ENTITY.get(),
                (sprinkler, side) -> sprinkler.tank);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SprinklerBlockEntity sprinkler) {
        if (sprinkler.outlineTicks > 0) sprinkler.drawOutline((ServerLevel) level);
        if (--sprinkler.cooldown > 0) return;
        sprinkler.cooldown = ServerConfig.SPRINKLER_INTERVAL_TICKS.getAsInt();

        // Out in the rain it slowly fills itself
        int rain = ServerConfig.SPRINKLER_RAIN_WATER.getAsInt();
        if (rain > 0 && level.isRainingAt(pos.above())) {
            sprinkler.tank.fill(new FluidStack(Fluids.WATER, rain), IFluidHandler.FluidAction.EXECUTE);
        }

        boolean running = sprinkler.status() == Status.RUNNING;
        sprinkler.updateWaterTicket(running);
        if (!running) return;

        sprinkler.tank.drain(ServerConfig.SPRINKLER_WATER_PER_SPRAY.getAsInt(), IFluidHandler.FluidAction.EXECUTE);
        sprinkler.spray((ServerLevel) level, pos);
    }

    public enum Status { RUNNING, POWERED, DRY }

    /** Whether it sprays next time: a redstone signal turns it off, and it needs enough water for a spray. */
    public Status status() {
        if (level != null && level.hasNeighborSignal(worldPosition)) return Status.POWERED;
        int cost = ServerConfig.SPRINKLER_WATER_PER_SPRAY.getAsInt();
        return tank.getFluidAmount() >= cost ? Status.RUNNING : Status.DRY;
    }

    // ------------------------------------------------------------------ showing the area

    private static final int OUTLINE_TICKS = 100;
    private static final DustParticleOptions OUTLINE = new DustParticleOptions(new Vector3f(0.35f, 0.7f, 1.0f), 1.0f);
    private int outlineTicks;
    private UUID outlineViewer;

    /** Outlines the watered area for a few seconds, for this player only. */
    public void showArea(ServerPlayer player) {
        outlineTicks = OUTLINE_TICKS;
        outlineViewer = player.getUUID();
    }

    private void drawOutline(ServerLevel level) {
        if (--outlineTicks % 10 != 0) return;
        if (!(level.getPlayerByUUID(outlineViewer) instanceof ServerPlayer viewer)) {
            outlineTicks = 0;
            return;
        }
        int r = ServerConfig.SPRINKLER_RADIUS.getAsInt();
        double minX = worldPosition.getX() - r, maxX = worldPosition.getX() + r + 1;
        double minZ = worldPosition.getZ() - r, maxZ = worldPosition.getZ() + r + 1;
        double y = worldPosition.getY() + 0.1;
        for (double d = 0; d <= maxX - minX; d += 0.5) {
            outlinePoint(level, viewer, minX + d, y, minZ);
            outlinePoint(level, viewer, minX + d, y, maxZ);
            outlinePoint(level, viewer, minX, y, minZ + d);
            outlinePoint(level, viewer, maxX, y, minZ + d);
        }
    }

    private static void outlinePoint(ServerLevel level, ServerPlayer viewer, double x, double y, double z) {
        level.sendParticles(viewer, OUTLINE, true, x, y, z, 1, 0, 0, 0, 0);
    }

    /**
     * While running, the whole area counts as "near water" for farmland, so it never dries out between sprays.
     * Uses NeoForge's farmland water tickets; dropped as soon as the Sprinkler stops.
     */
    private void updateWaterTicket(boolean running) {
        int radius = ServerConfig.SPRINKLER_RADIUS.getAsInt();
        if (waterTicket != null && (!running || ticketRadius != radius)) {
            waterTicket.invalidate();
            waterTicket = null;
        }
        if (running && waterTicket == null && level != null) {
            AABB area = new AABB(
                    worldPosition.getX() - radius, worldPosition.getY() - 2, worldPosition.getZ() - radius,
                    worldPosition.getX() + radius + 1, worldPosition.getY() + 2, worldPosition.getZ() + radius + 1);
            waterTicket = FarmlandWaterManager.addAABBTicket(level, area);
            waterTicket.validate();
            ticketRadius = radius;
        }
    }

    public boolean isWateringArea() {
        return waterTicket != null && waterTicket.isValid();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        updateWaterTicket(false);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        updateWaterTicket(false);
    }

    private void spray(ServerLevel level, BlockPos center) {
        int radius = ServerConfig.SPRINKLER_RADIUS.getAsInt();
        double growthChance = ServerConfig.SPRINKLER_GROWTH_CHANCE.getAsDouble();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -2; dy <= 1; dy++) {
                    p.setWithOffset(center, dx, dy, dz);
                    BlockState state = level.getBlockState(p);

                    if (state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                        level.setBlock(p, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), 2);
                    } else if (state.is(BOOSTED) && state.isRandomlyTicking()
                            && level.random.nextDouble() < growthChance) {
                        state.randomTick(level, p.immutable(), level.random);
                    }
                }
            }
        }

        // A ring of splashes that rotates a little each spray
        double spin = level.getGameTime() * 0.15;
        for (int i = 0; i < 16; i++) {
            double angle = spin + i * Math.PI / 8;
            double dist = 1.0 + level.random.nextDouble() * (radius - 0.5);
            level.sendParticles(ParticleTypes.SPLASH,
                    center.getX() + 0.5 + Math.cos(angle) * dist, center.getY() + 0.7, center.getZ() + 0.5 + Math.sin(angle) * dist,
                    3, 0.1, 0.05, 0.1, 0.0);
        }
        // A soft spray hiss every time, with a little pitch variation
        level.playSound(null, center, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS,
                0.2f, 1.6f + level.random.nextFloat() * 0.3f);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("tank"));
    }
}
