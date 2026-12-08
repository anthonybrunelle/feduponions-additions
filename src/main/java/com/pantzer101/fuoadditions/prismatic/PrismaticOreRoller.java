package com.pantzer101.fuoadditions.prismatic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Picks a random ore (vanilla or modded) and returns what that ore would drop with the same tool.
 * Materials are weighted by how common they are in world generation; see {@link PrismaticOreData}.
 */
public final class PrismaticOreRoller {
    private static final int MAX_ATTEMPTS = 6;

    private PrismaticOreRoller() {}

    /** Rolls a random ore the tool can mine and returns that ore's drops. Empty if nothing suitable exists. */
    public static List<ItemStack> roll(ServerLevel level, Vec3 origin, ItemStack tool, Entity breaker, RandomSource random) {
        PrismaticOreData data = PrismaticOreData.get(level.getServer());
        Map<String, List<BlockState>> materials = eligibleOres(data, tool);

        for (int attempt = 0; attempt < MAX_ATTEMPTS && !materials.isEmpty(); attempt++) {
            String material = pickMaterial(materials, data, random);
            List<BlockState> ores = materials.get(material);
            BlockState ore = ores.get(random.nextInt(ores.size()));

            LootParams.Builder params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, origin)
                    .withParameter(LootContextParams.TOOL, tool)
                    .withOptionalParameter(LootContextParams.THIS_ENTITY, breaker);
            List<ItemStack> drops = ore.getDrops(params);
            if (!drops.isEmpty()) {
                return drops;
            }
            // Some modded ores drop nothing through their loot table; don't roll that material again
            materials.remove(material);
        }
        return List.of();
    }

    /** The pool, limited to ores this tool can actually mine. */
    private static Map<String, List<BlockState>> eligibleOres(PrismaticOreData data, ItemStack tool) {
        Map<String, List<BlockState>> eligible = new LinkedHashMap<>();
        data.oresByMaterial.forEach((material, ores) -> {
            List<BlockState> mineable = new ArrayList<>();
            for (BlockState state : ores) {
                if (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state)) {
                    mineable.add(state);
                }
            }
            if (!mineable.isEmpty()) eligible.put(material, mineable);
        });
        return eligible;
    }

    private static String pickMaterial(Map<String, List<BlockState>> materials, PrismaticOreData data, RandomSource random) {
        double total = 0;
        for (String material : materials.keySet()) {
            total += data.weights.getOrDefault(material, 0.0);
        }
        double pick = random.nextDouble() * total;
        String last = null;
        for (String material : materials.keySet()) {
            last = material;
            pick -= data.weights.getOrDefault(material, 0.0);
            if (pick < 0) return material;
        }
        return last;
    }
}
