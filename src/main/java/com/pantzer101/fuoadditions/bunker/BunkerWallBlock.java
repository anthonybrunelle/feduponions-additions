package com.pantzer101.fuoadditions.bunker;

import com.pantzer101.fuoadditions.ServerConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Bunker Wall. Generated bunkers are SEALED: unbreakable and blast-proof until the puzzle is solved.
 * Unsealed walls (after solving, or placed by a player) mine like a heavy metal block.
 */
public class BunkerWallBlock extends Block {
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    private static final float SEALED_RESISTANCE = 3600000.0f;

    public BunkerWallBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SEALED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEALED);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return locked(state) ? 0.0f : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return locked(state) ? SEALED_RESISTANCE : super.getExplosionResistance(state, level, pos, explosion);
    }

    /** Sealed, and the server config keeps sealed walls unbreakable. */
    private static boolean locked(BlockState state) {
        return state.getValue(SEALED) && (!ServerConfig.loaded() ||ServerConfig.SEALED_WALLS_UNBREAKABLE.get());
    }
}
