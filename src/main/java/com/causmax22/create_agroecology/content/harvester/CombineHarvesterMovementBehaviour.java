package com.causmax22.create_agroecology.content.harvester;

import java.util.List;
import java.util.Map;

import com.causmax22.create_agroecology.compat.FarmersDelightIntegration;
import org.apache.commons.lang3.mutable.MutableFloat;

import com.causmax22.create_agroecology.content.sprinkler.AgroPartialModels;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.createmod.catnip.animation.AnimationTickHolder;

public class CombineHarvesterMovementBehaviour implements MovementBehaviour {

    private static final TagKey<Block> CREATE_NOT_HARVESTABLE =
            BlockTags.create(ResourceLocation.fromNamespaceAndPath("create", "not_harvestable"));

    @Override
    public void startMoving(MovementContext context) {
        // Ensure support visibility matches adjacent harvesters inside the contraption structure.
        if (!(context.state.getBlock() instanceof CombineHarvesterBlock)) return;

        Map<BlockPos, StructureBlockInfo> blocks = context.contraption.getBlocks();
        Direction facing = context.state.getValue(CombineHarvesterBlock.FACING);
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();

        boolean showLeft = !isHarvesterInContraption(blocks, context.localPos.relative(left), facing);
        boolean showRight = !isHarvesterInContraption(blocks, context.localPos.relative(right), facing);

        BlockState updated = context.state
                .setValue(CombineHarvesterBlock.SHOW_LEFT, showLeft)
                .setValue(CombineHarvesterBlock.SHOW_RIGHT, showRight);

        if (updated != context.state) {
            context.state = updated;
            StructureBlockInfo oldInfo = blocks.get(context.localPos);
            if (oldInfo != null) {
                blocks.put(context.localPos, new StructureBlockInfo(oldInfo.pos(), updated, oldInfo.nbt()));
            }
        }
    }

    private static boolean isHarvesterInContraption(Map<BlockPos, StructureBlockInfo> blocks,
                                                    BlockPos pos, Direction expectedFacing) {
        StructureBlockInfo info = blocks.get(pos);
        return info != null
                && info.state().getBlock() instanceof CombineHarvesterBlock
                && info.state().getValue(CombineHarvesterBlock.FACING) == expectedFacing;
    }

    @Override
    public void tick(MovementContext context) {
        if (!context.world.isClientSide) return;

        ReelState reel = getReelState(context);
        reel.prevAngle = reel.angle;
        if (context.disabled) return;

        float rawSpeed = (float) context.motion.length();
        reel.smoothedSpeed = Mth.lerp(0.25f, reel.smoothedSpeed, rawSpeed);

        float deltaDeg = reel.smoothedSpeed > 1.0e-3f
                ? Math.min(reel.smoothedSpeed * 75.0f, 10.0f)
                : 0f;
        reel.angle = (reel.angle + deltaDeg) % 360f;
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (context.world.isClientSide || context.disabled) return;
        if (!(context.world instanceof ServerLevel level)) return;

        // Primary sweep at reel position; if air, also check 1 block below for stepped terrain transitions.
        BlockState atPos = level.getBlockState(pos);
        if (tryHarvestAt(context, level, pos, atPos)) return;

        if (atPos.isAir()) {
            BlockPos stepDown = pos.below();
            BlockState belowState = level.getBlockState(stepDown);
            tryHarvestAt(context, level, stepDown, belowState);
        }
    }

    private boolean tryHarvestAt(MovementContext context, ServerLevel level, BlockPos targetPos, BlockState state) {
        if (state.isAir() || state.is(CREATE_NOT_HARVESTABLE)) return false;
        // Farmer's Delight special crops (tomato vines, rice panicles, mushroom colonies)
        FarmersDelightIntegration.HarvestResult fdResult =
                FarmersDelightIntegration.tryHarvest(level, targetPos, state);
        if (fdResult != null) {
            for (ItemStack drop : fdResult.drops()) {
                insertOrDrop(context, level, targetPos, drop);
            }
            incrementStat(context, "TotalHarvested");
            if (fdResult.replantedInPlace()) {
                incrementStat(context, "TotalReplanted");
            }
            return true;
        }

        Block block = state.getBlock();

        // 1. Standard CropBlock (wheat, carrots, potatoes, beetroots, modded CropBlocks)
        if (block instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) return false;
            return harvestAndReplant(context, level, targetPos, state, crop.getStateForAge(0));
        }

        // 2. Nether Wart
        if (block instanceof NetherWartBlock) {
            if (state.getValue(NetherWartBlock.AGE) < 3) return false;
            return harvestAndReplant(context, level, targetPos, state,
                    state.setValue(NetherWartBlock.AGE, 0));
        }

        // 3. Cocoa Pods
        if (block instanceof CocoaBlock) {
            if (state.getValue(CocoaBlock.AGE) < CocoaBlock.MAX_AGE) return false;
            return harvestAndReplant(context, level, targetPos, state,
                    state.setValue(CocoaBlock.AGE, 0));
        }

        // 4. Sweet Berry Bush (pick mature berries, leave bush at age 1)
        if (block instanceof SweetBerryBushBlock) {
            if (state.getValue(SweetBerryBushBlock.AGE) < 3) return false;
            List<ItemStack> drops = Block.getDrops(state, level, targetPos, null, null, ItemStack.EMPTY);
            level.setBlock(targetPos, state.setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_ALL);
            level.playSound(null, targetPos, state.getSoundType(level, targetPos, null).getBreakSound(),
                    SoundSource.BLOCKS, 0.7f, 1.0f);
            for (ItemStack drop : drops) {
                insertOrDrop(context, level, targetPos, drop);
            }
            incrementStat(context, "TotalHarvested");
            incrementStat(context, "TotalReplanted");
            return true;
        }

        // 5. Tall cuttable crops (Sugar Cane, Bamboo, Cactus): keep the bottom root block intact
        if (block instanceof SugarCaneBlock || block instanceof BambooStalkBlock || block instanceof CactusBlock) {
            if (!level.getBlockState(targetPos.below()).is(block)) return false;
            List<ItemStack> drops = Block.getDrops(state, level, targetPos, null, null, ItemStack.EMPTY);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, targetPos, Block.getId(state));
            level.setBlock(targetPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            for (ItemStack drop : drops) {
                insertOrDrop(context, level, targetPos, drop);
            }
            incrementStat(context, "TotalHarvested");
            return true;
        }

        return false;
    }

    private boolean harvestAndReplant(MovementContext context, ServerLevel level, BlockPos targetPos,
                                      BlockState matureState, BlockState replantedState) {
        List<ItemStack> drops = Block.getDrops(
                matureState, level, targetPos, level.getBlockEntity(targetPos), null, ItemStack.EMPTY);

        ItemStack seedTemplate = matureState.getCloneItemStack(
                new BlockHitResult(Vec3.atCenterOf(targetPos), Direction.UP, targetPos, false),
                level,
                targetPos,
                FakePlayerFactory.getMinecraft(level));
        boolean replanted = false;

        // First try to consume 1 matching seed directly from the harvested drops
        if (!seedTemplate.isEmpty()) {
            for (ItemStack drop : drops) {
                if (!drop.isEmpty() && ItemStack.isSameItem(drop, seedTemplate)) {
                    drop.shrink(1);
                    replanted = true;
                    break;
                }
            }
            // Fallback: pull 1 seed from contraption storage if loot table yielded none
            if (!replanted) {
                replanted = tryConsumeSeedFromStorage(context, seedTemplate);
            }
        }

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, targetPos, Block.getId(matureState));

        if (replanted && replantedState.canSurvive(level, targetPos)) {
            level.setBlock(targetPos, replantedState, Block.UPDATE_ALL);
            incrementStat(context, "TotalReplanted");
        } else {
            level.setBlock(targetPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                insertOrDrop(context, level, targetPos, drop);
            }
        }

        incrementStat(context, "TotalHarvested");
        return true;
    }

    private boolean tryConsumeSeedFromStorage(MovementContext context, ItemStack seedTemplate) {
        IItemHandlerModifiable storage = context.contraption.getStorage().getAllItems();
        if (storage == null) return false;

        for (int slot = 0; slot < storage.getSlots(); slot++) {
            ItemStack inSlot = storage.getStackInSlot(slot);
            if (!inSlot.isEmpty() && ItemStack.isSameItem(inSlot, seedTemplate)) {
                ItemStack extracted = storage.extractItem(slot, 1, false);
                if (!extracted.isEmpty()) return true;
            }
        }
        return false;
    }

    private void insertOrDrop(MovementContext context, Level level, BlockPos pos, ItemStack stack) {
        if (stack.isEmpty()) return;

        IItemHandlerModifiable storage = context.contraption.getStorage().getAllItems();
        ItemStack remainder = storage != null
                ? ItemHandlerHelper.insertItemStacked(storage, stack, false)
                : stack;

        if (!remainder.isEmpty()) {
            Vec3 center = Vec3.atCenterOf(pos);
            ItemEntity entity = new ItemEntity(level, center.x, center.y, center.z, remainder);
            level.addFreshEntity(entity);
        }
    }

    private static void incrementStat(MovementContext context, String key) {
        if (context.blockEntityData != null) {
            context.blockEntityData.putInt(key, context.blockEntityData.getInt(key) + 1);
        }
    }

    @Override
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
                                    ContraptionMatrices matrices, MultiBufferSource buffer) {
        Direction facing = context.state.getValue(CombineHarvesterBlock.FACING);
        ReelState reel = getReelState(context);

        float spinDeg;
        if (context.disabled) {
            reel.prevAngle = reel.angle;
            spinDeg = reel.angle;
        } else {
            spinDeg = Mth.rotLerp(
                    AnimationTickHolder.getPartialTicks(context.world), reel.prevAngle, reel.angle);
        }

        int light = LevelRenderer.getLightColor(
                context.world,
                BlockPos.containing(context.position.x, context.position.y + 0.5, context.position.z));

        SuperByteBuffer blade = CachedBuffers.partial(AgroPartialModels.COMBINE_HARVESTER_BLADE, context.state);
        blade.transform(matrices.getModel())
                .rotateCentered(CombineHarvesterRenderer.yRotRad(facing), Direction.UP)
                .translate(0.5, 0.0, 0.0)
                .rotateXDegrees(-spinDeg)
                .translate(-0.5, 0.0, 0.0)
                .light(light)
                .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.cutout()));
    }

    private static class ReelState {
        float prevAngle = 0f;
        float angle = 0f;
        float smoothedSpeed = 0f;
    }

    private static ReelState getReelState(MovementContext context) {
        if (context.temporaryData instanceof ReelState state) {
            return state;
        }
        ReelState state = new ReelState();
        context.temporaryData = state;
        return state;
    }

    private static MutableFloat getAngleState(MovementContext context) {
        if (context.temporaryData instanceof MutableFloat angle) {
            return angle;
        }
        MutableFloat angle = new MutableFloat(0f);
        context.temporaryData = angle;
        return angle;
    }
}