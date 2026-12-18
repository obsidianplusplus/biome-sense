package io.biomesense.engine;

import io.biomesense.catalog.BiomeProfile;

/**
 * Sampled kinematics, spatial consensus, lighting, and activity state of a player at a point in time.
 */
public record SenseSnapshot(
        long nowMs,
        String worldKey,
        String centerBiomeKey,
        int surroundMatchCount,
        boolean forwardMatchesCenter,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        double horizontalSpeedBlocksPerSec,
        boolean gliding,
        boolean flying,
        boolean inFastVehicle,
        boolean sneaking,
        int skyLightLevel,
        boolean openSkyAbove,
        boolean inCombat,
        boolean activelyMiningOrBuilding,
        TransitionEventHint eventHint
) {
    public SenseSnapshot {
        centerBiomeKey = BiomeProfile.normalizeKey(centerBiomeKey);
        worldKey = worldKey == null ? "minecraft:overworld" : worldKey;
        eventHint = eventHint == null ? TransitionEventHint.NONE : eventHint;
    }
}
