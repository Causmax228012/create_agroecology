package com.causmax22.create_agroecology.content.sowingpacket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import java.util.Comparator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import com.causmax22.create_agroecology.CreateAgroecology;

public class SowingPacketItem extends Item {

    public static final int MAX_SEEDS = 6;
    private static final int AREA_WIDTH = 3;   // sideways
    private static final int AREA_DEPTH = 2;   // away from the player

    public SowingPacketItem(Properties properties) {
        super(properties);
    }

    /** Anything tagged as a seed that is also a placeable block item (wheat, beetroot, melon, pumpkin, carrot, potato...). */
    public static boolean isValidSeed(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof BlockItem
                && (stack.is(Tags.Items.SEEDS) || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS));
    }

    public static List<ItemStack> getSeeds(ItemStack pack) {
        ItemContainerContents contents = pack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        List<ItemStack> seeds = new ArrayList<>();
        contents.stream().filter(s -> !s.isEmpty()).limit(MAX_SEEDS)
                .forEach(s -> seeds.add(s.copyWithCount(1)));
        /** Stores seeds in a fixed order so identical packs always have identical data (needed for stacking). */
        return seeds;
    }

    /** Stores seeds in a fixed order so identical packs always have identical data (needed for stacking). */
    public static ItemContainerContents pack(List<ItemStack> seeds) {
        List<ItemStack> sorted = new ArrayList<>(seeds);
        sorted.sort(Comparator.comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()));
        return ItemContainerContents.fromItems(sorted);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos clicked = context.getClickedPos();

        if (player != null && player.isShiftKeyDown()) {
            return unpack(level, player, context.getItemInHand());
        }

        if (player == null || !(level.getBlockState(clicked).getBlock() instanceof FarmBlock))
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        ItemStack pack = context.getItemInHand();
        List<ItemStack> seeds = getSeeds(pack);
        if (seeds.isEmpty())
            return InteractionResult.FAIL;

        // Collect the farmland in the 3x2 patch (starting at the clicked block, going away from the player)
        Direction forward = context.getHorizontalDirection();
        Direction right = forward.getClockWise();
        List<BlockPos> spots = new ArrayList<>();
        for (int row = 0; row < AREA_DEPTH; row++) {
            for (int col = -(AREA_WIDTH / 2); col <= AREA_WIDTH / 2; col++) {
                BlockPos p = clicked.relative(forward, row).relative(right, col);
                if (level.getBlockState(p).getBlock() instanceof FarmBlock)
                    spots.add(p);
            }
        }

        // Random seeds on random spots
        Random random = new Random(level.random.nextLong());
        Collections.shuffle(spots, random);
        Collections.shuffle(seeds, random);

        int planted = 0;
        for (BlockPos spot : spots) {
            if (seeds.isEmpty()) break;
            ItemStack seed = seeds.get(seeds.size() - 1);
            if (!(seed.getItem() instanceof BlockItem blockItem)) continue;

            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(spot).add(0, 0.5, 0), Direction.UP, spot, false);
            BlockPlaceContext placeContext = new BlockPlaceContext(level, player, context.getHand(), seed.copyWithCount(1), hit);

            // Normal block placement: handles "is the spot free", "can it survive here", and the placing sound
            if (blockItem.place(placeContext).consumesAction()) {
                seeds.remove(seeds.size() - 1);
                planted++;
            }
        }

        if (planted == 0)
            return InteractionResult.FAIL;

        // Split one pack off the stack and update only that one
        ItemStack used = pack.copyWithCount(1);
        pack.shrink(1);
        if (!seeds.isEmpty()) {
            used.set(DataComponents.CONTAINER, pack(seeds));
            if (pack.isEmpty()) {
                player.setItemInHand(context.getHand(), used);
            } else if (!player.getInventory().add(used)) {
                player.drop(used, false);
            }
        }
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResult.CONSUME;
    }

    // ---- Durability bar = seeds left / 6 ----
    @Override
    public boolean isBarVisible(ItemStack stack) {
        int left = getSeeds(stack).size();
        return left > 0 && left < MAX_SEEDS;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * getSeeds(stack).size() / MAX_SEEDS);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(getSeeds(stack).size() / (float) MAX_SEEDS / 3.0f, 1.0f, 1.0f);
    }

    // ---- Tooltip ----
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<ItemStack> seeds = getSeeds(stack);
        tooltip.add(Component.literal("Seeds: " + seeds.size() + "/" + MAX_SEEDS)
                .withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.literal("Sneak + right-click to unpack")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));

        Map<Item, Integer> counts = new LinkedHashMap<>();
        for (ItemStack s : seeds) counts.merge(s.getItem(), 1, Integer::sum);
        counts.forEach((item, count) -> tooltip.add(
                Component.literal(" " + count + "x ").append(item.getDescription())
                        .withStyle(net.minecraft.ChatFormatting.DARK_GRAY)));
    }
    /** Sneak + right-click in the air. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(pack);

        InteractionResult result = unpack(level, player, pack);
        // Return what is in the hand NOW: a seed stack may have landed in the pack's emptied slot
        return new InteractionResultHolder<>(result, player.getItemInHand(hand));
    }

    /** Gives back one pack's worth of seeds (no paper). */
    private InteractionResult unpack(Level level, Player player, ItemStack pack) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        List<ItemStack> seeds = getSeeds(pack);
        if (seeds.isEmpty()) return InteractionResult.FAIL;

        pack.shrink(1);
        CreateAgroecology.LOGGER.info("Seed pack unpacked: giving {} seeds", seeds.size());
        for (ItemStack seed : seeds) {
            ItemHandlerHelper.giveItemToPlayer(player, seed);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 1.2f);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResult.CONSUME;
    }
}