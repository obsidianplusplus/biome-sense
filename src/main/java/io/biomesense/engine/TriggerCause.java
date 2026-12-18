package io.biomesense.engine;

/**
 * Explains both why a biome cue WAS presented and why noisy candidates WERE suppressed.
 */
public enum TriggerCause {
    // === Positive Presentation Causes ===
    FIRST_DISCOVERY("初踏新境"),
    ARRIVAL_TELEPORT("瞬移抵达"),
    ARRIVAL_DIMENSION("跨维降临"),
    ARRIVAL_RESPAWN("重生归来"),
    TRANSIT_LANDING("远行落定"),
    LANDMARK_ENTRY("奇景入目"),
    ECOLOGICAL_SHIFT("风物变迁"),
    SUBBIOME_DRIFT("林野微移"),
    HOMECOMING_RETURN("远游归乡"),
    SIGHTSEEING_GAZE("驻足环顾"),
    COMBAT_CLEAR_REVEAL("战息景现"),
    EXPLICIT_PEEK("主动感知"),

    // === Suppression / Deferral Reasons ===
    INITIAL_ANCHOR("初始锚定"),
    SAME_BIOME("同群系驻留"),
    MODE_DISABLED("玩家已关闭"),
    SHALLOW_CAVE_BLEED("地表防地下穿透"),
    SURROUND_NOISE_REJECTED("边缘碎块过滤"),
    TRANSIENT_CORRIDOR_PASSING("横穿河滩过渡"),
    DWELL_WARMING_UP("边界驻留确认中"),
    IN_HIGH_SPEED_TRANSIT("高速过境静默"),
    IN_ACTIVE_COMBAT("战斗避让延后"),
    PING_PONG_FAMILIAR("局域往返静默"),
    FATIGUE_BUDGET_GUARD("感官预算保护");

    private final String zhLabel;

    TriggerCause(String zhLabel) {
        this.zhLabel = zhLabel;
    }

    public String zhLabel() {
        return zhLabel;
    }
}
