package com.causmax22.create_agroecology.compat;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.causmax22.create_agroecology.compat.FarmersDelightIntegration.HarvestResult;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;

/**
 * Isolated Farmer's Delight compat implementation.
 * Only loaded when ModList.get().isLoaded("farmersdelight") is true.
 */
final class FarmersDelightCompat {

    private static final ResourceLocation RICH_SOIL_FARMLAND_ID = fd("rich_soil_farmland");
    private static final ResourceLocation RICH_SOIL_ID = fd("rich_soil");

    private static final ResourceLocation TOMATOES_ID = fd("tomatoes");
    private static final ResourceLocation BUDDING_TOMATOES_ID = fd("budding_tomatoes");
    private static final ResourceLocation RICE_ID = fd("rice");
    private static final ResourceLocation RICE_PANICLES_ID = fd("rice_panicles");
    private static final ResourceLocation BROWN_COLONY_ID = fd("brown_mushroom_colony");
    private static final ResourceLocation RED_COLONY_ID = fd("red_mushroom_colony");

    private static final ResourceLocation CABBAGE_SEEDS_ID = fd("cabbage_seeds");
    private static final ResourceLocation TOMATO_SEEDS_ID = fd("tomato_seeds");
    private static final ResourceLocation ONION_ID = fd("onion");

    private static final Set<ResourceLocation> REGROWABLE_CROP_IDS = Set.of(
            TOMATOES_ID, RICE_PANICLES_ID, BROWN_COLONY_ID, RED_COLONY_ID
    );

    private static final Set<ResourceLocation> PLANTABLE_ITEM_IDS = Set.of(
            CABBAGE_SEEDS_ID, TOMATO_SEEDS_ID, ONION_ID, RICE_ID
    );

    private static final TagKey<Item> FD_CABBAGE_ROLL_INGREDIENTS =
            TagKey.create(Registries.ITEM, fd("cabbage_roll_ingredients")); // kept as example if you add tags later

    private FarmersDelightCompat() {}

    private static ResourceLocation fd(String path) {
        return ResourceLocation.fromNamespaceAndPath(FarmersDelightIntegration.MOD_ID, path);
    }

    static boolean isHydratableFarmland(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.equals(RICH_SOIL_FARMLAND_ID) && state.hasProperty(FarmBlock.MOISTURE);
    }

    static boolean isPlantingSoil(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.equals(RICH_SOIL_FARMLAND_ID);
    }

    @Nullable
    static HarvestResult tryHarvest(ServerLevel level, BlockPos pos, BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!REGROWABLE_CROP_IDS.contains(id)) {
            return null;
        }

        IntegerProperty ageProp = findAgeProperty(state);
        if (ageProp == null) return null;

        int maxAge = Collections.max(ageProp.getPossibleValues());
        if (state.getValue(ageProp) < maxAge) {
            return null;
        }

        List<ItemStack> drops = Block.getDrops(
                state, level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);

        // Reset age to 0 in place (preserves ropelogged on tomatoes & submerged rice base below panicles)
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.setBlock(pos, state.setValue(ageProp, 0), Block.UPDATE_ALL);

        return new HarvestResult(drops, true);
    }

    static boolean isPlantableItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return PLANTABLE_ITEM_IDS.contains(id);
    }

    static boolean isRiceItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(RICE_ID);
    }

    static boolean isValidRicePaddySlot(ServerLevel level, BlockPos soilPos, BlockPos waterPos) {
        // Must be a 1-deep still water source block with air above and valid dirt/mud/rich_soil below
        FluidState fluid = level.getFluidState(waterPos);
        if (!fluid.is(FluidTags.WATER) || !fluid.isSource()) return false;
        if (!level.getBlockState(waterPos).is(Blocks.WATER)) return false;
        if (!level.getBlockState(waterPos.above()).isAir()) return false;

        BlockState soil = level.getBlockState(soilPos);
        ResourceLocation soilId = BuiltInRegistries.BLOCK.getKey(soil.getBlock());
        return soil.is(BlockTags.DIRT) || soilId.equals(RICH_SOIL_ID);
    }

    @Nullable
    static BlockState resolvePlantState(ServerLevel level, BlockPos plantPos, ItemStack seedStack) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(seedStack.getItem());

        if (itemId.equals(RICE_ID)) {
            Block riceBlock = BuiltInRegistries.BLOCK.getOptional(RICE_ID).orElse(null);
            if (riceBlock != null && isValidRicePaddySlot(level, plantPos.below(), plantPos)) {
                BlockState state = riceBlock.defaultBlockState();
                if (state.canSurvive(level, plantPos)) {
                    return state;
                }
            }
            return null;
        }

        if (itemId.equals(TOMATO_SEEDS_ID)) {
            Block budding = BuiltInRegistries.BLOCK.getOptional(BUDDING_TOMATOES_ID).orElse(null);
            if (budding != null) {
                BlockState state = budding.defaultBlockState();
                return state.canSurvive(level, plantPos) ? state : null;
            }
        }

        if (PLANTABLE_ITEM_IDS.contains(itemId) && seedStack.getItem() instanceof BlockItem blockItem) {
            BlockState state = blockItem.getBlock().defaultBlockState();
            return state.canSurvive(level, plantPos) ? state : null;
        }

        return null;
    }

    @Nullable
    private static IntegerProperty findAgeProperty(BlockState state) {
        for (Property<?> prop : state.getProperties()) {
            if (prop instanceof IntegerProperty intProp
                    && (prop.getName().equals("age") || prop.getName().endsWith("_age"))) {
                return intProp;
            }
        }
        return null;
    }
}