package com.causmax22.create_agroecology.content.sprinkler;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.createmod.catnip.animation.AnimationTickHolder;
import com.tterrag.registrate.Registrate;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public class AgroSprinklerSetup {

    public static final String MOD_ID = "create_agroecology";

    // If your mod already has a Registrate, delete this line and point to yours instead.
    public static final Registrate REGISTRATE = Registrate.create(MOD_ID);

    // ---- Block ----
    public static final BlockEntry<AgroSprinklerBlock> AGRO_SPRINKLER =
        REGISTRATE.block("agro_sprinkler", AgroSprinklerBlock::new)
            .properties(p -> p
                .mapColor(MapColor.COLOR_ORANGE)
                .strength(2.0f)
                .noOcclusion()
                .requiresCorrectToolForDrops())
            .blockstate((ctx, prov) -> {})      // blockstate JSON is hand-written
            .item()
            .model((ctx, prov) -> {})           // item model JSON is hand-written
            .build()
            .register();

    // ---- Block entity ----
    public static final BlockEntityEntry<AgroSprinklerBlockEntity> AGRO_SPRINKLER_BE =
        REGISTRATE.blockEntity("agro_sprinkler", AgroSprinklerBlockEntity::new)
            .validBlocks(AGRO_SPRINKLER)
            .renderer(() -> AgroSprinklerRenderer::new)
            .register();

    public static void register() {}

    // ---- Pipe connection ----
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                AGRO_SPRINKLER_BE.get(),
                (be, side) -> side == Direction.DOWN ? be.tank.getCapability() : null);
    }

    // ---- Hitbox: placeholder, replace with your real cube coordinates ----
    public static final VoxelShape SHAPE = Shapes.or(
        Block.box(5, 0, 5, 11, 16, 11) // post// head area (rough)
    );

    // ---- Renderer for the spinning head ----
    public static class AgroSprinklerRenderer extends SafeBlockEntityRenderer<AgroSprinklerBlockEntity> {

        public AgroSprinklerRenderer(BlockEntityRendererProvider.Context context) {}

        @Override
        protected void renderSafe(AgroSprinklerBlockEntity be, float partialTicks, PoseStack ms,
                                  MultiBufferSource buffer, int light, int overlay) {
            float angleDeg = be.isActive() ? AgroSprinklerFX.headAngleDeg(be.getLevel(), partialTicks) : 0f;

            SuperByteBuffer head = CachedBuffers.partial(AgroPartialModels.SPRINKLER_HEAD, be.getBlockState());
            head.rotateCentered(angleDeg * Mth.DEG_TO_RAD, Direction.UP)
                    .light(light)
                    .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
        }
    }
}
