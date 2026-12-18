package io.biomesense.engine;

import io.biomesense.catalog.BiomeCatalogService;
import io.biomesense.catalog.BiomeProfile;
import io.biomesense.catalog.BiomeRarity;

/**
 * Core cognitive & sensory decision engine for BiomeSense.
 *
 * <p>Solves the twin failure modes of traditional biome title plugins:
 * <ul>
 *   <li><b>Anti-spam:</b> suppresses border jitter, {@code A <-> B} ping-pong oscillation,
 *       perpendicular river/beach crossings, shallow cave bleed onto surface terrain,
 *       mid-flight Elytra biome spam, and mid-combat crosshair obstruction.</li>
 *   <li><b>Intent alignment ("shows when the player expects it"):</b> immediately responds to
 *       teleports/portals/respawns, reveals the destination biome right as an Elytra flight or
 *       fast vehicle ride lands/settles, blooms deferred reveals once combat clears, detects
 *       stationary horizontal "stop-and-look-around" sightseeing curiosity, and supports
 *       organic RPG peek gestures (Compass/Spyglass/Map & Sneak+Sky-Gaze).</li>
 * </ul>
 */
public final class BiomeSenseEngine {

    private final BiomeCatalogService catalog;
    private volatile SenseEngineConfig config;

    public BiomeSenseEngine(BiomeCatalogService catalog, SenseEngineConfig config) {
        this.catalog = catalog;
        this.config = config;
    }

    public SenseEngineConfig config() {
        return config;
    }

    public void updateConfig(SenseEngineConfig config) {
        this.config = config;
    }

    /**
     * Explicit on-demand peek (Compass / Spyglass / Map / /biome command).
     */
    public SenseDecision evaluateExplicitPeek(PlayerSenseSession session, String biomeKey, long nowMs, boolean respectCooldown) {
        BiomeProfile profile = catalog.resolve(biomeKey);
        double fatigue = session.decayAndGetFatigue(nowMs, config.fatigueDecayTauMs());
        if (respectCooldown && (nowMs - session.lastExplicitPeekMs()) < 1500L) {
            return SenseDecision.silent(profile, TriggerCause.FATIGUE_BUDGET_GUARD, fatigue, "peek-debounce");
        }
        session.markExplicitPeek(nowMs);
        boolean first = session.markDiscovered(profile.key());
        return new SenseDecision(
                PresentationTier.HUD_INSPECT,
                profile,
                TriggerCause.EXPLICIT_PEEK,
                first,
                100.0,
                fatigue,
                "explicit-peek"
        );
    }

    /**
     * Evaluates one periodic player perception snapshot (typically every 250ms / 5 ticks).
     */
    public SenseDecision evaluate(PlayerSenseSession session, SenseSnapshot snap) {
        SenseEngineConfig cfg = this.config;
        long now = snap.nowMs();
        double fatigue = session.decayAndGetFatigue(now, cfg.fatigueDecayTauMs());
        BiomeProfile centerProfile = catalog.resolve(snap.centerBiomeKey());

        // Latch incoming teleport / dimension / respawn hints immediately
        if (snap.eventHint() != TransitionEventHint.NONE) {
            session.latchArrivalEvent(snap.eventHint(), snap.x(), snap.z(), now);
        }

        // 0. Check explicit Sky-Gaze gesture (Sneak + Look straight up for 0.8s while calm)
        if (cfg.skyGazeGestureEnabled() && session.displayMode() != PlayerDisplayMode.OFF) {
            boolean gazingUp = snap.sneaking()
                    && snap.pitch() <= -68.0f
                    && snap.horizontalSpeedBlocksPerSec() <= 0.65
                    && !snap.inCombat()
                    && !snap.activelyMiningOrBuilding();
            long heldMs = session.updateSkyGazeHold(gazingUp, now);
            if (heldMs >= cfg.skyGazeHoldMs() && (now - session.lastExplicitPeekMs()) >= cfg.skyGazeCooldownMs()) {
                session.resetSkyGazeHold(now);
                boolean first = session.markDiscovered(centerProfile.key());
                return new SenseDecision(
                        PresentationTier.HUD_INSPECT,
                        centerProfile,
                        TriggerCause.EXPLICIT_PEEK,
                        first,
                        100.0,
                        fatigue,
                        "sky-gaze-gesture"
                );
            }
        } else {
            session.updateSkyGazeHold(false, now);
        }

        // 1. Initial spawn / first join anchor (silent lock-in so login screen isn't cluttered)
        if (session.confirmedBiomeKey() == null) {
            session.confirmBiome(snap.worldKey(), centerProfile.key(), snap.x(), snap.y(), snap.z(), now, true, false);
            session.markDiscovered(centerProfile.key());
            return SenseDecision.silent(centerProfile, TriggerCause.INITIAL_ANCHOR, fatigue, "initial-join-anchor");
        }

        // Respect manual OFF mode (while keeping spatial tracking warm in case they re-enable)
        if (session.displayMode() == PlayerDisplayMode.OFF) {
            session.confirmBiome(snap.worldKey(), centerProfile.key(), snap.x(), snap.y(), snap.z(), now, false, false);
            return SenseDecision.silent(centerProfile, TriggerCause.MODE_DISABLED, fatigue, "mode=OFF");
        }

        // 2. High-intent Arrival Discontinuity (Teleport / Dimension Portal / Respawn)
        if (session.latchedArrivalHint() != TransitionEventHint.NONE) {
            if ((now - session.arrivalSignalMs()) < 450L) {
                return SenseDecision.silent(centerProfile, TriggerCause.DWELL_WARMING_UP, fatigue, "arrival-chunk-settle");
            }
            TransitionEventHint hint = session.latchedArrivalHint();
            String prevBiome = session.preArrivalBiomeKey();
            String prevWorld = session.preArrivalWorldKey();
            double jumpDist = session.preArrivalHorizontalDistance(snap.x(), snap.z());
            session.clearArrivalLatch();

            // Guard against shallow subterranean bleed at open-sky teleport target
            if (isShallowCaveBleed(centerProfile, snap, cfg)) {
                return SenseDecision.silent(centerProfile, TriggerCause.SHALLOW_CAVE_BLEED, fatigue, "arrival-shallow-cave-bleed");
            }

            boolean crossWorld = prevWorld != null && !prevWorld.equals(snap.worldKey());
            boolean biomeChanged = !centerProfile.key().equals(prevBiome);
            boolean farTeleport = jumpDist >= 120.0;

            if (crossWorld || biomeChanged || farTeleport || hint == TransitionEventHint.RESPAWNED) {
                TriggerCause arrivalCause = switch (hint) {
                    case CHANGED_DIMENSION -> TriggerCause.ARRIVAL_DIMENSION;
                    case RESPAWNED -> TriggerCause.ARRIVAL_RESPAWN;
                    default -> TriggerCause.ARRIVAL_TELEPORT;
                };
                boolean first = session.markDiscovered(centerProfile.key());
                PresentationTier tier = applyDisplayMode(session.displayMode(), PresentationTier.CINEMATIC);
                chargeFatigue(session, tier, now, cfg);
                session.confirmBiome(snap.worldKey(), centerProfile.key(), snap.x(), snap.y(), snap.z(), now, true, tier == PresentationTier.CINEMATIC);
                return new SenseDecision(tier, centerProfile, first ? TriggerCause.FIRST_DISCOVERY : arrivalCause,
                        first, 95.0, session.currentFatigue(), "arrival-reveal");
            }
        }

        // 3. High-speed Transit Suspension (Elytra gliding, fast boat/mount, fast creative flight)
        boolean currentlyFastTransit = snap.gliding()
                || snap.inFastVehicle()
                || snap.horizontalSpeedBlocksPerSec() >= cfg.highSpeedThresholdBps();

        if (currentlyFastTransit) {
            session.activateTransit(now);
            session.updateSightseeingYaw(snap.yaw(), false);
            return SenseDecision.silent(centerProfile, TriggerCause.IN_HIGH_SPEED_TRANSIT, fatigue,
                    String.format("transit(%.1f bps)", snap.horizontalSpeedBlocksPerSec()));
        }

        if (session.inTransit()) {
            // Waiting for post-flight / post-ride landing settle
            if ((now - session.lastTransitActiveMs()) < cfg.landingSettleMs()) {
                return SenseDecision.silent(centerProfile, TriggerCause.DWELL_WARMING_UP, fatigue, "landing-settling");
            }
            String originBiome = session.concludeTransit();
            if (!centerProfile.key().equals(originBiome)
                    && !isShallowCaveBleed(centerProfile, snap, cfg)
                    && snap.surroundMatchCount() >= Math.max(2, cfg.minSurroundConsensus() - 1)) {
                return commitIntentionalReveal(
                        session, snap, centerProfile, originBiome, TriggerCause.TRANSIT_LANDING, true, now, cfg
                );
            }
        }

        // 4. Deferred Combat Reveal: once combat clears, reveal the new biome if still inside it
        if (!snap.inCombat() && session.deferredCombatBiomeKey() != null) {
            String deferred = session.deferredCombatBiomeKey();
            session.setDeferredCombatBiomeKey(null);
            if (deferred.equals(centerProfile.key()) && !isShallowCaveBleed(centerProfile, snap, cfg)) {
                return commitIntentionalReveal(
                        session, snap, centerProfile, session.confirmedBiomeKey(), TriggerCause.COMBAT_CLEAR_REVEAL, false, now, cfg
                );
            }
        }

        // 5. Staying within the already-confirmed biome: refresh turf memory & check Sightseeing Curiosity
        if (centerProfile.key().equals(session.confirmedBiomeKey())) {
            session.clearCandidate();
            session.refreshConfirmedPresence(snap.x(), snap.y(), snap.z(), now);

            // Implicit Sightseeing Curiosity ("驻足环顾"):
            // Player entered a biome earlier without a full reveal (or long ago), stops moving, and pans camera around
            boolean eligibleForSightseeing = cfg.sightseeingEnabled()
                    && !session.sightseeingRevealedThisStay()
                    && !snap.inCombat()
                    && !snap.activelyMiningOrBuilding()
                    && !snap.sneaking()
                    && snap.horizontalSpeedBlocksPerSec() <= cfg.sightseeingMaxSpeedBps();

            double panDeg = session.updateSightseeingYaw(snap.yaw(), eligibleForSightseeing);
            if (eligibleForSightseeing && panDeg >= cfg.sightseeingAccumulatedYawDeg()) {
                PlayerSenseSession.VisitedBiomeMemory mem = session.memoryOf(centerProfile.key());
                long sinceLastShown = mem == null || mem.lastPresentedMs() == 0L
                        ? Long.MAX_VALUE
                        : (now - mem.lastPresentedMs());
                boolean neverFullRevealedThisStay = !session.currentStayHadFullReveal();
                if ((neverFullRevealedThisStay && sinceLastShown >= 8_000L)
                        || sinceLastShown >= cfg.sightseeingMinUnannouncedMs()) {
                    session.markSightseeingRevealedThisStay();
                    if (mem != null) {
                        mem.markPresented(now);
                    }
                    PresentationTier tier = applyDisplayMode(session.displayMode(), PresentationTier.AMBIENT_WHISPER);
                    chargeFatigue(session, tier, now, cfg);
                    return new SenseDecision(
                            tier, centerProfile, TriggerCause.SIGHTSEEING_GAZE, false, 68.0,
                            session.currentFatigue(), String.format("sightseeing(yaw=%.0f°)", panDeg)
                    );
                }
            }

            return SenseDecision.silent(centerProfile, TriggerCause.SAME_BIOME, fatigue, "steady");
        }

        // Reset sightseeing pan when actively crossing into a different biome
        session.updateSightseeingYaw(snap.yaw(), false);

        // 6. Shallow subterranean cave bleed filter (e.g., 26.4 Ice Caves or 26.2 Sulfur Caves under sunny open sky)
        if (isShallowCaveBleed(centerProfile, snap, cfg)) {
            session.clearCandidate();
            return SenseDecision.silent(centerProfile, TriggerCause.SHALLOW_CAVE_BLEED, fatigue,
                    "open-sky-light=" + snap.skyLightLevel());
        }

        // 7. Surround Spatial Consensus Filter (rejects 1-2 block jagged Voronoi noise corners)
        if (snap.surroundMatchCount() < cfg.minSurroundConsensus()) {
            return SenseDecision.silent(centerProfile, TriggerCause.SURROUND_NOISE_REJECTED, fatigue,
                    "surround=" + snap.surroundMatchCount() + "/5");
        }

        // 8. Boundary Dwell & Penetration Depth Hysteresis
        session.startOrKeepCandidate(centerProfile.key(), snap.x(), snap.y(), snap.z(), now);
        long dwellMs = now - session.candidateEnteredMs();
        double penetration = session.candidatePenetrationDistance(snap.x(), snap.y(), snap.z());

        if (centerProfile.family().transientCorridor()) {
            // Narrow rivers, beaches, shores: require sustained stay or stopping by the water
            boolean stoppedByWater = snap.horizontalSpeedBlocksPerSec() <= 0.85 && dwellMs >= (cfg.transientCorridorDwellMs() * 6 / 10);
            if (dwellMs < cfg.transientCorridorDwellMs() && !stoppedByWater) {
                return SenseDecision.silent(centerProfile, TriggerCause.TRANSIENT_CORRIDOR_PASSING, fatigue,
                        "corridor-dwell=" + dwellMs + "ms");
            }
        } else {
            boolean standardConfirmed = dwellMs >= cfg.baseDwellMs() && penetration >= cfg.minPenetrationBlocks();
            boolean pausedInsideExpanse = dwellMs >= (long) (cfg.baseDwellMs() * 1.45) && snap.surroundMatchCount() >= cfg.minSurroundConsensus();
            boolean briskDeepEntry = penetration >= (cfg.minPenetrationBlocks() * 1.4)
                    && dwellMs >= (long) (cfg.baseDwellMs() * 0.70)
                    && snap.forwardMatchesCenter();

            if (!standardConfirmed && !pausedInsideExpanse && !briskDeepEntry) {
                return SenseDecision.silent(centerProfile, TriggerCause.DWELL_WARMING_UP, fatigue,
                        String.format("dwell=%dms,pen=%.1fb", dwellMs, penetration));
            }
        }

        // 9. Active Combat Deferral: never flash UI over crosshairs mid-fight
        if (snap.inCombat()) {
            session.setDeferredCombatBiomeKey(centerProfile.key());
            return SenseDecision.silent(centerProfile, TriggerCause.IN_ACTIVE_COMBAT, fatigue, "deferred-until-calm");
        }

        // 10. Ping-Pong & Local Working-Set Turf Memory Check
        String previousBiomeKey = session.confirmedBiomeKey();
        PlayerSenseSession.VisitedBiomeMemory existingMem = session.memoryOf(centerProfile.key());
        boolean firstDiscovery = session.markDiscovered(centerProfile.key());

        if (!firstDiscovery && existingMem != null && existingMem.knownToPlayer()) {
            long awayMs = now - existingMem.lastSeenMs();
            double distFromAnchor = existingMem.distanceTo(snap.x(), snap.y(), snap.z());
            double maxExcursion = existingMem.maxDisplacementSinceExit();

            // Local back-and-forth oscillation (A <-> B or A -> B -> C -> A around player's active area)
            if (awayMs <= cfg.pingPongQuietWindowMs() && distFromAnchor <= cfg.localTurfRadiusBlocks()) {
                session.confirmBiome(snap.worldKey(), centerProfile.key(), snap.x(), snap.y(), snap.z(), now, false, false);
                return SenseDecision.silent(centerProfile, TriggerCause.PING_PONG_FAMILIAR, fatigue,
                        String.format("ping-pong(away=%ds,dist=%.0fb)", awayMs / 1000L, distFromAnchor));
            }

            // Homecoming Return: left this biome far behind for a long journey and finally returned
            if (awayMs >= cfg.homecomingAwayMs() && maxExcursion >= cfg.homecomingDistanceBlocks()) {
                return commitTransitionWithSalience(
                        session, snap, centerProfile, previousBiomeKey, TriggerCause.HOMECOMING_RETURN, false, now, cfg
                );
            }
        }

        // 11. Compute Salience & Sensory Tier for Genuine Biome Transition
        TriggerCause baseCause = resolveNaturalCause(centerProfile, catalog.resolve(previousBiomeKey), firstDiscovery);
        return commitTransitionWithSalience(session, snap, centerProfile, previousBiomeKey, baseCause, firstDiscovery, now, cfg);
    }

    private SenseDecision commitIntentionalReveal(
            PlayerSenseSession session,
            SenseSnapshot snap,
            BiomeProfile target,
            String previousBiomeKey,
            TriggerCause cause,
            boolean bypassFatigueForMajor,
            long now,
            SenseEngineConfig cfg
    ) {
        boolean firstDiscovery = session.markDiscovered(target.key());
        BiomeProfile prev = previousBiomeKey != null ? catalog.resolve(previousBiomeKey) : null;
        boolean sameFamily = prev != null && prev.family() == target.family();

        PresentationTier desired = (firstDiscovery || target.rarity() == BiomeRarity.LANDMARK || !sameFamily)
                ? PresentationTier.CINEMATIC
                : PresentationTier.AMBIENT_WHISPER;

        if (!bypassFatigueForMajor && !firstDiscovery && session.currentFatigue() > cfg.cinematicFatigueCeiling()) {
            desired = PresentationTier.AMBIENT_WHISPER;
        }

        PresentationTier finalTier = applyDisplayMode(session.displayMode(), desired);
        chargeFatigue(session, finalTier, now, cfg);
        session.confirmBiome(snap.worldKey(), target.key(), snap.x(), snap.y(), snap.z(),
                now, true, finalTier == PresentationTier.CINEMATIC);

        return new SenseDecision(
                finalTier,
                target,
                firstDiscovery ? TriggerCause.FIRST_DISCOVERY : cause,
                firstDiscovery,
                88.0,
                session.currentFatigue(),
                "intentional-" + cause.name().toLowerCase()
        );
    }

    private SenseDecision commitTransitionWithSalience(
            PlayerSenseSession session,
            SenseSnapshot snap,
            BiomeProfile target,
            String previousBiomeKey,
            TriggerCause cause,
            boolean firstDiscovery,
            long now,
            SenseEngineConfig cfg
    ) {
        BiomeProfile prev = previousBiomeKey != null ? catalog.resolve(previousBiomeKey) : null;
        boolean sameFamily = prev != null && prev.family() == target.family();
        double fatigue = session.currentFatigue();

        double salience = 35.0 + target.rarity().salienceBonus();
        if (firstDiscovery) {
            salience += 35.0;
        }
        if (!sameFamily) {
            salience += 20.0;
        } else {
            salience -= 18.0;
        }
        if (target.family().transientCorridor()) {
            salience -= 22.0;
        }

        PresentationTier desired;
        if (firstDiscovery && (target.rarity() == BiomeRarity.LANDMARK || !sameFamily)) {
            // First discovery of a distinct ecological zone or landmark always earns Cinematic
            desired = PresentationTier.CINEMATIC;
        } else if (sameFamily && target.rarity() != BiomeRarity.LANDMARK) {
            // Sub-biome variation within the same family (e.g. Forest -> Birch Forest, Ocean -> Deep Ocean)
            desired = fatigue >= cfg.whisperFatigueCeiling()
                    ? PresentationTier.SILENT
                    : PresentationTier.AMBIENT_WHISPER;
        } else if (target.family().transientCorridor()) {
            desired = fatigue >= cfg.whisperFatigueCeiling()
                    ? PresentationTier.SILENT
                    : PresentationTier.AMBIENT_WHISPER;
        } else if (salience >= 55.0 && fatigue < cfg.cinematicFatigueCeiling()) {
            desired = PresentationTier.CINEMATIC;
        } else if (fatigue < cfg.whisperFatigueCeiling()) {
            desired = PresentationTier.AMBIENT_WHISPER;
        } else {
            desired = PresentationTier.SILENT;
        }

        // Focused mining/building: avoid center-screen Title obstruction unless entering a Landmark Cave for the first time
        if (snap.activelyMiningOrBuilding()
                && desired == PresentationTier.CINEMATIC
                && !(firstDiscovery && target.subterranean() && target.rarity() == BiomeRarity.LANDMARK)) {
            desired = PresentationTier.AMBIENT_WHISPER;
        }

        if (desired == PresentationTier.SILENT) {
            session.confirmBiome(snap.worldKey(), target.key(), snap.x(), snap.y(), snap.z(), now, false, false);
            return SenseDecision.silent(target, TriggerCause.FATIGUE_BUDGET_GUARD, fatigue,
                    String.format("fatigue=%.2f,salience=%.0f", fatigue, salience));
        }

        PresentationTier finalTier = applyDisplayMode(session.displayMode(), desired);
        chargeFatigue(session, finalTier, now, cfg);
        session.confirmBiome(snap.worldKey(), target.key(), snap.x(), snap.y(), snap.z(),
                now, true, finalTier == PresentationTier.CINEMATIC);

        return new SenseDecision(
                finalTier,
                target,
                cause,
                firstDiscovery,
                salience,
                session.currentFatigue(),
                String.format("salience=%.0f,fatigue=%.2f", salience, session.currentFatigue())
        );
    }

    private static TriggerCause resolveNaturalCause(BiomeProfile target, BiomeProfile previous, boolean firstDiscovery) {
        if (firstDiscovery) {
            return TriggerCause.FIRST_DISCOVERY;
        }
        if (target.rarity() == BiomeRarity.LANDMARK) {
            return TriggerCause.LANDMARK_ENTRY;
        }
        if (previous != null && previous.family() == target.family()) {
            return TriggerCause.SUBBIOME_DRIFT;
        }
        return TriggerCause.ECOLOGICAL_SHIFT;
    }

    private static boolean isShallowCaveBleed(BiomeProfile profile, SenseSnapshot snap, SenseEngineConfig cfg) {
        return profile.subterranean()
                && snap.openSkyAbove()
                && snap.skyLightLevel() >= cfg.subterraneanMaxOpenSkyLight();
    }

    private static PresentationTier applyDisplayMode(PlayerDisplayMode mode, PresentationTier computed) {
        if (!computed.isPresented()) {
            return PresentationTier.SILENT;
        }
        return switch (mode) {
            case AUTO -> computed;
            case CINEMATIC -> PresentationTier.CINEMATIC;
            case MINIMAL -> PresentationTier.AMBIENT_WHISPER;
            case AUDIO_ONLY -> PresentationTier.PERIPHERAL_BREATH;
            case OFF -> PresentationTier.SILENT;
        };
    }

    private static void chargeFatigue(PlayerSenseSession session, PresentationTier tier, long now, SenseEngineConfig cfg) {
        switch (tier) {
            case CINEMATIC -> session.addFatigue(cfg.cinematicFatigueCost(), now, cfg.fatigueDecayTauMs());
            case AMBIENT_WHISPER -> session.addFatigue(cfg.whisperFatigueCost(), now, cfg.fatigueDecayTauMs());
            case PERIPHERAL_BREATH -> session.addFatigue(cfg.whisperFatigueCost() * 0.5, now, cfg.fatigueDecayTauMs());
            default -> {
            }
        }
    }
}
