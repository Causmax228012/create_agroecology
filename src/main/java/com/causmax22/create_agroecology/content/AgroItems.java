package com.causmax22.create_agroecology.content;

import java.util.ArrayList;
import java.util.List;

import com.causmax22.create_agroecology.content.harvester.CombineHarvesterSetup;
import com.causmax22.create_agroecology.content.sower.MechanicalSowerSetup;
import com.causmax22.create_agroecology.content.sowingpacket.SowingPacketItem;
import com.causmax22.create_agroecology.content.sowingpacket.SowingPacketRecipe;
import com.causmax22.create_agroecology.content.sprinkler.AgroSprinklerSetup;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class AgroItems {

    // ---- Items ----
    public static final ItemEntry<SowingPacketItem> SOWING_PACKET =
            AgroSprinklerSetup.REGISTRATE.item("sowing_packet", SowingPacketItem::new)
                    .properties(p -> p.stacksTo(32))
                    .model((ctx, prov) -> {})   // item model JSON is hand-written
                    .register();

    // ---- Recipe serializer ----
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AgroSprinklerSetup.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SowingPacketRecipe>> SOWING_PACKET_RECIPE =
            RECIPE_SERIALIZERS.register("sowing_packet", () -> new SimpleCraftingRecipeSerializer<>(SowingPacketRecipe::new));

    // ---- Creative tab ----
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AgroSprinklerSetup.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_agroecology.main"))
                    .icon(() -> new ItemStack(AgroSprinklerSetup.AGRO_SPRINKLER.get()))
                    .displayItems((parameters, output) -> {

                        // A seed pack filled with 6 wheat seeds
                        List<ItemStack> seeds = new ArrayList<>();
                        for (int i = 0; i < SowingPacketItem.MAX_SEEDS; i++) {
                            seeds.add(new ItemStack(Items.WHEAT_SEEDS));
                        }
                        ItemStack wheatPack = new ItemStack(SOWING_PACKET.get());
                        wheatPack.set(net.minecraft.core.component.DataComponents.CONTAINER, SowingPacketItem.pack(seeds));
                        output.accept(wheatPack);

                        output.accept(AgroFluids.LIQUID_FERTILIZER_BUCKET.get());
                    })
                    .build());

    public static void register(IEventBus modEventBus) {
        RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        // LOWEST = runs after everything else has filled the tab
        modEventBus.addListener(EventPriority.LOWEST, AgroItems::addBlocksToTab);
    }

    private static void addBlocksToTab(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(MAIN_TAB.getKey())) return;

        acceptParentOnly(event, new ItemStack(AgroSprinklerSetup.AGRO_SPRINKLER.get()));
        acceptParentOnly(event, new ItemStack(CombineHarvesterSetup.COMBINE_HARVESTER.get()));
        acceptParentOnly(event, new ItemStack(MechanicalSowerSetup.MECHANICAL_SOWER));
    }

    private static void acceptParentOnly(BuildCreativeModeTabContentsEvent event, ItemStack stack) {
        try {
            // Visible tab only: Registrate already put the item in the search list
            event.accept(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
        } catch (IllegalArgumentException ignored) {
            // Already in the tab, nothing to do
        }
    }
}