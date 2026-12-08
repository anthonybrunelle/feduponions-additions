package com.pantzer101.fuoadditions.rgblamp;

import com.mojang.serialization.MapCodec;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A lamp whose color can be set with dye or from a CC: Tweaked computer.
 * Brightness follows redstone signal strength unless a computer overrides it.
 */
public class RgbLampBlock extends BaseEntityBlock {
    public static final MapCodec<RgbLampBlock> CODEC = simpleCodec(RgbLampBlock::new);
    public static final IntegerProperty BRIGHTNESS = IntegerProperty.create("brightness", 0, 15);

    public RgbLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BRIGHTNESS, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BRIGHTNESS);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RgbLampBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, FedUpOnionsAdditions.RGB_LAMP_BLOCK_ENTITY.get(), RgbLampBlockEntity::tick);
    }

    // Dye: set the color without using up the dye
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RgbLampBlockEntity lamp) {
            lamp.setColor(dye.getDyeColor().getTextureDiffuseColor() & 0xFFFFFF);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1f, 1f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    // Redstone: signal strength sets brightness unless a computer has taken over
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        updateBrightness(level, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        updateBrightness(level, pos);
    }

    /** Recomputes brightness from the computer override or the redstone signal. */
    public static void updateBrightness(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RgbLampBlock)) return;

        int target = level.getBestNeighborSignal(pos);
        if (level.getBlockEntity(pos) instanceof RgbLampBlockEntity lamp && lamp.getComputerBrightness() >= 0) {
            target = lamp.getComputerBrightness();
        }
        if (state.getValue(BRIGHTNESS) != target) {
            level.setBlock(pos, state.setValue(BRIGHTNESS, target), Block.UPDATE_ALL);
        }
    }
}
