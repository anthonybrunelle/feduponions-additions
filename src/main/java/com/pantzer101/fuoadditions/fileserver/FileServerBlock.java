package com.pantzer101.fuoadditions.fileserver;

import com.mojang.serialization.MapCodec;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * File Server rack, two blocks tall like a door. The lower half holds the block entity; the upper half
 * forwards everything to it. Right-click either half with a Hard Drive to add it; sneak-right-click with
 * an empty hand to take one out (only if the files still fit in the space that's left).
 */
public class FileServerBlock extends BaseEntityBlock {
    public static final MapCodec<FileServerBlock> CODEC = simpleCodec(FileServerBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty DRIVES = IntegerProperty.create("drives", 0, FileServerBlockEntity.MAX_DRIVES);

    public FileServerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER).setValue(DRIVES, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, DRIVES);
    }

    /** The server behind either half, or null. */
    public static FileServerBlockEntity serverAt(BlockGetter level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof FileServerBlock)) return null;
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return level.getBlockEntity(lower) instanceof FileServerBlockEntity server ? server : null;
    }

    // ------------------------------------------------------------------ two blocks tall

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level level = context.getLevel();
        if (pos.getY() >= level.getMaxBuildHeight() - 1 || !level.getBlockState(pos.above()).canBeReplaced(context)) {
            return null; // no room for the top half
        }
        Integer drives = context.getItemInHand().get(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get());
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(DRIVES, drives == null ? 0 : Math.clamp(drives, 0, FileServerBlockEntity.MAX_DRIVES));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    /** If one half goes missing, the other turns to air too (and the lower half drops the server). */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (direction.getAxis() == Direction.Axis.Y && (half == DoubleBlockHalf.LOWER) == (direction == Direction.UP)) {
            boolean partnerOk = neighbor.is(this) && neighbor.getValue(HALF) != half;
            return partnerOk ? state : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new FileServerBlockEntity(pos, state) : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(FedUpOnionsAdditions.HARD_DRIVE.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        FileServerBlockEntity server = serverAt(level, pos, state);
        if (!level.isClientSide && server != null) {
            if (server.insertDrive()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1f, 0.8f);
                player.displayClientMessage(Component.translatable("message.fuoadditions.file_server.drive_added",
                        server.getDriveCount(), FileServerBlockEntity.MAX_DRIVES, megabytes(server.getCapacity())), true);
            } else {
                player.displayClientMessage(Component.translatable("message.fuoadditions.file_server.full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        FileServerBlockEntity server = serverAt(level, pos, state);
        if (!level.isClientSide && server != null) {
            if (server.getDriveCount() == 0) {
                player.displayClientMessage(Component.translatable("message.fuoadditions.file_server.no_drives"), true);
            } else if (server.removeDrive()) {
                player.getInventory().placeItemBackInInventory(new ItemStack(FedUpOnionsAdditions.HARD_DRIVE.get()));
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1f, 0.8f);
                player.displayClientMessage(Component.translatable("message.fuoadditions.file_server.drive_removed",
                        server.getDriveCount(), FileServerBlockEntity.MAX_DRIVES, megabytes(server.getCapacity())), true);
            } else {
                player.displayClientMessage(Component.translatable("message.fuoadditions.file_server.too_full",
                        kilobytes(server.bytesBlockingRemoval())), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Creative mode skips loot tables, so drop the server ourselves when it holds anything worth keeping,
     * like CC computers and vanilla shulker boxes do. An empty, unnamed server drops nothing.
     *
     * In creative, breaking the top half also clears the bottom half without drops, so nothing is dropped twice.
     * (In survival the bottom half's loot table does the dropping, whichever half was broken.)
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative()) {
            FileServerBlockEntity server = serverAt(level, pos, state);
            if (server != null && server.hasStoredData()) {
                ItemStack stack = new ItemStack(this);
                stack.applyComponents(server.collectComponents());
                ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
            }
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
                BlockPos lower = pos.below();
                if (level.getBlockState(lower).is(this)) {
                    level.setBlock(lower, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    static String megabytes(long bytes) {
        return String.format("%.1f", bytes / 1_000_000.0);
    }

    static String kilobytes(long bytes) {
        return String.valueOf((bytes + 999) / 1000);
    }
}
