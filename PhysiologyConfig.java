package com.physiology.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class PhysiologyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("physiology.json");

    public float bladderGainPerSecond = 0.25f;
    public float bladderDrinkBonus = 18.0f;
    public float bowelGainPerFoodNutrition = 3.0f;
    public float bowelGainPerSecond = 0.05f;
    public float peeDrainPerTick = 1.1f;
    public boolean extinguishFire = true;
    public boolean intercomShortCircuit = true;
    public float intercomMoisturePerTick = 2.0f;
    public boolean spawnPoopPileOutside = true;
    public boolean requireToiletPaper = true;
    public boolean poopPileFertilizer = true;

    public static PhysiologyConfig load() {
        if (Files.exists(PATH)) {
            try {
                return GSON.fromJson(Files.readString(PATH), PhysiologyConfig.class);
            } catch (IOException ignored) {}
        }
        PhysiologyConfig cfg = new PhysiologyConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (IOException ignored) {}
    }
}
