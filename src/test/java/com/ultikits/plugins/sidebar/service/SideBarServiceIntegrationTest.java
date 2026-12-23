package com.ultikits.plugins.sidebar.service;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import com.ultikits.plugins.sidebar.UltiSideBar;
import com.ultikits.plugins.sidebar.config.SideBarConfig;
import com.ultikits.plugins.sidebar.data.SideBarPreference;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.exceptions.DataAccessException;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.Mockito;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.*;

@UltiToolsTest(value = UltiSideBar.class, config = {
        @ConfigOverride(module = UltiSideBar.class, entity = SideBarConfig.class, key = "default-enabled", value = "false"),
        @ConfigOverride(module = UltiSideBar.class, entity = SideBarConfig.class, key = "update-interval", value = "5")})
class SideBarServiceIntegrationTest {
    @Autowired
    private UltiSideBar module;
    @Autowired
    private SideBarService service;
    @Autowired
    private SideBarConfig config;

    @Test
    void automaticDisplayFollowsLaterDefaults(ServerMock server) {
        config.setDefaultEnabled(true);
        var player = server.addPlayer("Inherited");
        var home = player.getLocation();
        var main = server.getScoreboardManager().getMainScoreboard();
        new TestTime(server).advanceTicks(10);
        assertThat(player.getScoreboard()).isNotSameAs(main);
        service.reload();
        assertThat(player.getScoreboard()).isNotSameAs(main);
        player.teleport(new Location(server.addSimpleWorld("world_event"), 0, 64, 0));
        assertThat(player.getScoreboard()).isSameAs(main);
        player.teleport(home);
        assertThat(player.getScoreboard()).isNotSameAs(main);
        assertThat(module.getDataOperator(SideBarPreference.class).query().where("player_uuid")
                .eq(player.getUniqueId().toString()).list()).isEmpty();

        config.setDefaultEnabled(false);
        service.reload();
        assertThat(player.getScoreboard()).isSameAs(main);
    }

    @Test
    void delayedDisplayHonorsOffDuringJoin(ServerMock server) {
        config.setDefaultEnabled(true);
        var player = server.addPlayer("EarlyOff");
        service.disableSidebar(player);
        new TestTime(server).advanceTicks(10);
        assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
    }

    @Test
    void refreshUsesSessionPreferences(ServerMock server) throws Exception {
        var field = SideBarService.class.getDeclaredField("dataOperator");
        field.setAccessible(true);
        var storage = mock(DataOperator.class, delegatesTo(field.get(service)));
        field.set(service, storage);
        config.setDefaultEnabled(true);
        var inherited = server.addPlayer("Inherited");
        var explicit = server.addPlayer("Explicit");
        verify(storage, times(2)).query();
        service.enableSidebar(explicit);
        clearInvocations(storage);

        var time = new TestTime(server);
        time.advanceTicks(20);
        verifyNoInteractions(storage);
        config.setDefaultEnabled(false);
        assertThat(service.isSidebarEnabled(inherited)).isFalse();
        assertThat(service.isSidebarEnabled(explicit)).isTrue();
        verifyNoInteractions(storage);

        service.disableSidebar(explicit);
        clearInvocations(storage);
        time.advanceTicks(10);
        assertThat(service.isSidebarEnabled(explicit)).isFalse();
        verifyNoInteractions(storage);
        service.onPlayerQuit(explicit);
        service.onPlayerJoin(explicit);
        verify(storage).query();
    }

    @Test
    void toggleReportsWhetherThePreferenceWasEnabled(ServerMock server) {
        var player = server.addPlayer("ToggleResult");
        config.setEnabled(false);
        assertThat(service.toggleSidebar(player)).isFalse();
        config.setEnabled(true);
        assertThat(service.toggleSidebar(player)).isTrue();
        assertThat(service.toggleSidebar(player)).isFalse();
    }

    @Test
    void configOnlyReloadRemovesIneligibleBoards(ServerMock server) throws Exception {
        var file = Path.of(module.getResourceFolderPath(), "config/sidebar.yml").toFile();
        var yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("default-enabled", true);
        yaml.save(file);
        config.reload();
        assertThat(config.isDefaultEnabled()).isTrue();
        var inherited = server.addPlayer("DefaultOn");
        var occupied = server.addPlayer("OtherOwner");
        var manager = server.getScoreboardManager();
        var foreign = manager.getNewScoreboard();
        new TestTime(server).advanceTicks(10);
        assertThat(inherited.getScoreboard()).isNotSameAs(manager.getMainScoreboard());
        occupied.setScoreboard(foreign);

        yaml.set("default-enabled", false);
        yaml.save(file);
        config.reload();

        assertThat(config.isDefaultEnabled()).isFalse();
        assertThat(occupied.getScoreboard()).isSameAs(foreign);
        assertThat(inherited.getScoreboard()).isSameAs(manager.getMainScoreboard());
    }

    @Test
    void failedPreferenceReadBacksOffOutsideRefresh(ServerMock server) throws Exception {
        var player = server.addPlayer("Unavailable");
        service.onPlayerQuit(player);
        config.setDefaultEnabled(true);
        var field = SideBarService.class.getDeclaredField("dataOperator");
        field.setAccessible(true);
        var operator = module.getDataOperator(SideBarPreference.class);
        var storage = mock(DataOperator.class, delegatesTo(operator));
        doThrow(new DataAccessException("Storage unavailable")).when(storage).query();
        field.set(service, storage);
        var time = new TestTime(server);
        var main = server.getScoreboardManager().getMainScoreboard();

        service.onPlayerJoin(player);
        time.advanceTicks(20);
        verify(storage).query();
        assertThat(player.getScoreboard()).isSameAs(main);
        time.advanceTicks(80);
        verify(storage, times(2)).query();
        time.advanceTicks(199);
        verify(storage, times(2)).query();
        assertThat(player.getScoreboard()).isSameAs(main);

        doAnswer(call -> operator.query()).when(storage).query();
        time.advanceTicks(6);
        verify(storage, times(3)).query();
        assertThat(player.getScoreboard()).isNotSameAs(main);
    }

    @BeforeEach
    void resetConfig() {
        config.setEnabled(true);
        config.setDefaultEnabled(false);
        config.setUpdateInterval(5);
        config.setWorldBlacklist(List.of("world_event"));
        config.setTitle("&6Test Server");
        config.setLines(List.of("First", "Second"));
        service.reload();
    }

    @Test
    void teleportBeforeJoinHandlerWaitsForJoinDelay(ServerMock server) {
        config.setDefaultEnabled(true);
        var time = new TestTime(server);
        server.addSimpleWorld("home");
        var lobby = server.addSimpleWorld("lobby");
        var main = server.getScoreboardManager().getMainScoreboard();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler(priority = EventPriority.LOWEST)
            public void teleportOnJoin(PlayerJoinEvent event) {
                HandlerList.unregisterAll(this);
                event.getPlayer().teleport(new Location(lobby, 0, 64, 0));
            }
        }, MockBukkit.createMockPlugin());

        var player = server.addPlayer("EarlyTeleport");
        assertThat(player.getWorld()).isSameAs(lobby);
        assertThat(player.getScoreboard()).as("during join").isSameAs(main);
        time.advanceTicks(9);
        assertThat(player.getScoreboard()).as("tick nine").isSameAs(main);
        time.advanceTicks(1);
        assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
    }

    @Test
    void earlyJoinTeleportHidesExplicitSidebarInBlacklistedWorld(ServerMock server) {
        var time = new TestTime(server);
        server.addSimpleWorld("home");
        var blocked = server.addSimpleWorld("world_event");
        var main = server.getScoreboardManager().getMainScoreboard();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler(priority = EventPriority.LOWEST)
            public void teleportOnJoin(PlayerJoinEvent event) {
                HandlerList.unregisterAll(this);
                var player = event.getPlayer();
                service.enableSidebar(player);
                assertThat(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).isNotNull();
                player.teleport(new Location(blocked, 0, 64, 0));
            }
        }, MockBukkit.createMockPlugin());

        var player = server.addPlayer("BlockedJoin");
        assertThat(player.getWorld()).isSameAs(blocked);
        assertThat(player.getScoreboard()).as("after teleport").isSameAs(main);
        time.advanceTicks(10);
        assertThat(player.getScoreboard()).as("tick ten").isSameAs(main);
    }

    @Test
    void refreshesOnThePlayerScheduleAndStopsOnDisable(ServerMock server) {
        var time = new TestTime(server);
        var player = server.addPlayer("Repeating");
        service.enableSidebar(player);
        var board = player.getScoreboard();
        var objective = board.getObjective(DisplaySlot.SIDEBAR);
        assertThat(objective.displayName()).isEqualTo(Component.text("Test Server", NamedTextColor.GOLD));
        assertThat(objective.getScore("First").getScore()).isEqualTo(2);
        assertThat(objective.getScore("Second").getScore()).isOne();

        config.setLines(List.of("Third", "Second"));
        assertThat(objective.getScore("Third").isScoreSet()).isFalse();
        time.advanceTicks(1);
        assertThat(objective.getScore("Third").getScore()).isEqualTo(2);
        assertThat(objective.getScore("First").isScoreSet()).isFalse();

        config.setLines(List.of("Fourth"));
        time.advanceTicks(4);
        assertThat(objective.getScore("Fourth").isScoreSet()).isFalse();
        time.advanceTicks(1);
        assertThat(player.getScoreboard()).isSameAs(board);
        assertThat(objective.getScore("Fourth").getScore()).isOne();
        assertThat(objective.getScore("Second").isScoreSet()).isFalse();

        service.disableSidebar(player);
        config.setLines(List.of("Fifth"));
        time.advanceTicks(10);
        assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
        assertThat(objective.getScore("Fifth").isScoreSet()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Transition.class)
    void restoresTheRefreshCadenceAfterThePreviousTaskStops(Transition transition, ServerMock server) throws Exception {
        var time = new TestTime(server);
        var player = server.addPlayer();
        var home = player.getLocation();
        var away = transition == Transition.WORLD_CHANGE
                ? new Location(server.addSimpleWorld("refresh_destination"), 0, 64, 0) : home;
        try {
            service.enableSidebar(player);
            var board = player.getScoreboard();
            var objective = board.getObjective(DisplaySlot.SIDEBAR);
            time.advanceTicks(1);

            var original = refreshHandle(player);
            assertThat(original.cancel()).isTrue();
            config.setLines(List.of("After transition"));
            time.advanceTicks(5);
            assertThat(objective.getScore("First").isScoreSet()).isTrue();
            assertThat(objective.getScore("After transition").isScoreSet()).isFalse();

            transition.fire(player, away);
            time.advanceTicks(4);
            assertThat(objective.getScore("After transition").isScoreSet()).isFalse();
            time.advanceTicks(1);
            assertThat(player.getScoreboard()).isSameAs(board);
            assertThat(objective.getScore("After transition").isScoreSet()).as("refresh after %s", transition).isTrue();
            assertThat(objective.getScore("First").isScoreSet()).isFalse();

            var restored = refreshHandle(player);
            assertThat(restored).isNotSameAs(original);
            transition.fire(player, home);
            var current = refreshHandle(player);
            assertThat(current).isNotSameAs(restored);
            assertThat(restored.state()).isEqualTo(TaskState.CANCELLED);
            config.setLines(List.of("After second transition"));
            time.advanceTicks(5);
            assertThat(objective.getScore("After second transition").isScoreSet()).isTrue();

            player.disconnect();
            assertThat(refreshHandle(player)).isNull();
            assertThat(current.state()).isEqualTo(TaskState.CANCELLED);
        } finally {
            if (player.isOnline()) {
                player.disconnect();
            }
        }
    }

    @Test
    void respawnShowsTheSidebarWhenTheJoinDelayExpiredOnTheDeathScreen(ServerMock server) throws Exception {
        var time = new TestTime(server);
        config.setDefaultEnabled(true);
        var main = server.getScoreboardManager().getMainScoreboard();
        var player = server.addPlayer("JoinedDead");
        player.setHealth(0);
        time.advanceTicks(20);
        assertThat(handle("pendingJoins", player).state()).isEqualTo(TaskState.RETIRED);
        assertThat(player.getScoreboard()).isSameAs(main);

        respawn(player);
        time.advanceTicks(5);
        assertThat(player.getScoreboard()).isNotSameAs(main);
        var sidebar = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR);
        assertThat(sidebar.getScore("First").isScoreSet()).isTrue();
        config.setLines(List.of("Later"));
        time.advanceTicks(5);
        assertThat(sidebar.getScore("Later").isScoreSet()).isTrue();
    }

    @Test
    void respawnInAnotherWorldShowsTheSidebarOnce(ServerMock server) throws Exception {
        var time = new TestTime(server);
        config.setDefaultEnabled(true);
        var main = server.getScoreboardManager().getMainScoreboard();
        var destination = new Location(server.addSimpleWorld("respawn_destination"), 0, 64, 0);
        var player = server.addPlayer("RespawnedElsewhere");
        player.setHealth(0);
        time.advanceTicks(20);
        assertThat(handle("pendingJoins", player).state()).isEqualTo(TaskState.RETIRED);

        // Paper calls the world-change event before the post-respawn event.
        player.respawn();
        var beforeWorldChange = refreshHandle(player);
        Transition.WORLD_CHANGE.fire(player, destination);
        assertThat(refreshHandle(player)).as("the world change was handled").isNotSameAs(beforeWorldChange);
        assertThat(player.getScoreboard()).as("after the world change").isSameAs(main);
        Transition.RESPAWN.fire(player, destination);
        var board = player.getScoreboard();
        assertThat(board).as("after the respawn").isNotSameAs(main);

        time.advanceTicks(10);
        assertThat(player.getScoreboard()).as("after later refreshes").isSameAs(board);
        assertThat(board.getObjective(DisplaySlot.SIDEBAR).getScore("First").isScoreSet()).isTrue();
    }

    @Test
    void respawnFollowsADefaultTurnedOffOnTheDeathScreen(ServerMock server) throws Exception {
        var time = new TestTime(server);
        config.setDefaultEnabled(true);
        var player = server.addPlayer("DefaultOffDead");
        player.setHealth(0);
        time.advanceTicks(20);
        assertThat(handle("pendingJoins", player).state()).isEqualTo(TaskState.RETIRED);
        config.setDefaultEnabled(false);

        respawn(player);
        time.advanceTicks(20);
        assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
    }

    @Test
    void respawnDoesNotShortenAJoinDelayThatIsStillRunning(ServerMock server) {
        var time = new TestTime(server);
        config.setDefaultEnabled(true);
        var main = server.getScoreboardManager().getMainScoreboard();
        var player = server.addPlayer("QuickRespawn");
        time.advanceTicks(2);
        Transition.RESPAWN.fire(player, player.getLocation());
        time.advanceTicks(7);
        assertThat(player.getScoreboard()).as("tick nine").isSameAs(main);
        time.advanceTicks(1);
        assertThat(player.getScoreboard()).as("tick ten").isNotSameAs(main);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void respawnResumesAStorageRetryLostOnTheDeathScreen(boolean recovered, ServerMock server) throws Exception {
        var player = server.addPlayer("RetryWhileDead");
        service.onPlayerQuit(player);
        config.setDefaultEnabled(true);
        var field = SideBarService.class.getDeclaredField("dataOperator");
        field.setAccessible(true);
        var operator = module.getDataOperator(SideBarPreference.class);
        var storage = mock(DataOperator.class, delegatesTo(operator));
        doThrow(new DataAccessException("Storage unavailable")).when(storage).query();
        field.set(service, storage);
        var time = new TestTime(server);
        var main = server.getScoreboardManager().getMainScoreboard();

        service.onPlayerJoin(player);
        player.setHealth(0);
        time.advanceTicks(100);
        verify(storage).query();
        assertThat(handle("pendingJoins", player).state()).isEqualTo(TaskState.RETIRED);

        if (recovered) {
            doAnswer(call -> operator.query()).when(storage).query();
        }
        respawn(player);
        verify(storage, times(2)).query();
        if (!recovered) {
            time.advanceTicks(99);
            verify(storage, times(2)).query();
            assertThat(player.getScoreboard()).isSameAs(main);
            doAnswer(call -> operator.query()).when(storage).query();
            time.advanceTicks(1);
            verify(storage, times(3)).query();
        }
        time.advanceTicks(5);
        assertThat(player.getScoreboard()).isNotSameAs(main);
    }

    /** MockBukkit revives the player but does not call Paper's post-respawn event. */
    private static void respawn(PlayerMock player) {
        player.respawn();
        Transition.RESPAWN.fire(player, player.getLocation());
    }

    private TaskHandle refreshHandle(Player player) throws ReflectiveOperationException {
        return handle("refreshTasks", player);
    }

    private TaskHandle handle(String tasks, Player player) throws ReflectiveOperationException {
        var field = SideBarService.class.getDeclaredField(tasks);
        field.setAccessible(true);
        return (TaskHandle) ((Map<?, ?>) field.get(service)).get(player.getUniqueId());
    }

    private enum Transition {
        RESPAWN, WORLD_CHANGE;

        void fire(Player player, Location destination) {
            if (this == RESPAWN) {
                new PlayerPostRespawnEvent(player, destination, false, false, false, RespawnReason.DEATH).callEvent();
            } else {
                assertThat(player.teleport(destination)).isTrue();
            }
        }
    }

    @Test
    void yieldsToAnotherBoardAndTakesOverWhenItGoesAway(ServerMock server) {
        var time = new TestTime(server);
        var manager = server.getScoreboardManager();
        var player = server.addPlayer("OtherBoard");
        var other = manager.getNewScoreboard();
        var objective = other.registerNewObjective("foreign", Criteria.DUMMY, Component.text("Foreign"));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(other);
        service.enableSidebar(player);
        assertThat(service.isSidebarEnabled(player)).isTrue();
        assertThat(service.isSlotTakenByAnother(player)).isTrue();
        service.removeSidebar(player);
        time.advanceTicks(1);
        assertThat(player.getScoreboard()).isSameAs(other);
        assertThat(other.getObjective(DisplaySlot.SIDEBAR)).isSameAs(objective);

        var shared = manager.getMainScoreboard().registerNewObjective("shared", Criteria.DUMMY, Component.text("Shared"));
        try {
            shared.setDisplaySlot(DisplaySlot.SIDEBAR);
            player.setScoreboard(manager.getMainScoreboard());
            time.advanceTicks(5);
            var own = player.getScoreboard();
            assertThat(own).isNotSameAs(other).isNotSameAs(manager.getMainScoreboard());
            assertThat(own.getObjective(DisplaySlot.SIDEBAR).getScore("First").getScore()).isEqualTo(2);
            service.enableSidebar(player);
            assertThat(player.getScoreboard()).isSameAs(own);

            player.setScoreboard(other);
            service.shutdown();
            assertThat(player.getScoreboard()).isSameAs(other);
            assertThat(other.getObjective(DisplaySlot.SIDEBAR)).isSameAs(objective);
            assertThat(manager.getMainScoreboard().getObjective(DisplaySlot.SIDEBAR)).isSameAs(shared);
        } finally {
            shared.unregister();
        }
    }

    @Test
    void duplicatesChooseAndOnlyUpdateTheStableCanonicalRow(ServerMock server) {
        var player = server.addPlayer("DuplicatePreference");
        var operator = module.getDataOperator(SideBarPreference.class);
        var follower = new SideBarPreference(player.getUniqueId().toString(), true);
        follower.setId("z-secondary");
        var canonical = new SideBarPreference(player.getUniqueId().toString(), false);
        canonical.setId("a-canonical");
        operator.insert(follower);
        operator.insert(canonical);
        service.reload();

        assertThat(service.isSidebarEnabled(player)).isFalse();
        service.enableSidebar(player);
        assertThat(service.isSidebarEnabled(player)).isTrue();
        service.disableSidebar(player);
        assertThat(operator.query().where("player_uuid").eq(player.getUniqueId().toString()).list())
                .extracting(SideBarPreference::getId, SideBarPreference::getEnabled)
                .containsExactlyInAnyOrder(tuple("a-canonical", false), tuple("z-secondary", true));
    }

    @Test
    void aNullPreferenceFieldUsesTheConfiguredDefault(ServerMock server) {
        var player = server.addPlayer("NullPreference");
        var operator = module.getDataOperator(SideBarPreference.class);
        var preference = new SideBarPreference(player.getUniqueId().toString(), null);
        operator.insert(preference);
        service.reload();

        assertThat(operator.query().where("player_uuid").eq(player.getUniqueId().toString()).list())
                .singleElement().extracting(SideBarPreference::getEnabled).isNull();
        assertThat(service.isSidebarEnabled(player)).isFalse();
        config.setDefaultEnabled(true);
        assertThat(service.isSidebarEnabled(player)).isTrue();
    }

    @Test
    void configurationChangeListenerImmediatelyRefreshesOnlyEnabledPlayers(ServerMock server) throws Exception {
        var enabled = server.addPlayer("ChangedConfigOn");
        var disabled = server.addPlayer("ChangedConfigOff");
        service.enableSidebar(enabled);
        service.disableSidebar(disabled);
        var oldBoard = enabled.getScoreboard();
        var file = Path.of(module.getResourceFolderPath(), "config/sidebar.yml").toFile();
        var yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("title", "&cNew title");
        yaml.set("lines", List.of("New line"));
        yaml.save(file);

        config.reload();

        var board = enabled.getScoreboard();
        assertThat(board).isNotSameAs(oldBoard);
        var objective = board.getObjective(DisplaySlot.SIDEBAR);
        assertThat(objective.displayName()).isEqualTo(Component.text("New title", NamedTextColor.RED));
        assertThat(objective.getScore("New line").getScore()).isOne();
        assertThat(disabled.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
    }

    @Test
    void onlinePlayersUseStoredOrDefaultPreferencesAcrossInitAndReload(ServerMock server) {
        var on = server.addPlayer("StoredOn");
        var off = server.addPlayer("StoredOff");
        var unconfigured = server.addPlayer("NoPreference");
        service.enableSidebar(on);
        service.disableSidebar(off);
        service.shutdown();
        assertThat(config.getChangeListenerCount()).isZero();
        var main = server.getScoreboardManager().getMainScoreboard();
        assertThat(on.getScoreboard()).isSameAs(main);

        service.init();
        assertThat(config.getChangeListenerCount()).isOne();
        assertThat(on.getScoreboard()).isNotSameAs(main);
        assertThat(off.getScoreboard()).isSameAs(main);
        assertThat(unconfigured.getScoreboard()).isSameAs(main);

        config.setDefaultEnabled(true);
        service.reload();
        assertThat(config.getChangeListenerCount()).isOne();
        assertThat(unconfigured.getScoreboard()).isNotSameAs(main);
        assertThat(off.getScoreboard()).isSameAs(main);
    }

    @Test
    void disabledConfigNeitherRendersNorStoresPreference(ServerMock server) {
        var time = new TestTime(server);
        config.setEnabled(false);
        config.setDefaultEnabled(true);
        service.reload();
        var player = server.addPlayer("GlobalOff");
        service.enableSidebar(player);
        time.advanceTicks(20);
        assertThat(service.isSidebarEnabled(player)).isFalse();
        assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
        assertThat(module.getDataOperator(SideBarPreference.class).query().where("player_uuid")
                .eq(player.getUniqueId().toString()).list()).isEmpty();
    }

    @Test
    void refreshCannotBypassTheJoinDelay(ServerMock server) {
        var time = new TestTime(server);
        config.setDefaultEnabled(true);
        service.reload();
        var main = server.getScoreboardManager().getMainScoreboard();
        var player = server.addPlayer("SameTick");

        // The five-tick refresh runs on ticks 1, 6 and 11.
        for (int tick = 1; tick < 10; tick++) {
            time.advanceTicks(1);
            assertThat(player.getScoreboard()).as("board at tick %d", tick).isSameAs(main);
        }
        time.advanceTicks(1);
        var sidebar = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR);
        assertThat(sidebar).isNotNull();

        config.setLines(List.of("After join"));
        time.advanceTicks(1);
        assertThat(sidebar.getScore("After join").getScore()).isOne();
    }

    @Test
    void delayedJoinWaitsTenTicksAndQuitCancelsPendingWork(ServerMock server) throws Exception {
        var time = new TestTime(server);
        config.setUpdateInterval(20);
        config.setDefaultEnabled(true);
        service.reload();
        time.advanceTicks(1);
        var main = server.getScoreboardManager().getMainScoreboard();
        var stays = server.addPlayer("Joining");
        var leaves = server.addPlayer("QuitBeforeDelay");
        leaves.disconnect();
        time.advanceTicks(9);
        assertThat(stays.getScoreboard()).isSameAs(main);
        time.advanceTicks(1);
        assertThat(stays.getScoreboard()).isNotSameAs(main);
        assertThat(leaves.getScoreboard()).isSameAs(main);
        assertThat(module.getDataOperator(SideBarPreference.class).query().where("player_uuid")
                .eq(leaves.getUniqueId().toString()).list()).isEmpty();

        stays.disconnect();
        time.advanceTicks(10);
        for (String fieldName : List.of("playerScoreboards", "contentCache", "boardMirrors", "pendingJoins", "refreshTasks")) {
            var field = SideBarService.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            var state = (java.util.Map<?, ?>) field.get(service);
            assertThat(state.containsKey(leaves.getUniqueId()) || state.containsKey(stays.getUniqueId()))
                    .as("quit clears %s", fieldName).isFalse();
        }
    }

    @Test
    void refreshSurvivesReloadAndDisableDuringJoin(ServerMock server) {
        var time = new TestTime(server);
        config.setDefaultEnabled(true);
        var player = server.addPlayer("ReloadThenOff");
        time.advanceTicks(1);
        service.reload();
        service.disableSidebar(player);
        time.advanceTicks(9);
        assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());

        service.enableSidebar(player);
        config.setLines(List.of("Updated"));
        time.advanceTicks(5);
        var sidebar = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR);
        assertThat(sidebar.getScore("Updated").getScore()).isOne();
    }

    @Test
    void delayedJoinUsesTheReloadedDefault(ServerMock server) throws Exception {
        var time = new TestTime(server);
        var file = Path.of(module.getResourceFolderPath(), "config/sidebar.yml").toFile();
        var yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("update-interval", 20);
        yaml.set("default-enabled", true);
        yaml.save(file);
        module.reloadSelf();
        assertThat(config.isDefaultEnabled()).isTrue();
        time.advanceTicks(1);
        var player = server.addPlayer("DefaultChange");
        time.advanceTicks(1);

        yaml.set("default-enabled", false);
        yaml.save(file);
        module.reloadSelf();
        assertThat(config.isDefaultEnabled()).isFalse();

        time.advanceTicks(9);
        assertThat(player.getScoreboard()).isSameAs(server.getScoreboardManager().getMainScoreboard());
        assertThat(module.getDataOperator(SideBarPreference.class).query().where("player_uuid")
                .eq(player.getUniqueId().toString()).list()).isEmpty();
    }

    private enum JoinEvent {
        WORLD_CHANGE, CONFIG_CHANGE, SERVICE_RELOAD
    }

    @ParameterizedTest
    @EnumSource(JoinEvent.class)
    void automaticDisplayWaitsForTheOriginalJoinTask(JoinEvent event, ServerMock server) throws Exception {
        var time = new TestTime(server);
        config.setUpdateInterval(20);
        config.setDefaultEnabled(true);
        service.reload();
        time.advanceTicks(1); // Join just after the first periodic refresh slot.
        var main = server.getScoreboardManager().getMainScoreboard();
        var player = server.addPlayer("LobbyJoin");
        time.advanceTicks(1);
        assertThat(player.getScoreboard()).isSameAs(main);

        switch (event) {
            case WORLD_CHANGE -> assertThat(player.teleport(
                    new Location(server.addSimpleWorld("lobby"), 0, 64, 0))).isTrue();
            case CONFIG_CHANGE -> {
                var file = Path.of(module.getResourceFolderPath(), "config/sidebar.yml").toFile();
                var yaml = YamlConfiguration.loadConfiguration(file);
                yaml.set("default-enabled", true);
                yaml.set("title", "Lobby");
                yaml.save(file);
                config.reload();
            }
            case SERVICE_RELOAD -> service.reload();
        }
        assertThat(player.getScoreboard()).as("after %s on tick one", event).isSameAs(main);
        time.advanceTicks(8);
        assertThat(player.getScoreboard()).as("tick nine").isSameAs(main);
        time.advanceTicks(1);
        var sidebar = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR);
        assertThat(sidebar).isNotNull();
        config.setLines(List.of("After join"));
        time.advanceTicks(12);
        assertThat(sidebar.getScore("After join").getScore()).isOne();
    }

    @Test
    void enteringAndLeavingBlacklistedWorldPreservesPlayerPreference(ServerMock server) {
        var player = server.addPlayer("WorldChange");
        var disabledPlayer = server.addPlayer("DisabledWorldChange");
        var main = server.getScoreboardManager().getMainScoreboard();
        var home = player.getLocation();
        var blacklisted = new Location(server.addSimpleWorld("world_event"), 0, 64, 0);
        service.enableSidebar(player);

        player.teleport(blacklisted);
        assertThat(player.getScoreboard()).isSameAs(main);
        service.enableSidebar(player);
        assertThat(service.isSidebarEnabled(player)).isFalse();
        assertThat(player.getScoreboard()).isSameAs(main);

        player.teleport(home);
        disabledPlayer.teleport(blacklisted);
        disabledPlayer.teleport(home);
        assertThat(service.isSidebarEnabled(player)).isTrue();
        assertThat(player.getScoreboard()).isNotSameAs(main);
        assertThat(disabledPlayer.getScoreboard()).isSameAs(main);
    }

    @Test
    void mirrorsMainDisplays(ServerMock server) {
        var time = new TestTime(server);
        // MockBukkit does not implement Paper's objective or score number formats.
        var source = FakeObjectives.board();
        var main = source.scoreboard;
        var manager = Mockito.mock(ScoreboardManager.class);
        var target = FakeObjectives.board().scoreboard;
        Mockito.when(manager.getMainScoreboard()).thenReturn(main);
        Mockito.when(manager.getNewScoreboard()).thenReturn(target);
        var player = server.addPlayer("Viewer");
        player.setScoreboard(main);
        try (var bukkit = Mockito.mockStatic(Bukkit.class, Mockito.CALLS_REAL_METHODS)) {
            bukkit.when(Bukkit::getScoreboardManager).thenReturn(manager);
            var health = main.registerNewObjective("health", Criteria.DUMMY, Component.text("HP"));
            var list = main.registerNewObjective("sidebar", Criteria.DUMMY, Component.text("Points"));
            health.setRenderType(RenderType.HEARTS);
            health.setDisplaySlot(DisplaySlot.BELOW_NAME);
            list.setDisplaySlot(DisplaySlot.PLAYER_LIST);
            health.getScore("Viewer").setScore(18);
            list.getScore("Viewer").setScore(0);
            service.enableSidebar(player);
            var board = player.getScoreboard();
            var below = board.getObjective(DisplaySlot.BELOW_NAME);
            var tab = board.getObjective(DisplaySlot.PLAYER_LIST);
            assertThat(below).isNotNull();
            assertThat(below.getRenderType()).isEqualTo(health.getRenderType());
            assertThat(below.getScore("Viewer").getScore()).isEqualTo(18);
            assertThat(tab).isNotNull().isNotSameAs(board.getObjective(DisplaySlot.SIDEBAR));
            assertThat(tab.getScore("Viewer").isScoreSet()).isTrue();

            health.getScore("Viewer").setScore(12);
            list.getScore("Viewer").resetScore();
            list.displayName(Component.text("Wins"));
            time.advanceTicks(5);
            assertThat(board.getObjective(DisplaySlot.BELOW_NAME)).isSameAs(below);
            assertThat(below.getScore("Viewer").getScore()).isEqualTo(12);
            assertThat(tab.getScore("Viewer").isScoreSet()).isFalse();
            assertThat(tab.displayName()).isEqualTo(Component.text("Wins"));

            source.clearSlot(DisplaySlot.PLAYER_LIST);
            time.advanceTicks(5);
            assertThat(board.getObjective(DisplaySlot.PLAYER_LIST)).isNull();
            assertThat(board.getObjective(DisplaySlot.SIDEBAR).getName()).isEqualTo("sidebar");
            assertThat(main.getObjective(DisplaySlot.BELOW_NAME)).isSameAs(health);
            assertThat(board.getObjective(DisplaySlot.BELOW_NAME)).isSameAs(below);
            assertThat(below.getScore("Viewer").getScore()).isEqualTo(12);

            source.clearSlot(DisplaySlot.BELOW_NAME);
            time.advanceTicks(5);
            assertThat(board.getObjective(DisplaySlot.BELOW_NAME)).isNull();
            assertThat(board.getObjective(DisplaySlot.SIDEBAR).getName()).isEqualTo("sidebar");
        }
    }

    @Test
    void mirrorsNumberFormats() {
        var main = FakeObjectives.board();
        var target = FakeObjectives.board();
        var mirror = new MainBoardMirror();
        var points = main.register("points", "Points");
        points.setDisplaySlot(DisplaySlot.PLAYER_LIST);
        var fixed = NumberFormat.fixed(Component.text("VIP"));
        points.numberFormat(fixed);
        var score = points.getScore("Viewer");
        score.setScore(7);
        score.numberFormat(NumberFormat.blank());

        mirror.mirror(main.scoreboard, target.scoreboard);
        var copy = target.slots.get(DisplaySlot.PLAYER_LIST);
        assertThat(copy.numberFormat()).isEqualTo(fixed);
        assertThat(copy.getScore("Viewer").numberFormat()).isEqualTo(NumberFormat.blank());
        mirror.mirror(main.scoreboard, target.scoreboard);
        assertThat(target.formatWrites).isEqualTo(2);

        points.numberFormat(NumberFormat.blank());
        score.numberFormat(fixed);
        mirror.mirror(main.scoreboard, target.scoreboard);
        assertThat(copy.numberFormat()).isEqualTo(NumberFormat.blank());
        assertThat(copy.getScore("Viewer").numberFormat()).isEqualTo(fixed);

        points.numberFormat(null);
        score.numberFormat(null);
        mirror.mirror(main.scoreboard, target.scoreboard);
        assertThat(copy.numberFormat()).isNull();
        assertThat(copy.getScore("Viewer").numberFormat()).isNull();
        assertThat(target.scoreWrites).isOne();
    }

    @Test
    void updatesOnlyChangedScores() {
        var main = FakeObjectives.board();
        var target = FakeObjectives.board();
        var mirror = new MainBoardMirror();
        var points = main.register("points", "Points");
        points.setDisplaySlot(DisplaySlot.PLAYER_LIST);
        main.put(points, "First", 10);
        main.put(points, "Second", 20);
        mirror.mirror(main.scoreboard, target.scoreboard);
        var copy = target.slots.get(DisplaySlot.PLAYER_LIST);
        assertThat(target.scoreWrites).isEqualTo(2);

        mirror.mirror(main.scoreboard, target.scoreboard);
        assertThat(target.scoreWrites).isEqualTo(2);
        points.getScore("First").resetScore();
        main.put(points, "Second", 21);
        mirror.mirror(main.scoreboard, target.scoreboard);
        assertThat(target.scoreWrites).isEqualTo(3);
        assertThat(target.scoreOf(copy, "First")).isNull();
        assertThat(target.scoreOf(copy, "Second")).isEqualTo(21);
        assertThat(target.boardWideResets).isZero();
    }

    @Test
    void mirrorsTeamChangesWithoutFormattingAConflictingScoreEntry(ServerMock server) {
        var time = new TestTime(server);
        var main = server.getScoreboardManager().getMainScoreboard();
        var team = main.registerNewTeam("original");
        try {
            team.prefix(Component.text("[Admin] "));
            team.addEntry("Mirrored");
            config.setLines(List.of("Mirrored", "Second"));
            var player = server.addPlayer("Mirrored");
            service.enableSidebar(player);
            var board = player.getScoreboard();
            var copy = board.getTeam("original");
            assertThat(copy.getEntries()).containsExactly("Mirrored");
            assertThat(copy.prefix()).isEqualTo(Component.text("[Admin] "));
            var objective = board.getObjective(DisplaySlot.SIDEBAR);
            assertThat(objective.getScore("Mirrored").isScoreSet()).isFalse();
            assertThat(objective.getScore("Mirrored§r").getScore()).isEqualTo(2);

            var added = main.registerNewTeam("addedLater");
            try {
                added.suffix(Component.text(" first"));
                team.removeEntry("Mirrored");
                team.addEntry("Other");
                time.advanceTicks(1);
                assertThat(board.getTeam("addedLater").suffix()).isEqualTo(Component.text(" first"));
                assertThat(board.getTeam("original")).isSameAs(copy);
                assertThat(copy.getEntries()).containsExactly("Other");
            } finally {
                added.unregister();
            }
            time.advanceTicks(5);
            assertThat(board.getTeam("addedLater")).isNull();
        } finally {
            team.unregister();
        }
    }

    @Test
    void duplicateBlankAndOverlongEntriesRemainDistinct(ServerMock server) {
        var player = server.addPlayer("LongRows");
        String prefix = "a".repeat(40);
        config.setLines(List.of("", "", prefix + "X", prefix + "Y", "same", "same"));
        service.enableSidebar(player);
        var objective = player.getScoreboard().getObjective(DisplaySlot.SIDEBAR);
        assertThat(objective.getScore("").getScore()).isEqualTo(6);
        assertThat(objective.getScore("§r").getScore()).isEqualTo(5);
        assertThat(objective.getScore(prefix).getScore()).isEqualTo(4);
        assertThat(objective.getScore("a".repeat(38) + "§r").getScore()).isEqualTo(3);
        assertThat(objective.getScore("same").getScore()).isEqualTo(2);
        assertThat(objective.getScore("same§r").getScore()).isOne();
    }

    @Test
    void neverTruncatesInTheMiddleOfALegacyColourCode() {
        var entries = new HashSet<String>();
        String prefix = "a".repeat(39);
        assertThat(SideBarService.uniqueEntry(prefix + "§bXYZ", entries)).isEqualTo(prefix);
        assertThat(SideBarService.uniqueEntry(prefix + "§eUVW", entries)).isEqualTo("a".repeat(38) + "§r");
        assertThat(entries).hasSize(2);
    }
}
