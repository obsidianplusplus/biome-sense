package io.biomesense.catalog;

/**
 * Ecological biome families used to distinguish major landscape shifts
 * (which merit cinematic reveals) from subtle sub-biome transitions
 * (which smoothly downgrade to non-intrusive ambient whispers).
 */
public enum BiomeFamily {
    PLAINS_MEADOW("原野草甸", false),
    TEMPERATE_FOREST("温带林地", false),
    AUTUMN_WOODLAND("金秋阔叶林", false),
    CHERRY_BLOSSOM("落樱芳林", false),
    PALE_HAUNTED("苍白诡林", false),
    TAIGA_BOREAL("寒带针叶林", false),
    JUNGLE_TROPICAL("热带雨林", false),
    SAVANNA_SCRUB("稀树荒原", false),
    ARID_DESERT("瀚海大漠", false),
    MESA_BADLANDS("赤岩恶地", false),
    SWAMP_WETLAND("泥沼湿地", false),
    WINDSWEPT_HIGHLAND("风袭高地", false),
    ALPINE_PEAKS("雪域崇山", false),
    SNOWY_TUNDRA("冰原冻土", false),
    RIVER_SHORE("河滩水岸", true),
    OCEANIC("无垠海域", false),
    MUSHROOM_ISLE("菌丝秘岛", false),
    KARST_CAVE("喀斯特与繁茂洞窟", false),
    SULFUR_VOLCANIC_CAVE("硫磺地热洞窟", false),
    FROZEN_ABYSS_CAVE("极寒冰晶洞窟", false),
    DEEP_DARK_ABYSS("幽匿深渊", false),
    NETHER_HELLSCAPE("下界炼狱", false),
    END_VOID("末地虚空", false),
    CUSTOM_REALM("未知秘境", false);

    private final String zhLabel;
    private final boolean transientCorridor;

    BiomeFamily(String zhLabel, boolean transientCorridor) {
        this.zhLabel = zhLabel;
        this.transientCorridor = transientCorridor;
    }

    public String zhLabel() {
        return zhLabel;
    }

    /**
     * True for narrow geographic corridors (rivers, beaches, rocky shores)
     * that players routinely sprint or boat across in 1-3 seconds on their way elsewhere.
     */
    public boolean transientCorridor() {
        return transientCorridor;
    }
}
