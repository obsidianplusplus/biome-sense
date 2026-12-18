package io.biomesense.presentation;

import io.biomesense.catalog.BiomeCatalogService;
import io.biomesense.catalog.BiomeProfile;
import io.biomesense.engine.PlayerSenseSession;
import io.biomesense.engine.PresentationTier;
import io.biomesense.engine.SenseDecision;
import io.biomesense.engine.SenseEngineConfig;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.Locale;

/**
 * Renders multi-tier sensory feedback (Cinematic Title, Ambient Whisper ActionBar,
 * Peripheral Particles, Spatial Ambient Audio, and On-Demand HUD Inspection) via Paper's Adventure API.
 */
public final class SensoryPresenter {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final BiomeCatalogService catalog;

    public SensoryPresenter(BiomeCatalogService catalog) {
        this.catalog = catalog;
    }

    public void present(Player player, PlayerSenseSession session, SenseDecision decision, SenseEngineConfig cfg) {
        if (!decision.shouldPresent()) {
            if (session.debugOverlay()) {
                renderDebugTelemetry(player, decision);
            }
            return;
        }

        BiomeProfile profile = decision.profile();
        switch (decision.tier()) {
            case CINEMATIC -> renderCinematic(player, profile, decision, cfg);
            case AMBIENT_WHISPER -> renderAmbientWhisper(player, profile, decision, cfg);
            case PERIPHERAL_BREATH -> renderPeripheralBreath(player, profile, cfg);
            case HUD_INSPECT -> renderHudInspect(player, session, profile, cfg);
            case SILENT -> {
            }
        }
    }

    private void renderCinematic(Player player, BiomeProfile p, SenseDecision decision, SenseEngineConfig cfg) {
        String titleMarkup = "<dark_gray>「</dark_gray> <gradient:"
                + p.primaryHex() + ":" + p.secondaryHex() + "><b>"
                + escapeTags(p.spacedZhTitle())
                + "</b></gradient> <dark_gray>」</dark_gray>";

        String badge = decision.firstDiscovery()
                ? "<gold>✦ 初踏新境</gold> <dark_gray>·</dark_gray> "
                : "<color:" + p.primaryHex() + ">" + escapeTags(p.icon()) + "</color> ";

        String subtitleMarkup = badge
                + "<gray>" + escapeTags(p.poeticSubtitle()) + "</gray> "
                + "<dark_gray>· " + escapeTags(p.enName()) + "</dark_gray>";

        Title.Times times = Title.Times.times(
                Duration.ofMillis(cfg.titleFadeInMs()),
                Duration.ofMillis(cfg.titleStayMs()),
                Duration.ofMillis(cfg.titleFadeOutMs())
        );

        player.showTitle(Title.title(MM.deserialize(titleMarkup), MM.deserialize(subtitleMarkup), times));
        playAmbientSound(player, p.soundKey(), p.soundVolume(), p.soundPitch(), 1.0f, cfg);
        spawnPeripheralParticles(player, p.particleName(), 9, cfg);
    }

    private void renderAmbientWhisper(Player player, BiomeProfile p, SenseDecision decision, SenseEngineConfig cfg) {
        String prefix = decision.firstDiscovery()
                ? "<gold>✦</gold> "
                : "<color:" + p.primaryHex() + ">" + escapeTags(p.icon()) + "</color> ";

        String barMarkup = prefix
                + "<gradient:" + p.primaryHex() + ":" + p.secondaryHex() + "><b>"
                + escapeTags(p.zhName()) + "</b></gradient> "
                + "<dark_gray>·</dark_gray> <gray>" + escapeTags(p.enName()) + "</gray> "
                + "<dark_gray>│</dark_gray> <color:#A6B0BD>" + escapeTags(p.poeticSubtitle()) + "</color>";

        player.sendActionBar(MM.deserialize(barMarkup));
        playAmbientSound(player, p.soundKey(), p.soundVolume(), p.soundPitch(), 0.45f, cfg);
        spawnPeripheralParticles(player, p.particleName(), 4, cfg);
    }

    private void renderPeripheralBreath(Player player, BiomeProfile p, SenseEngineConfig cfg) {
        playAmbientSound(player, p.soundKey(), p.soundVolume(), p.soundPitch(), 0.55f, cfg);
        spawnPeripheralParticles(player, p.particleName(), 6, cfg);
    }

    private void renderHudInspect(Player player, PlayerSenseSession session, BiomeProfile p, SenseEngineConfig cfg) {
        int y = player.getLocation().getBlockY();
        int discovered = session.discoveredBiomes().size();
        int total = Math.max(discovered, catalog.size());

        String inspectMarkup = "<color:" + p.primaryHex() + ">" + escapeTags(p.icon()) + "</color> "
                + "<gradient:" + p.primaryHex() + ":" + p.secondaryHex() + "><b>"
                + escapeTags(p.zhName()) + "</b></gradient> "
                + "<gray>(" + escapeTags(p.enName()) + ")</gray> "
                + "<dark_gray>│</dark_gray> <white>" + escapeTags(p.family().zhLabel()) + "</white> "
                + "<dark_gray>·</dark_gray> <aqua>Y=" + y + "</aqua> "
                + "<dark_gray>·</dark_gray> <gold>已探索 " + discovered + "/" + total + "</gold>";

        player.sendActionBar(MM.deserialize(inspectMarkup));
        playAmbientSound(player, "minecraft:block.amethyst_block.chime", 0.28f, 1.32f, 1.0f, cfg);
        spawnPeripheralParticles(player, p.particleName(), 4, cfg);
    }

    public void renderDebugTelemetry(Player player, SenseDecision decision) {
        BiomeProfile p = decision.profile();
        String debugMarkup = "<dark_gray>[</dark_gray><aqua>SenseDebug</aqua><dark_gray>]</dark_gray> "
                + "<white>" + escapeTags(p.zhName()) + "</white> "
                + "<dark_gray>│</dark_gray> <yellow>" + decision.cause().name() + "</yellow> "
                + "<gray>(" + escapeTags(decision.cause().zhLabel()) + ")</gray> "
                + "<dark_gray>│</dark_gray> <green>疲劳=" + String.format(Locale.ROOT, "%.2f", decision.fatigueAfter()) + "</green> "
                + "<dark_gray>│</dark_gray> <gray>" + escapeTags(decision.debugNote()) + "</gray>";
        player.sendActionBar(MM.deserialize(debugMarkup));
    }

    public Component buildChatInspectionCard(Player player, PlayerSenseSession session, BiomeProfile p) {
        int y = player.getLocation().getBlockY();
        int discovered = session.discoveredBiomes().size();
        int total = Math.max(discovered, catalog.size());
        String envTag = p.subterranean() ? "地下洞窟生态" : "地表/维度生态";

        String markup = "\n"
                + "<dark_gray>╭──</dark_gray> <color:" + p.primaryHex() + ">" + escapeTags(p.icon()) + "</color> "
                + "<gradient:" + p.primaryHex() + ":" + p.secondaryHex() + "><b>"
                + escapeTags(p.zhName()) + " · " + escapeTags(p.enName())
                + "</b></gradient> <dark_gray>([v" + escapeTags(p.introducedVersion()) + "])</dark_gray>\n"
                + "<dark_gray>│</dark_gray> <gray>意境：</gray><white>" + escapeTags(p.poeticSubtitle()) + "</white>\n"
                + "<dark_gray>│</dark_gray> <gray>谱系：</gray><aqua>" + escapeTags(p.family().zhLabel()) + "</aqua> "
                + "<dark_gray>·</dark_gray> <gray>" + envTag + "</gray> "
                + "<dark_gray>·</dark_gray> <gray>海拔 Y=" + y + "</gray>\n"
                + "<dark_gray>╰──</dark_gray> <gray>探索进度：</gray><gold>" + discovered + " / " + total + " 群系</gold> "
                + "<dark_gray>│</dark_gray> <gray>模式：</gray><green>" + session.displayMode().zhLabel() + "</green>\n";
        return MM.deserialize(markup);
    }

    private void playAmbientSound(
            Player player,
            String soundKey,
            float baseVolume,
            float pitch,
            float tierMultiplier,
            SenseEngineConfig cfg
    ) {
        if (!cfg.soundEnabled() || soundKey == null || soundKey.isBlank()) {
            return;
        }
        float finalVol = (float) Math.clamp(baseVolume * tierMultiplier * cfg.masterVolumeScale(), 0.02, 2.0);
        float finalPitch = Math.clamp(pitch, 0.5f, 2.0f);
        try {
            Key key = Key.key(BiomeProfile.normalizeKey(soundKey));
            Sound sound = Sound.sound(key, Sound.Source.AMBIENT, finalVol, finalPitch);
            player.playSound(sound, Sound.Emitter.self());
        } catch (InvalidKeyException ignored) {
            // Ignore malformed custom config sound keys gracefully
        }
    }

    private void spawnPeripheralParticles(Player player, String particleName, int count, SenseEngineConfig cfg) {
        if (!cfg.particlesEnabled() || particleName == null || particleName.isBlank() || count <= 0) {
            return;
        }
        Particle particle;
        try {
            particle = Particle.valueOf(particleName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return;
        }
        // Only spawn data-free ambient particles so extra data classes are never required
        if (particle.getDataType() != Void.class) {
            return;
        }

        Location eye = player.getEyeLocation();
        Vector forward = eye.getDirection().setY(0.0);
        if (forward.lengthSquared() > 1.0e-4) {
            forward.normalize().multiply(2.3);
        } else {
            forward = new Vector(0, 0, 2.0);
        }
        Location center = eye.add(forward).add(0.0, 0.55, 0.0);
        player.spawnParticle(particle, center, count, 1.55, 0.65, 1.55, 0.01);
    }

    private static String escapeTags(String text) {
        return text.replace("<", "\\<").replace(">", "\\>");
    }
}
