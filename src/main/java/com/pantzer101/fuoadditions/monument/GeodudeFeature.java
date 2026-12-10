package com.pantzer101.fuoadditions.monument;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A giant Geodude: a round boulder with ore bits, angry brows, eyes and a grin, and two arms flexing up into fists.
 * Spawns rarely in mountains and hills; place one by hand with /place feature fuoadditions:geodude.
 *
 * <p>The shape is built facing +Z around the origin (on the ground, at the body's middle), then turned to a random side.
 * It reaches 13 blocks out from the origin, so it stays inside the area a feature is allowed to write to.
 */
public class GeodudeFeature extends Feature<NoneFeatureConfiguration> {
    public enum Part { BODY, EYE, GLINT, BROW, MOUTH }

    // Body: a squashed ball resting on the ground
    static final double BODY_RX = 6.5, BODY_RY = 5.6, BODY_RZ = 6.5;
    static final int BODY_Y = 5;
    /** Furthest any block gets from the origin, sideways. */
    static final int REACH = 13;

    public GeodudeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, context.origin());
        BlockState ground = level.getBlockState(origin.below());
        if (!ground.isSolidRender(level, origin.below()) || !level.getFluidState(origin).isEmpty()) return false;
        // Not on a cliff edge: the ground under the body can't drop away by more than a few blocks
        for (int[] corner : new int[][] { { -5, -5 }, { 5, -5 }, { -5, 5 }, { 5, 5 } }) {
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX() + corner[0], origin.getZ() + corner[1]);
            if (Math.abs(y - origin.getY()) > 4) return false;
        }
        build(level, origin, Direction.Plane.HORIZONTAL.getRandomDirection(random), random);
        GeodudeSpots.add(level.getLevel(), origin); // for the "Geo-Dude!" advancement
        return true;
    }

    /** Builds it with its face toward {@code facing}. */
    public static void build(WorldGenLevel level, BlockPos origin, Direction facing, RandomSource random) {
        for (var entry : shape().entrySet()) {
            BlockPos local = entry.getKey();
            level.setBlock(origin.offset(turn(local, facing)), block(entry.getValue(), random), Block.UPDATE_CLIENTS);
        }
        // Fill under the middle of the body down to the ground, so it never floats on uneven ground
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (x * x + z * z > 16) continue;
                BlockPos.MutableBlockPos pos = origin.offset(turn(new BlockPos(x, -1, z), facing)).mutable();
                for (int depth = 0; depth < 10 && !level.getBlockState(pos).isSolidRender(level, pos); depth++) {
                    level.setBlock(pos, block(Part.BODY, random), Block.UPDATE_CLIENTS);
                    pos.move(Direction.DOWN);
                }
            }
        }
    }

    /** Every block of the statue, facing +Z, relative to the origin. */
    public static Map<BlockPos, Part> shape() {
        Map<BlockPos, Part> blocks = new HashMap<>();
        int r = REACH;
        for (int x = -r; x <= r; x++) {
            for (int y = -1; y <= 16; y++) {
                for (int z = -r; z <= r; z++) {
                    if (inBody(x, y, z) || inArm(Math.abs(x), y, z)) blocks.put(new BlockPos(x, y, z), Part.BODY);
                }
            }
        }

        // The face, on the front of the body (y relative to the body's middle)
        for (int side = -1; side <= 1; side += 2) {
            // Eyes: white, with a black pupil low on the side toward the nose
            face(blocks, side * 2, 0, Part.EYE, 0);
            face(blocks, side * 2, 1, Part.GLINT, 0);
            face(blocks, side * 3, 0, Part.GLINT, 0);
            face(blocks, side * 3, 1, Part.GLINT, 0);
            // Angry brows: low over the nose, rising toward the sides, sticking out of the face
            face(blocks, side, 2, Part.BROW, 1);
            face(blocks, side * 2, 2, Part.BROW, 1);
            face(blocks, side * 3, 3, Part.BROW, 1);
            face(blocks, side * 4, 3, Part.BROW, 1);
        }
        // Mouth: a straight row, filled out flush with the front of the face
        int front = BODY_Y - 2;
        int frontZ = surfaceZ(blocks, 0, -2);
        for (int x = -2; x <= 2; x++) {
            for (int z = surfaceZ(blocks, x, -2); z <= frontZ; z++) blocks.put(new BlockPos(x, front, z), Part.MOUTH);
        }
        return blocks;
    }

    /** The outermost body block's z at this spot on the face. */
    private static int surfaceZ(Map<BlockPos, Part> blocks, int x, int dy) {
        int y = BODY_Y + dy;
        int z = (int) Math.floor(BODY_RZ * Math.sqrt(Math.max(0, 1 - Math.pow(x / BODY_RX, 2) - Math.pow(dy / BODY_RY, 2))));
        while (!blocks.containsKey(new BlockPos(x, y, z)) && z > 0) z--;
        return z;
    }

    private static boolean inBody(int x, int y, int z) {
        double dx = x / BODY_RX, dy = (y - BODY_Y) / BODY_RY, dz = z / BODY_RZ;
        return dx * dx + dy * dy + dz * dz <= 1.0;
    }

    /** One arm (x mirrored to the right side): out from the body's side, then the forearm straight up to a fist. */
    private static boolean inArm(int x, int y, int z) {
        return nearSegment(x, y, z, 5, BODY_Y - 1, 1, 10, BODY_Y, 1, 1.6)      // upper arm
                || nearSegment(x, y, z, 10, BODY_Y, 1, 10, BODY_Y + 5, 1, 1.5) // forearm
                || nearSegment(x, y, z, 10, BODY_Y + 7, 1, 10, BODY_Y + 7, 1, 2.3); // fist
    }

    private static boolean nearSegment(int px, int py, int pz, double ax, double ay, double az, double bx, double by, double bz, double radius) {
        double vx = bx - ax, vy = by - ay, vz = bz - az;
        double length = vx * vx + vy * vy + vz * vz;
        double t = length == 0 ? 0 : Math.clamp(((px - ax) * vx + (py - ay) * vy + (pz - az) * vz) / length, 0, 1);
        double dx = px - (ax + t * vx), dy = py - (ay + t * vy), dz = pz - (az + t * vz);
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    /** Puts a face block on the front surface of the body ({@code out} blocks further forward). */
    private static void face(Map<BlockPos, Part> blocks, int x, int dy, Part part, int out) {
        blocks.put(new BlockPos(x, BODY_Y + dy, surfaceZ(blocks, x, dy) + out), part);
    }

    private static BlockPos turn(BlockPos pos, Direction facing) {
        return switch (facing) {
            case SOUTH -> pos;
            case NORTH -> new BlockPos(-pos.getX(), pos.getY(), -pos.getZ());
            case EAST -> new BlockPos(pos.getZ(), pos.getY(), -pos.getX());
            default -> new BlockPos(-pos.getZ(), pos.getY(), pos.getX()); // WEST
        };
    }

    /** Mostly stone and cobble, with bits of ore poking out. */
    private static BlockState block(Part part, RandomSource random) {
        return switch (part) {
            case EYE, MOUTH -> Blocks.BLACK_CONCRETE.defaultBlockState();
            case GLINT -> Blocks.WHITE_CONCRETE.defaultBlockState();
            case BROW -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case BODY -> {
                float roll = random.nextFloat();
                if (roll < 0.04f) yield Blocks.COPPER_ORE.defaultBlockState();
                if (roll < 0.08f) yield Blocks.IRON_ORE.defaultBlockState();
                if (roll < 0.11f) yield Blocks.COAL_ORE.defaultBlockState();
                if (roll < 0.12f) yield Blocks.GOLD_ORE.defaultBlockState();
                if (roll < 0.25f) yield Blocks.ANDESITE.defaultBlockState();
                if (roll < 0.50f) yield Blocks.COBBLESTONE.defaultBlockState();
                yield Blocks.STONE.defaultBlockState();
            }
        };
    }
}
