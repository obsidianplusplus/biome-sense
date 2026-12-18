package io.biomesense;

import io.biomesense.catalog.BiomeCatalogService;
import io.biomesense.command.BiomeSenseCommand;
import io.biomesense.engine.BiomeSenseEngine;
import io.biomesense.engine.SenseEngineConfig;
import io.biomesense.listener.PlayerSenseListener;
import io.biomesense.presentation.SensoryPresenter;
import io.biomesense.storage.PlayerPreferenceStore;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * BiomeSense entry point for Paper 26.4.1 (Java 25).
 */
public final class BiomeSensePlugin extends JavaPlugin {

    private BiomeCatalogService catalogService;
    private BiomeSenseEngine senseEngine;
    private PlayerSenseListener senseListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.catalogService = new BiomeCatalogService();
        Path biomesYaml = getDataPath().resolve("biomes-26.4.1.yml");
        if (Files.notExists(biomesYaml)) {
            try {
                catalogService.writeCatalogYaml(biomesYaml);
                getLogger().info("[BiomeSense] Generated complete 68-biome catalog at " + biomesYaml);
            } catch (IOException ex) {
                getLogger().warning("[BiomeSense] Could not write default biomes-26.4.1.yml: " + ex.getMessage());
            }
        }
        catalogService.reloadFromYaml(biomesYaml, getLogger());
        catalogService.syncWithLivePaperRegistry(getLogger());

        SenseEngineConfig engineConfig = SenseEngineConfig.fromBukkitConfig(getConfig());
        this.senseEngine = new BiomeSenseEngine(catalogService, engineConfig);

        SensoryPresenter presenter = new SensoryPresenter(catalogService);
        PlayerPreferenceStore preferenceStore = new PlayerPreferenceStore(this);
        this.senseListener = new PlayerSenseListener(this, senseEngine, presenter, preferenceStore);

        getServer().getPluginManager().registerEvents(senseListener, this);
        senseListener.startTrackingOnlinePlayers();

        BiomeSenseCommand command = new BiomeSenseCommand(
                this, catalogService, senseEngine, presenter, senseListener, preferenceStore
        );
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register(
                        "biome",
                        "Intent-aware sensory biome presence & Paper 26.4.1 biome catalog",
                        List.of("biomesense", "bs"),
                        command
                )
        );

        getLogger().info("[BiomeSense] Enabled for Paper 26.4.1 (Java " + Runtime.version().feature()
                + ") with " + catalogService.size() + " biomes ready.");
    }

    @Override
    public void onDisable() {
        if (senseListener != null) {
            senseListener.flushAndStopAll();
        }
    }

    public void reloadBiomeSense() {
        reloadConfig();
        Path biomesYaml = getDataPath().resolve("biomes-26.4.1.yml");
        catalogService.reloadFromYaml(biomesYaml, getLogger());
        catalogService.syncWithLivePaperRegistry(getLogger());
        senseEngine.updateConfig(SenseEngineConfig.fromBukkitConfig(getConfig()));
        senseListener.restartAllPulseTasks();
    }
}
