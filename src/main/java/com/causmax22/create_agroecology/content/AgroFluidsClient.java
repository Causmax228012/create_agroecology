package com.causmax22.create_agroecology.content;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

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
    }
}