package com.pantzer101.fuoadditions.prismatic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.pantzer101.fuoadditions.ServerConfig;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Everything Prismatic Ore needs to roll, computed once per server and cached:
 * which ores exist (grouped by material), and how likely each material is.
 *
 * A material's weight is how much of it world generation actually produces:
 * for every ore feature used in any biome, attempts per chunk x vein size x share of its dimension's biomes.
 * Modded ores are picked up automatically because their world generation is read the same way.
 */
@EventBusSubscriber(modid = FedUpOnionsAdditions.MODID)
public final class PrismaticOreData {
    public static final TagKey<Block> PRISMATIC_ORES = blockTag("prismatic_ores");

    private static MinecraftServer cachedFor;
    private static PrismaticOreData cached;

    /** Ores in the pool, grouped by material, e.g. "iron" -> [iron ore, deepslate iron ore]. */
    final Map<String, List<BlockState>> oresByMaterial;
    /** Final weight per material, after the config exponent. */
    final Map<String, Double> weights;

    private PrismaticOreData(Map<String, List<BlockState>> oresByMaterial, Map<String, Double> weights) {
        this.oresByMaterial = oresByMaterial;
        this.weights = weights;
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, path));
    }

    public static synchronized PrismaticOreData get(MinecraftServer server) {
        if (cached == null || cachedFor != server) {
            cached = compute(server);
            cachedFor = server;
        }
        return cached;
    }

    @SubscribeEvent
    static void onTagsUpdated(TagsUpdatedEvent event) {
        clear();
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        clear();
    }

    /** Forget the cached data so it's rebuilt on the next roll (after tag reloads or config changes). */
    public static synchronized void clear() {
        cached = null;
        cachedFor = null;
    }

    private static PrismaticOreData compute(MinecraftServer server) {
        Map<Block, String> materialOf = materialLookup();

        // 1. The pool: every block in c:ores, minus our own ores and the config blocklist
        Set<Block> blockedBlocks = new HashSet<>();
        List<TagKey<Block>> blockedTags = new ArrayList<>();
        readBlocklist(blockedBlocks, blockedTags);

        Map<String, List<BlockState>> oresByMaterial = new LinkedHashMap<>();
        for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(Tags.Blocks.ORES)) {
            if (holder.is(PRISMATIC_ORES) || blockedBlocks.contains(holder.value())) continue;
            if (blockedTags.stream().anyMatch(holder::is)) continue;
            oresByMaterial.computeIfAbsent(materialName(holder.value(), materialOf), k -> new ArrayList<>())
                    .add(holder.value().defaultBlockState());
        }

        // 2. How much of each material world generation produces
        Map<String, Double> raw = worldgenWeights(server, materialOf, oresByMaterial.keySet());

        // 3. Fallback for ores we couldn't measure, then apply the exponent
        double fallback = raw.values().stream().filter(w -> w > 0).mapToDouble(Double::doubleValue).min().orElse(1.0);
        double exponent = ServerConfig.PRISMATIC_WEIGHT_EXPONENT.getAsDouble();
        Map<String, Double> weights = new LinkedHashMap<>();
        for (String material : oresByMaterial.keySet()) {
            double w = raw.getOrDefault(material, 0.0);
            if (w <= 0) w = fallback;
            weights.put(material, Math.pow(w, exponent));
        }

        logWeights(weights, raw, fallback);
        return new PrismaticOreData(oresByMaterial, weights);
    }

    /** Splits the config blocklist into block IDs and #tags, warning about entries that don't exist. */
    private static void readBlocklist(Set<Block> blocks, List<TagKey<Block>> tags) {
        for (String entry : ServerConfig.PRISMATIC_BLOCKLIST.get()) {
            boolean isTag = entry.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(isTag ? entry.substring(1) : entry);
            if (id == null) continue;
            if (isTag) {
                TagKey<Block> tag = TagKey.create(Registries.BLOCK, id);
                if (BuiltInRegistries.BLOCK.getTag(tag).isEmpty()) {
                    FedUpOnionsAdditions.LOGGER.warn("Prismatic Ore blocklist: block tag {} doesn't exist", entry);
                }
                tags.add(tag);
            } else if (BuiltInRegistries.BLOCK.containsKey(id)) {
                blocks.add(BuiltInRegistries.BLOCK.get(id));
            } else {
                FedUpOnionsAdditions.LOGGER.warn("Prismatic Ore blocklist: block {} doesn't exist", entry);
            }
        }
    }

    private static Map<String, Double> worldgenWeights(MinecraftServer server, Map<Block, String> materialOf, Set<String> pool) {
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);

        // Which biomes use each placed feature
        Map<PlacedFeature, Set<Biome>> featureBiomes = new HashMap<>();
        for (Biome biome : biomes) {
            for (HolderSet<PlacedFeature> step : biome.getGenerationSettings().features()) {
                for (Holder<PlacedFeature> feature : step) {
                    featureBiomes.computeIfAbsent(feature.value(), k -> new HashSet<>()).add(biome);
                }
            }
        }

        // Group biomes by dimension so an ore in every Nether biome counts as fully as one in every Overworld biome
        List<Set<Biome>> dimensions = new ArrayList<>();
        for (TagKey<Biome> tag : List.of(BiomeTags.IS_OVERWORLD, BiomeTags.IS_NETHER, BiomeTags.IS_END)) {
            Set<Biome> set = new HashSet<>();
            biomes.getTagOrEmpty(tag).forEach(h -> set.add(h.value()));
            if (!set.isEmpty()) dimensions.add(set);
        }
        Set<Biome> other = new HashSet<>();
        for (Biome biome : biomes) {
            if (dimensions.stream().noneMatch(d -> d.contains(biome))) other.add(biome);
        }
        if (!other.isEmpty()) dimensions.add(other);

        Map<String, Double> weights = new HashMap<>();
        featureBiomes.forEach((placed, usedIn) -> {
            if (!(placed.feature().value().config() instanceof OreConfiguration ore)) return;

            Set<String> materials = new HashSet<>();
            for (OreConfiguration.TargetBlockState target : ore.targetStates) {
                Block block = target.state.getBlock();
                String material = materialName(block, materialOf);
                if (pool.contains(material)) materials.add(material);
            }
            if (materials.isEmpty()) return;

            double coverage = 0;
            for (Set<Biome> dimension : dimensions) {
                long inDimension = usedIn.stream().filter(dimension::contains).count();
                coverage = Math.max(coverage, (double) inDimension / dimension.size());
            }

            double perChunk = attemptsPerChunk(placed) * ore.size * coverage;
            for (String material : materials) {
                weights.merge(material, perChunk, Double::sum);
            }
        });
        return weights;
    }

    /** Average attempts per chunk from count and rarity placement modifiers. Unknown modifiers count as 1. */
    private static double attemptsPerChunk(PlacedFeature placed) {
        double attempts = 1;
        for (PlacementModifier modifier : placed.placement()) {
            JsonElement json = PlacementModifier.CODEC.encodeStart(JsonOps.INSTANCE, modifier).result().orElse(null);
            if (!(json instanceof JsonObject obj) || !obj.has("type")) continue;
            String type = obj.get("type").getAsString();
            if (type.equals("minecraft:count") && obj.has("count")) {
                attempts *= IntProvider.CODEC.parse(JsonOps.INSTANCE, obj.get("count")).result()
                        .map(p -> (p.getMinValue() + p.getMaxValue()) / 2.0).orElse(1.0);
            } else if (type.equals("minecraft:rarity_filter") && obj.has("chance")) {
                attempts /= Math.max(1, obj.get("chance").getAsInt());
            }
        }
        return attempts;
    }

    /** Maps each ore block to its material name from the c:ores/&lt;material&gt; tags. */
    private static Map<Block, String> materialLookup() {
        Map<Block, String> lookup = new HashMap<>();
        BuiltInRegistries.BLOCK.getTags().forEach(pair -> {
            ResourceLocation id = pair.getFirst().location();
            if (!id.getNamespace().equals("c") || !id.getPath().startsWith("ores/")) return;
            String material = id.getPath().substring("ores/".length());
            for (Holder<Block> holder : pair.getSecond()) {
                lookup.putIfAbsent(holder.value(), material);
            }
        });
        return lookup;
    }

    private static String materialName(Block block, Map<Block, String> materialOf) {
        return materialOf.getOrDefault(block, BuiltInRegistries.BLOCK.getKey(block).toString());
    }

    private static void logWeights(Map<String, Double> weights, Map<String, Double> raw, double fallback) {
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        Map<String, String> table = new TreeMap<>();
        weights.forEach((material, w) -> {
            double r = raw.getOrDefault(material, 0.0);
            table.put(material, String.format("%.2f%% (spawn weight %.1f%s)", 100 * w / total,
                    r > 0 ? r : fallback, r > 0 ? "" : ", no worldgen found, fallback"));
        });
        FedUpOnionsAdditions.LOGGER.info("Prismatic Ore drop chances (fallback weight {}): {}", String.format("%.1f", fallback), table);
    }
}
