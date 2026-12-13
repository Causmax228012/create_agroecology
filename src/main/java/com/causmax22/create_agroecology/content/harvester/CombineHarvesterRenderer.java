package com.causmax22.create_agroecology.content.harvester;

import com.causmax22.create_agroecology.content.sprinkler.AgroPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.ContraptionWorld;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

public class CombineHarvesterRenderer extends SafeBlockEntityRenderer<CombineHarvesterBlockEntity> {

    public CombineHarvesterRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(CombineHarvesterBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        // MovementBehaviour handles contraption rendering; avoid drawing a static duplicate.
        if (be.getLevel() instanceof VirtualRenderWorld || be.getLevel() instanceof ContraptionWorld) {
            return;
        }

        Direction facing = be.getBlockState().getValue(CombineHarvesterBlock.FACING);

        SuperByteBuffer blade = CachedBuffers.partial(AgroPartialModels.COMBINE_HARVESTER_BLADE, be.getBlockState());
        blade.rotateCentered(yRotRad(facing), Direction.UP)
                .light(light)
                .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
    }

    public static float yRotRad(Direction facing) {
        return switch (facing) {
            case NORTH -> 0f;
            case WEST -> 90f * Mth.DEG_TO_RAD;
            case SOUTH -> 180f * Mth.DEG_TO_RAD;
            case EAST -> 270f * Mth.DEG_TO_RAD;
            default -> 0f;
        };
    }
}