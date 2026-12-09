package com.arbcraft.exiledminers.workshop;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

public final class UpgradeBenchBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape TABLE = Shapes.or(
            box(0.5, 10.5, 0.5, 15.5, 12.5, 15.5),
            box(2, 8, 2, 14, 10.5, 14),
            box(2, 3.5, 2, 14, 4.5, 14),
            box(1.75, 0, 1.75, 4, 10.5, 4),
            box(12, 0, 1.75, 14.25, 10.5, 4),
            box(1.75, 0, 12, 4, 10.5, 14.25),
            box(12, 0, 12, 14.25, 10.5, 14.25));
    private static final Map<Direction, VoxelShape> OUTLINES = Map.of(
            Direction.NORTH, Shapes.or(TABLE, box(2.5, 12.5, 2.5, 8.5, 14, 9.5), box(9, 12.5, 8.5, 14.5, 16, 14.5)),
            Direction.EAST, Shapes.or(TABLE, box(6.5, 12.5, 2.5, 13.5, 14, 8.5), box(1.5, 12.5, 9, 7.5, 16, 14.5)),
            Direction.SOUTH, Shapes.or(TABLE, box(7.5, 12.5, 6.5, 13.5, 14, 13.5), box(1.5, 12.5, 1.5, 7, 16, 7.5)),
            Direction.WEST, Shapes.or(TABLE, box(2.5, 12.5, 7.5, 9.5, 14, 13.5), box(8.5, 12.5, 1.5, 14.5, 16, 7)));
    private final int tier;

    public UpgradeBenchBlock(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public int tier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINES.get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TABLE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                    new UpgradeBenchMenu(id, inventory, ContainerLevelAccess.create(level, pos), tier),
                    Component.translatable(getDescriptionId())));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
