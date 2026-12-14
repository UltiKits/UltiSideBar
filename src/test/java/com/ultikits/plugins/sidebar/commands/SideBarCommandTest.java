package com.ultikits.plugins.sidebar.commands;

import com.ultikits.plugins.sidebar.UltiSideBar;
import com.ultikits.plugins.sidebar.config.SideBarConfig;
import com.ultikits.plugins.sidebar.service.SideBarService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.testkit.time.TestTime;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.DisplaySlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = UltiSideBar.class, config = @ConfigOverride(
        module = UltiSideBar.class, entity = SideBarConfig.class, key = "default-enabled", value = "false"))
class SideBarCommandTest {
    @Autowired
    private Messages messages;
    @Autowired
    private SideBarConfig config;
    @Autowired
    private SideBarService service;

    @AfterEach
    void restoreDefaultEnabled() {
        config.setDefaultEnabled(false);
    }

    @ParameterizedTest
    @ValueSource(strings = {"off", "toggle"})
    void disableDuringJoinDelaySurvivesTickTen(String verb, ServerMock server) {
        config.setDefaultEnabled(true);
        var time = new TestTime(server);
        var player = player(server, "EarlyDisable", Locale.US, false);
        var main = Objects.requireNonNull(server.getScoreboardManager()).getMainScoreboard();

        time.advanceTicks(9);
        assertThat(server.dispatchCommand(player, "sidebar " + verb)).isTrue();
        assertReply(player, "sidebar.toggle.off");
        assertThat(service.isSidebarEnabled(player)).isFalse();

        time.advanceTicks(1);
        assertThat(service.isSidebarEnabled(player)).as("stored preference at tick 10").isFalse();
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    @Test
    void reportsServerDisablement(ServerMock server) {
        var player = player(server, "GlobalOff", Locale.US, false);
        config.setEnabled(false);
        try {
            for (String verb : new String[]{"on", "toggle"}) {
                assertThat(server.dispatchCommand(player, "sidebar " + verb)).isTrue();
                assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()))
                        .isEqualTo("Sidebars are disabled server-wide.");
                assertThat(player.nextComponentMessage()).isNull();
                assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
            }
        } finally {
            config.setEnabled(true);
        }
        server.dispatchCommand(player, "sidebar toggle");
        assertReply(player, "sidebar.toggle.on");
    }

    @Test
    void reportsWorldRestriction(ServerMock server) {
        var player = player(server, "Hidden", Locale.US, false);
        var home = player.getLocation();
        player.teleport(server.addSimpleWorld("world_event").getSpawnLocation());
        server.dispatchCommand(player, "sidebar on");
        assertThat(PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()))
                .isEqualTo("Your sidebar is enabled but hidden in this world.");
        player.teleport(home);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
    }

    @Test
    void togglesAndTellsEachClientInItsLanguage(ServerMock server) {
        var english = player(server, "ToggleEn", Locale.US, false);
        var chinese = player(server, "ToggleZh", Locale.SIMPLIFIED_CHINESE, false);
        var main = Objects.requireNonNull(server.getScoreboardManager()).getMainScoreboard();

        for (var player : new PlayerMock[]{english, chinese}) {
            assertThat(server.dispatchCommand(player, "sb TOGGLE")).isTrue();
            var enabled = messages.key("sidebar.toggle.on");
            assertThat(PlainTextComponentSerializer.plainText().serialize(messages.render(enabled, player)))
                    .isEqualTo(player == english ? "Sidebar has been enabled!" : "侧边栏已开启！");
            new MessageAssertions(messages).assertMessage(player, enabled);
            assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();

            assertThat(server.dispatchCommand(player, "sidebar toggle")).isTrue();
            assertReply(player, "sidebar.toggle.off");
            assertThat(player.getScoreboard()).isSameAs(main);
        }
    }

    @Test
    void directOnAndOffAndOccupiedReplyUseActualScoreboards(ServerMock server) {
        var player = player(server, "Occupied", Locale.US, false);
        var manager = Objects.requireNonNull(server.getScoreboardManager());
        var foreign = manager.getNewScoreboard();
        player.setScoreboard(foreign);
        for (String verb : new String[]{"on", "toggle"}) {
            assertThat(server.dispatchCommand(player, "sidebar " + verb)).isTrue();
            assertReply(player, "sidebar.toggle.on_occupied");
            assertThat(player.getScoreboard()).isSameAs(foreign);
            assertThat(server.dispatchCommand(player, "sidebar off")).isTrue();
            assertReply(player, "sidebar.toggle.off");
            assertThat(player.getScoreboard()).isSameAs(foreign);
        }

        player.setScoreboard(manager.getMainScoreboard());
        assertThat(server.dispatchCommand(player, "sidebar on")).isTrue();
        assertReply(player, "sidebar.toggle.on");
        assertThat(player.getScoreboard()).isNotSameAs(manager.getMainScoreboard());
    }

    @Test
    void rootAndHelpOnlyShowTheAdministrativeEntryToAdmins(ServerMock server) {
        var normal = player(server, "NormalHelp", Locale.US, false);
        assertThat(server.dispatchCommand(normal, "sidebar")).isTrue();
        assertHelp(normal, false);

        var admin = player(server, "AdminHelp", Locale.SIMPLIFIED_CHINESE, true);
        assertThat(server.dispatchCommand(admin, "sb help")).isTrue();
        assertHelp(admin, true);
        assertThat(server.dispatchCommand(admin, "sidebar reload")).isTrue();
        assertReply(admin, "sidebar.lifecycle.reloaded");
    }

    @Test
    void brigadierCompletesOnlyAccessibleLiterals(ServerMock server) {
        var normal = player(server, "NormalTabs", Locale.US, false);
        var admin = player(server, "AdminTabs", Locale.US, true);
        server.dispatchCommand(admin, "sb");
        var commands = server.getCommandMap();
        var root = PaperCommandsMock.INSTANCE.getDispatcherInternal().getRoot().getChild("sidebar");
        var normalSource = CommandSourceStackMock.from(normal);
        var adminSource = CommandSourceStackMock.from(admin);
        assertThat(root.getChildren().stream().filter(node -> node.canUse(normalSource)).map(node -> node.getName()))
                .contains("on", "off", "toggle").doesNotContain("reload");
        assertThat(root.getChild("reload").canUse(adminSource)).isTrue();
        assertThat(commands.tabComplete(admin, "sb ")).contains("on", "off", "toggle", "reload");
        assertThat(commands.tabComplete(admin, "sidebar O")).containsExactlyInAnyOrder("on", "off");
        assertThat(commands.tabComplete(admin, "sidebar to")).containsExactly("toggle");
        assertThat(commands.tabComplete(admin, "sidebar re")).containsExactly("reload");
        assertThat(commands.tabComplete(normal, "sidebar toggle extra")).isEmpty();
    }

    private static PlayerMock player(ServerMock server, String name, Locale locale, boolean admin) {
        var player = server.addPlayer(name);
        player.setLocale(locale);
        player.setOp(admin);
        var framework = Objects.requireNonNull(server.getPluginManager().getPlugin("UltiTools"));
        player.addAttachment(framework, "ultisidebar.toggle", true);
        player.addAttachment(framework, "ultisidebar.admin", admin);
        while (player.nextComponentMessage() != null) {
            continue;
        }
        return player;
    }

    private void assertReply(PlayerMock player, String key) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void assertHelp(PlayerMock player, boolean admin) {
        MessageAssertions assertions = new MessageAssertions(messages);
        for (String key : new String[]{"sidebar.help.title", "sidebar.help.toggle", "sidebar.help.on", "sidebar.help.off"}) {
            assertions.assertMessage(player, messages.key(key));
        }
        if (admin) {
            assertions.assertMessage(player, messages.key("sidebar.help.reload"));
        }
        assertThat(player.nextComponentMessage()).isNull();
    }
}
