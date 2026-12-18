package io.biomesense.engine;

/**
 * Multi-tier sensory output hierarchy so not every biome transition competes for center-screen focus.
 */
public enum PresentationTier {
    /** Complete silence — used during border jitter, ping-pong oscillation, transit, or combat. */
    SILENT(false),

    /** Subconscious micro-cue: subtle peripheral particles / ultra-soft rustle only, zero text. */
    PERIPHERAL_BREATH(true),

    /** Non-intrusive pill above the hotbar (ActionBar) + soft ambient audio cue. Never blocks crosshairs. */
    AMBIENT_WHISPER(true),

    /** Chapter-grade reveal: spaced gradient Title + poetic subtitle + ambient soundscape + gentle particles. */
    CINEMATIC(true),

    /** On-demand rich inspection readout triggered by Compass/Spyglass/Map, Sky-Gaze gesture, or /biome. */
    HUD_INSPECT(true);

    private final boolean visibleOrAudible;

    PresentationTier(boolean visibleOrAudible) {
        this.visibleOrAudible = visibleOrAudible;
    }

    public boolean isPresented() {
        return visibleOrAudible;
    }
}
