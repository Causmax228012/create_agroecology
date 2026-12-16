package com.causmax22.create_agroecology.content.sprinkler;

import java.util.List;

import com.causmax22.create_agroecology.compat.FarmersDelightIntegration;
import com.causmax22.create_agroecology.content.AgroFluids;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;

public class AgroSprinklerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    public enum SprinklerMode {
        OFF, WATER, SNOW;

        public boolean isActive() {
            return this != OFF;
        }
    }

    // --- Tuning knobs ---
    public static final int RADIUS = 15;          // 15 -> 31x31 plot
    static final int SIDE            = RADIUS * 2 + 1;
    static final int TOTAL_COLUMNS   = SIDE * SIDE;
    static final int COLUMNS_PER_TICK = 64;       // ~15 ticks per full sweep
    static final int DEPTH           = 8;         // blocks below the sprinkler to scan
    static final int TANK_CAPACITY   = 100;       // mB, just a "fluid is arriving" detector
    static final int UPKEEP_INTERVAL = 20;        // ticks between upkeep checks
    static final int UPKEEP_COST     = 50;        // mB per check; 0 = free

    // --- Snow tuning ---
    static final int MAX_SNOW_LAYERS = 7;         // max snow layer height (1..8)
    static final float SNOW_CHANCE   = 0.01f;     // chance per column sweep -> gradual snowfall

    public SmartFluidTankBehaviour tank;
    private SprinklerMode mode = SprinklerMode.OFF;
    private int upkeepTimer = 0;
    private int scanIndex = 0;

    public AgroSprinklerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        tank = SmartFluidTankBehaviour.single(this, TANK_CAPACITY);
        tank.getPrimaryHandler().setValidator(fs ->
                fs.getFluid().is(FluidTags.WATER) || fs.getFluid().isSame(AgroFluids.POWDER_SNOW.get()));
        behaviours.add(tank);
    }

    public boolean isActive() {
        return mode.isActive();
    }

    public SprinklerMode getMode() {
        return mode;
    }

    private void setMode(SprinklerMode value) {
        if (mode == value) return;
        mode = value;
        setChanged();
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) {
            if (mode.isActive()) AgroSprinklerFX.tick(this);
            return;
        }

        // Once per interval: is water or powder snow still arriving?
        if (--upkeepTimer <= 0) {
            upkeepTimer = UPKEEP_INTERVAL;
            var handler = tank.getPrimaryHandler();
            FluidStack inTank = handler.getFluidInTank(0);

            boolean hasFluid = !inTank.isEmpty() && (UPKEEP_COST <= 0
                    || handler.drain(UPKEEP_COST, FluidAction.SIMULATE).getAmount() >= UPKEEP_COST);

            SprinklerMode nextMode = SprinklerMode.OFF;
            if (hasFluid) {
                nextMode = inTank.getFluid().isSame(AgroFluids.POWDER_SNOW.get())
                        ? SprinklerMode.SNOW
                        : SprinklerMode.WATER;
                if (UPKEEP_COST > 0) handler.drain(UPKEEP_COST, FluidAction.EXECUTE);
            }
            setMode(nextMode);
        }

        if (!mode.isActive()) return;

        for (int i = 0; i < COLUMNS_PER_TICK; i++) {
            int dx = scanIndex % SIDE - RADIUS;
            int dz = scanIndex / SIDE - RADIUS;
            scanIndex = (scanIndex + 1) % TOTAL_COLUMNS;

            int x = worldPosition.getX() + dx;
            int z = worldPosition.getZ() + dz;
            if (mode == SprinklerMode.WATER) {
                hydrateColumn(x, z);
            } else if (mode == SprinklerMode.SNOW) {
                snowColumn(x, z);
            }
        }
    }

    private void hydrateColumn(int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, worldPosition.getY(), z))) return;

        for (int dy = 1; dy <= DEPTH; dy++) {
            BlockPos p = new BlockPos(x, worldPosition.getY() - dy, z);
            BlockState s = level.getBlockState(p);

            if (s.getBlock() instanceof FarmBlock) {
                if (s.getValue(FarmBlock.MOISTURE) < 7) {
                    level.setBlock(p, s.setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
                }
                return;
            }
            if (s.getBlock() instanceof FarmBlock || FarmersDelightIntegration.isHydratableFarmland(s)) {
                if (s.hasProperty(FarmBlock.MOISTURE) && s.getValue(FarmBlock.MOISTURE) < 7) {
                    level.setBlock(p, s.setValue(FarmBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
                }
                return;
            }
            if (s.isSolidRender(level, p)) return;
        }
    }

    private void snowColumn(int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, worldPosition.getY(), z))) return;

        for (int dy = 1; dy <= DEPTH; dy++) {
            BlockPos p = new BlockPos(x, worldPosition.getY() - dy, z);
            BlockState s = level.getBlockState(p);

            if (s.isAir()) continue;

            // Deepen existing snow layers up to MAX_SNOW_LAYERS
            if (s.is(Blocks.SNOW)) {
                int layers = s.getValue(SnowLayerBlock.LAYERS);
                if (layers < MAX_SNOW_LAYERS && level.random.nextFloat() < SNOW_CHANCE) {
                    level.setBlock(p, s.setValue(SnowLayerBlock.LAYERS, layers + 1), Block.UPDATE_ALL);
                }
                return;
            }

            // Place a fresh snow layer on top of the first supporting block hit
            BlockPos above = p.above();
            if (dy > 1 && level.getBlockState(above).isAir()) {
                BlockState snow = Blocks.SNOW.defaultBlockState();
                if (snow.canSurvive(level, above) && level.random.nextFloat() < SNOW_CHANCE) {
                    level.setBlock(above, snow, Block.UPDATE_ALL);
                }
            }
            return; // first non-air block shields everything below it
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putString("Mode", mode.name());
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ")
                .append(Component.literal("Sprinkler Info:")
                        .withStyle(ChatFormatting.WHITE)));

        // Current liquid dispensing
        Component fluidName;
        ChatFormatting fluidColor;

        if (mode == SprinklerMode.OFF) {
            fluidName = Component.literal("None (Idle)");
            fluidColor = ChatFormatting.DARK_GRAY;
        } else {
            FluidStack inTank = tank.getPrimaryHandler().getFluidInTank(0);
            if (!inTank.isEmpty()) {
                fluidName = inTank.getHoverName();
            } else if (mode == SprinklerMode.SNOW) {
                fluidName = AgroFluids.POWDER_SNOW_TYPE.get().getDescription();
            } else {
                fluidName = Fluids.WATER.getFluidType().getDescription();
            }
            fluidColor = mode == SprinklerMode.SNOW ? ChatFormatting.WHITE : ChatFormatting.AQUA;
        }

        tooltip.add(Component.literal("    ")
                .append(Component.literal("Dispensing: ").withStyle(ChatFormatting.GRAY))
                .append(fluidName.copy().withStyle(fluidColor)));

        // Coverage radius
        tooltip.add(Component.literal("    ")
                .append(Component.literal("Radius: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(RADIUS + " blocks (" + SIDE + "x" + SIDE + ")")
                        .withStyle(ChatFormatting.GOLD)));

        return true;
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (tag.contains("Mode")) {
            try {
                mode = SprinklerMode.valueOf(tag.getString("Mode"));
            } catch (IllegalArgumentException e) {
                mode = SprinklerMode.OFF;
            }
        } else {
            mode = SprinklerMode.OFF;
        }
    }
}