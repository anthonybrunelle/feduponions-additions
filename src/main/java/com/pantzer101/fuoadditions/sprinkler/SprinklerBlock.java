package com.pantzer101.fuoadditions.sprinkler;

import com.mojang.serialization.MapCodec;
import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Waters farmland around it and gives nearby crops occasional extra growth.
 * Needs water: fill it with buckets or fluid pipes. A redstone signal turns it off.
 */
public class SprinklerBlock extends BaseEntityBlock {
    public static final MapCodec<SprinklerBlock> CODEC = simpleCodec(SprinklerBlock::new);

    private static final VoxelShape SHAPE = Shapes.or(
            box(4, 0, 4, 12, 2, 12),   // base plate
            box(7, 2, 7, 9, 8, 9),     // pipe
            box(5, 8, 5, 11, 10, 11)); // sprinkler head

    public SprinklerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SprinklerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, FedUpOnionsAdditions.SPRINKLER_BLOCK_ENTITY.get(), SprinklerBlockEntity::serverTick);
    }

    // Buckets (and other fluid containers) fill or empty the tank
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    // Empty hand: show the water level and whether it's running, and outline the area it waters
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof SprinklerBlockEntity sprinkler) {
            var status = sprinkler.status();
            player.displayClientMessage(Component.translatable("message.fuoadditions.sprinkler.water",
                    sprinkler.tank.getFluidAmount(), sprinkler.tank.getCapacity())
                    .append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable("message.fuoadditions.sprinkler." + status.name().toLowerCase(java.util.Locale.ROOT))
                            .withStyle(status == SprinklerBlockEntity.Status.RUNNING ? ChatFormatting.AQUA : ChatFormatting.RED)), true);
            sprinkler.showArea(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SprinklerBlockEntity sprinkler && sprinkler.tank.getFluidAmount() > 0) {
            return 1 + (int) (14f * sprinkler.tank.getFluidAmount() / sprinkler.tank.getCapacity());
        }
        return 0;
    }
}
