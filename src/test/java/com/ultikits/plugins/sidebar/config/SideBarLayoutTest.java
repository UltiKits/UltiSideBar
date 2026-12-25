package com.ultikits.plugins.sidebar.config;

import com.ultikits.plugins.sidebar.UltiSideBar;
import com.ultikits.plugins.sidebar.service.SideBarService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.config.document.ConfigDocument;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeModel;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@UltiToolsTest(value = UltiSideBar.class, config = @ConfigOverride(
        module = UltiSideBar.class, entity = SideBarConfig.class, key = "default-enabled", value = "false"))
class SideBarLayoutTest {
    private static final List<String> CHINESE_LAYOUT = List.of("&7欢迎, &f%player_name%", "",
            "&e在线人数: &f%server_online%/%server_max_players%", "&e世界: &f%player_world%", "",
            "&e金币: &f%vault_eco_balance_formatted%", "&ePing: &f%player_ping%ms", "", "&7服务器时间",
            "&f%server_time_HH:mm:ss%", "", "&6play.example.com");
    private static final List<String> ENGLISH_LAYOUT = List.of("&7Welcome, &f%player_name%", "",
            "&eOnline: &f%server_online%/%server_max_players%", "&eWorld: &f%player_world%", "",
            "&eBalance: &f%vault_eco_balance_formatted%", "&ePing: &f%player_ping%ms", "", "&7Server time",
            "&f%server_time_HH:mm:ss%", "", "&6play.example.com");

    @Autowired
    private UltiSideBar module;
    @Autowired
    private SideBarService sidebars;
    @Autowired
    private SideBarConfig config;

    @Test
    void showsTheDefaultInEachPlayersLanguageWithoutWritingItBack(ServerMock server) throws Exception {
        useClientLanguage(server);
        Files.delete(configFile());
        new SideBarConfig().init(module);
        var before = storedEntries();
        assertThat(before).containsEntry("title", null).containsEntry("lines", null);
        module.reloadSelf();
        var english = show(server, "English", Locale.US);
        var chinese = show(server, "Chinese", Locale.SIMPLIFIED_CHINESE);

        assertThat(title(english)).isEqualTo(Component.text("My Server", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertThat(title(chinese)).isEqualTo(Component.text("我的服务器", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(english, "&7Welcome, &f%player_name%", 12);
        assertRow(chinese, "&7欢迎, &f%player_name%", 12);
        assertRow(english, "&eWorld: &f%player_world%", 9);
        assertRow(chinese, "&e世界: &f%player_world%", 9);
        assertRow(english, "&f%server_time_HH:mm:ss%", 3);
        assertRow(chinese, "&f%server_time_HH:mm:ss%", 3);
        assertRow(english, "", 11);
        assertRow(chinese, "", 11);

        module.reloadSelf();
        assertStoredEntries(before);
        assertThat(title(english)).isNotEqualTo(title(chinese));
    }

    @Test
    void clearingCustomOverridesAtReloadRestoresLocalizedLayout(ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = ConfigDocument.parse(Files.readString(configFile()));
        yaml.set(List.of("title"), "&6Operator title");
        yaml.set(List.of("lines"), List.of("&aOperator line"));
        Files.writeString(configFile(), yaml.render());
        module.reloadSelf();

        var english = show(server, "ResetEnglish", Locale.US);
        var chinese = show(server, "ResetChinese", Locale.SIMPLIFIED_CHINESE);
        assertThat(title(english)).isEqualTo(title(chinese)).isEqualTo(Component.text("Operator title", NamedTextColor.GOLD));
        assertRow(english, "&aOperator line", 1);
        assertRow(chinese, "&aOperator line", 1);

        yaml.set(List.of("title"), null);
        yaml.set(List.of("lines"), null);
        Files.writeString(configFile(), yaml.render());
        var before = storedEntries();
        module.reloadSelf();

        assertThat(title(english)).isEqualTo(Component.text("My Server", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertThat(title(chinese)).isEqualTo(Component.text("我的服务器", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(english, "&eWorld: &f%player_world%", 9);
        assertRow(chinese, "&e世界: &f%player_world%", 9);
        assertStoredEntries(before);
    }

    @Test
    void preservesCustomTitleAndLinesOnReload(ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = YamlConfiguration.loadConfiguration(configFile().toFile());
        yaml.set("title", "&B&lOperator title");
        yaml.set("lines", List.of("&ATeam line", "<red>Literal tag", ""));
        yaml.save(configFile().toFile());
        var before = storedEntries();
        module.reloadSelf();

        var english = show(server, "CustomEng", Locale.US);
        var chinese = show(server, "CustomZh", Locale.SIMPLIFIED_CHINESE);
        assertThat(title(english)).isEqualTo(Component.text("Operator title", NamedTextColor.AQUA, TextDecoration.BOLD));
        assertThat(title(chinese)).isEqualTo(title(english));
        for (Player player : List.of(english, chinese)) {
            assertRow(player, "&aTeam line", 3);
            assertRow(player, "<red>Literal tag", 2);
            assertRow(player, "", 1);
        }
        assertStoredEntries(before);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void recognizesEveryShippedLayoutWithoutPersistingItsTranslation(int template, ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = YamlConfiguration.loadConfiguration(configFile().toFile());
        var lines = new ArrayList<>(template == 3 ? ENGLISH_LAYOUT : CHINESE_LAYOUT);
        if (template == 0) {
            lines.set(3, "&e世界: &f%world_name%");
        }
        if (template < 2) {
            lines.set(9, "&f%server_time_hh:mm:ss%");
        }
        yaml.set("title", template == 3 ? "&6&lMy Server" : "&6&l我的服务器");
        yaml.set("lines", lines);
        yaml.save(configFile().toFile());
        var before = storedEntries();
        module.reloadSelf();

        var english = show(server, "LegacyEnglish", Locale.US);
        var chinese = show(server, "LegacyChinese", Locale.SIMPLIFIED_CHINESE);
        assertThat(title(english)).isEqualTo(Component.text("My Server", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertThat(title(chinese)).isEqualTo(Component.text("我的服务器", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(english, "&eWorld: &f%player_world%", 9);
        assertRow(chinese, "&e世界: &f%player_world%", 9);
        assertRow(english, "&f%server_time_HH:mm:ss%", 3);
        assertStoredEntries(before);
    }

    @Test
    void oneCustomLineKeepsTheWholeCustomLayoutAndStillLocalizesTheShippedTitle(ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = YamlConfiguration.loadConfiguration(configFile().toFile());
        var lines = new ArrayList<>(CHINESE_LAYOUT);
        lines.set(9, "&f%server_time_hh:mm:ss%");
        lines.set(11, "&6play.example.net");
        yaml.set("lines", lines);
        yaml.save(configFile().toFile());
        var before = storedEntries();
        module.reloadSelf();

        var player = show(server, "EditedLines", Locale.US);
        assertThat(title(player)).isEqualTo(Component.text("My Server", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(player, "&f%server_time_hh:mm:ss%", 3);
        assertRow(player, "&6play.example.net", 1);
        assertThat(config.getLines()).containsExactlyElementsOf(lines);
        assertStoredEntries(before);
    }

    @Test
    void missingTitleAndLinesUseBuiltinWithoutReinsertingThemOnReload(ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = YamlConfiguration.loadConfiguration(configFile().toFile());
        yaml.set("title", null);
        yaml.set("lines", null);
        yaml.save(configFile().toFile());
        var before = storedEntries();
        module.reloadSelf();

        var player = show(server, "MissingLayout", Locale.US);
        assertThat(title(player)).isEqualTo(Component.text("My Server", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(player, "&eWorld: &f%player_world%", 9);
        assertStoredEntries(before);
    }

    @Test
    void explicitEmptyLinesRetainTheCustomTitleAndUseBuiltinWithoutRewriting(ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = YamlConfiguration.loadConfiguration(configFile().toFile());
        yaml.set("title", "&6&lMy Server!");
        yaml.set("lines", List.of());
        yaml.save(configFile().toFile());
        var before = storedEntries();
        module.reloadSelf();

        var player = show(server, "EmptyLayout", Locale.SIMPLIFIED_CHINESE);
        assertThat(title(player)).isEqualTo(Component.text("My Server!", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(player, "&e世界: &f%player_world%", 9);
        assertThat(config.getLines()).isEmpty();
        assertStoredEntries(before);
    }

    @ParameterizedTest(name = "Empty title on startup={0}")
    @ValueSource(booleans = {true, false})
    void emptyTitleUsesTheBuiltinTitleWithoutRewriting(boolean startup, ServerMock server) throws Exception {
        useClientLanguage(server);
        var yaml = ConfigDocument.parse(Files.readString(configFile()));
        yaml.set(List.of("title"), "");
        yaml.set(List.of("lines"), List.of("&aOperator line"));
        Files.writeString(configFile(), yaml.render());
        var before = storedEntries();
        assertThat(before).containsEntry("title", "");

        if (startup) {
            var bound = new SideBarConfig();
            bound.init(module);
            assertThat(bound.getTitle()).isEmpty();
            assertThat(bound.hasBuiltInTitle()).isTrue();
            assertThat(bound.isModifiedSinceSnapshot()).isFalse();
        }
        module.reloadSelf();

        var english = show(server, "EmptyEnglish", Locale.US);
        var chinese = show(server, "EmptyChinese", Locale.SIMPLIFIED_CHINESE);
        assertThat(title(english)).isEqualTo(Component.text("My Server", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertThat(title(chinese)).isEqualTo(Component.text("我的服务器", NamedTextColor.GOLD, TextDecoration.BOLD));
        assertRow(english, "&aOperator line", 1);
        assertRow(chinese, "&aOperator line", 1);
        assertStoredEntries(before);
    }

    @Test
    void titleStillAcceptsThirtyTwoCharactersAndRefusesMoreOrOnlySpaces() throws Exception {
        writeTitle("x".repeat(32));
        var longest = new SideBarConfig();
        longest.init(module);
        assertThat(longest.getTitle()).hasSize(32);
        assertThat(longest.hasBuiltInTitle()).isFalse();

        for (var refused : List.of("x".repeat(33), "   ")) {
            writeTitle(refused);
            assertThatThrownBy(() -> new SideBarConfig().init(module)).as("title '%s'", refused)
                    .hasStackTraceContaining("title");
        }
    }

    @ParameterizedTest(name = "Existing values are preserved on startup={0}")
    @ValueSource(booleans = {true, false})
    void keepsExistingCommentlessCustomValuesUnchanged(boolean startup, ServerMock server) throws Exception {
        useClientLanguage(server);
        var before = """
                # Enable the sidebar
                enabled: true
                title: '&6Operator title'
                # Update interval (ticks; 20 ticks = 1 second)
                update-interval: 20
                lines:
                - '&aOperator line'
                # Worlds in which the sidebar is disabled
                world-blacklist: [world_event]
                # Whether players have the sidebar enabled by default
                default-enabled: false
                """;
        Files.writeString(configFile(), before);
        var existing = storedEntries();

        SideBarConfig bound;
        if (startup) {
            bound = new SideBarConfig();
            bound.init(module);
        } else {
            module.reloadSelf();
            bound = config;
        }

        assertThat(bound.getTitle()).isEqualTo("&6Operator title");
        assertThat(bound.getLines()).containsExactly("&aOperator line");
        assertStoredEntries(existing);
    }

    @Test
    void layoutCodeNeverCallsConfigurationSave() throws Exception {
        var owners = List.of(SideBarService.class, UltiSideBar.class, SideBarConfig.class);
        for (var owner : owners) {
            try (var classBytes = owner.getResourceAsStream(owner.getSimpleName() + ".class")) {
                var calls = ClassFile.of().parse(Objects.requireNonNull(classBytes).readAllBytes()).methods().stream()
                        .flatMap(method -> method.code().stream())
                        .flatMap(CodeModel::elementStream)
                        .filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast)
                        .map(call -> call.name().stringValue())
                        .toList();
                assertThat(calls).as("calls in %s", owner.getSimpleName()).isNotEmpty()
                        .doesNotContain("save", "saveOperatorChange", "saveOperatorMapEntry", "updateProperties");
            }
        }
    }

    private Map<String, Object> storedEntries() throws Exception {
        return ConfigDocument.parse(Files.readString(configFile())).toPlain();
    }

    private void assertStoredEntries(Map<String, Object> before) throws Exception {
        assertThat(storedEntries()).containsAllEntriesOf(before);
    }

    private void writeTitle(String title) throws Exception {
        var yaml = ConfigDocument.parse(Files.readString(configFile()));
        yaml.set(List.of("title"), title);
        Files.writeString(configFile(), yaml.render());
    }

    private Path configFile() {
        return Path.of(module.getResourceFolderPath(), "config", "sidebar.yml");
    }

    private static void useClientLanguage(ServerMock server) {
        var framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
        Objects.requireNonNull(framework).getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", "en");
    }

    private Player show(ServerMock server, String name, Locale locale) {
        var player = server.addPlayer(name);
        player.setLocale(locale);
        sidebars.enableSidebar(player);
        return player;
    }

    private static Component title(Player player) {
        return Objects.requireNonNull(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR)).displayName();
    }

    private static void assertRow(Player player, String entry, int position) {
        var objective = Objects.requireNonNull(player.getScoreboard().getObjective(DisplaySlot.SIDEBAR));
        String serialized = LegacyComponentSerializer.legacySection()
                .serialize(LegacyComponentSerializer.legacyAmpersand().deserialize(entry));
        var score = objective.getScore(serialized);
        assertThat(score.isScoreSet()).as("%s has row %s", player.getName(), entry).isTrue();
        assertThat(score.getScore()).isEqualTo(position);
    }
}
