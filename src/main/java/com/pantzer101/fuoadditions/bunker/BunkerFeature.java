package com.pantzer101.fuoadditions.bunker;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import java.util.List;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Builds a bunker underground. Seen from above, with the origin at the front-left corner:
 *
 * <pre>
 *  z=7  W W W W W    W = Bunker Wall (5x5, 4 tall, unbreakable)
 *  z=6  W e m s W    e = End City barrel, m = bunker supplies (this mod), s = dungeon, Ancient City or buried treasure barrel
 *  z=5  W . . . W
 *  z=4  W . . . W
 *  z=3  W W C W W    C = CC computer set into the wall, with the Bunker Lock right above it
 *  z=2    . . .
 *  z=1    . . .      small room in front, 3 tall, lit
 *  z=0    l . .      l = lantern
 * </pre>
 */
public class BunkerFeature extends Feature<NoneFeatureConfiguration> {
    public static final int SIZE_X = 5, SIZE_Y = 5, SIZE_Z = 8;
    private static final ResourceLocation COMPUTER = ResourceLocation.fromNamespaceAndPath("computercraft", "computer_normal");

    public BunkerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Keep in step with the height range in worldgen/placed_feature/bunker.json. */
    private static final int MIN_Y = -52, MAX_Y = 0;
    /** Nearby spots tried when the chosen one isn't beside a cave, so needing a cave doesn't make bunkers rarer. */
    private static final int TRIES = 24;

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        for (int i = 0; i < TRIES; i++) {
            BlockPos pos = i == 0 ? origin : origin.offset(random.nextInt(9) - 4, random.nextInt(17) - 8, random.nextInt(9) - 4);
            if (pos.getY() < MIN_Y || pos.getY() > MAX_Y) continue;
            if (!canPlace(level, pos) || !touchesCave(level, pos)) continue;
            BunkerPuzzle.Kind[] kinds = BunkerPuzzle.Kind.values();
            placeBunker(level, pos, random, kinds[random.nextInt(kinds.length)]);
            return true;
        }
        return false;
    }

    /**
     * Like a dungeon, a bunker must open onto a cave so players can find it: the open sides of its entrance room
     * (the front, and the left and right of the room) need 1 to 6 two-block-tall gaps of air. More than that and
     * it's sitting in a big open cave.
     */
    static boolean touchesCave(WorldGenLevel level, BlockPos origin) {
        int openings = 0;
        for (int x = 1; x <= 3; x++) {
            if (isGap(level, origin.offset(x, 1, -1))) openings++; // in front of the room
        }
        for (int z = 0; z <= 2; z++) {
            if (isGap(level, origin.offset(0, 1, z))) openings++;  // left of the room
            if (isGap(level, origin.offset(4, 1, z))) openings++;  // right of the room
        }
        return openings >= 1 && openings <= 6;
    }

    private static boolean isGap(WorldGenLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above());
    }

    /** Only in solid ground: no water or lava, not in a big cave, not over other structures' containers. */
    static boolean canPlace(WorldGenLevel level, BlockPos origin) {
        if (origin.getY() <= level.getMinBuildHeight() + 1 || origin.getY() + SIZE_Y >= level.getMaxBuildHeight()) return false;
        int air = 0, total = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(SIZE_X - 1, SIZE_Y - 1, SIZE_Z - 1))) {
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0) return false;
            if (state.isAir()) air++;
            total++;
        }
        return air * 10 <= total * 4; // at most 40% air
    }

    public static void placeBunker(WorldGenLevel level, BlockPos origin, RandomSource random, BunkerPuzzle.Kind kind) {
        BlockState wall = FedUpOnionsAdditions.BUNKER_WALL.get().defaultBlockState().setValue(BunkerWallBlock.SEALED, true);

        // Small room in front of the lock, with a tidy floor and a lantern
        for (int x = 1; x <= 3; x++) {
            for (int z = 0; z <= 2; z++) {
                set(level, origin.offset(x, 0, z), Blocks.POLISHED_ANDESITE.defaultBlockState());
                for (int y = 1; y <= 3; y++) set(level, origin.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }
        set(level, origin.offset(1, 1, 0), Blocks.LANTERN.defaultBlockState());

        // The box: unbreakable shell, hollow inside
        for (int x = 0; x < 5; x++) {
            for (int y = 0; y < 4; y++) {
                for (int z = 3; z < 8; z++) {
                    boolean shell = x == 0 || x == 4 || y == 0 || y == 3 || z == 3 || z == 7;
                    set(level, origin.offset(x, y, z), shell ? wall : Blocks.AIR.defaultBlockState());
                }
            }
        }
        set(level, origin.offset(2, 2, 5), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // Computer set into the front wall, with the lock right above it
        BlockPos lockPos = origin.offset(2, 2, 3);
        set(level, lockPos, FedUpOnionsAdditions.BUNKER_LOCK.get().defaultBlockState().setValue(BunkerLockBlock.FACING, Direction.NORTH));
        if (level.getBlockEntity(lockPos) instanceof BunkerLockBlockEntity lock) lock.setup(random.nextLong(), kind);
        set(level, origin.offset(2, 1, 3), computer(Direction.NORTH));

        // Loot: an End City barrel, plus a second barrel from somewhere else underground
        placeBarrel(level, random, origin.offset(1, 1, 6), BuiltInLootTables.END_CITY_TREASURE);
        placeBarrel(level, random, origin.offset(3, 1, 6), SECOND_BARREL.get(random.nextInt(SECOND_BARREL.size())));
        placeBarrel(level, random, origin.offset(2, 1, 6), SUPPLIES); // this mod's own loot

        // Cobwebs: it's been sealed a long time. Mostly up in the corners; the middle stays walkable.
        for (BlockPos spot : COBWEB_SPOTS) {
            if (random.nextFloat() < 0.45f) set(level, origin.offset(spot), Blocks.COBWEB.defaultBlockState());
        }
    }

    /** Where cobwebs may go inside the box: ceiling corners and edges, plus a few low corners. */
    private static final List<BlockPos> COBWEB_SPOTS = List.of(
            new BlockPos(1, 2, 4), new BlockPos(3, 2, 4), new BlockPos(1, 2, 5), new BlockPos(3, 2, 5),
            new BlockPos(1, 2, 6), new BlockPos(3, 2, 6), new BlockPos(2, 2, 6),
            new BlockPos(1, 1, 4), new BlockPos(3, 1, 4), new BlockPos(1, 1, 5), new BlockPos(3, 1, 5));

    /** The middle barrel: data/fuoadditions/loot_table/chests/bunker_supplies.json */
    static final ResourceKey<LootTable> SUPPLIES = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "chests/bunker_supplies"));

    /** The second barrel rolls one of these each bunker. */
    static final List<ResourceKey<LootTable>> SECOND_BARREL = List.of(
            BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.ANCIENT_CITY, BuiltInLootTables.BURIED_TREASURE);

    private static void placeBarrel(WorldGenLevel level, RandomSource random, BlockPos pos, ResourceKey<LootTable> loot) {
        set(level, pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        RandomizableContainer.setBlockEntityLootTable(level, random, pos, loot);
    }

    /** A CC computer facing the given way (looked up by ID, since CC's blocks aren't in its API). */
    static BlockState computer(Direction facing) {
        BlockState state = BuiltInRegistries.BLOCK.get(COMPUTER).defaultBlockState();
        for (Property<?> property : state.getProperties()) {
            if (property instanceof DirectionProperty direction && property.getName().equals("facing")
                    && direction.getPossibleValues().contains(facing)) {
                state = state.setValue(direction, facing);
            }
        }
        return state;
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }
}
