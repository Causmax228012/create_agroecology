package com.causmax22.create_agroecology.content.sower;

import com.causmax22.create_agroecology.content.sprinkler.AgroPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.ContraptionWorld;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class MechanicalSowerRenderer extends SmartBlockEntityRenderer<MechanicalSowerBlockEntity> {

    public MechanicalSowerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(MechanicalSowerBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);

        if (be.getLevel() instanceof VirtualRenderWorld || be.getLevel() instanceof ContraptionWorld) {
            return;
        }

        SuperByteBuffer blade = CachedBuffers.partial(AgroPartialModels.SOWER_BLADE, be.getBlockState());
        blade.light(light)
                .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
    }
}