package com.pantzer101.fuoadditions.trough;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

public class FeedingTroughBlockEntity extends BlockEntity {
    public static final int SLOTS = 9;
    /** How far it reaches, sideways and up/down. */
    public static final int RADIUS = 6, HEIGHT = 3;
    private static final int INTERVAL_TICKS = 40;

    final SimpleContainer food = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            FeedingTroughBlockEntity.this.setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    };
    private int cooldown;

    public FeedingTroughBlockEntity(BlockPos pos, BlockState state) {
        super(FedUpOnionsAdditions.FEEDING_TROUGH_BLOCK_ENTITY.get(), pos, state);
    }

    /** Lets hoppers and pipes fill it from any side. */
    public static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FedUpOnionsAdditions.FEEDING_TROUGH_BLOCK_ENTITY.get(),
                (trough, side) -> new InvWrapper(trough.food));
    }

    public SimpleContainer food() {
        return food;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FeedingTroughBlockEntity trough) {
        if (--trough.cooldown > 0) return;
        trough.cooldown = INTERVAL_TICKS;
        if (!trough.food.isEmpty()) trough.feed((ServerLevel) level, pos);
    }

    /** Feeds ready animals in pairs of the same kind, so food is never wasted on an animal with no partner. */
    private void feed(ServerLevel level, BlockPos pos) {
        AABB area = new AABB(pos).inflate(RADIUS, HEIGHT, RADIUS);
        Map<EntityType<?>, List<Animal>> ready = new LinkedHashMap<>();
        for (Animal animal : level.getEntitiesOfClass(Animal.class, area,
                a -> a.isAlive() && a.getAge() == 0 && a.canFallInLove())) {
            ready.computeIfAbsent(animal.getType(), t -> new ArrayList<>()).add(animal);
        }
        for (List<Animal> kind : ready.values()) {
            for (int i = 0; i + 1 < kind.size(); i += 2) {
                Animal a = kind.get(i), b = kind.get(i + 1);
                int slotA = foodSlotFor(a), slotB = foodSlotFor(b);
                if (slotA < 0) break; // none of this kind's food here
                // Both need a bite: make sure there are two if they share a slot
                if (slotB < 0 || (slotA == slotB && food.getItem(slotA).getCount() < 2)) break;
                food.removeItem(slotA, 1);
                food.removeItem(slotB, 1);
                fallInLove(level, a);
                fallInLove(level, b);
            }
        }
    }

    private int foodSlotFor(Animal animal) {
        for (int slot = 0; slot < SLOTS; slot++) {
            var stack = food.getItem(slot);
            if (!stack.isEmpty() && animal.isFood(stack)) return slot;
        }
        return -1;
    }

    private static void fallInLove(ServerLevel level, Animal animal) {
        animal.setInLove(null);
        level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY(1.0), animal.getZ(), 3, 0.3, 0.2, 0.3, 0);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("food", food.createTag(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        food.clearContent();
        food.fromTag(tag.getList("food", 10), registries);
    }

    // Sent to clients so the food shows inside the trough
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
