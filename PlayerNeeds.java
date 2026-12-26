package com.physiology;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerNeeds {
    public float bladder = 0.0f; // 0..100
    public float bowel = 0.0f;   // 0..100
    public boolean isPeeing = false;
    public boolean dirtySync = true;

    private static final Map<UUID, PlayerNeeds> DATA = new ConcurrentHashMap<>();

    public static PlayerNeeds get(UUID uuid) {
        return DATA.computeIfAbsent(uuid, k -> new PlayerNeeds());
    }

    public static void remove(UUID uuid) {
        DATA.remove(uuid);
    }

    public static Map<UUID, PlayerNeeds> snapshot() {
        return DATA;
    }

    public static void clearAll() {
        DATA.clear();
    }

    public void addBladder(float amount) {
        float next = Math.max(0.0f, Math.min(100.0f, this.bladder + amount));
        if (next != this.bladder) {
            this.bladder = next;
            this.dirtySync = true;
        }
    }

    public void addBowel(float amount) {
        float next = Math.max(0.0f, Math.min(100.0f, this.bowel + amount));
        if (next != this.bowel) {
            this.bowel = next;
            this.dirtySync = true;
        }
    }

    public void resetBoth() {
        this.bladder = 0.0f;
        this.bowel = 0.0f;
        this.isPeeing = false;
        this.dirtySync = true;
    }
}
