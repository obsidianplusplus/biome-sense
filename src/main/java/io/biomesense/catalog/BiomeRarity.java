package io.biomesense.catalog;

/**
 * Intrinsic visual & emotional prominence of a biome.
 */
public enum BiomeRarity {
    /** Everyday terrain variants (e.g., Plains, Forest, Ocean, River). */
    COMMON(0.0),
    /** Visually distinctive environments (e.g., Flower Forest, Old Growth Taiga, Jungle, Badlands). */
    DISTINCT(15.0),
    /** High-awe or iconic biomes (e.g., 26.4 Ice Caves, 26.3 Dappled Forest, 26.2 Sulfur Caves, Pale Garden, Deep Dark, Cherry Grove). */
    LANDMARK(32.0);

    private final double salienceBonus;

    BiomeRarity(double salienceBonus) {
        this.salienceBonus = salienceBonus;
    }

    public double salienceBonus() {
        return salienceBonus;
    }
}
