package com.causmax22.create_agroecology.content.harvester;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Predicate;

import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CombineHarvesterBlock extends HorizontalDirectionalBlock
        implements IBE<CombineHarvesterBlockEntity>, IWrenchable {

    public static final MapCodec<CombineHarvesterBlock> CODEC = simpleCodec(CombineHarvesterBlock::new);

    public static final BooleanProperty SHOW_LEFT = BooleanProperty.create("show_left");
    public static final BooleanProperty SHOW_RIGHT = BooleanProperty.create("show_right");

    // Base hitbox facing NORTH (adjust coordinates to match your Blockbench bounds)
    private static final VoxelShape NORTH_SHAPE = Block.box(0, 0, 1, 16, 16, 16);
    private static final Map<Direction, VoxelShape> SHAPES = buildRotatedShapes(NORTH_SHAPE);

    public CombineHarvesterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(SHOW_LEFT, true)
                .setValue(SHOW_RIGHT, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SHOW_LEFT, SHOW_RIGHT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        // Attaching against a horizontal chassis/wall faces outward; on ground faces away/toward player.
        Direction facing = ctx.getClickedFace().getAxis().isHorizontal()
                ? ctx.getClickedFace()
                : ctx.getHorizontalDirection().getOpposite();
        if (ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown()) {
            facing = facing.getOpposite();
        }
        BlockState state = defaultBlockState().setValue(FACING, facing);
        return resolveConnections(ctx.getLevel(), ctx.getClickedPos(), state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction.getAxis().isHorizontal()) {
            return resolveConnections(level, pos, state);
        }
        return state;
    }

    /**
     * Hides left/right supports when an identically oriented Combine Harvester is directly adjacent.
     * Note: "left" = counter-clockwise from facing, "right" = clockwise from facing.
     */
    public static BlockState resolveConnections(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        Direction leftDir = facing.getClockWise();         // +X when NORTH -> matches lharvester_l_support
        Direction rightDir = facing.getCounterClockWise(); // -X when NORTH -> matches lharvester_r_support

        boolean showLeft = !isConnectedHarvester(level, pos.relative(leftDir), facing);
        boolean showRight = !isConnectedHarvester(level, pos.relative(rightDir), facing);

        return state.setValue(SHOW_LEFT, showLeft).setValue(SHOW_RIGHT, showRight);
    }

    public static boolean isConnectedHarvester(BlockGetter level, BlockPos neighborPos, Direction expectedFacing) {
        BlockState neighbor = level.getBlockState(neighborPos);
        return neighbor.getBlock() instanceof CombineHarvesterBlock
                && neighbor.getValue(FACING) == expectedFacing;
    }

    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        BlockState rotated = originalState.setValue(FACING, originalState.getValue(FACING).getClockWise());
        return rotated;
    }

    @Override
    public BlockState updateAfterWrenched(BlockState newState, UseOnContext context) {
        BlockState updated = IWrenchable.super.updateAfterWrenched(newState, context);
        return resolveConnections(context.getLevel(), context.getClickedPos(), updated);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state.rotate(mirror.getRotation(state.getValue(FACING)));
        if (mirror != Mirror.NONE) {
            mirrored = mirrored
                    .setValue(SHOW_LEFT, state.getValue(SHOW_RIGHT))
                    .setValue(SHOW_RIGHT, state.getValue(SHOW_LEFT));
        }
        return mirrored;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue(FACING), NORTH_SHAPE);
    }

    @Override
    public Class<CombineHarvesterBlockEntity> getBlockEntityClass() {
        return CombineHarvesterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CombineHarvesterBlockEntity> getBlockEntityType() {
        return CombineHarvesterSetup.COMBINE_HARVESTER_BE.get();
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
    private static final int PLACEMENT_HELPER_ID = PlacementHelpers.register(new PlacementHelper());

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        IPlacementHelper helper = PlacementHelpers.get(PLACEMENT_HELPER_ID);
        if (!player.isShiftKeyDown() && player.mayBuild() && helper.matchesItem(stack)
                && stack.getItem() instanceof BlockItem blockItem) {
            PlacementOffset offset = helper.getOffset(player, level, state, pos, hitResult);
            if (offset.isSuccessful()) {
                offset.placeInWorld(level, blockItem, player, hand, hitResult);
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    private static class PlacementHelper implements IPlacementHelper {

        private static final int MAX_ASSIST_RANGE = 16;

        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return stack -> CombineHarvesterSetup.COMBINE_HARVESTER.isIn(stack);
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return state -> state.getBlock() instanceof CombineHarvesterBlock;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
                                         BlockHitResult ray) {
            Direction facing = state.getValue(FACING);
            Direction left = facing.getClockWise();
            Direction right = facing.getCounterClockWise();

            // If clicking a side face directly, extend that way; otherwise use whichever half is aimed at.
            Direction extendDir;
            Direction hitFace = ray.getDirection();
            if (hitFace == left || hitFace == right) {
                extendDir = hitFace;
            } else {
                Vec3 localHit = ray.getLocation().subtract(Vec3.atCenterOf(pos));
                double dotLeft = localHit.x * left.getStepX() + localHit.z * left.getStepZ();
                extendDir = dotLeft >= 0 ? left : right;
            }

            BlockPos.MutableBlockPos cursor = pos.mutable();
            for (int i = 0; i < MAX_ASSIST_RANGE; i++) {
                cursor.move(extendDir);
                BlockState atCursor = world.getBlockState(cursor);

                if (atCursor.getBlock() instanceof CombineHarvesterBlock
                        && atCursor.getValue(FACING) == facing) {
                    continue;
                }

                if (atCursor.canBeReplaced()) {
                    BlockPos targetPos = cursor.immutable();
                    return PlacementOffset.success(targetPos, newState ->
                            resolveConnections(world, targetPos, newState.setValue(FACING, facing)));
                }
                break;
            }

            return PlacementOffset.fail();
        }
    }
}