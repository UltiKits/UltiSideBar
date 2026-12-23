package com.ultikits.plugins.sidebar;

import com.ultikits.plugins.sidebar.config.SideBarConfig;
import com.ultikits.plugins.sidebar.service.SideBarService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.beans.BeanOverrides;
import com.ultikits.ultitools.testkit.beans.ConfigureTestBeans;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiSideBar.class)
class UltiSideBarLifecycleTest {
    @Autowired
    private UltiSideBar module;
    @Autowired
    private SideBarConfig config;
    @Autowired
    private Messages messages;

    @ConfigureTestBeans
    static void replaceService(BeanOverrides beans) {
        beans.replace(UltiSideBar.class, SideBarService.class, new SidebarCalls());
    }

    @Test
    void registrationReloadAndUnregistrationInvokeTheServiceAndLogExactlyOnce(ServerMock server) throws Exception {
        var calls = (SidebarCalls) module.getBeanRegistry().getBean(SideBarService.class);
        assertThat(calls.lifecycle).containsExactly("init", "notice");
        var logs = new ArrayList<String>();
        var logger = Objects.requireNonNull(server.getPluginManager().getPlugin("UltiTools")).getLogger();
        var handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record.getMessage().startsWith("[UltiSideBar] ")) {
                    logs.add(record.getMessage().substring("[UltiSideBar] ".length()));
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        logger.addHandler(handler);
        try {
            var file = Path.of(module.getResourceFolderPath(), "config/sidebar.yml");
            var document = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file.toFile());
            document.set("update-interval", 60);
            document.save(file.toFile());
            var changes = new ArrayList<Integer>();
            com.ultikits.ultitools.interfaces.ConfigChangeListener listener = ignored -> changes.add(config.getUpdateInterval());
            config.addChangeListener(listener);
            try {
                module.reloadSelf();
            } finally {
                config.removeChangeListener(listener);
            }
            assertThat(Files.readString(file)).contains("update-interval: 60");
            assertThat(changes).containsExactly(60);
            module.onUnregister();
            assertThat(calls.lifecycle).containsExactly("init", "notice", "reload", "shutdown");
            assertThat(logs).containsExactly(log("sidebar.lifecycle.reloaded"), log("sidebar.lifecycle.disabled"));
        } finally {
            logger.removeHandler(handler);
        }
    }

    @Test
    void listenerRoutesRealEventsForEachPlayer(ServerMock server) {
        var calls = (SidebarCalls) module.getBeanRegistry().getBean(SideBarService.class);
        var first = server.addPlayer("FirstListener");
        var second = server.addPlayer("SecondListener");
        var destination = server.addSimpleWorld("dest");
        first.teleport(new Location(destination, 0, 64, 0));
        second.teleport(new Location(destination, 0, 64, 0));
        first.disconnect();
        second.disconnect();
        assertThat(calls.events).containsExactly("join FirstListener", "join SecondListener", "world FirstListener",
                "world SecondListener", "quit FirstListener", "quit SecondListener");
    }

    private String log(String key) {
        return PlainTextComponentSerializer.plainText().serialize(messages.render(messages.key(key), Audience.empty()));
    }

    private static final class SidebarCalls extends SideBarService {
        private final List<String> lifecycle = new ArrayList<>();
        private final List<String> events = new ArrayList<>();

        @Override
        public void init() {
            lifecycle.add("init");
        }

        @Override
        public void scheduleOtherSidebarNotice() {
            lifecycle.add("notice");
        }

        @Override
        public void shutdown() {
            lifecycle.add("shutdown");
        }

        @Override
        public void reload() {
            lifecycle.add("reload");
        }

        @Override
        public void onPlayerJoin(Player player) {
            events.add("join " + player.getName());
        }

        @Override
        public void onPlayerQuit(Player player) {
            events.add("quit " + player.getName());
        }

        @Override
        public void onWorldChange(Player player) {
            events.add("world " + player.getName());
        }
    }
}
