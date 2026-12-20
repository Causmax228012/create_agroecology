package com.causmax22.create_agroecology.content.sprinkler;

import com.causmax22.create_agroecology.content.AgroFluids;
import com.causmax22.create_agroecology.content.sprinkler.AgroSprinklerBlockEntity.SprinklerMode;
import com.simibubi.create.AllParticleTypes;
import com.simibubi.create.content.fluids.particle.FluidParticleData;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Client-only visuals for the sprinkler. Only call from client code. */
public class AgroSprinklerFX {

    // --- Head animation (your knock animation, shared by renderer and particles) ---
    public static final int STEPS = 180;              // 360 / 180 = 2 degrees per knock
    public static final float STEP_DURATION = 3f;     // ticks per knock
    public static final float MOVE_DURATION = 1.5f;   // ticks spent moving within a knock

    // --- Muzzle position, relative to the block centre with the head at angle 0 (barrel points north) ---
    static final double MUZZLE_HEIGHT  = 0.9;         // blocks above the block's bottom
    static final double MUZZLE_FORWARD = 0.6;         // blocks out from the centre along the barrel
    static final float  BARREL_PITCH_DEG = 22.5f;     // same tilt as head.json

    // --- Spray tuning ---
    static final int   DROPLETS_PER_KNOCK = 8;
    static final float SPEED = 1f;                  // was 0.55, higher = longer jet ("pressure")
    static final float SPREAD = 0.12f;                // tighter scatter so it reads as a focused jet
    static final boolean KNOCK_SOUND = true;

    public static float headAngleDeg(Level level, float partialTicks) {
        float time = AnimationTickHolder.getTicks(level) + partialTicks;
        float stepAngle = 360f / STEPS;

        float totalStepIndex = time / STEP_DURATION;
        int completedSteps = Mth.floor(totalStepIndex);
        float stepProgress = totalStepIndex - completedSteps;

        float moveFraction = MOVE_DURATION / STEP_DURATION;
        float eased;
        if (stepProgress < moveFraction) {
            float t = stepProgress / moveFraction;
            eased = t * t * (3f - 2f * t);
        } else {
            eased = 1f;
        }
        return ((completedSteps + eased) * stepAngle) % 360f;
    }

    /** Called every client tick while the sprinkler is active. */
    public static void tick(AgroSprinklerBlockEntity be) {
        Level level = be.getLevel();
        if (level == null) return;

        // One burst per knock
        int ticks = AnimationTickHolder.getTicks(level);
        if (ticks % Mth.floor(STEP_DURATION) != 0) return;

        BlockPos pos = be.getBlockPos();
        double cx = pos.getX() + 0.5, cz = pos.getZ() + 0.5;

        // Skip the work when nobody is near enough to see it
        if (level.getNearestPlayer(cx, pos.getY(), cz, 48, false) == null) return;

        RandomSource rand = level.random;
        float headYaw = headAngleDeg(level, 0f) * Mth.DEG_TO_RAD;

        // Muzzle position, turned with the head (positive angle = same direction as rotateCentered)
        double mx = cx - MUZZLE_FORWARD * Mth.sin(headYaw);
        double mz = cz - MUZZLE_FORWARD * Mth.cos(headYaw);
        double my = pos.getY() + MUZZLE_HEIGHT;

        // --- NEW: pick particle and speed based on water vs snow ---
        SprinklerMode mode = be.getMode();
        ParticleOptions particle = particleFor(mode);
        float baseSpeed = mode == SprinklerMode.SNOW ? SPEED * 0.75f : SPEED;

        for (int i = 0; i < DROPLETS_PER_KNOCK; i++) {
            if (mode == SprinklerMode.FERTILIZER && rand.nextFloat() < 0.35f) {
                level.addParticle(ParticleTypes.HAPPY_VILLAGER,
                        mx + (rand.nextDouble() - 0.5) * 0.4,
                        my + 0.1,
                        mz + (rand.nextDouble() - 0.5) * 0.4,
                        0.0, 0.05, 0.0);
            }
            float yaw = headYaw + (rand.nextFloat() - 0.5f) * SPREAD;
            float pitch = BARREL_PITCH_DEG * Mth.DEG_TO_RAD + (rand.nextFloat() - 0.5f) * 0.14f;
            float speed = baseSpeed * (0.85f + rand.nextFloat() * 0.3f);

            double vx = -Mth.cos(pitch) * Mth.sin(yaw) * speed;
            double vy = Mth.sin(pitch) * speed;
            double vz = -Mth.cos(pitch) * Mth.cos(yaw) * speed;

            level.addParticle(particle, mx, my, mz, vx, vy, vz);
        }

        if (KNOCK_SOUND) {
            level.playLocalSound(cx, my, cz, SoundEvents.COPPER_HIT, SoundSource.BLOCKS,
                    0.12f, 1.5f + rand.nextFloat() * 0.2f, false);
        }
    }

    // --- NEW: replaces waterDrop() ---
    private static ParticleOptions particleFor(SprinklerMode mode) {
        if (mode == SprinklerMode.SNOW) {
            return ParticleTypes.SNOWFLAKE;
        }
        if (mode == SprinklerMode.FERTILIZER) {
            return new FluidParticleData(
                    AllParticleTypes.FLUID_PARTICLE.get(),
                    new FluidStack(AgroFluids.LIQUID_FERTILIZER.get(), 1));
        }
        return new FluidParticleData(AllParticleTypes.FLUID_PARTICLE.get(), new FluidStack(Fluids.WATER, 1));
    }
}