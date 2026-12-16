package com.causmax22.create_agroecology.content.sower;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class MechanicalSowerBlock extends HorizontalDirectionalBlock
        implements IBE<MechanicalSowerBlockEntity>, IWrenchable {

    public static final MapCodec<MechanicalSowerBlock> CODEC = simpleCodec(MechanicalSowerBlock::new);

    // Placeholder hitbox facing NORTH (update to match your Blockbench model)
    private static final VoxelShape NORTH_SHAPE = Shapes.or(
            Block.box(0, 6, 0, 16, 16, 16),   // upper casing
            Block.box(5, 3.25, 5, 11, 6, 11), // center hub
            Block.box(0, 0, 0, 16, 3.25, 16)  // lower blade disc
    );
    private static final Map<Direction, VoxelShape> SHAPES = buildRotatedShapes(NORTH_SHAPE);

    public MechanicalSowerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getClickedFace().getAxis().isHorizontal()
                ? ctx.getClickedFace()
                : ctx.getHorizontalDirection().getOpposite();
        if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) {
            facing = facing.getOpposite();
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        return originalState.setValue(FACING, originalState.getValue(FACING).getClockWise());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue(FACING), NORTH_SHAPE);
    }

    @Override
    public Class<MechanicalSowerBlockEntity> getBlockEntityClass() {
        return MechanicalSowerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MechanicalSowerBlockEntity> getBlockEntityType() {
        return MechanicalSowerSetup.MECHANICAL_SOWER_BE.get();
    }

    private static Map<Direction, VoxelShape> buildRotatedShapes(VoxelShape northShape) {
        Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, northShape);
        map.put(Direction.EAST, rotateY(northShape, 1));
        map.put(Direction.SOUTH, rotateY(northShape, 2));
        map.put(Direction.WEST, rotateY(northShape, 3));
        return map;
    }

    private static VoxelShape rotateY(VoxelShape shape, int quarterTurnsCW) {
        VoxelShape current = shape;
        for (int i = 0; i < quarterTurnsCW; i++) {
            VoxelShape[] next = { Shapes.empty() };
            current.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    next[0] = Shapes.or(next[0], Shapes.box(1 - maxZ, minY, minX, 1 - minZ, maxY, maxX)));
            current = next[0];
        }
        return current;
    }
}