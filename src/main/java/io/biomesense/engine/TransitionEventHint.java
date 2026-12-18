package io.biomesense.engine;

/**
 * High-intent spatial discontinuity events captured from Bukkit listeners.
 */
public enum TransitionEventHint {
    NONE,
    TELEPORTED,
    CHANGED_DIMENSION,
    RESPAWNED
}
