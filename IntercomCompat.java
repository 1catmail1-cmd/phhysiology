package com.physiology.compat;

import com.physiology.network.IntercomMoistureSyncPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

public class IntercomCompat {
    private static final ResourceLocation PANEL_ID = ResourceLocation.fromNamespaceAndPath("intercom", "panel");
    private static final Map<BlockPos, Float> MOISTURE = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    public static boolean isIntercomPanel(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(PANEL_ID);
    }

    /**
     * >= 50: sticky keys (buzzing/warning + splashed HUD)
     * >= 100: short circuit -> 50/50 chance (jam shut vs randomly open)
     */
    public static void applyMoisture(ServerLevel level, BlockPos pos, float amount) {
        float current = MOISTURE.getOrDefault(pos, 0.0f);
        float next = Math.min(100.0f, current + amount);
        MOISTURE.put(pos.immutable(), next);

        syncMoisture(level, pos, next);

        if (current < 50.0f && next >= 50.0f) {
            level.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 0.7f, 1.4f);
            level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.1, 0.1, 0.1, 0.01);
        } else if (current < 100.0f && next >= 100.0f) {
            level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.9f, 0.8f);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.15, 0.15, 0.15, 0.05);
            boolean randomlyOpened = RANDOM.nextBoolean(); // 50/50 outcome
            if (randomlyOpened) {
                level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.8f, 1.0f);
            } else {
                level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8f, 0.7f);
            }
        }
    }

    public static float reduceMoisture(ServerLevel level, BlockPos pos, float amount) {
        float current = MOISTURE.getOrDefault(pos, 0.0f);
        if (current <= 0.0f) return 0.0f;
        float next = Math.max(0.0f, current - amount);
        if (next <= 0.0f) {
            MOISTURE.remove(pos);
        } else {
            MOISTURE.put(pos.immutable(), next);
        }
        syncMoisture(level, pos, next);
        return next;
    }

    public static float getMoisture(BlockPos pos) {
        return MOISTURE.getOrDefault(pos, 0.0f);
    }

    public static void dryPanel(ServerLevel level, BlockPos pos) {
        MOISTURE.remove(pos);
        syncMoisture(level, pos, 0.0f);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.15, 0.15, 0.15, 0.02);
    }

    public static Map<BlockPos, Float> snapshotMoisture() {
        return MOISTURE;
    }

    public static void setMoistureRaw(BlockPos pos, float moisture) {
        if (moisture <= 0.0f) {
            MOISTURE.remove(pos);
        } else {
            MOISTURE.put(pos.immutable(), Math.min(100.0f, moisture));
        }
    }

    public static void clearAllMoisture() {
        MOISTURE.clear();
    }

    private static void syncMoisture(ServerLevel level, BlockPos pos, float moisture) {
        IntercomMoistureSyncPayload sync = new IntercomMoistureSyncPayload(pos.immutable(), moisture);
        for (ServerPlayer player : PlayerLookup.around(level, pos.getCenter(), 24.0)) {
            ServerPlayNetworking.send(player, sync);
        }
    }
}
