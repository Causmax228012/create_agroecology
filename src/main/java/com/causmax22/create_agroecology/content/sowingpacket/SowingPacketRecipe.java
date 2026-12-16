package com.causmax22.create_agroecology.content.sowingpacket;

import java.util.ArrayList;
import java.util.List;

import com.causmax22.create_agroecology.content.AgroItems;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** 1 paper + 6 seeds, anywhere in the grid. Each slot contributes one seed. */
public class SowingPacketRecipe extends CustomRecipe {

    public SowingPacketRecipe(CraftingBookCategory category) {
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
            else if (SowingPacketItem.isValidSeed(stack)) seeds++;
            else return false;
        }
        return paper == 1 && seeds >= 1 && seeds <= SowingPacketItem.MAX_SEEDS;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        List<ItemStack> seeds = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (SowingPacketItem.isValidSeed(stack)) seeds.add(stack.copyWithCount(1));
        }
        ItemStack pack = new ItemStack(AgroItems.SOWING_PACKET.get());
        pack.set(DataComponents.CONTAINER, SowingPacketItem.pack(seeds));
        return pack;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2; // paper + at least one seed
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AgroItems.SOWING_PACKET_RECIPE.get();
    }
}