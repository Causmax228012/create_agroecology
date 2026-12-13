package com.causmax22.create_agroecology.content.harvester;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CombineHarvesterBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    private int totalHarvested = 0;
    private int totalReplanted = 0;

    public CombineHarvesterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        // No extra behaviours needed yet
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BlockState state = getBlockState();
        Direction facing = state.getValue(CombineHarvesterBlock.FACING);
        boolean showLeft = state.getValue(CombineHarvesterBlock.SHOW_LEFT);
        boolean showRight = state.getValue(CombineHarvesterBlock.SHOW_RIGHT);
        int rowWidth = countConnectedRowWidth(facing);

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Combine Harvester:").withStyle(ChatFormatting.WHITE)));

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Facing: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(facing.getName().toUpperCase()).withStyle(ChatFormatting.GOLD)));

        String supportStatus;
        if (!showLeft && !showRight) supportStatus = "Middle (Both Supports Hidden)";
        else if (!showLeft) supportStatus = "Right End (Left Hidden)";
        else if (!showRight) supportStatus = "Left End (Right Hidden)";
        else supportStatus = "Standalone";

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Header: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(supportStatus + " [" + rowWidth + " wide]").withStyle(ChatFormatting.AQUA)));

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Sweep: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("Auto-Harvest & Replant").withStyle(ChatFormatting.GREEN)));

        if (totalHarvested > 0 || isPlayerSneaking) {
            tooltip.add(Component.literal("    ")
                    .append(Component.literal("Yield: ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(totalHarvested + " harvested, " + totalReplanted + " replanted")
                            .withStyle(ChatFormatting.YELLOW)));
        }

        return true;
    }

    private int countConnectedRowWidth(Direction facing) {
        if (level == null) return 1;
        int width = 1;
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();

        for (int i = 1; i < 32; i++) {
            if (!CombineHarvesterBlock.isConnectedHarvester(level, worldPosition.relative(left, i), facing)) break;
            width++;
        }
        for (int i = 1; i < 32; i++) {
            if (!CombineHarvesterBlock.isConnectedHarvester(level, worldPosition.relative(right, i), facing)) break;
            width++;
        }
        return width;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("TotalHarvested", totalHarvested);
        tag.putInt("TotalReplanted", totalReplanted);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        totalHarvested = tag.getInt("TotalHarvested");
        totalReplanted = tag.getInt("TotalReplanted");
    }
}