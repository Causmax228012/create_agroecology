package com.causmax22.create_agroecology.content.sprinkler;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AgroSprinklerBlock extends Block implements IBE<AgroSprinklerBlockEntity>, IWrenchable {

    public AgroSprinklerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        // Nothing to rotate on this block; keep Sneak + Wrench pickup from IWrenchable.
        return InteractionResult.PASS;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AgroSprinklerSetup.SHAPE;
    }

    @Override
    public Class<AgroSprinklerBlockEntity> getBlockEntityClass() {
        return AgroSprinklerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends AgroSprinklerBlockEntity> getBlockEntityType() {
        return AgroSprinklerSetup.AGRO_SPRINKLER_BE.get();
    }
}