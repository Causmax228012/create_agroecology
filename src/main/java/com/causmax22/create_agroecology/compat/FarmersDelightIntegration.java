package com.causmax22.create_agroecology.compat;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/**
 * Safe soft-dependency gateway for Farmer's Delight.
 * Never reference FarmersDelightCompat directly outside this class.
 */
public final class FarmersDelightIntegration {

    public static final String MOD_ID = "farmersdelight";

    private FarmersDelightIntegration() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** True if the block is a Farmer's Delight moisturizable farmland (e.g. rich_soil_farmland). */
    public static boolean isHydratableFarmland(BlockState state) {
        return isLoaded() && FarmersDelightCompat.isHydratableFarmland(state);
    }

    /** True if the block is a valid Farmer's Delight planting soil (e.g. rich_soil_farmland). */
    public static boolean isPlantingSoil(BlockState state) {
        return isLoaded() && FarmersDelightCompat.isPlantingSoil(state);
    }

    /**
     * Attempts a Farmer's Delight-specific harvest (tomato vines, rice panicles, mushroom colonies),
     * resetting crop age in place so supporting vines/ropes/bases stay intact.
     */
    @Nullable
    public static HarvestResult tryHarvest(ServerLevel level, BlockPos pos, BlockState state) {
        if (!isLoaded()) return null;
        return FarmersDelightCompat.tryHarvest(level, pos, state);
    }

    /** True if the item is a Farmer's Delight plantable (e.g. cabbage/tomato seeds, onion, rice). */
    public static boolean isPlantableItem(ItemStack stack) {
        return isLoaded() && FarmersDelightCompat.isPlantableItem(stack);
    }

    /** True if the item is specifically farmersdelight:rice (planted in shallow water). */
    public static boolean isRiceItem(ItemStack stack) {
        return isLoaded() && FarmersDelightCompat.isRiceItem(stack);
    }

    /** True if pos is a valid shallow-water paddy spot for planting farmersdelight:rice. */
    public static boolean isValidRicePaddySlot(ServerLevel level, BlockPos soilPos, BlockPos waterPos) {
        return isLoaded() && FarmersDelightCompat.isValidRicePaddySlot(level, soilPos, waterPos);
    }

    /** Resolves FD crop blockstates (including rice in water and budding_tomatoes on farmland). */
    @Nullable
    public static BlockState resolvePlantState(ServerLevel level, BlockPos plantPos, ItemStack seedStack) {
        if (!isLoaded()) return null;
        return FarmersDelightCompat.resolvePlantState(level, plantPos, seedStack);
    }

    public record HarvestResult(List<ItemStack> drops, boolean replantedInPlace) {}
}