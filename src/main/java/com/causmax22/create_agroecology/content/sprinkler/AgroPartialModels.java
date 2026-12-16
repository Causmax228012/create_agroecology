package com.causmax22.create_agroecology.content.sprinkler;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/** Client-only models. Only touch this class from client code. */
public class AgroPartialModels {

    public static final PartialModel SPRINKLER_HEAD = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create_agroecology", "block/agro_sprinkler/head"));

    public static final PartialModel COMBINE_HARVESTER_BLADE = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create_agroecology", "block/combine_harvester/lharvester_blade"));

    public static final PartialModel SOWER_BLADE = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath("create_agroecology", "block/sower/blade"));

    /** Calling this forces the class to load so the partial gets registered. */
    public static void init() {}
}