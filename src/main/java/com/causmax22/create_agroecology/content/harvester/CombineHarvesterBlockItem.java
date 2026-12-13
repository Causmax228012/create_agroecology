package com.causmax22.create_agroecology.content.harvester;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;

public class CombineHarvesterBlockItem extends BlockItem {

    public CombineHarvesterBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    @Nullable
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        // When clicking a floor (top face), place 1 block higher so the hanging reel doesn't clip.
        if (context.getClickedFace() != Direction.UP) {
            return context;
        }

        BlockPos elevatedPos = context.getClickedPos().above();
        if (!context.getLevel().getBlockState(elevatedPos).canBeReplaced(context)) {
            return null;
        }

        BlockHitResult hit = new BlockHitResult(
                context.getClickLocation(),
                context.getClickedFace(),
                elevatedPos,
                context.isInside()
        );

        return new BlockPlaceContext(
                context.getLevel(),
                context.getPlayer(),
                context.getHand(),
                context.getItemInHand(),
                hit
        );
    }
}