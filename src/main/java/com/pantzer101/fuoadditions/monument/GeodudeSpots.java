package com.pantzer101.fuoadditions.monument;

import com.pantzer101.fuoadditions.ModAdvancements;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where each Geodude statue stands, saved per dimension, so walking up to one can award "Geo-Dude!".
 * (Statues are features, not structures, so vanilla's location checks can't see them.)
 */
public class GeodudeSpots extends SavedData {
    private static final String NAME = "fuoadditions_geodudes";
    /** How close counts as finding one. */
    static final double FIND_RADIUS = 24;

    private final LongSet spots = new LongOpenHashSet();

    static GeodudeSpots get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(GeodudeSpots::new, GeodudeSpots::load, null), NAME);
    }

    /** Remembers a new statue. World generation runs off the main thread, so this hops onto it. */
    static void add(ServerLevel level, BlockPos pos) {
        level.getServer().execute(() -> get(level).remember(pos));
    }

    void remember(BlockPos pos) {
        if (spots.add(pos.asLong())) setDirty();
    }

    public boolean isNear(BlockPos pos) {
        for (long spot : spots) {
            if (BlockPos.of(spot).distSqr(pos) <= FIND_RADIUS * FIND_RADIUS) return true;
        }
        return false;
    }

    /** Once a second, players near a statue get the advancement. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        GeodudeSpots data = get(player.serverLevel());
        if (!data.spots.isEmpty() && data.isNear(player.blockPosition())) ModAdvancements.award(player, ModAdvancements.FIND_GEODUDE);
    }

    private static GeodudeSpots load(CompoundTag tag, HolderLookup.Provider registries) {
        GeodudeSpots data = new GeodudeSpots();
        for (long spot : tag.getLongArray("spots")) data.spots.add(spot);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("spots", new LongArrayTag(spots.toLongArray()));
        return tag;
    }
}
