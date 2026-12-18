package io.biomesense.listener;

import io.biomesense.engine.BiomeSenseEngine;
import io.biomesense.engine.PlayerDisplayMode;
import io.biomesense.engine.PlayerSenseSession;
import io.biomesense.engine.SenseDecision;
import io.biomesense.engine.SenseEngineConfig;
import io.biomesense.engine.SenseSnapshot;
import io.biomesense.engine.TransitionEventHint;
import io.biomesense.presentation.SensoryPresenter;
import io.biomesense.storage.PlayerPreferenceStore;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bridges live Paper/Folia player events and 5-tick entity scheduler pulses
 * into {@link BiomeSenseEngine} snapshots.
 */
public final class PlayerSenseListener implements Listener {

    public static final class LivePlayerContext {
        private final PlayerSenseSession session = new PlayerSenseSession();
        private ScheduledTask pulseTask;
        private double lastX;
        private double lastZ;
        private long lastSampleMs;
        private boolean positionInitialized;
        private volatile long lastCombatMs = -100_000L;
        private volatile long lastBlockWorkMs = -100_000L;
        private int dirtySaveCounter = 0;

        public PlayerSenseSession session() {
            return session;
        }
    }

    private final Plugin plugin;
    private final BiomeSenseEngine engine;
    private final SensoryPresenter presenter;
    private final PlayerPreferenceStore preferenceStore;
    private final Map<UUID, LivePlayerContext> contexts = new ConcurrentHashMap<>();

    public PlayerSenseListener(
            Plugin plugin,
            BiomeSenseEngine engine,
            SensoryPresenter presenter,
            PlayerPreferenceStore preferenceStore
    ) {
        this.plugin = plugin;
        this.engine = engine;
        this.presenter = presenter;
        this.preferenceStore = preferenceStore;
    }

    public LivePlayerContext getOrCreateContext(Player player) {
        return contexts.computeIfAbsent(player.getUniqueId(), id -> {
            LivePlayerContext ctx = new LivePlayerContext();
            preferenceStore.loadIntoSession(player, ctx.session);
            return ctx;
        });
    }

    public void startTrackingOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            attachPulseTask(player);
        }
    }

    public void restartAllPulseTasks() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            LivePlayerContext ctx = contexts.get(player.getUniqueId());
            if (ctx != null && ctx.pulseTask != null) {
                ctx.pulseTask.cancel();
                ctx.pulseTask = null;
            }
            attachPulseTask(player);
        }
    }

    public void flushAndStopAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            LivePlayerContext ctx = contexts.get(player.getUniqueId());
            if (ctx != null) {
                if (ctx.pulseTask != null) {
                    ctx.pulseTask.cancel();
                }
                preferenceStore.saveSession(player, ctx.session);
            }
        }
        contexts.clear();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        attachPulseTask(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        LivePlayerContext ctx = contexts.remove(player.getUniqueId());
        if (ctx != null) {
            if (ctx.pulseTask != null) {
                ctx.pulseTask.cancel();
            }
            preferenceStore.saveSession(player, ctx.session);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        boolean crossWorld = from.getWorld() != to.getWorld();
        double distSq = crossWorld ? Double.MAX_VALUE : from.distanceSquared(to);
        // Ignore tiny micro-adjustments (< 18 blocks, e.g. dismount or anti-stuck nudges)
        if (!crossWorld && distSq < (18.0 * 18.0)) {
            return;
        }

        LivePlayerContext ctx = getOrCreateContext(event.getPlayer());
        ctx.session.latchArrivalEvent(
                crossWorld ? TransitionEventHint.CHANGED_DIMENSION : TransitionEventHint.TELEPORTED,
                from.getX(),
                from.getZ(),
                System.currentTimeMillis()
        );
        // Reset speed delta anchor to destination so teleport jump isn't misread as flight speed
        ctx.lastX = to.getX();
        ctx.lastZ = to.getZ();
        ctx.lastSampleMs = System.currentTimeMillis();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        Location loc = player.getLocation();
        LivePlayerContext ctx = getOrCreateContext(player);
        ctx.session.latchArrivalEvent(TransitionEventHint.CHANGED_DIMENSION, loc.getX(), loc.getZ(), System.currentTimeMillis());
        ctx.lastX = loc.getX();
        ctx.lastZ = loc.getZ();
        ctx.lastSampleMs = System.currentTimeMillis();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Location to = event.getRespawnLocation();
        LivePlayerContext ctx = getOrCreateContext(event.getPlayer());
        ctx.session.latchArrivalEvent(TransitionEventHint.RESPAWNED, to.getX(), to.getZ(), System.currentTimeMillis());
        ctx.lastX = to.getX();
        ctx.lastZ = to.getZ();
        ctx.lastSampleMs = System.currentTimeMillis();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDamaged(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            // Only count meaningful combat/hazard hits, not 0-damage ticks
            if (event.getFinalDamage() > 0.1 || event instanceof EntityDamageByEntityEvent) {
                LivePlayerContext ctx = contexts.get(player.getUniqueId());
                if (ctx != null) {
                    ctx.lastCombatMs = System.currentTimeMillis();
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityAttack(EntityDamageByEntityEvent event) {
        Player attacker = null;
        Entity damager = event.getDamager();
        if (damager instanceof Player p) {
            attacker = p;
        } else if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
        }
        if (attacker != null) {
            LivePlayerContext ctx = contexts.get(attacker.getUniqueId());
            if (ctx != null) {
                ctx.lastCombatMs = System.currentTimeMillis();
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        LivePlayerContext ctx = contexts.get(event.getPlayer().getUniqueId());
        if (ctx != null) {
            ctx.lastBlockWorkMs = System.currentTimeMillis();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        LivePlayerContext ctx = contexts.get(event.getPlayer().getUniqueId());
        if (ctx != null) {
            ctx.lastBlockWorkMs = System.currentTimeMillis();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHotbarSwitch(PlayerItemHeldEvent event) {
        if (!engine.config().toolPeekEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        if (item != null && isNavigationPeekTool(item.getType())) {
            triggerToolPeek(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onToolUse(PlayerInteractEvent event) {
        if (!engine.config().toolPeekEnabled()) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        if (item != null && isNavigationPeekTool(item.getType())) {
            triggerToolPeek(event.getPlayer());
        }
    }

    private void triggerToolPeek(Player player) {
        LivePlayerContext ctx = getOrCreateContext(player);
        if (ctx.session.displayMode() == PlayerDisplayMode.OFF) {
            return;
        }
        Location loc = player.getLocation();
        World world = loc.getWorld();
        if (world == null || !world.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            return;
        }
        Biome biome = world.getBiome(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        SenseDecision decision = engine.evaluateExplicitPeek(
                ctx.session, biome.getKey().asString(), System.currentTimeMillis(), true
        );
        if (decision.shouldPresent()) {
            presenter.present(player, ctx.session, decision, engine.config());
            if (decision.firstDiscovery()) {
                preferenceStore.saveSession(player, ctx.session);
            }
        }
    }

    private static boolean isNavigationPeekTool(Material type) {
        return type == Material.COMPASS
                || type == Material.RECOVERY_COMPASS
                || type == Material.SPYGLASS
                || type == Material.FILLED_MAP;
    }

    private void attachPulseTask(Player player) {
        LivePlayerContext ctx = getOrCreateContext(player);
        if (ctx.pulseTask != null) {
            ctx.pulseTask.cancel();
        }
        int interval = Math.max(2, engine.config().pulseTicks());
        ctx.pulseTask = player.getScheduler().runAtFixedRate(
                plugin,
                task -> pulsePlayer(player, ctx),
                null,
                interval,
                interval
        );
    }

    private void pulsePlayer(Player player, LivePlayerContext ctx) {
        if (!player.isOnline() || player.isDead()) {
            return;
        }
        Location loc = player.getLocation();
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        int bx = loc.getBlockX();
        int by = loc.getBlockY();
        int bz = loc.getBlockZ();
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            return;
        }

        SenseEngineConfig cfg = engine.config();
        long now = System.currentTimeMillis();

        // Measure actual horizontal displacement speed in blocks/sec
        double speedBps = 0.0;
        if (ctx.positionInitialized && now > ctx.lastSampleMs) {
            double dtSec = (now - ctx.lastSampleMs) / 1000.0;
            double dist = Math.hypot(loc.getX() - ctx.lastX, loc.getZ() - ctx.lastZ);
            if (dtSec >= 0.05) {
                speedBps = Math.min(120.0, dist / dtSec);
            }
        }
        ctx.lastX = loc.getX();
        ctx.lastZ = loc.getZ();
        ctx.lastSampleMs = now;
        ctx.positionInitialized = true;

        // Sample center + 4 surrounding compass points along player's horizontal gaze
        Biome centerBiome = world.getBiome(bx, by, bz);
        String centerKey = centerBiome.getKey().asString();
        SurroundConsensus consensus = sampleSurroundConsensus(world, loc, by, centerKey, cfg.surroundSampleRadius());

        // Sky-light & open-sky surface check for subterranean cave bleed protection
        Block sampleBlock = world.getBlockAt(bx, Math.clamp(by, world.getMinHeight(), world.getMaxHeight() - 1), bz);
        int skyLight = sampleBlock.getLightFromSky();
        boolean openSkyAbove = world.getEnvironment() == World.Environment.NORMAL
                && by >= (world.getHighestBlockYAt(bx, bz) - 1);

        boolean fastVehicle = player.isInsideVehicle() && speedBps >= (cfg.highSpeedThresholdBps() * 0.85);
        boolean inCombat = (now - ctx.lastCombatMs) <= cfg.combatQuietMs();
        boolean blockWork = (now - ctx.lastBlockWorkMs) <= cfg.miningBuildingFocusMs();

        SenseSnapshot snapshot = new SenseSnapshot(
                now,
                world.getKey().asString(),
                centerKey,
                consensus.matchCount(),
                consensus.forwardMatches(),
                loc.getX(),
                loc.getY(),
                loc.getZ(),
                loc.getYaw(),
                loc.getPitch(),
                speedBps,
                player.isGliding(),
                player.isFlying(),
                fastVehicle,
                player.isSneaking(),
                skyLight,
                openSkyAbove,
                inCombat,
                blockWork,
                TransitionEventHint.NONE
        );

        SenseDecision decision = engine.evaluate(ctx.session, snapshot);
        presenter.present(player, ctx.session, decision, cfg);

        if (decision.firstDiscovery()) {
            ctx.dirtySaveCounter++;
            if (ctx.dirtySaveCounter >= 1) {
                ctx.dirtySaveCounter = 0;
                preferenceStore.saveSession(player, ctx.session);
            }
        }
    }

    private record SurroundConsensus(int matchCount, boolean forwardMatches) {
    }

    private static SurroundConsensus sampleSurroundConsensus(
            World world,
            Location loc,
            int by,
            String centerKey,
            double radius
    ) {
        Vector dir = loc.getDirection().setY(0.0);
        double fx;
        double fz;
        if (dir.lengthSquared() > 1.0e-4) {
            dir.normalize();
            fx = dir.getX() * radius;
            fz = dir.getZ() * radius;
        } else {
            fx = 0.0;
            fz = radius;
        }

        int clampedY = Math.clamp(by, world.getMinHeight(), world.getMaxHeight() - 1);
        int matches = 1; // center itself matches
        boolean forwardMatches = matchesBiomeIfLoaded(world, loc.getX() + fx, clampedY, loc.getZ() + fz, centerKey);
        if (forwardMatches) {
            matches++;
        }
        if (matchesBiomeIfLoaded(world, loc.getX() - fx, clampedY, loc.getZ() - fz, centerKey)) {
            matches++;
        }
        // Left (-fz, +fx) & Right (+fz, -fx)
        if (matchesBiomeIfLoaded(world, loc.getX() - fz, clampedY, loc.getZ() + fx, centerKey)) {
            matches++;
        }
        if (matchesBiomeIfLoaded(world, loc.getX() + fz, clampedY, loc.getZ() - fx, centerKey)) {
            matches++;
        }
        return new SurroundConsensus(matches, forwardMatches);
    }

    private static boolean matchesBiomeIfLoaded(World world, double x, int y, double z, String targetKey) {
        int bx = Location.locToBlock(x);
        int bz = Location.locToBlock(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            return true; // Do not penalize unloaded edge chunks
        }
        return world.getBiome(bx, y, bz).getKey().asString().equals(targetKey);
    }
}
