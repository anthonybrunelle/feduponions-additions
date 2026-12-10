package com.pantzer101.fuoadditions.bunker;

import com.pantzer101.fuoadditions.ServerConfig;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The bunker's Vault Lock. Holds the puzzle (from a seed, so it never changes),
 * checks answers, and opens the bunker when the right one comes in.
 */
public class BunkerLockBlockEntity extends BlockEntity {
    // Wrong answers lock the terminal out for ServerConfig.wrongAnswerSeconds, so guessing is slow

    /** A bunker is a 5x5x4 box; never unseal more than this many blocks. */
    private static final int MAX_SHELL_BLOCKS = 200;
    /** Ticks between the right answer and the bunker opening. */
    public static final int OPEN_DELAY = 20;

    private long seed;
    private BunkerPuzzle.Kind kind = BunkerPuzzle.Kind.PASSWORD;

    // not saved
    private BunkerPuzzle puzzle;
    private long nextAttempt;
    private boolean opening;
    private final BunkerLockPeripheral peripheral = new BunkerLockPeripheral(this);

    public BunkerLockBlockEntity(BlockPos pos, BlockState state) {
        super(FedUpOnionsAdditions.BUNKER_LOCK_BLOCK_ENTITY.get(), pos, state);
    }

    public BunkerLockPeripheral peripheral() {
        return peripheral;
    }

    /** Called when the bunker generates. */
    public void setup(long seed, BunkerPuzzle.Kind kind) {
        this.seed = seed == 0 ? 1 : seed;
        this.kind = kind;
        this.puzzle = null;
        setChanged();
    }

    public BunkerPuzzle puzzle() {
        if (seed == 0) {
            // Placed by hand (creative): roll a random puzzle the first time it's used
            Random random = new Random();
            setup(random.nextLong(), BunkerPuzzle.Kind.values()[random.nextInt(BunkerPuzzle.Kind.values().length)]);
        }
        if (puzzle == null) puzzle = BunkerPuzzle.generate(seed, kind);
        return puzzle;
    }

    // ------------------------------------------------------------------ answering

    /** Checks an answer. Right: the bunker opens. Wrong: throws, and the lock waits a second. */
    public void tryUnlock(String answer) throws LuaException {
        if (opening) return; // already solved, about to open
        long now = level.getGameTime();
        if (now < nextAttempt) throw new LuaException("Lock is resetting. Wait a moment and try again.");
        if (!puzzle().isCorrect(answer)) {
            nextAttempt = now + ServerConfig.WRONG_ANSWER_SECONDS.get() * 20L;
            throw new LuaException("ACCESS DENIED");
        }
        // Open after a short pause, so "ACCESS GRANTED" shows before the computer breaks
        opening = true;
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 1.6f);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), OPEN_DELAY);
    }

    // ------------------------------------------------------------------ opening

    /**
     * Opens the bunker: every connected wall becomes breakable, and the computer and this lock are removed
     * to leave a doorway. The computer drops as an item; the lock drops nothing.
     */
    void open() {
        if (level == null || level.isClientSide) return;
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            com.pantzer101.fuoadditions.ModAdvancements.awardNearby(server, worldPosition, 16, com.pantzer101.fuoadditions.ModAdvancements.BUNKER_OPEN);
        }
        List<BlockPos> shell = findShell();
        for (BlockPos pos : shell) {
            BlockState state = level.getBlockState(pos);
            if (state.hasProperty(BunkerWallBlock.SEALED)) level.setBlock(pos, state.setValue(BunkerWallBlock.SEALED, false), Block.UPDATE_ALL);
        }
        // The guards inside wake up
        if (level instanceof net.minecraft.server.level.ServerLevel server) BunkerGuard.wakeInside(server, shell);
        level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.6f);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.5f, 0.6f);
        for (Direction dir : Direction.values()) {
            BlockPos next = worldPosition.relative(dir);
            if (BunkerProtection.isComputer(level.getBlockState(next))) level.destroyBlock(next, true);
        }
        level.destroyBlock(worldPosition, false);
    }

    /** The lock plus every Bunker Wall block touching it, through other wall blocks. */
    List<BlockPos> findShell() {
        List<BlockPos> shell = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        queue.add(worldPosition);
        seen.add(worldPosition);
        while (!queue.isEmpty() && shell.size() < MAX_SHELL_BLOCKS) {
            BlockPos pos = queue.poll();
            shell.add(pos);
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.relative(dir);
                if (seen.add(next) && isShell(level.getBlockState(next))) queue.add(next);
            }
        }
        return shell;
    }

    static boolean isShell(BlockState state) {
        return state.is(FedUpOnionsAdditions.BUNKER_WALL.get()) || state.is(FedUpOnionsAdditions.BUNKER_LOCK.get());
    }

    // ------------------------------------------------------------------ saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("seed", seed);
        tag.putString("kind", kind.id());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        seed = tag.getLong("seed");
        kind = BunkerPuzzle.Kind.PASSWORD;
        for (BunkerPuzzle.Kind t : BunkerPuzzle.Kind.values()) {
            if (t.id().equals(tag.getString("kind"))) kind = t;
        }
        puzzle = null;
    }
}
