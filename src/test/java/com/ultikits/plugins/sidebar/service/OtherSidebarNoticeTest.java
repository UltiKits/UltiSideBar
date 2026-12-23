package com.ultikits.plugins.sidebar.service;

import com.ultikits.plugins.sidebar.UltiSideBar;
import com.ultikits.plugins.sidebar.config.SideBarConfig;
import com.ultikits.testfixtures.essentials.EssentialsFixture;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

import static org.assertj.core.api.Assertions.assertThat;

@Isolated
class OtherSidebarNoticeTest {
    @Nested
    @UltiToolsTest(UltiSideBar.class)
    class EssentialsEnabled {
        @Test
        void logsExactlyOnceOnTheFirstTickEvenIfTheOtherModuleLoadsLater(ServerMock server, @TempDir Path folder)
                throws IOException {
            registerEssentials(folder, true);
            assertStartupNotice(server, true);
        }
    }

    @Nested
    @UltiToolsTest(UltiSideBar.class)
    class EssentialsAbsent {
        @Test
        void staysSilentWithoutUltiEssentials(ServerMock server) {
            assertThat(UltiToolsPlugin.getPluginManager().getPluginList()).noneMatch(module ->
                    module.getPluginName().equals("UltiEssentials"));
            assertStartupNotice(server, false);
        }
    }

    @Nested
    @UltiToolsTest(value = UltiSideBar.class, config = @ConfigOverride(
            module = UltiSideBar.class, entity = SideBarConfig.class, key = "enabled", value = "false"))
    class SidebarDisabled {
        @Test
        void staysSilentWhenOnlyThisSidebarIsDisabled(ServerMock server, @TempDir Path folder) throws IOException {
            registerEssentials(folder, true);
            assertStartupNotice(server, false);
        }
    }

    @Nested
    @UltiToolsTest(UltiSideBar.class)
    class EssentialsDisabled {
        @Test
        void staysSilentWhenOnlyTheOtherSidebarIsDisabled(ServerMock server, @TempDir Path folder) throws IOException {
            registerEssentials(folder, false);
            assertStartupNotice(server, false);
        }
    }

    private static void registerEssentials(Path folder, boolean enabled) throws IOException {
        var manager = UltiToolsPlugin.getPluginManager();
        var fixture = new EssentialsFixture(folder, enabled);
        assertThat(manager.register(fixture)).isTrue();
        assertThat(manager.getPluginList()).contains(fixture);
    }

    private static void assertStartupNotice(ServerMock server, boolean shouldLog) {
        var module = UltiToolsPlugin.getPluginManager().getPluginList().stream()
                .filter(UltiSideBar.class::isInstance).findFirst().orElseThrow();
        var messages = module.getBeanRegistry().getBean(Messages.class);
        String notice = PlainTextComponentSerializer.plainText().serialize(
                messages.render(messages.key("sidebar.log.other_sidebar"), Audience.empty()));
        String expectedLog = "[UltiSideBar] " + notice;
        List<String> notices = new ArrayList<>();
        var logger = server.getPluginManager().getPlugin("UltiTools").getLogger();
        var handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (expectedLog.equals(record.getMessage())) {
                    notices.add(record.getMessage());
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
            var time = new TestTime(server);
            var expected = shouldLog ? List.of(expectedLog) : List.<String>of();
            assertThat(notices).isEmpty();
            time.advanceTicks(1);
            assertThat(notices).containsExactlyElementsOf(expected);
            time.advanceTicks(2);
            assertThat(notices).containsExactlyElementsOf(expected);
        } finally {
            logger.removeHandler(handler);
        }
    }
}
