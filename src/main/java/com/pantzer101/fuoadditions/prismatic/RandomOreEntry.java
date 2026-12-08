package com.pantzer101.fuoadditions.prismatic;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/**
 * Loot table entry "fuoadditions:random_ore": drops whatever a random ore would drop with the same tool.
 * Fortune and modded drop rules work because the rolled ore's own loot table is used.
 */
public class RandomOreEntry extends LootPoolSingletonContainer {
    public static final MapCodec<RandomOreEntry> CODEC =
            RecordCodecBuilder.mapCodec(instance -> singletonFields(instance).apply(instance, RandomOreEntry::new));

    protected RandomOreEntry(int weight, int quality, List<LootItemCondition> conditions, List<LootItemFunction> functions) {
        super(weight, quality, conditions, functions);
    }

    @Override
    public LootPoolEntryType getType() {
        return FedUpOnionsAdditions.RANDOM_ORE_ENTRY.get();
    }

    @Override
    protected void createItemStack(Consumer<ItemStack> output, LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) return;
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (tool == null) tool = ItemStack.EMPTY;

        PrismaticOreRoller.roll(context.getLevel(), origin, tool,
                context.getParamOrNull(LootContextParams.THIS_ENTITY), context.getRandom())
                .forEach(output);
    }
}
