package com.ultikits.plugins.sidebar.config;

import com.ultikits.plugins.sidebar.UltiSideBar;
import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.ConfigEntry;
import com.ultikits.ultitools.annotations.config.Size;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(UltiSideBar.class)
class SideBarConfigEmptyLinesTest {
    @Autowired
    private UltiSideBar module;

    @Autowired
    private SideBarConfig config;

    @ParameterizedTest
    @ValueSource(strings = {"[]", "''", "foo", "{a: b}"})
    void unusableLinesWarnOncePerLoadWithoutReplacingTheWrittenValue(String value) throws Exception {
        var file = Path.of(module.getResourceFolderPath(), "config/sidebar.yml");
        Files.writeString(file, """
                enabled: true
                title: '&6Operator title'
                update-interval: 20
                world-blacklist: [world_event]
                default-enabled: false
                lines: %s
                """.formatted(value));
        var before = YamlConfiguration.loadConfiguration(file.toFile()).getValues(false);
        var warnings = new ArrayList<String>();
        var logger = Logger.getLogger(AbstractConfigEntity.class.getName());
        var capture = new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        logger.addHandler(capture);
        try {
            var fresh = new SideBarConfig();
            fresh.init(module);
            assertThat(fresh.hasBuiltInLines()).isTrue();
            assertThat(fresh.isModifiedSinceSnapshot()).isFalse();
            assertWarnings(warnings);

            warnings.clear();
            module.reloadSelf();
            assertThat(config.hasBuiltInLines()).isTrue();
            assertThat(config.getTitle()).isEqualTo("&6Operator title");
            assertThat(config.isModifiedSinceSnapshot()).isFalse();
            assertWarnings(warnings);
            assertThat(YamlConfiguration.loadConfiguration(file.toFile()).getValues(false).keySet())
                    .containsExactlyInAnyOrderElementsOf(before.keySet());
            assertThat(Files.readString(file)).contains("lines: " + value);

            warnings.clear();
            Files.writeString(file, Files.readString(file).replace("lines: " + value, "lines: ['my line', another]"));
            module.reloadSelf();
            assertThat(config.getLines()).containsExactly("my line", "another");
            assertThat(warnings).isEmpty();
        } finally {
            logger.removeHandler(capture);
        }
    }

    @Test
    void declaredDefaultFitsItsOwnLimits() throws Exception {
        var lines = SideBarConfig.class.getDeclaredField("lines");
        Size bounds = lines.getAnnotation(Size.class);
        assertThat(lines.isAnnotationPresent(ConfigEntry.class)).isTrue();
        assertThat(bounds.min()).isEqualTo(1);
        assertThat(bounds.max()).isEqualTo(15);
        assertThat(new SideBarConfig().getLines()).hasSize(12);
    }

    private static void assertWarnings(List<String> warnings) {
        assertThat(warnings).singleElement().asString().contains("lines", "declared default")
                .doesNotContain("were not written");
    }
}
