package io.biomesense.engine;

import io.biomesense.catalog.BiomeProfile;

/**
 * Immutable decision emitted by {@link BiomeSenseEngine} on a player perception pulse or explicit peek.
 */
public record SenseDecision(
        PresentationTier tier,
        BiomeProfile profile,
        TriggerCause cause,
        boolean firstDiscovery,
        double salienceScore,
        double fatigueAfter,
        String debugNote
) {
    public boolean shouldPresent() {
        return tier.isPresented();
    }

    public static SenseDecision silent(BiomeProfile profile, TriggerCause reason, double fatigue, String debugNote) {
        return new SenseDecision(PresentationTier.SILENT, profile, reason, false, 0.0, fatigue, debugNote);
    }
}
