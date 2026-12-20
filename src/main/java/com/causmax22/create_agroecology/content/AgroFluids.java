package com.causmax22.create_agroecology.content;

import com.causmax22.create_agroecology.content.sprinkler.AgroSprinklerSetup;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class AgroFluids {

    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, AgroSprinklerSetup.MOD_ID);

    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, AgroSprinklerSetup.MOD_ID);

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(AgroSprinklerSetup.MOD_ID);

    // ---- Powder Snow ----
    public static final DeferredHolder<FluidType, FluidType> POWDER_SNOW_TYPE =
            FLUID_TYPES.register("powder_snow", () -> new FluidType(
                    FluidType.Properties.create()
                            .descriptionId("block.minecraft.powder_snow")
                            .density(700)
                            .viscosity(3500)
                            .temperature(250)
                            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_POWDER_SNOW)
                            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_POWDER_SNOW)
            ));

    public static final DeferredHolder<Fluid, FlowingFluid> POWDER_SNOW =
            FLUIDS.register("powder_snow", () -> new BaseFlowingFluid.Source(powderSnowProperties()));

    public static final DeferredHolder<Fluid, FlowingFluid> POWDER_SNOW_FLOWING =
            FLUIDS.register("powder_snow_flowing", () -> new BaseFlowingFluid.Flowing(powderSnowProperties()));

    private static BaseFlowingFluid.Properties powderSnowProperties() {
        return new BaseFlowingFluid.Properties(POWDER_SNOW_TYPE, POWDER_SNOW, POWDER_SNOW_FLOWING)
                .bucket(() -> Items.POWDER_SNOW_BUCKET);
    }

    // ---- Liquid Fertilizer ----
    public static final DeferredHolder<FluidType, FluidType> LIQUID_FERTILIZER_TYPE =
            FLUID_TYPES.register("liquid_fertilizer", () -> new FluidType(
                    FluidType.Properties.create()
                            .descriptionId("fluid.create_agroecology.liquid_fertilizer")
                            .density(1050)
                            .viscosity(1200)
                            .temperature(295)
                            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
            ));

    public static final DeferredHolder<Fluid, FlowingFluid> LIQUID_FERTILIZER =
            FLUIDS.register("liquid_fertilizer", () -> new BaseFlowingFluid.Source(liquidFertilizerProperties()));

    public static final DeferredHolder<Fluid, FlowingFluid> LIQUID_FERTILIZER_FLOWING =
            FLUIDS.register("liquid_fertilizer_flowing", () -> new BaseFlowingFluid.Flowing(liquidFertilizerProperties()));

    public static final DeferredItem<BucketItem> LIQUID_FERTILIZER_BUCKET = ITEMS.register(
            "liquid_fertilizer_bucket",
            () -> new BucketItem(
                    LIQUID_FERTILIZER.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)
            )
    );

    private static BaseFlowingFluid.Properties liquidFertilizerProperties() {
        return new BaseFlowingFluid.Properties(
                LIQUID_FERTILIZER_TYPE, LIQUID_FERTILIZER, LIQUID_FERTILIZER_FLOWING)
                .bucket(LIQUID_FERTILIZER_BUCKET);
    }

    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
                Capabilities.FluidHandler.ITEM,
                (stack, ctx) -> new PowderSnowBucketHandler(stack),
                Items.POWDER_SNOW_BUCKET
        );
    }

    /** Wraps minecraft:powder_snow_bucket as a 1000 mB drainable fluid container. */
    private static class PowderSnowBucketHandler implements IFluidHandlerItem {
        private ItemStack container;

        PowderSnowBucketHandler(ItemStack container) {
            this.container = container;
        }

        @Override
        public ItemStack getContainer() {
            return container;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank == 0 && container.is(Items.POWDER_SNOW_BUCKET)) {
                return new FluidStack(POWDER_SNOW.get(), FluidType.BUCKET_VOLUME);
            }
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return FluidType.BUCKET_VOLUME;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(POWDER_SNOW.get());
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (container.getCount() != 1 || resource.getAmount() < FluidType.BUCKET_VOLUME) return FluidStack.EMPTY;
            if (!container.is(Items.POWDER_SNOW_BUCKET) || !resource.getFluid().isSame(POWDER_SNOW.get())) {
                return FluidStack.EMPTY;
            }
            return drain(FluidType.BUCKET_VOLUME, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (container.getCount() != 1 || maxDrain < FluidType.BUCKET_VOLUME || !container.is(Items.POWDER_SNOW_BUCKET)) {
                return FluidStack.EMPTY;
            }
            FluidStack drained = new FluidStack(POWDER_SNOW.get(), FluidType.BUCKET_VOLUME);
            if (action.execute()) {
                container = new ItemStack(Items.BUCKET);
            }
            return drained;
        }
    }
}