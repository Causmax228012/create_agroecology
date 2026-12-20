package com.causmax22.create_agroecology.content;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

/** Client-only fluid visuals. Only subscribe/call on Dist.CLIENT. */
public class AgroFluidsClient {

    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            private static final ResourceLocation SNOW_TEX =
                    ResourceLocation.withDefaultNamespace("block/powder_snow");

            @Override
            public ResourceLocation getStillTexture() {
                return SNOW_TEX;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return SNOW_TEX;
            }
        }, AgroFluids.POWDER_SNOW_TYPE.get());

        event.registerFluidType(new IClientFluidTypeExtensions() {
            private static final ResourceLocation WATER_STILL =
                    ResourceLocation.withDefaultNamespace("block/water_still");
            private static final ResourceLocation WATER_FLOW =
                    ResourceLocation.withDefaultNamespace("block/water_flow");

            @Override
            public ResourceLocation getStillTexture() {
                return WATER_STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return WATER_FLOW;
            }

            @Override
            public int getTintColor() {
                return 0xFF7CB342;
            }
        }, AgroFluids.LIQUID_FERTILIZER_TYPE.get());
    }
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                new DynamicFluidContainerModel.Colors(),
                AgroFluids.LIQUID_FERTILIZER_BUCKET.get()
        );
    }
}