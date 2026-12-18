package io.biomesense.catalog;

import java.util.Locale;
import java.util.Objects;

/**
 * Complete sensory & aesthetic specification for a Minecraft 26.4.1 biome.
 */
public record BiomeProfile(
        String key,
        String zhName,
        String enName,
        String poeticSubtitle,
        String icon,
        String primaryHex,
        String secondaryHex,
        BiomeFamily family,
        BiomeRarity rarity,
        boolean subterranean,
        String introducedVersion,
        String soundKey,
        float soundVolume,
        float soundPitch,
        String particleName
) {
    public BiomeProfile {
        key = normalizeKey(Objects.requireNonNull(key, "key"));
        Objects.requireNonNull(zhName, "zhName");
        Objects.requireNonNull(enName, "enName");
        Objects.requireNonNull(poeticSubtitle, "poeticSubtitle");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(primaryHex, "primaryHex");
        Objects.requireNonNull(secondaryHex, "secondaryHex");
        Objects.requireNonNull(family, "family");
        Objects.requireNonNull(rarity, "rarity");
        Objects.requireNonNull(introducedVersion, "introducedVersion");
        Objects.requireNonNull(soundKey, "soundKey");
        particleName = particleName == null ? "" : particleName.trim().toUpperCase(Locale.ROOT);
    }

    public static String normalizeKey(String raw) {
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        return trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
    }

    public String shortPath() {
        int idx = key.indexOf(':');
        return idx >= 0 ? key.substring(idx + 1) : key;
    }

    /**
     * Generates spaced cinematic typography for CJK characters, e.g. "冰晶洞窟" -> "冰 晶 洞 窟".
     */
    public String spacedZhTitle() {
        if (zhName.length() <= 1 || zhName.length() > 8) {
            return zhName;
        }
        StringBuilder sb = new StringBuilder(zhName.length() * 2);
        for (int i = 0; i < zhName.length(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(zhName.charAt(i));
        }
        return sb.toString();
    }
}
