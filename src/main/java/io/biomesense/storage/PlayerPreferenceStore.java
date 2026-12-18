package io.biomesense.storage;

import io.biomesense.catalog.BiomeProfile;
import io.biomesense.engine.PlayerDisplayMode;
import io.biomesense.engine.PlayerSenseSession;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Persists per-player sensory preferences and discovered biome history in Paper's PersistentDataContainer.
 */
public final class PlayerPreferenceStore {

    private final NamespacedKey modeKey;
    private final NamespacedKey discoveredKey;

    public PlayerPreferenceStore(Plugin plugin) {
        this.modeKey = new NamespacedKey(plugin, "display_mode");
        this.discoveredKey = new NamespacedKey(plugin, "discovered_biomes");
    }

    public void loadIntoSession(Player player, PlayerSenseSession session) {
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        String rawMode = pdc.get(modeKey, PersistentDataType.STRING);
        if (rawMode != null) {
            session.setDisplayMode(PlayerDisplayMode.fromString(rawMode));
        }

        String rawDiscovered = pdc.get(discoveredKey, PersistentDataType.STRING);
        if (rawDiscovered != null && !rawDiscovered.isBlank()) {
            Set<String> keys = Arrays.stream(rawDiscovered.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(BiomeProfile::normalizeKey)
                    .collect(Collectors.toSet());
            session.seedDiscoveredBiomes(keys);
        }
    }

    public void saveSession(Player player, PlayerSenseSession session) {
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        pdc.set(modeKey, PersistentDataType.STRING, session.displayMode().name());

        String joined = String.join(",", session.discoveredBiomes());
        pdc.set(discoveredKey, PersistentDataType.STRING, joined);
    }
}
