package io.biomesense.engine;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per-player cognitive, spatial, and sensory fatigue state tracked across pulses.
 */
public final class PlayerSenseSession {

    public static final class VisitedBiomeMemory {
        private double anchorX;
        private double anchorY;
        private double anchorZ;
        private long lastSeenMs;
        private long lastPresentedMs;
        private boolean knownToPlayer;
        private double maxDisplacementSinceExit;

        public VisitedBiomeMemory(double x, double y, double z, long nowMs, boolean knownToPlayer) {
            this.anchorX = x;
            this.anchorY = y;
            this.anchorZ = z;
            this.lastSeenMs = nowMs;
            this.knownToPlayer = knownToPlayer;
            this.maxDisplacementSinceExit = 0.0;
        }

        public void updatePresence(double x, double y, double z, long nowMs) {
            this.anchorX = x;
            this.anchorY = y;
            this.anchorZ = z;
            this.lastSeenMs = nowMs;
            this.maxDisplacementSinceExit = 0.0;
        }

        public void recordFarDisplacement(double x, double y, double z) {
            double dist = distanceTo(x, y, z);
            if (dist > maxDisplacementSinceExit) {
                maxDisplacementSinceExit = dist;
            }
        }

        public void markPresented(long nowMs) {
            this.knownToPlayer = true;
            this.lastPresentedMs = nowMs;
        }

        public double distanceTo(double x, double y, double z) {
            double dx = x - anchorX;
            double dy = y - anchorY;
            double dz = z - anchorZ;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        public long lastSeenMs() {
            return lastSeenMs;
        }

        public long lastPresentedMs() {
            return lastPresentedMs;
        }

        public boolean knownToPlayer() {
            return knownToPlayer;
        }

        public double maxDisplacementSinceExit() {
            return maxDisplacementSinceExit;
        }
    }

    private PlayerDisplayMode displayMode = PlayerDisplayMode.AUTO;
    private boolean debugOverlay = false;

    // Confirmed current biome
    private String confirmedWorldKey;
    private String confirmedBiomeKey;
    private long confirmedSinceMs;
    private boolean sightseeingRevealedThisStay;
    private boolean currentStayHadFullReveal;

    // Candidate biome undergoing boundary hysteresis / dwell check
    private String candidateBiomeKey;
    private long candidateEnteredMs;
    private double candidateEntryX;
    private double candidateEntryY;
    private double candidateEntryZ;

    // High-speed transit state (Elytra / Ice Boat / Fast Flight)
    private boolean inTransit;
    private String transitOriginBiomeKey;
    private long lastTransitActiveMs;

    // Pending high-intent discontinuity (Teleport / Dimension / Respawn)
    private TransitionEventHint latchedArrivalHint = TransitionEventHint.NONE;
    private String preArrivalBiomeKey;
    private String preArrivalWorldKey;
    private double preArrivalX;
    private double preArrivalZ;
    private long arrivalSignalMs;

    // Deferred reveal (e.g. suppressed during active combat)
    private String deferredCombatBiomeKey;

    // Sensory fatigue leaky integrator
    private double fatigue = 0.0;
    private long lastFatigueUpdateMs = 0L;

    // Sightseeing horizontal pan detector
    private Float lastYaw = null;
    private double accumulatedSightseeingYaw = 0.0;

    // Sky-gaze gesture hold detector
    private long skyGazeStartMs = -1L;
    private long lastExplicitPeekMs = -100_000L;

    // Biome memory & lifetime discovery tracking
    private final Map<String, VisitedBiomeMemory> visitedMemories = new HashMap<>();
    private final Set<String> discoveredBiomes = new LinkedHashSet<>();

    public PlayerDisplayMode displayMode() {
        return displayMode;
    }

    public void setDisplayMode(PlayerDisplayMode displayMode) {
        this.displayMode = displayMode == null ? PlayerDisplayMode.AUTO : displayMode;
    }

    public boolean debugOverlay() {
        return debugOverlay;
    }

    public void setDebugOverlay(boolean debugOverlay) {
        this.debugOverlay = debugOverlay;
    }

    public String confirmedWorldKey() {
        return confirmedWorldKey;
    }

    public String confirmedBiomeKey() {
        return confirmedBiomeKey;
    }

    public long confirmedSinceMs() {
        return confirmedSinceMs;
    }

    public void confirmBiome(String worldKey, String biomeKey, double x, double y, double z, long nowMs, boolean knownToPlayer, boolean fullReveal) {
        this.confirmedWorldKey = worldKey;
        this.confirmedBiomeKey = biomeKey;
        this.confirmedSinceMs = nowMs;
        this.sightseeingRevealedThisStay = false;
        this.currentStayHadFullReveal = fullReveal;
        clearCandidate();

        VisitedBiomeMemory mem = visitedMemories.get(biomeKey);
        if (mem == null) {
            mem = new VisitedBiomeMemory(x, y, z, nowMs, knownToPlayer);
            visitedMemories.put(biomeKey, mem);
        } else {
            mem.updatePresence(x, y, z, nowMs);
            if (knownToPlayer) {
                mem.markPresented(nowMs);
            }
        }
        if (fullReveal || knownToPlayer) {
            mem.markPresented(nowMs);
        }
    }

    public void refreshConfirmedPresence(double x, double y, double z, long nowMs) {
        for (Map.Entry<String, VisitedBiomeMemory> entry : visitedMemories.entrySet()) {
            if (entry.getKey().equals(confirmedBiomeKey)) {
                entry.getValue().updatePresence(x, y, z, nowMs);
            } else {
                entry.getValue().recordFarDisplacement(x, y, z);
            }
        }
    }

    public VisitedBiomeMemory memoryOf(String biomeKey) {
        return visitedMemories.get(biomeKey);
    }

    public boolean markDiscovered(String biomeKey) {
        return discoveredBiomes.add(biomeKey);
    }

    public void seedDiscoveredBiomes(Collection<String> keys) {
        if (keys != null) {
            discoveredBiomes.addAll(keys);
        }
    }

    public Set<String> discoveredBiomes() {
        return Collections.unmodifiableSet(discoveredBiomes);
    }

    // === Candidate Hysteresis ===
    public String candidateBiomeKey() {
        return candidateBiomeKey;
    }

    public long candidateEnteredMs() {
        return candidateEnteredMs;
    }

    public void startOrKeepCandidate(String biomeKey, double x, double y, double z, long nowMs) {
        if (!biomeKey.equals(this.candidateBiomeKey)) {
            this.candidateBiomeKey = biomeKey;
            this.candidateEnteredMs = nowMs;
            this.candidateEntryX = x;
            this.candidateEntryY = y;
            this.candidateEntryZ = z;
        }
    }

    public double candidatePenetrationDistance(double x, double y, double z) {
        double dx = x - candidateEntryX;
        double dy = y - candidateEntryY;
        double dz = z - candidateEntryZ;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public void clearCandidate() {
        this.candidateBiomeKey = null;
        this.candidateEnteredMs = 0L;
    }

    // === High-Speed Transit ===
    public boolean inTransit() {
        return inTransit;
    }

    public String transitOriginBiomeKey() {
        return transitOriginBiomeKey;
    }

    public long lastTransitActiveMs() {
        return lastTransitActiveMs;
    }

    public void activateTransit(long nowMs) {
        if (!this.inTransit) {
            this.inTransit = true;
            this.transitOriginBiomeKey = this.confirmedBiomeKey;
        }
        this.lastTransitActiveMs = nowMs;
        clearCandidate();
    }

    public String concludeTransit() {
        String origin = this.transitOriginBiomeKey;
        this.inTransit = false;
        this.transitOriginBiomeKey = null;
        return origin;
    }

    // === Arrival Discontinuity Latch ===
    public void latchArrivalEvent(TransitionEventHint hint, double prevX, double prevZ, long nowMs) {
        if (hint == null || hint == TransitionEventHint.NONE) {
            return;
        }
        // Preserve higher-priority dimension/respawn hints over plain teleport fired right alongside them
        if (this.latchedArrivalHint == TransitionEventHint.CHANGED_DIMENSION
                || this.latchedArrivalHint == TransitionEventHint.RESPAWNED) {
            if (hint == TransitionEventHint.TELEPORTED && (nowMs - arrivalSignalMs) < 1500L) {
                return;
            }
        }
        this.latchedArrivalHint = hint;
        this.preArrivalBiomeKey = this.confirmedBiomeKey;
        this.preArrivalWorldKey = this.confirmedWorldKey;
        this.preArrivalX = prevX;
        this.preArrivalZ = prevZ;
        this.arrivalSignalMs = nowMs;
        this.inTransit = false;
        clearCandidate();
    }

    public TransitionEventHint latchedArrivalHint() {
        return latchedArrivalHint;
    }

    public long arrivalSignalMs() {
        return arrivalSignalMs;
    }

    public String preArrivalBiomeKey() {
        return preArrivalBiomeKey;
    }

    public String preArrivalWorldKey() {
        return preArrivalWorldKey;
    }

    public double preArrivalHorizontalDistance(double x, double z) {
        double dx = x - preArrivalX;
        double dz = z - preArrivalZ;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public void clearArrivalLatch() {
        this.latchedArrivalHint = TransitionEventHint.NONE;
    }

    // === Combat Deferral ===
    public String deferredCombatBiomeKey() {
        return deferredCombatBiomeKey;
    }

    public void setDeferredCombatBiomeKey(String biomeKey) {
        this.deferredCombatBiomeKey = biomeKey;
    }

    // === Sensory Fatigue ===
    public double decayAndGetFatigue(long nowMs, double tauMs) {
        if (lastFatigueUpdateMs > 0L && nowMs > lastFatigueUpdateMs) {
            double dt = nowMs - lastFatigueUpdateMs;
            fatigue *= Math.exp(-dt / tauMs);
            if (fatigue < 0.005) {
                fatigue = 0.0;
            }
        }
        lastFatigueUpdateMs = nowMs;
        return fatigue;
    }

    public void addFatigue(double amount, long nowMs, double tauMs) {
        decayAndGetFatigue(nowMs, tauMs);
        this.fatigue = Math.min(1.5, this.fatigue + amount);
    }

    public double currentFatigue() {
        return fatigue;
    }

    // === Sightseeing & Sky-Gaze Intent ===
    public double updateSightseeingYaw(float currentYaw, boolean eligible) {
        if (lastYaw == null) {
            lastYaw = currentYaw;
            return accumulatedSightseeingYaw;
        }
        float delta = wrapDegrees(currentYaw - lastYaw);
        lastYaw = currentYaw;
        if (!eligible) {
            accumulatedSightseeingYaw = Math.max(0.0, accumulatedSightseeingYaw * 0.5);
            return accumulatedSightseeingYaw;
        }
        double absDelta = Math.min(45.0, Math.abs(delta));
        if (absDelta >= 1.5) {
            accumulatedSightseeingYaw += absDelta;
        } else {
            accumulatedSightseeingYaw = Math.max(0.0, accumulatedSightseeingYaw - 4.0);
        }
        return accumulatedSightseeingYaw;
    }

    public void resetSightseeingYaw() {
        this.accumulatedSightseeingYaw = 0.0;
    }

    public boolean sightseeingRevealedThisStay() {
        return sightseeingRevealedThisStay;
    }

    public void markSightseeingRevealedThisStay() {
        this.sightseeingRevealedThisStay = true;
        this.accumulatedSightseeingYaw = 0.0;
    }

    public boolean currentStayHadFullReveal() {
        return currentStayHadFullReveal;
    }

    public void markCurrentStayFullReveal() {
        this.currentStayHadFullReveal = true;
    }

    public long updateSkyGazeHold(boolean holdingGesture, long nowMs) {
        if (!holdingGesture) {
            skyGazeStartMs = -1L;
            return 0L;
        }
        if (skyGazeStartMs < 0L) {
            skyGazeStartMs = nowMs;
        }
        return nowMs - skyGazeStartMs;
    }

    public void resetSkyGazeHold(long nowMs) {
        this.skyGazeStartMs = -1L;
        this.lastExplicitPeekMs = nowMs;
    }

    public long lastExplicitPeekMs() {
        return lastExplicitPeekMs;
    }

    public void markExplicitPeek(long nowMs) {
        this.lastExplicitPeekMs = nowMs;
    }

    private static float wrapDegrees(float deg) {
        float d = deg % 360.0f;
        if (d >= 180.0f) {
            d -= 360.0f;
        }
        if (d < -180.0f) {
            d += 360.0f;
        }
        return d;
    }
}
