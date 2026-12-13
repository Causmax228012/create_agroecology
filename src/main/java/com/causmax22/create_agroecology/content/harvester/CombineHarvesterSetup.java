package com.causmax22.create_agroecology.content.harvester;

import com.causmax22.create_agroecology.content.sprinkler.AgroSprinklerSetup;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

public class CombineHarvesterSetup {

    public static final BlockEntry<CombineHarvesterBlock> COMBINE_HARVESTER =
            AgroSprinklerSetup.REGISTRATE.block("combine_harvester", CombineHarvesterBlock::new)
                    .properties(p -> p
                            .mapColor(MapColor.METAL)
                            .strength(2.5f)
                            .noOcclusion()
                            .requiresCorrectToolForDrops())
                    .blockstate((ctx, prov) -> {}) // hand-written multipart blockstate JSON
                    .item(CombineHarvesterBlockItem::new)
                    .model((ctx, prov) -> {})      // hand-written item model JSON
                    .build()
                    .onRegister(block ->
                            MovementBehaviour.REGISTRY.register(block, new CombineHarvesterMovementBehaviour()))
                    .register();

    public static final BlockEntityEntry<CombineHarvesterBlockEntity> COMBINE_HARVESTER_BE =
            AgroSprinklerSetup.REGISTRATE.blockEntity("combine_harvester", CombineHarvesterBlockEntity::new)
                    .validBlocks(COMBINE_HARVESTER)
                    .renderer(() -> CombineHarvesterRenderer::new)
                    .register();

    public static void register() {}
}