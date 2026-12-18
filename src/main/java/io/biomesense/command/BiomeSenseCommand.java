package io.biomesense.command;

import io.biomesense.BiomeSensePlugin;
import io.biomesense.catalog.BiomeCatalogService;
import io.biomesense.catalog.BiomeProfile;
import io.biomesense.engine.BiomeSenseEngine;
import io.biomesense.engine.PlayerDisplayMode;
import io.biomesense.engine.PlayerSenseSession;
import io.biomesense.engine.PresentationTier;
import io.biomesense.engine.SenseDecision;
import io.biomesense.engine.TriggerCause;
import io.biomesense.listener.PlayerSenseListener;
import io.biomesense.presentation.SensoryPresenter;
import io.biomesense.storage.PlayerPreferenceStore;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Paper 26.4.1 Brigadier command suite (/biome, /biomesense, /bs).
 */
public final class BiomeSenseCommand implements BasicCommand {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final int PAGE_SIZE = 10;

    private final BiomeSensePlugin plugin;
    private final BiomeCatalogService catalog;
    private final BiomeSenseEngine engine;
    private final SensoryPresenter presenter;
    private final PlayerSenseListener listener;
    private final PlayerPreferenceStore preferenceStore;

    public BiomeSenseCommand(
            BiomeSensePlugin plugin,
            BiomeCatalogService catalog,
            BiomeSenseEngine engine,
            SensoryPresenter presenter,
            PlayerSenseListener listener,
            PlayerPreferenceStore preferenceStore
    ) {
        this.plugin = plugin;
        this.catalog = catalog;
        this.engine = engine;
        this.presenter = presenter;
        this.listener = listener;
        this.preferenceStore = preferenceStore;
    }

    @Override
    public String permission() {
        return "biomesense.use";
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        CommandSender sender = stack.getSender();
        if (args.length == 0 || args[0].equalsIgnoreCase("now")) {
            handleNow(sender);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "mode" -> handleMode(sender, args);
            case "catalog", "list" -> handleCatalog(sender, args);
            case "preview" -> handlePreview(sender, args);
            case "debug" -> handleDebug(sender);
            case "export" -> handleExport(sender);
            case "reload" -> handleReload(sender);
            default -> sendHelp(sender);
        }
    }

    private void handleNow(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>该指令需由玩家在游戏内执行（控制台可使用 /biome catalog 或 /biome export）。</red>"));
            return;
        }
        Location loc = player.getLocation();
        World world = loc.getWorld();
        if (world == null) {
            return;
        }
        Biome biome = world.getBiome(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        PlayerSenseSession session = listener.getOrCreateContext(player).session();
        SenseDecision decision = engine.evaluateExplicitPeek(session, biome.getKey().asString(), System.currentTimeMillis(), false);
        presenter.present(player, session, decision, engine.config());
        player.sendMessage(presenter.buildChatInspectionCard(player, session, decision.profile()));
        if (decision.firstDiscovery()) {
            preferenceStore.saveSession(player, session);
        }
    }

    private void handleMode(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>仅玩家可切换个人显示模式。</red>"));
            return;
        }
        PlayerSenseSession session = listener.getOrCreateContext(player).session();
        if (args.length < 2) {
            player.sendMessage(MM.deserialize(
                    "<aqua>✦ 当前群系感知模式：</aqua><green>" + session.displayMode().zhLabel() + " (" + session.displayMode().name() + ")</green>\n"
                            + "<gray>可选模式：</gray>"
                            + "<click:run_command:'/biome mode auto'><hover:show_text:'智能分级防打扰（推荐）'><yellow>[auto 智能]</yellow></hover></click> "
                            + "<click:run_command:'/biome mode cinematic'><hover:show_text:'每次确认切换均使用电影标题'><gold>[cinematic 电影]</gold></hover></click> "
                            + "<click:run_command:'/biome mode minimal'><hover:show_text:'仅底部轻语，绝不弹出中央标题'><green>[minimal 轻语]</green></hover></click> "
                            + "<click:run_command:'/biome mode audio'><hover:show_text:'仅播放群系环境音与微粒子，无任何文字'><aqua>[audio 纯境]</aqua></hover></click> "
                            + "<click:run_command:'/biome mode off'><hover:show_text:'关闭自动提示'><red>[off 关闭]</red></hover></click>"
            ));
            return;
        }
        PlayerDisplayMode mode = PlayerDisplayMode.fromString(args[1]);
        session.setDisplayMode(mode);
        preferenceStore.saveSession(player, session);
        player.sendMessage(MM.deserialize("<green>✦ 已切换群系感知模式为：</green><gold><b>" + mode.zhLabel() + "</b></gold> <gray>(" + mode.name() + ")</gray>"));
    }

    private void handleCatalog(CommandSender sender, String[] args) {
        int page = 1;
        String query = "";
        if (args.length >= 2) {
            try {
                page = Math.max(1, Integer.parseInt(args[1]));
            } catch (NumberFormatException ex) {
                query = args[1];
                if (args.length >= 3) {
                    try {
                        page = Math.max(1, Integer.parseInt(args[2]));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        List<BiomeProfile> matched = catalog.search(query);
        if (matched.isEmpty()) {
            sender.sendMessage(MM.deserialize("<yellow>未找到匹配 '" + query + "' 的群系。</yellow>"));
            return;
        }

        int totalPages = Math.max(1, (matched.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.min(page, totalPages);
        int start = (page - 1) * PAGE_SIZE;
        int end = Math.min(matched.size(), start + PAGE_SIZE);

        PlayerSenseSession session = (sender instanceof Player p) ? listener.getOrCreateContext(p).session() : null;

        StringBuilder sb = new StringBuilder();
        sb.append("<dark_gray>───</dark_gray> <aqua><b>Paper 26.4.1 群系图鉴</b></aqua> <gray>(")
                .append(matched.size()).append(" 个 · 第 ").append(page).append("/").append(totalPages).append(" 页)</gray> <dark_gray>───</dark_gray>\n");

        for (int i = start; i < end; i++) {
            BiomeProfile bp = matched.get(i);
            boolean unlocked = session != null && session.discoveredBiomes().contains(bp.key());
            String mark = unlocked ? "<gold>✦</gold>" : "<dark_gray>·</dark_gray>";
            sb.append(mark).append(" ")
                    .append("<color:").append(bp.primaryHex()).append(">").append(bp.icon()).append("</color> ")
                    .append("<click:run_command:'/biome preview ").append(bp.key()).append("'>")
                    .append("<hover:show_text:'<gray>点击预览电影级揭示效果\nKey: ").append(bp.key())
                    .append("\n谱系: ").append(bp.family().zhLabel())
                    .append("\n音效: ").append(bp.soundKey()).append("</gray>'>")
                    .append("<gradient:").append(bp.primaryHex()).append(":").append(bp.secondaryHex()).append(">")
                    .append(bp.zhName()).append("</gradient> <gray>").append(bp.enName()).append("</gray>")
                    .append("</hover></click> ")
                    .append("<dark_gray>[v").append(bp.introducedVersion()).append("]</dark_gray>\n");
        }

        if (totalPages > 1) {
            String cmdBase = query.isEmpty() ? "/biome catalog " : "/biome catalog " + query + " ";
            if (page > 1) {
                sb.append("<click:run_command:'").append(cmdBase).append(page - 1).append("'><yellow>[« 上一页]</yellow></click> ");
            }
            if (page < totalPages) {
                sb.append("<click:run_command:'").append(cmdBase).append(page + 1).append("'><yellow>[下一页 »]</yellow></click>");
            }
        }
        sender.sendMessage(MM.deserialize(sb.toString()));
    }

    private void handlePreview(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>仅玩家可在游戏内预览感官效果。</red>"));
            return;
        }
        if (!player.hasPermission("biomesense.admin") && !player.hasPermission("biomesense.use")) {
            player.sendMessage(MM.deserialize("<red>权限不足。</red>"));
            return;
        }
        String key = args.length >= 2
                ? args[1]
                : player.getWorld().getBiome(player.getLocation()).getKey().asString();
        BiomeProfile profile = catalog.resolve(key);
        PlayerSenseSession session = listener.getOrCreateContext(player).session();
        SenseDecision preview = new SenseDecision(
                PresentationTier.CINEMATIC,
                profile,
                TriggerCause.EXPLICIT_PEEK,
                false,
                100.0,
                session.currentFatigue(),
                "manual-preview"
        );
        presenter.present(player, session, preview, engine.config());
    }

    private void handleDebug(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>仅玩家可开启实时感知调试悬浮条。</red>"));
            return;
        }
        if (!player.hasPermission("biomesense.admin")) {
            player.sendMessage(MM.deserialize("<red>需要 biomesense.admin 权限。</red>"));
            return;
        }
        PlayerSenseSession session = listener.getOrCreateContext(player).session();
        boolean next = !session.debugOverlay();
        session.setDebugOverlay(next);
        player.sendMessage(MM.deserialize(next
                ? "<aqua>✦ 已开启实时意图/防打扰感知遥测悬浮条（ActionBar）。</aqua>"
                : "<gray>✦ 已关闭实时感知遥测悬浮条。</gray>"));
    }

    private void handleExport(CommandSender sender) {
        if (!sender.hasPermission("biomesense.admin")) {
            sender.sendMessage(MM.deserialize("<red>需要 biomesense.admin 权限。</red>"));
            return;
        }
        int custom = catalog.syncWithLivePaperRegistry(plugin.getLogger());
        Path dumpPath = plugin.getDataPath().resolve("biomes-registry-dump-26.4.1.yml");
        try {
            catalog.writeCatalogYaml(dumpPath);
            sender.sendMessage(MM.deserialize("<green>✦ 已拉取并导出当前服务端全部 " + catalog.size()
                    + " 个群系（含 " + custom + " 个数据包群系）至：</green><yellow>" + dumpPath.getFileName() + "</yellow>"));
        } catch (IOException ex) {
            sender.sendMessage(MM.deserialize("<red>导出失败：" + ex.getMessage() + "</red>"));
        }
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("biomesense.admin")) {
            sender.sendMessage(MM.deserialize("<red>需要 biomesense.admin 权限。</red>"));
            return;
        }
        plugin.reloadBiomeSense();
        sender.sendMessage(MM.deserialize("<green>✦ BiomeSense 配置与 26.4.1 群系图鉴已热重载（共 " + catalog.size() + " 个群系）。</green>"));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(MM.deserialize("""
                <aqua><b>✦ BiomeSense 意图感知群系系统 (Paper 26.4.1)</b></aqua>
                <yellow>/biome</yellow> <gray>- 主动感知并展示当前所在群系详情</gray>
                <yellow>/biome mode [auto|cinematic|minimal|audio|off]</yellow> <gray>- 切换个人呈现偏好</gray>
                <yellow>/biome catalog [关键词|页码]</yellow> <gray>- 浏览全部 68+ 个 26.4.1 群系图鉴（支持点击预览）</gray>
                <yellow>/biome preview <群系ID></yellow> <gray>- 预览任意群系标题、环境音与粒子</gray>
                <yellow>/biome debug</yellow> <gray>- 开启/关闭实时防打扰引擎状态监控</gray>
                <yellow>/biome export</yellow> <gray>- 拉取并导出服务端实时 RegistryKey.BIOME 全量表</gray>
                <yellow>/biome reload</yellow> <gray>- 热重载 config.yml 与 biomes-26.4.1.yml</gray>
                <dark_gray>小贴士：手持指南针/望远镜/地图，或潜行并仰望天空 0.8 秒亦可随时自然唤出群系感知。</dark_gray>"""));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        if (args.length <= 1) {
            String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return List.of("now", "mode", "catalog", "preview", "debug", "export", "reload").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && sub.equals("mode")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return List.of("auto", "cinematic", "minimal", "audio", "off").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2 && (sub.equals("preview") || sub.equals("catalog"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>();
            if (sub.equals("catalog")) {
                for (String ver : List.of("26.4", "26.3", "26.2", "1.21.4")) {
                    if (ver.startsWith(prefix)) {
                        suggestions.add(ver);
                    }
                }
            }
            for (BiomeProfile bp : catalog.allProfiles()) {
                if (bp.key().startsWith(prefix) || bp.shortPath().startsWith(prefix)) {
                    suggestions.add(bp.shortPath());
                    if (suggestions.size() >= 30) {
                        break;
                    }
                }
            }
            return suggestions;
        }
        return List.of();
    }
}
