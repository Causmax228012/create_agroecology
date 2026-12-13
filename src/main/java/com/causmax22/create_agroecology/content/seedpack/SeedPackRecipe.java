package com.causmax22.create_agroecology.content.seedpack;

import java.util.ArrayList;
import java.util.List;

import com.causmax22.create_agroecology.content.AgroItems;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** 1 paper + 6 seeds, anywhere in the grid. Each slot contributes one seed. */
public class SeedPackRecipe extends CustomRecipe {

    public SeedPackRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        int paper = 0;
        int seeds = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(Items.PAPER)) paper++;
            else if (SeedPackItem.isValidSeed(stack)) seeds++;
            else return false;
        }
        return paper == 1 && seeds >= 1 && seeds <= SeedPackItem.MAX_SEEDS;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        List<ItemStack> seeds = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (SeedPackItem.isValidSeed(stack)) seeds.add(stack.copyWithCount(1));
        }
        ItemStack pack = new ItemStack(AgroItems.SEED_PACK.get());
        pack.set(DataComponents.CONTAINER, SeedPackItem.pack(seeds));
        return pack;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2; // paper + at least one seed
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AgroItems.SEED_PACK_RECIPE.get();
    }
}