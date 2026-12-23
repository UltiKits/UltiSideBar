package com.ultikits.testfixtures.sidebar;

import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Scoreboard;

import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** Exercises the packaged service on a real Paper scoreboard without needing a client connection. */
public final class SidebarPaperProbe extends JavaPlugin {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            return false;
        }
        var expansion = new ProbeExpansion();
        var playerExpansion = new ProbeExpansion("player");
        var serverExpansion = new ProbeExpansion("server");
        if (!expansion.register() || !playerExpansion.register() || !serverExpansion.register()) {
            throw new IllegalStateException("Could not register the test expansion");
        }
        try {
            var manager = Objects.requireNonNull(Bukkit.getScoreboardManager());
            var scoreboard = new AtomicReference<Scoreboard>(manager.getMainScoreboard());
            var world = Bukkit.getWorlds().getFirst();
            UUID id = UUID.randomUUID();
            Player viewer = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                    (proxy, method, arguments) -> switch (method.getName()) {
                        case "getUniqueId" -> id;
                        case "getName" -> "SidebarProbe";
                        case "getWorld" -> world;
                        case "getScoreboard" -> scoreboard.get();
                        case "setScoreboard" -> {
                            scoreboard.set((Scoreboard) arguments[0]);
                            yield null;
                        }
                        case "locale" -> Locale.US;
                        default -> throw new UnsupportedOperationException(method.toString());
                    });

            var module = UltiToolsPlugin.getPluginManager().getPluginList().stream()
                    .filter(candidate -> candidate.getPluginName().equals("UltiSideBar")).findFirst().orElseThrow();
            Class<?> serviceType = module.getClass().getClassLoader()
                    .loadClass("com.ultikits.plugins.sidebar.service.SideBarService");
            Object service = module.getBeanRegistry().getBean(serviceType);
            serviceType.getMethod("enableSidebar", Player.class).invoke(service, viewer);
            var objective = Objects.requireNonNull(scoreboard.get().getObjective(DisplaySlot.SIDEBAR));
            if (args.length > 0 && args[0].equals("factory")) {
                assertFactoryRows(scoreboard.get());
                sender.sendMessage("Sidebar: factory world and clock tokens resolved");
            } else if (args.length > 0 && args[0].equals("hex")) {
                var row = objective.getScore("§x§d§a§7§4§2§bRGB row");
                if (!objective.displayName().equals(Component.text("RGB title", TextColor.color(0x123abc)))
                        || !row.isScoreSet() || row.getScore() != 12) {
                    throw new IllegalStateException("Layout overrides lost their RGB colors: "
                            + objective.displayName() + "; " + scoreboard.get().getEntries());
                }
                sender.sendMessage("Sidebar: layout overrides retained exact RGB colors");
            } else {
                var rendered = objective.getScore("§aSidebarProbe on Paper");
                if (!objective.displayName().equals(Component.text("Installed PlaceholderAPI", NamedTextColor.GOLD))
                        || !rendered.isScoreSet() || rendered.getScore() != 4
                        || !objective.getScore("%sidebarprobe_unknown%").isScoreSet()
                        || !objective.getScore("%sidebarprobe_fail%").isScoreSet()
                        || !objective.getScore("%server_time_foo%").isScoreSet()
                        || objective.getScore("§a%sidebarprobe_line%").isScoreSet()) {
                    throw new IllegalStateException("Packaged sidebar did not use the installed expansion correctly");
                }
                sender.sendMessage("Sidebar: installed PlaceholderAPI rendered the title and row");
            }
            return true;
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not invoke the packaged sidebar service", failure);
        } finally {
            expansion.unregister();
            playerExpansion.unregister();
            serverExpansion.unregister();
        }
    }

    private static void assertFactoryRows(Scoreboard scoreboard) {
        var entries = scoreboard.getEntries();
        if (!entries.contains("§eWorld: §fworld") || !entries.contains("§f23:04:05")
                || entries.stream().anyMatch(line -> line.contains("%server_time_") || line.contains("%world_name%"))) {
            throw new IllegalStateException("Factory world and 24-hour clock did not render: " + entries);
        }
    }

    private static final class ProbeExpansion extends PlaceholderExpansion {
        private final String identifier;

        private ProbeExpansion() {
            this("sidebarprobe");
        }

        private ProbeExpansion(String identifier) {
            this.identifier = identifier;
        }

        @Override
        public String getIdentifier() {
            return identifier;
        }

        @Override
        public String getAuthor() {
            return "UltiSideBar tests";
        }

        @Override
        public String getVersion() {
            return "1";
        }

        @Override
        public String onRequest(OfflinePlayer player, String parameter) {
            if (identifier.equals("player")) {
                return switch (parameter) {
                    case "name" -> player.getName();
                    case "world" -> ((Player) player).getWorld().getName();
                    case "ping" -> "42";
                    default -> null;
                };
            }
            if (identifier.equals("server")) {
                if (!parameter.startsWith("time_")) {
                    return switch (parameter) {
                        case "online" -> "12";
                        case "max_players" -> "100";
                        default -> null;
                    };
                }
                try {
                    var formatter = new SimpleDateFormat(parameter.substring("time_".length()), Locale.US);
                    formatter.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                    return formatter.format(new Date(83_045_000));
                } catch (IllegalArgumentException invalidPattern) {
                    return null;
                }
            }
            return switch (parameter) {
                case "title" -> "Installed PlaceholderAPI";
                case "line" -> player.getName() + " on Paper";
                case "fail" -> throw new IllegalArgumentException("Test expansion failure");
                default -> null;
            };
        }
    }
}
