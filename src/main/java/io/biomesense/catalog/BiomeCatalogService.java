package io.biomesense.catalog;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Manages the biome profile catalog:
 * 1. Seeds all 68 authoritative Paper 26.4.1 vanilla biomes.
 * 2. Applies user overrides from biomes-26.4.1.yml.
 * 3. Pulls live entries from Paper's runtime {@code RegistryKey.BIOME} so custom datapack biomes
 *    (e.g. Terralith / William Wythers) automatically receive sensible profiles too.
 */
public final class BiomeCatalogService {

    private final Map<String, BiomeProfile> profiles = new LinkedHashMap<>();

    public BiomeCatalogService() {
        profiles.putAll(VanillaBiomes2641.all());
    }

    public void reloadFromYaml(Path yamlFile, Logger logger) {
        profiles.clear();
        profiles.putAll(VanillaBiomes2641.all());

        if (yamlFile != null && Files.exists(yamlFile)) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(yamlFile.toFile());
            ConfigurationSection biomesSec = yaml.getConfigurationSection("biomes");
            if (biomesSec != null) {
                int overrides = 0;
                for (String rawKey : biomesSec.getKeys(false)) {
                    ConfigurationSection entry = biomesSec.getConfigurationSection(rawKey);
                    if (entry == null) {
                        continue;
                    }
                    String normalizedKey = BiomeProfile.normalizeKey(rawKey.replace("__", ":"));
                    BiomeProfile base = profiles.getOrDefault(normalizedKey, createFallbackProfile(normalizedKey));
                    BiomeProfile merged = mergeOverride(normalizedKey, base, entry);
                    profiles.put(normalizedKey, merged);
                    overrides++;
                }
                if (logger != null) {
                    logger.info("[BiomeSense] Loaded " + overrides + " biome entries from " + yamlFile.getFileName());
                }
            }
        }
    }

    /**
     * Pulls every biome registered in the live Paper 26.4.1 server registry (including datapacks).
     *
     * @return number of newly discovered custom/datapack biomes registered dynamically
     */
    public int syncWithLivePaperRegistry(Logger logger) {
        Registry<Biome> biomeRegistry = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
        int customAdded = 0;
        int totalLive = 0;
        for (Biome biome : biomeRegistry) {
            NamespacedKey nk = biome.getKey();
            String key = nk.asString();
            totalLive++;
            if (!profiles.containsKey(key)) {
                profiles.put(key, createFallbackProfile(key));
                customAdded++;
            }
        }
        if (logger != null) {
            logger.info("[BiomeSense] Pulled " + totalLive + " live biomes from Paper 26.4.1 RegistryKey.BIOME ("
                    + VanillaBiomes2641.all().size() + " built-in vanilla + " + customAdded + " custom/datapack).");
        }
        return customAdded;
    }

    /**
     * Writes out the complete catalog (or live registry dump) to YAML for inspection or customization.
     */
    public void writeCatalogYaml(Path targetPath) throws IOException {
        Path parent = targetPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "BiomeSense - Minecraft / Paper 26.4.1 全量群系感官图鉴配置",
                "包含至 26.4.1 版本的全部 68 个原版群系（含 26.2 硫磺洞窟、26.3 斑驳秋林、26.4 冰晶洞窟）及数据包自定义群系。",
                "键名中 '__' 等价于命名空间 ':'（例如 minecraft__ice_caves -> minecraft:ice_caves）。"
        ));

        for (BiomeProfile profile : profiles.values()) {
            String safeKey = profile.key().replace(":", "__");
            String path = "biomes." + safeKey;
            yaml.set(path + ".zh-name", profile.zhName());
            yaml.set(path + ".en-name", profile.enName());
            yaml.set(path + ".subtitle", profile.poeticSubtitle());
            yaml.set(path + ".icon", profile.icon());
            yaml.set(path + ".primary-hex", profile.primaryHex());
            yaml.set(path + ".secondary-hex", profile.secondaryHex());
            yaml.set(path + ".family", profile.family().name());
            yaml.set(path + ".rarity", profile.rarity().name());
            yaml.set(path + ".subterranean", profile.subterranean());
            yaml.set(path + ".introduced-version", profile.introducedVersion());
            yaml.set(path + ".sound-key", profile.soundKey());
            yaml.set(path + ".sound-volume", (double) profile.soundVolume());
            yaml.set(path + ".sound-pitch", (double) profile.soundPitch());
            yaml.set(path + ".particle", profile.particleName());
        }
        yaml.save(targetPath.toFile());
    }

    public BiomeProfile resolve(String biomeKey) {
        String normalized = BiomeProfile.normalizeKey(biomeKey);
        return profiles.computeIfAbsent(normalized, BiomeCatalogService::createFallbackProfile);
    }

    public Collection<BiomeProfile> allProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    public int size() {
        return profiles.size();
    }

    public List<BiomeProfile> search(String query) {
        if (query == null || query.isBlank()) {
            return new ArrayList<>(profiles.values());
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        return profiles.values().stream()
                .filter(p -> p.key().contains(q)
                        || p.zhName().toLowerCase(Locale.ROOT).contains(q)
                        || p.enName().toLowerCase(Locale.ROOT).contains(q)
                        || p.introducedVersion().toLowerCase(Locale.ROOT).contains(q)
                        || p.family().name().toLowerCase(Locale.ROOT).contains(q)
                        || p.family().zhLabel().contains(q))
                .toList();
    }

    private static BiomeProfile mergeOverride(String key, BiomeProfile base, ConfigurationSection sec) {
        BiomeFamily family = parseEnum(BiomeFamily.class, sec.getString("family"), base.family());
        BiomeRarity rarity = parseEnum(BiomeRarity.class, sec.getString("rarity"), base.rarity());
        return new BiomeProfile(
                key,
                sec.getString("zh-name", base.zhName()),
                sec.getString("en-name", base.enName()),
                sec.getString("subtitle", base.poeticSubtitle()),
                sec.getString("icon", base.icon()),
                sec.getString("primary-hex", base.primaryHex()),
                sec.getString("secondary-hex", base.secondaryHex()),
                family,
                rarity,
                sec.getBoolean("subterranean", base.subterranean()),
                sec.getString("introduced-version", base.introducedVersion()),
                sec.getString("sound-key", base.soundKey()),
                (float) sec.getDouble("sound-volume", base.soundVolume()),
                (float) sec.getDouble("sound-pitch", base.soundPitch()),
                sec.getString("particle", base.particleName())
        );
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, E fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    public static BiomeProfile createFallbackProfile(String key) {
        String normalized = BiomeProfile.normalizeKey(key);
        int colon = normalized.indexOf(':');
        String path = colon >= 0 ? normalized.substring(colon + 1) : normalized;
        String prettyEn = humanizeIdentifier(path);
        boolean caveLike = path.contains("cave") || path.contains("underground") || path.contains("depths");
        return new BiomeProfile(
                normalized,
                prettyEn,
                prettyEn,
                "未知疆域 · 秘境初探",
                "✦",
                "#8EC5FC",
                "#E0C3FC",
                BiomeFamily.CUSTOM_REALM,
                BiomeRarity.DISTINCT,
                caveLike,
                "custom",
                "minecraft:block.amethyst_block.chime",
                0.36f,
                1.10f,
                ""
        );
    }

    private static String humanizeIdentifier(String rawPath) {
        String[] parts = rawPath.replace('/', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1));
            }
        }
        return sb.isEmpty() ? rawPath : sb.toString();
    }
}
