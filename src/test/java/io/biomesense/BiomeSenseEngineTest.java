package io.biomesense;

import io.biomesense.catalog.BiomeCatalogService;
import io.biomesense.catalog.BiomeProfile;
import io.biomesense.catalog.VanillaBiomes2641;
import io.biomesense.engine.BiomeSenseEngine;
import io.biomesense.engine.PlayerSenseSession;
import io.biomesense.engine.PresentationTier;
import io.biomesense.engine.SenseDecision;
import io.biomesense.engine.SenseEngineConfig;
import io.biomesense.engine.SenseSnapshot;
import io.biomesense.engine.TransitionEventHint;
import io.biomesense.engine.TriggerCause;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiomeSenseEngineTest {

    private BiomeCatalogService catalog;
    private BiomeSenseEngine engine;
    private PlayerSenseSession session;

    @BeforeEach
    void setUp() {
        catalog = new BiomeCatalogService();
        engine = new BiomeSenseEngine(catalog, SenseEngineConfig.defaults());
        session = new PlayerSenseSession();
    }

    @Test
    void paper2641BiomeRegistryIs100PercentCovered(@TempDir Path tempDir) throws Exception {
        // Inspect org.bukkit.block.Biome from paper-api:26.4.1 without running server <clinit>
        Class<?> biomeClass = Class.forName("org.bukkit.block.Biome", false, getClass().getClassLoader());
        Set<String> paperApiBiomes = new LinkedHashSet<>();
        for (Field field : biomeClass.getDeclaredFields()) {
            int mod = field.getModifiers();
            if (Modifier.isPublic(mod) && Modifier.isStatic(mod) && Modifier.isFinal(mod)
                    && field.getType() == biomeClass
                    && !field.getName().equals("CUSTOM")) {
                paperApiBiomes.add("minecraft:" + field.getName().toLowerCase(Locale.ROOT));
            }
        }

        // Verify exact 68 biomes including 2026 drops (26.2 sulfur_caves, 26.3 dappled_forest, 26.4 ice_caves)
        assertEquals(68, paperApiBiomes.size(), "Paper 26.4.1 should expose 68 vanilla Biome constants");
        assertTrue(paperApiBiomes.contains("minecraft:ice_caves"));
        assertTrue(paperApiBiomes.contains("minecraft:dappled_forest"));
        assertTrue(paperApiBiomes.contains("minecraft:sulfur_caves"));
        assertTrue(paperApiBiomes.contains("minecraft:pale_garden"));

        assertEquals(paperApiBiomes, VanillaBiomes2641.all().keySet(),
                "VanillaBiomes2641 must match Paper 26.4.1 Biome constants 1-to-1");

        // Verify YAML catalog export & reload round-trip, and also materialize biomes-26.4.1.yml in project root
        Path yamlPath = tempDir.resolve("biomes-26.4.1.yml");
        catalog.writeCatalogYaml(yamlPath);
        catalog.writeCatalogYaml(Path.of("biomes-26.4.1.yml"));
        assertTrue(Files.exists(yamlPath));

        BiomeCatalogService reloaded = new BiomeCatalogService();
        reloaded.reloadFromYaml(yamlPath, null);
        assertEquals(68, reloaded.size());
        BiomeProfile iceCaves = reloaded.resolve("minecraft:ice_caves");
        assertNotNull(iceCaves);
        assertEquals("冰晶洞窟", iceCaves.zhName());
        assertTrue(iceCaves.subterranean());
    }

    @Test
    void pingPongBackAndForthNeverSpams() {
        long t = 1_000L;
        // Initial spawn anchor in Plains -> silent
        SenseDecision init = engine.evaluate(session, walkSnap(t, "minecraft:plains", 0, 64, 0, 4, 4.3));
        assertFalse(init.shouldPresent());
        assertEquals(TriggerCause.INITIAL_ANCHOR, init.cause());

        // Walk 8 blocks into Forest over 2.5 seconds -> reveals ONCE
        t += 1_000L;
        assertFalse(engine.evaluate(session, walkSnap(t, "minecraft:forest", 3, 64, 0, 4, 4.3)).shouldPresent());
        t += 1_200L;
        SenseDecision firstForest = engine.evaluate(session, walkSnap(t, "minecraft:forest", 8, 64, 0, 5, 4.3));
        assertTrue(firstForest.shouldPresent());
        assertEquals(PresentationTier.CINEMATIC, firstForest.tier());

        // Now bounce back and forth between Plains and Forest 8 times near a base -> ZERO popups
        for (int i = 0; i < 8; i++) {
            String target = (i % 2 == 0) ? "minecraft:plains" : "minecraft:forest";
            double x = (i % 2 == 0) ? -6.0 : 10.0;
            t += 2_000L;
            engine.evaluate(session, walkSnap(t, target, x * 0.5, 64, 0, 5, 4.3));
            t += 2_200L;
            SenseDecision bounce = engine.evaluate(session, walkSnap(t, target, x, 64, 0, 5, 4.3));
            assertFalse(bounce.shouldPresent(), "Iteration " + i + " into " + target + " should be suppressed as ping-pong");
            assertEquals(TriggerCause.PING_PONG_FAMILIAR, bounce.cause());
        }
    }

    @Test
    void borderNoiseAndBriefToeDipAreIgnored() {
        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:plains", 0, 64, 0, 5, 4.0));

        // 1-block jagged corner (surround consensus only 2/5) -> rejected even over several seconds
        t += 1_500L;
        SenseDecision noisy = engine.evaluate(session, walkSnap(t, "minecraft:cherry_grove", 4, 64, 0, 2, 4.0));
        assertFalse(noisy.shouldPresent());
        assertEquals(TriggerCause.SURROUND_NOISE_REJECTED, noisy.cause());

        // Step 2 blocks into Cherry Grove for only 900ms, then step back into Plains -> neither fires
        t += 500L;
        assertFalse(engine.evaluate(session, walkSnap(t, "minecraft:cherry_grove", 5, 64, 0, 4, 4.0)).shouldPresent());
        t += 900L;
        SenseDecision backToPlains = engine.evaluate(session, walkSnap(t, "minecraft:plains", 1, 64, 0, 5, 4.0));
        assertFalse(backToPlains.shouldPresent());
        assertEquals(TriggerCause.SAME_BIOME, backToPlains.cause());
    }

    @Test
    void runningAcrossNarrowRiverDoesNotInterruptJourney() {
        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:plains", 0, 64, 0, 5, 5.6));

        // Sprint across a 14-block river in 2.6 seconds -> River is filtered out as transient corridor
        t += 1_200L;
        SenseDecision r1 = engine.evaluate(session, walkSnap(t, "minecraft:river", 6, 63, 0, 4, 5.6));
        assertFalse(r1.shouldPresent());
        assertEquals(TriggerCause.TRANSIENT_CORRIDOR_PASSING, r1.cause());

        t += 1_400L;
        SenseDecision r2 = engine.evaluate(session, walkSnap(t, "minecraft:river", 13, 63, 0, 4, 5.6));
        assertFalse(r2.shouldPresent());
        assertEquals(TriggerCause.TRANSIENT_CORRIDOR_PASSING, r2.cause());

        // Step onto far bank into 26.3 Dappled Forest -> cleanly reveals Dappled Forest!
        t += 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:dappled_forest", 19, 65, 0, 5, 4.3));
        t += 2_000L;
        SenseDecision dappled = engine.evaluate(session, walkSnap(t, "minecraft:dappled_forest", 26, 65, 0, 5, 4.3));
        assertTrue(dappled.shouldPresent());
        assertEquals(PresentationTier.CINEMATIC, dappled.tier());
        assertEquals("minecraft:dappled_forest", dappled.profile().key());
    }

    @Test
    void elytraFlightStaysSilentMidAirAndRevealsUponLanding() {
        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:plains", 0, 80, 0, 5, 0.0));

        // Glide fast across 4 biomes -> all silent
        String[] flyOver = {"minecraft:desert", "minecraft:badlands", "minecraft:savanna", "minecraft:cherry_grove"};
        double x = 30;
        for (String b : flyOver) {
            t += 1_000L;
            x += 32;
            SenseSnapshot flySnap = new SenseSnapshot(
                    t, "minecraft:overworld", b, 5, true, x, 110, 0, 0f, 5f,
                    28.0, true, false, false, false, 15, true, false, false, TransitionEventHint.NONE
            );
            SenseDecision midAir = engine.evaluate(session, flySnap);
            assertFalse(midAir.shouldPresent());
            assertEquals(TriggerCause.IN_HIGH_SPEED_TRANSIT, midAir.cause());
        }

        // Touch down in Cherry Grove and settle for 1.0s -> immediately blooms!
        t += 500L;
        assertFalse(engine.evaluate(session, walkSnap(t, "minecraft:cherry_grove", x + 3, 72, 0, 5, 1.5)).shouldPresent());
        t += 600L;
        SenseDecision landed = engine.evaluate(session, walkSnap(t, "minecraft:cherry_grove", x + 4, 72, 0, 5, 0.2));
        assertTrue(landed.shouldPresent());
        assertEquals(PresentationTier.CINEMATIC, landed.tier());
        assertEquals("minecraft:cherry_grove", landed.profile().key());
    }

    @Test
    void shallowSubterraneanIceCavesUnderOpenSkyIsSuppressedUntilUnderground() {
        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:snowy_plains", 0, 70, 0, 5, 4.0));

        // Walking under bright open sky (skyLight=15, openSkyAbove=true) over a shallow 26.4 Ice Caves column -> suppressed
        t += 2_000L;
        SenseDecision surfaceBleed = engine.evaluate(session, new SenseSnapshot(
                t, "minecraft:overworld", "minecraft:ice_caves", 5, true, 10, 68, 0, 0f, 0f,
                4.0, false, false, false, false, 15, true, false, false, TransitionEventHint.NONE
        ));
        assertFalse(surfaceBleed.shouldPresent());
        assertEquals(TriggerCause.SHALLOW_CAVE_BLEED, surfaceBleed.cause());

        // Descend into the actual underground cavern (openSkyAbove=false, skyLight=0) -> reveals Ice Caves!
        t += 1_000L;
        engine.evaluate(session, new SenseSnapshot(
                t, "minecraft:overworld", "minecraft:ice_caves", 5, true, 14, 32, 0, 0f, 15f,
                3.5, false, false, false, false, 0, false, false, false, TransitionEventHint.NONE
        ));
        t += 2_000L;
        SenseDecision underground = engine.evaluate(session, new SenseSnapshot(
                t, "minecraft:overworld", "minecraft:ice_caves", 5, true, 20, 28, 0, 0f, 10f,
                3.5, false, false, false, false, 0, false, false, false, TransitionEventHint.NONE
        ));
        assertTrue(underground.shouldPresent());
        assertEquals(PresentationTier.CINEMATIC, underground.tier());
        assertEquals("冰晶洞窟", underground.profile().zhName());
    }

    @Test
    void activeCombatDefersTitleAndRevealsOnceCalm() {
        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:plains", 0, 64, 0, 5, 4.0));

        // Back into Dark Forest while fighting mobs -> deferred so crosshair stays unobstructed
        t += 1_000L;
        engine.evaluate(session, combatSnap(t, "minecraft:dark_forest", 4, 64, 0));
        t += 2_000L;
        SenseDecision duringFight = engine.evaluate(session, combatSnap(t, "minecraft:dark_forest", 10, 64, 0));
        assertFalse(duringFight.shouldPresent());
        assertEquals(TriggerCause.IN_ACTIVE_COMBAT, duringFight.cause());

        // Combat ends -> deferred reveal blooms cleanly
        t += 1_000L;
        SenseDecision postFight = engine.evaluate(session, walkSnap(t, "minecraft:dark_forest", 11, 64, 0, 5, 1.0));
        assertTrue(postFight.shouldPresent());
        assertEquals("minecraft:dark_forest", postFight.profile().key());
    }

    @Test
    void teleportBypassesFatigueAndImmediatelyRevealsDestination() {
        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:plains", 0, 64, 0, 5, 0.0));
        // Simulate heavily saturated sensory fatigue
        session.addFatigue(1.1, t, 36_000.0);

        // Player teleports 500 blocks into Pale Garden
        t += 500L;
        session.latchArrivalEvent(TransitionEventHint.TELEPORTED, 0, 0, t);
        t += 600L;
        SenseDecision arrival = engine.evaluate(session, walkSnap(t, "minecraft:pale_garden", 500, 68, 0, 5, 0.0));
        assertTrue(arrival.shouldPresent());
        assertEquals(PresentationTier.CINEMATIC, arrival.tier());
        assertEquals("苍白之园", arrival.profile().zhName());
    }

    @Test
    void subBiomeShiftUsesAmbientWhisperWhileSightseeingAndSkyGazeRespondToIntent() {
        // Pre-seed Forest and Birch Forest as already discovered in previous play
        session.seedDiscoveredBiomes(Set.of("minecraft:forest", "minecraft:birch_forest"));

        long t = 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:forest", 0, 64, 0, 5, 4.0));

        // Move from Forest into Birch Forest (same TEMPERATE_FOREST family) -> gentle ActionBar Whisper, NOT giant Title
        t += 1_000L;
        engine.evaluate(session, walkSnap(t, "minecraft:birch_forest", 4, 64, 0, 5, 4.0));
        t += 1_800L;
        SenseDecision subShift = engine.evaluate(session, walkSnap(t, "minecraft:birch_forest", 10, 64, 0, 5, 4.0));
        assertTrue(subShift.shouldPresent());
        assertEquals(PresentationTier.AMBIENT_WHISPER, subShift.tier());
        assertEquals(TriggerCause.SUBBIOME_DRIFT, subShift.cause());

        // Return to Forest nearby (ping-pong silent), wait 12s, then stop and pan camera 90 deg -> Sightseeing whisper!
        t += 1_500L;
        engine.evaluate(session, walkSnap(t, "minecraft:forest", 2, 64, 0, 5, 4.0));
        t += 1_800L;
        SenseDecision silentReturn = engine.evaluate(session, walkSnap(t, "minecraft:forest", -2, 64, 0, 5, 4.0));
        assertFalse(silentReturn.shouldPresent());
        assertEquals(TriggerCause.PING_PONG_FAMILIAR, silentReturn.cause());

        t += 12_000L;
        engine.evaluate(session, lookSnap(t, "minecraft:forest", -2, 64, 0, 0f, 0f, false));
        t += 250L;
        engine.evaluate(session, lookSnap(t, "minecraft:forest", -2, 64, 0, 35f, 0f, false));
        t += 250L;
        engine.evaluate(session, lookSnap(t, "minecraft:forest", -2, 64, 0, 70f, 0f, false));
        t += 250L;
        SenseDecision sightseeing = engine.evaluate(session, lookSnap(t, "minecraft:forest", -2, 64, 0, 100f, 0f, false));
        assertTrue(sightseeing.shouldPresent());
        assertEquals(TriggerCause.SIGHTSEEING_GAZE, sightseeing.cause());
        assertEquals(PresentationTier.AMBIENT_WHISPER, sightseeing.tier());

        // Explicit Sky-Gaze gesture: Sneak + Look Up (-78 pitch) for 900ms -> HUD_INSPECT!
        t += 6_000L;
        assertFalse(engine.evaluate(session, lookSnap(t, "minecraft:forest", -2, 64, 0, 100f, -78f, true)).shouldPresent());
        t += 900L;
        SenseDecision skyGaze = engine.evaluate(session, lookSnap(t, "minecraft:forest", -2, 64, 0, 100f, -78f, true));
        assertTrue(skyGaze.shouldPresent());
        assertEquals(PresentationTier.HUD_INSPECT, skyGaze.tier());
        assertEquals(TriggerCause.EXPLICIT_PEEK, skyGaze.cause());
    }

    private static SenseSnapshot walkSnap(
            long nowMs, String biome, double x, double y, double z, int surround, double speedBps
    ) {
        return new SenseSnapshot(
                nowMs, "minecraft:overworld", biome, surround, true,
                x, y, z, 0f, 0f, speedBps,
                false, false, false, false, 15, true, false, false, TransitionEventHint.NONE
        );
    }

    private static SenseSnapshot combatSnap(long nowMs, String biome, double x, double y, double z) {
        return new SenseSnapshot(
                nowMs, "minecraft:overworld", biome, 5, true,
                x, y, z, 0f, 0f, 4.0,
                false, false, false, false, 15, true, true, false, TransitionEventHint.NONE
        );
    }

    private static SenseSnapshot lookSnap(
            long nowMs, String biome, double x, double y, double z, float yaw, float pitch, boolean sneaking
    ) {
        return new SenseSnapshot(
                nowMs, "minecraft:overworld", biome, 5, true,
                x, y, z, yaw, pitch, 0.0,
                false, false, false, sneaking, 15, true, false, false, TransitionEventHint.NONE
        );
    }
}
