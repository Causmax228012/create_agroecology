package com.causmax22.create_agroecology.content.sower;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class MechanicalSowerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public FilteringBehaviour filtering;
    private int totalSown = 0;
    private int totalUnpacked = 0;

    public MechanicalSowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        filtering = new FilteringBehaviour(this, new FilterSlotPositioning());
        behaviours.add(filtering);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        Direction facing = getBlockState().getValue(MechanicalSowerBlock.FACING);

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Mechanical Sower:").withStyle(ChatFormatting.WHITE)));

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Pattern: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("1x3 Strip (up to 3/pass)").withStyle(ChatFormatting.GOLD)));

        ItemStack filterStack = filtering != null ? filtering.getFilter() : ItemStack.EMPTY;
        Component filterText = filterStack.isEmpty()
                ? Component.literal("Any Plantable / Packet").withStyle(ChatFormatting.AQUA)
                : filterStack.getHoverName().copy().withStyle(ChatFormatting.GREEN);

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Filter: ").withStyle(ChatFormatting.GRAY))
                .append(filterText));

        if (totalSown > 0 || totalUnpacked > 0 || isPlayerSneaking) {
            tooltip.add(Component.literal("    ")
                    .append(Component.literal("Stats: ").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(totalSown + " sown, " + totalUnpacked + " unpacked")
                            .withStyle(ChatFormatting.YELLOW)));
        }

        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("TotalSown", totalSown);
        tag.putInt("TotalUnpacked", totalUnpacked);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        totalSown = tag.getInt("TotalSown");
        totalUnpacked = tag.getInt("TotalUnpacked");
    }

    private static class FilterSlotPositioning extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 11, 16);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return direction.getAxis().isHorizontal();
        }
    }
}