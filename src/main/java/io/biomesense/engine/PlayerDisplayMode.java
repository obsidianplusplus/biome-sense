package io.biomesense.engine;

import java.util.Locale;

/**
 * Per-player personal sensory preference persisted via PersistentDataContainer.
 */
public enum PlayerDisplayMode {
    /** Smart intent-aware hierarchy (Cinematic for major/arrival, Whisper for minor/busy, Silent for noise). */
    AUTO("智能感知"),
    /** Prefers full Titles whenever a legitimate non-spam transition confirms. */
    CINEMATIC("电影标题"),
    /** Never shows center-screen Titles; all reveals appear cleanly in the ActionBar. */
    MINIMAL("极简轻语"),
    /** Pure soundscape & subtle particles only — zero HUD text. */
    AUDIO_ONLY("纯境声效"),
    /** Completely muted automatic triggers (manual /biome still works). */
    OFF("关闭自动");

    private final String zhLabel;

    PlayerDisplayMode(String zhLabel) {
        this.zhLabel = zhLabel;
    }

    public String zhLabel() {
        return zhLabel;
    }

    public static PlayerDisplayMode fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return AUTO;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "auto", "smart" -> AUTO;
            case "cinematic", "title" -> CINEMATIC;
            case "minimal", "actionbar", "whisper" -> MINIMAL;
            case "audio", "audio_only", "immersive" -> AUDIO_ONLY;
            case "off", "mute", "none" -> OFF;
            default -> AUTO;
        };
    }
}
