package com.pantzer101.fuoadditions.sprinkler;

import com.pantzer101.fuoadditions.ServerConfig;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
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
        if (--sprinkler.cooldown > 0) return;
        sprinkler.cooldown = ServerConfig.SPRINKLER_INTERVAL_TICKS.getAsInt();

        int cost = ServerConfig.SPRINKLER_WATER_PER_SPRAY.getAsInt();
        boolean running = !level.hasNeighborSignal(pos) // redstone turns it off
                && sprinkler.tank.drain(cost, IFluidHandler.FluidAction.SIMULATE).getAmount() >= cost;
        sprinkler.updateWaterTicket(running);
        if (!running) return;

        sprinkler.tank.drain(cost, IFluidHandler.FluidAction.EXECUTE);
        sprinkler.spray((ServerLevel) level, pos);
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
