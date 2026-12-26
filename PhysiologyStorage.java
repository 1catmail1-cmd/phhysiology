package com.physiology;

import com.physiology.compat.IntercomCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * Saves and loads player needs (bladder/bowel) and wet Intercom panel moisture
 * in the world's data/physiology.dat file using Minecraft's native NBT format.
 */
public class PhysiologyStorage {
    private static final String FILE_NAME = "physiology.dat";

    private static Path getFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FILE_NAME);
    }

    public static void save(MinecraftServer server) {
        Path file = getFile(server);
        CompoundTag root = new CompoundTag();

        // Players NBT
        CompoundTag playersTag = new CompoundTag();
        for (Map.Entry<UUID, PlayerNeeds> entry : PlayerNeeds.snapshot().entrySet()) {
            PlayerNeeds needs = entry.getValue();
            CompoundTag pTag = new CompoundTag();
            pTag.putFloat("bladder", needs.bladder);
            pTag.putFloat("bowel", needs.bowel);
            playersTag.put(entry.getKey().toString(), pTag);
        }
        root.put("players", playersTag);

        // Intercom moisture NBT
        ListTag panelsList = new ListTag();
        for (Map.Entry<BlockPos, Float> entry : IntercomCompat.snapshotMoisture().entrySet()) {
            float m = entry.getValue();
            if (m <= 0.0f) continue;
            BlockPos pos = entry.getKey();
            CompoundTag tag = new CompoundTag();
            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            tag.putFloat("moisture", m);
            panelsList.add(tag);
        }
        root.put("intercom_panels", panelsList);

        try {
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(root, file);
        } catch (IOException e) {
            PhysiologyMod.LOGGER.error("Failed to save Physiology NBT data to {}", file, e);
        }
    }

    public static void load(MinecraftServer server) {
        Path file = getFile(server);
        if (!Files.exists(file)) return;

        try {
            CompoundTag root = NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.unlimitedHeap());

            PlayerNeeds.clearAll();
            if (root.contains("players", Tag.TAG_COMPOUND)) {
                CompoundTag playersTag = root.getCompound("players");
                for (String key : playersTag.getAllKeys()) {
                    try {
                        UUID uuid = UUID.fromString(key);
                        CompoundTag pTag = playersTag.getCompound(key);
                        PlayerNeeds needs = PlayerNeeds.get(uuid);
                        needs.bladder = pTag.getFloat("bladder");
                        needs.bowel = pTag.getFloat("bowel");
                        needs.isPeeing = false;
                        needs.dirtySync = true;
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }

            IntercomCompat.clearAllMoisture();
            if (root.contains("intercom_panels", Tag.TAG_LIST)) {
                ListTag panelsList = root.getList("intercom_panels", Tag.TAG_COMPOUND);
                for (int i = 0; i < panelsList.size(); i++) {
                    CompoundTag tag = panelsList.getCompound(i);
                    BlockPos pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
                    float moisture = tag.getFloat("moisture");
                    if (moisture > 0.0f) {
                        IntercomCompat.setMoistureRaw(pos, moisture);
                    }
                }
            }

            PhysiologyMod.LOGGER.info("Loaded Physiology NBT data ({} players, {} wet panels)",
                    PlayerNeeds.snapshot().size(), IntercomCompat.snapshotMoisture().size());
        } catch (IOException e) {
            PhysiologyMod.LOGGER.error("Failed to load Physiology NBT data from {}", file, e);
        }
    }
}
