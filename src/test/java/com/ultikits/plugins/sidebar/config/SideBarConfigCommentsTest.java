package com.ultikits.plugins.sidebar.config;

import com.ultikits.plugins.sidebar.i18n.CatalogueText;
import com.ultikits.plugins.sidebar.UltiSideBar;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.config.document.ConfigDocument;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The comments above the keys of {@code config/sidebar.yml} come from the module's language files, so
 * a server set to English writes English comments (UltiKits/UltiSideBar#32; framework
 * UltiTools-Reborn#542). Every case runs the framework's real {@code AbstractConfigEntity#init} on a
 * temporary folder and answers {@code i18n} from the module's real catalogues.
 * <p>
 * 注释从语言文件取：英文服务器写入英文注释，中文服务器写入中文注释；升级时只改注释，不改值。
 */
@DisplayName("sidebar.yml writes its comments in the server's language (#32)")
@UltiToolsTest(UltiSideBar.class)
class SideBarConfigCommentsTest {

    /** The six keys of the file, in declaration order, with the catalogue key of the comment above each. */
    private static final List<String[]> KEYS = Arrays.asList(
            new String[] {"enabled", "sidebar_config_comment_enabled"},
            new String[] {"title", "sidebar_config_comment_title"},
            new String[] {"update-interval", "sidebar_config_comment_update_interval"},
            new String[] {"lines", "sidebar_config_comment_lines"},
            new String[] {"world-blacklist", "sidebar_config_comment_world_blacklist"},
            new String[] {"default-enabled", "sidebar_config_comment_default_enabled"});

    @Autowired
    private UltiSideBar module;

    private JavaPlugin framework;

    @BeforeEach
    void captureFramework(ServerMock server) {
        framework = (JavaPlugin) server.getPluginManager().getPlugin("UltiTools");
    }

    private File file() {
        return new File(module.getResourceFolderPath(), "config/sidebar.yml");
    }

    private String read() throws IOException {
        return Files.readString(file().toPath());
    }

    private SideBarConfig load(String language) throws IOException {
        framework.getConfig().set("language", "auto");
        framework.getConfig().set("fallback-language", language);
        SideBarConfig config = new SideBarConfig();
        config.init(module);
        return config;
    }
    /** The comment line directly above {@code key:} in the file text, without its leading {@code # }. */
    private static String commentAbove(String text, String key) {
        String[] lines = text.split("\\R");
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].startsWith(key + ":")) {
                String above = lines[i - 1];
                return above.startsWith("# ") ? above.substring(2) : above;
            }
        }
        throw new AssertionError("no line for key " + key + " in:\n" + text);
    }

    @Test
    @DisplayName("a fresh install with English fallback writes English comments and unset layout keys")
    void freshInstallWritesEnglishComments() throws Exception {
        Files.deleteIfExists(file().toPath());
        assertUnsetLayout(load("en"));

        String text = read();
        for (String[] key : KEYS) {
            assertThat(commentAbove(text, key[0])).as("comment above " + key[0])
                    .isEqualTo(CatalogueText.text("en", key[1]));
        }
        assertThat(text).as("no Chinese comment is written").doesNotContainPattern("#.*[\\u4e00-\\u9fff]");
    }

    @Test
    @DisplayName("a fresh install with Chinese fallback writes Chinese comments and unset layout keys")
    void freshInstallWritesChineseComments() throws Exception {
        Files.deleteIfExists(file().toPath());
        assertUnsetLayout(load("zh"));

        String text = read();
        for (String[] key : KEYS) {
            assertThat(commentAbove(text, key[0])).as("comment above " + key[0])
                    .isEqualTo(CatalogueText.text("zh", key[1]));
        }
    }

    private void assertUnsetLayout(SideBarConfig config) throws Exception {
        assertThat(ConfigDocument.parse(read()).toPlain()).containsEntry("title", null).containsEntry("lines", null);
        assertThat(config.getTitle()).isNull();
        assertThat(config.getLines()).isNull();
    }

    @Test
    @DisplayName("an upgrade: a file written with the Chinese comments gets the English ones, its values stay, and a second start leaves it byte for byte")
    void upgradeSwitchesTheCommentsAndKeepsTheValues() throws IOException {
        Files.createDirectories(file().getParentFile().toPath());
        StringBuilder old = new StringBuilder();
        old.append("# ").append(CatalogueText.text("zh", "sidebar_config_comment_enabled")).append("\nenabled: false\n");
        old.append("# 侧边栏标题（支持颜色代码和变量）\ntitle: 'My own title'\n");
        old.append("# ").append(CatalogueText.text("zh", "sidebar_config_comment_update_interval")).append("\nupdate-interval: 40\n");
        old.append("# 侧边栏内容（支持 PlaceholderAPI 变量）\nlines:\n- 'First'\n- 'Second'\n");
        old.append("# ").append(CatalogueText.text("zh", "sidebar_config_comment_world_blacklist")).append("\nworld-blacklist:\n- 'nether'\n");
        old.append("# ").append(CatalogueText.text("zh", "sidebar_config_comment_default_enabled")).append("\ndefault-enabled: false\n");
        Files.write(file().toPath(), old.toString().getBytes(StandardCharsets.UTF_8));

        SideBarConfig first = load("en");

        String afterFirst = read();
        for (String[] key : KEYS) {
            assertThat(commentAbove(afterFirst, key[0])).as("comment above " + key[0])
                    .isEqualTo(CatalogueText.text("en", key[1]));
        }
        assertThat(first.isEnabled()).isFalse();
        assertThat(first.getTitle()).isEqualTo("My own title");
        assertThat(first.getUpdateInterval()).isEqualTo(40);
        assertThat(first.getLines()).containsExactly("First", "Second");
        assertThat(first.getWorldBlacklist()).containsExactly("nether");
        assertThat(first.isDefaultEnabled()).isFalse();

        load("en");

        assertThat(read()).as("the second start").isEqualTo(afterFirst);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Sidebar title: null or leave unset for the built-in title in each player's language; enter a value to override it for everyone (supports colour codes and placeholders)",
            "侧边栏标题：填 null 或留空，按每个玩家的语言显示内置标题；填写自定义值则全服使用该标题（支持颜色代码和变量）"})
    @DisplayName("an upgrade from 3.0.0 or 4.0.0 replaces the old title comment")
    void upgradeReplacesTheFormerTitleComment(String former) throws IOException {
        Files.createDirectories(file().getParentFile().toPath());
        Files.writeString(file().toPath(), "# " + former + "\ntitle: 'My own title'\n");

        for (String language : List.of("en", "zh")) {
            SideBarConfig config = load(language);

            assertThat(read()).doesNotContain(former);
            String comment = commentAbove(read(), "title");
            assertThat(comment).isEqualTo(CatalogueText.text(language, "sidebar_config_comment_title"));
            assertThat(comment).contains("null", "''");
            assertThat(config.getTitle()).isEqualTo("My own title");
        }
    }
}
