package com.causmax22.create_agroecology.content.sower;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.causmax22.create_agroecology.compat.FarmersDelightIntegration;
import com.causmax22.create_agroecology.content.sowingpacket.SowingPacketItem;
import com.causmax22.create_agroecology.content.sowingpacket.SowingPacketItem;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.logistics.filter.FilterItemStack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import com.causmax22.create_agroecology.content.sprinkler.AgroPartialModels;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public class MechanicalSowerMovementBehaviour implements MovementBehaviour {

    public static final int PASS_COST = 3;

    public static final TagKey<Item> SOWER_PLANTABLE = ItemTags.create(
            ResourceLocation.fromNamespaceAndPath("create_agroecology", "sower_plantable"));

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (context.world.isClientSide || context.disabled) return;
        if (!(context.world instanceof ServerLevel level)) return;

        IItemHandlerModifiable storage = context.contraption.getStorage().getAllItems();
        if (storage == null) return;

        SowerFilter filter = SowerFilter.read(context, level);
        boolean canSowRice = FarmersDelightIntegration.isLoaded()
                && hasMatchingRice(level, storage, filter);

        // 1. Find valid planting positions in the 1x3 strip perpendicular to movement/facing
        List<BlockPos> validSpots = findValidStripSpots(context, level, pos, canSowRice);
        if (validSpots.isEmpty()) {
            return; // Option C: Do nothing if 0 slots are valid
        }

        // ... keep Pass A (SowerPackets) and Pass B (loose items) below unchanged!

        // 2. Option C: Plant valid slots and consume up to 3 seeds/charges per pass (overshooting if < 3 valid)
        int budget = PASS_COST;
        int plantIndex = 0;

        // Pass A: Consume from Sowing Packets first
        for (int slot = 0; slot < storage.getSlots() && budget > 0; slot++) {
            ItemStack inSlot = storage.getStackInSlot(slot);
            if (inSlot.isEmpty() || !(inSlot.getItem() instanceof SowingPacketItem)) continue;

            SeedPackConsumption result = consumeFromPacket(
                    context, level, storage, slot, inSlot, filter, validSpots, plantIndex, budget);
            plantIndex = result.nextPlantIndex;
            budget -= result.chargesUsed;
        }

        // Pass B: Consume from loose tagged plantable items
        for (int slot = 0; slot < storage.getSlots() && budget > 0; slot++) {
            ItemStack inSlot = storage.getStackInSlot(slot);
            if (inSlot.isEmpty() || inSlot.getItem() instanceof SowingPacketItem) continue;
            if (!filter.matchesLoose(level, inSlot)) continue;

            while (budget > 0 && !storage.getStackInSlot(slot).isEmpty()) {
                ItemStack current = storage.getStackInSlot(slot);

                if (plantIndex < validSpots.size()) {
                    BlockPos targetPos = validSpots.get(plantIndex);
                    BlockState plantState = resolvePlantState(level, targetPos, current);
                    if (plantState == null) {
                        break;
                    }
                    ItemStack extracted = storage.extractItem(slot, 1, false);
                    if (extracted.isEmpty()) break;

                    placeCrop(context, level, targetPos, plantState);
                    plantIndex++;
                    budget--;
                } else {
                    // Overshoot: < 3 slots were valid, consume remaining burst charges up to 3
                    int toConsume = Math.min(budget, current.getCount());
                    ItemStack extracted = storage.extractItem(slot, toConsume, false);
                    if (extracted.isEmpty()) break;
                    budget -= extracted.getCount();
                }
            }
        }
    }

    private List<BlockPos> findValidStripSpots(MovementContext context, ServerLevel level,
                                               BlockPos pos, boolean canSowRice) {
        Direction forward = resolveForwardDirection(context);
        Direction side = forward.getClockWise();

        List<BlockPos> valid = new ArrayList<>(3);
        for (int offset = -1; offset <= 1; offset++) {
            BlockPos col = pos.relative(side, offset);
            BlockPos plantPos = findPlantPosInColumn(level, col, canSowRice);
            if (plantPos != null) {
                valid.add(plantPos);
            }
        }
        return valid;
    }

    private static Direction resolveForwardDirection(MovementContext context) {
        if (context.motion.horizontalDistanceSqr() > 1.0e-6) {
            return Direction.getNearest(context.motion.x, 0, context.motion.z);
        }
        return context.state.getValue(MechanicalSowerBlock.FACING);
    }

    private static boolean hasMatchingRice(ServerLevel level, IItemHandlerModifiable storage, SowerFilter filter) {
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            ItemStack inSlot = storage.getStackInSlot(slot);
            if (inSlot.isEmpty()) continue;

            if (inSlot.getItem() instanceof SowingPacketItem) {
                ItemContainerContents contents = inSlot.getOrDefault(
                        DataComponents.CONTAINER, ItemContainerContents.EMPTY);
                boolean packetMatched = filter.matchesPacketItem(level, inSlot);
                for (ItemStack seed : contents.nonEmptyItems()) {
                    if (FarmersDelightIntegration.isRiceItem(seed)
                            && filter.matchesPacketSeed(level, packetMatched, seed)) {
                        return true;
                    }
                }
            } else if (FarmersDelightIntegration.isRiceItem(inSlot) && filter.matchesLoose(level, inSlot)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static BlockPos findPlantPosInColumn(ServerLevel level, BlockPos col, boolean canSowRice) {
        // 1. Standard farmland (vanilla FarmBlock or FD rich_soil_farmland)
        if (isValidFarmlandSlot(level, col.below(), col)) {
            return col;
        }
        if (isValidFarmlandSlot(level, col.below(2), col.below())) {
            return col.below();
        }
        if (isValidFarmlandSlot(level, col, col.above())) {
            return col.above();
        }

        // 2. Farmer's Delight rice paddies (1-deep source water) — only if matching rice is present
        if (canSowRice) {
            if (FarmersDelightIntegration.isValidRicePaddySlot(level, col.below(), col)) {
                return col;
            }
            if (FarmersDelightIntegration.isValidRicePaddySlot(level, col.below(2), col.below())) {
                return col.below();
            }
        }

        return null;
    }

    private static boolean isValidFarmlandSlot(ServerLevel level, BlockPos soilPos, BlockPos plantPos) {
        BlockState soil = level.getBlockState(soilPos);
        if (!(soil.getBlock() instanceof FarmBlock) && !FarmersDelightIntegration.isPlantingSoil(soil)) {
            return false;
        }
        BlockState above = level.getBlockState(plantPos);
        if (above.getBlock() instanceof CropBlock || above.is(BlockTags.CROPS)) return false;
        return above.canBeReplaced();
    }

    private SeedPackConsumption consumeFromPacket(
            MovementContext context,
            ServerLevel level,
            IItemHandlerModifiable storage,
            int slot,
            ItemStack stackInSlot,
            SowerFilter filter,
            List<BlockPos> validSpots,
            int plantIndex,
            int budget) {

        ItemContainerContents contents = stackInSlot.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        List<ItemStack> inside = new ArrayList<>();
        int totalSeeds = 0;
        for (ItemStack s : contents.nonEmptyItems()) {
            inside.add(s.copy());
            totalSeeds += s.getCount();
        }

        if (totalSeeds == 0) {
            consumeOneFromSlot(storage, slot, stackInSlot);
            return new SeedPackConsumption(plantIndex, 0);
        }

        boolean packetMatchedCreateFilter = filter.matchesPacketItem(level, stackInSlot);
        boolean anyUsable = false;
        for (ItemStack seed : inside) {
            if (filter.matchesPacketSeed(level, packetMatchedCreateFilter, seed)) {
                anyUsable = true;
                break;
            }
        }
        if (!anyUsable) {
            return new SeedPackConsumption(plantIndex, 0);
        }

        // Detach 1 packet from the slot (safe even if SeedPackItem is stacked > 1)
        ItemStack activePack = stackInSlot.copyWithCount(1);
        consumeOneFromSlot(storage, slot, stackInSlot);

        int chargesUsed = 0;

        for (int i = 0; i < inside.size() && budget > 0; i++) {
            ItemStack seed = inside.get(i);
            while (!seed.isEmpty() && budget > 0) {
                if (!filter.matchesPacketSeed(level, packetMatchedCreateFilter, seed)) break;

                if (plantIndex < validSpots.size()) {
                    BlockPos targetPos = validSpots.get(plantIndex);
                    BlockState plantState = resolvePlantState(level, targetPos, seed);
                    if (plantState == null) break;

                    seed.shrink(1);
                    placeCrop(context, level, targetPos, plantState);
                    plantIndex++;
                    budget--;
                    chargesUsed++;
                } else {
                    int consume = Math.min(budget, seed.getCount());
                    seed.shrink(consume);
                    budget -= consume;
                    chargesUsed += consume;
                }
            }
        }

        List<ItemStack> remaining = new ArrayList<>();
        int remainingTotal = 0;
        for (ItemStack s : inside) {
            if (!s.isEmpty()) {
                remaining.add(s);
                remainingTotal += s.getCount();
            }
        }

        if (remainingTotal >= PASS_COST) {
            activePack.set(DataComponents.CONTAINER, SowingPacketItem.pack(remaining));
            insertOrDrop(context, level, storage, slot, activePack);
        } else if (remainingTotal > 0) {
            for (ItemStack leftover : remaining) {
                insertOrDrop(context, level, storage, -1, leftover);
            }
            incrementStat(context, "TotalUnpacked", remainingTotal);
        }

        return new SeedPackConsumption(plantIndex, chargesUsed);
    }

    private static void consumeOneFromSlot(IItemHandlerModifiable storage, int slot, ItemStack stackInSlot) {
        if (stackInSlot.getCount() > 1) {
            storage.setStackInSlot(slot, stackInSlot.copyWithCount(stackInSlot.getCount() - 1));
        } else {
            storage.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    private static void insertOrDrop(MovementContext context, ServerLevel level,
                                     IItemHandlerModifiable storage, int preferredSlot, ItemStack stack) {
        if (stack.isEmpty()) return;

        ItemStack toInsert = stack;
        if (preferredSlot >= 0 && storage.getStackInSlot(preferredSlot).isEmpty()) {
            toInsert = storage.insertItem(preferredSlot, toInsert, false);
        }
        if (!toInsert.isEmpty()) {
            toInsert = ItemHandlerHelper.insertItemStacked(storage, toInsert, false);
        }
        if (!toInsert.isEmpty()) {
            Vec3 dropPos = context.position != null ? context.position : Vec3.ZERO;
            level.addFreshEntity(new ItemEntity(level, dropPos.x, dropPos.y + 0.25, dropPos.z, toInsert));
        }
    }

    @Nullable
    private static BlockState resolvePlantState(ServerLevel level, BlockPos plantPos, ItemStack seedStack) {
        if (!(seedStack.getItem() instanceof BlockItem blockItem)) return null;
        BlockState state = blockItem.getBlock().defaultBlockState();
        return state.canSurvive(level, plantPos) ? state : null;
    }

    private static void placeCrop(MovementContext context, ServerLevel level, BlockPos targetPos, BlockState plantState) {
        level.setBlock(targetPos, plantState, Block.UPDATE_ALL);
        level.playSound(null, targetPos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.7f, 1.0f);
        incrementStat(context, "TotalSown", 1);
    }

    private static void incrementStat(MovementContext context, String key, int amount) {
        if (context.blockEntityData != null && amount > 0) {
            context.blockEntityData.putInt(key, context.blockEntityData.getInt(key) + amount);
        }
    }

    private record SeedPackConsumption(int nextPlantIndex, int chargesUsed) {}

    /**
     * Filter helper that inspects the contents of SeedPackItem filters directly
     * instead of matching all seed packs by item ID alone.
     */
    private static class SowerFilter {
        private final FilterItemStack createFilter;
        private final boolean isSeedPackFilter;
        private final List<ItemStack> filterPackSeeds;

        private SowerFilter(FilterItemStack createFilter, boolean isSeedPackFilter, List<ItemStack> filterPackSeeds) {
            this.createFilter = createFilter;
            this.isSeedPackFilter = isSeedPackFilter;
            this.filterPackSeeds = filterPackSeeds;
        }

        static SowerFilter read(MovementContext context, ServerLevel level) {
            if (context.blockEntityData == null || !context.blockEntityData.contains("Filter")) {
                return new SowerFilter(FilterItemStack.empty(), false, List.of());
            }
            CompoundTag filterTag = context.blockEntityData.getCompound("Filter");
            FilterItemStack createFilter = FilterItemStack.of(level.registryAccess(), filterTag);
            ItemStack rawStack = ItemStack.parseOptional(level.registryAccess(), filterTag);

            if (rawStack.getItem() instanceof SowingPacketItem) {
                ItemContainerContents contents = rawStack.getOrDefault(
                        DataComponents.CONTAINER, ItemContainerContents.EMPTY);
                List<ItemStack> seeds = new ArrayList<>();
                for (ItemStack s : contents.nonEmptyItems()) {
                    seeds.add(s);
                }
                return new SowerFilter(createFilter, true, seeds);
            }

            return new SowerFilter(createFilter, false, List.of());
        }

        boolean matchesLoose(ServerLevel level, ItemStack looseStack) {
            if (!looseStack.is(SOWER_PLANTABLE)) return false;
            if (createFilter.isEmpty()) return true;

            if (isSeedPackFilter) {
                // Empty SeedPack filter = packets only; non-empty = match unpacked leftovers of that seed
                return !filterPackSeeds.isEmpty() && matchesFilterPackSeeds(looseStack);
            }
            return createFilter.test(level, looseStack);
        }

        boolean matchesPacketItem(ServerLevel level, ItemStack packetStack) {
            // Only let Create's item-level test accept a packet wholesale when using a List/Attribute filter
            // (where the player can configure "Respect Data"), never for a bare SeedPackItem filter.
            return !isSeedPackFilter && createFilter.isFilterItem() && createFilter.test(level, packetStack);
        }

        boolean matchesPacketSeed(ServerLevel level, boolean packetMatchedCreateFilter, ItemStack seed) {
            if (seed.isEmpty()) return false;
            if (!seed.is(SOWER_PLANTABLE) && !(seed.getItem() instanceof BlockItem)) return false;
            if (createFilter.isEmpty()) return true;

            if (isSeedPackFilter) {
                // Empty SeedPack filter = allow any packet's seeds; filled = only seeds matching what's inside
                return filterPackSeeds.isEmpty() || matchesFilterPackSeeds(seed);
            }
            return packetMatchedCreateFilter || createFilter.test(level, seed);
        }

        private boolean matchesFilterPackSeeds(ItemStack candidate) {
            for (ItemStack allowed : filterPackSeeds) {
                if (ItemStack.isSameItem(candidate, allowed)) return true;
            }
            return false;
        }
    }
    @Override
    public void tick(MovementContext context) {
        if (!context.world.isClientSide) return;

        DiscState disc = getDiscState(context);
        disc.prevAngle = disc.angle;
        if (context.disabled) return;

        double speed = context.motion.length();
        float deltaDeg = speed > 1.0e-3 ? (float) Math.min(speed * 90.0, 14.0) : 0f;
        disc.angle = (disc.angle + deltaDeg) % 360f;
    }

    @Override
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
                                    ContraptionMatrices matrices, MultiBufferSource buffer) {
        DiscState disc = getDiscState(context);
        float spinDeg;
        if (context.disabled) {
            disc.prevAngle = disc.angle;
            spinDeg = disc.angle;
        } else {
            spinDeg = Mth.rotLerp(
                    AnimationTickHolder.getPartialTicks(context.world), disc.prevAngle, disc.angle);
        }

        int light = LevelRenderer.getLightColor(
                context.world,
                BlockPos.containing(context.position.x, context.position.y + 0.5, context.position.z));

        SuperByteBuffer blade = CachedBuffers.partial(AgroPartialModels.SOWER_BLADE, context.state);
        blade.transform(matrices.getModel())
                .rotateCentered(spinDeg * Mth.DEG_TO_RAD, Direction.UP)
                .light(light)
                .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.cutout()));
    }

    private static class DiscState {
        float prevAngle = 0f;
        float angle = 0f;
    }

    private static DiscState getDiscState(MovementContext context) {
        if (context.temporaryData instanceof DiscState state) {
            return state;
        }
        DiscState state = new DiscState();
        context.temporaryData = state;
        return state;
    }
}