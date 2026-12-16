package com.causmax22.create_agroecology.content.sower;

import com.causmax22.create_agroecology.content.sprinkler.AgroSprinklerSetup;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

public class MechanicalSowerSetup {

    public static final BlockEntry<MechanicalSowerBlock> MECHANICAL_SOWER =
            AgroSprinklerSetup.REGISTRATE.block("mechanical_sower", MechanicalSowerBlock::new)
                    .properties(p -> p
                            .mapColor(MapColor.WOOD)
                            .strength(2.0f)
                            .noOcclusion()
                            .requiresCorrectToolForDrops())
                    .blockstate((ctx, prov) -> {}) // hand-written blockstate JSON
                    .item()
                    .model((ctx, prov) -> {})      // hand-written item model JSON
                    .build()
                    .onRegister(block ->
                            MovementBehaviour.REGISTRY.register(block, new MechanicalSowerMovementBehaviour()))
                    .register();

    public static final BlockEntityEntry<MechanicalSowerBlockEntity> MECHANICAL_SOWER_BE =
            AgroSprinklerSetup.REGISTRATE.blockEntity("mechanical_sower", MechanicalSowerBlockEntity::new)
                    .validBlocks(MECHANICAL_SOWER)
                    .renderer(() -> MechanicalSowerRenderer::new)
                    .register();

    public static void register() {}
}