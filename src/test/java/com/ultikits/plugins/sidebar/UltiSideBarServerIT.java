package com.ultikits.plugins.sidebar;

import com.ultikits.ultitools.testkit.server.RealServer;
import com.ultikits.ultitools.testkit.server.UltiToolsServerTest;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsServerTest(alsoInstall = {"target/paper-test/PlaceholderAPI-2.12.3.jar", "target/paper-test/SidebarPaperProbe.jar"})
class UltiSideBarServerIT {
    @Test
    void packagedModuleRegistersCommandsAndUsesTheInstalledPlaceholderApi(RealServer server) throws Exception {
        server.assertModuleLoaded("UltiSideBar");
        for (String command : new String[]{"sidebar", "sb", "ultitools:sidebar", "ultitools:sb"}) {
            server.assertCommandRegistered(command);
        }
        assertThat(server.console("sidebar")).containsAnyOf("UltiSideBar Help", "UltiSideBar 帮助")
                .contains("/sidebar toggle", "/sidebar on", "/sidebar off", "/sidebar reload");
        assertThat(server.console("sb help")).containsAnyOf("UltiSideBar Help", "UltiSideBar 帮助");
        assertThat(server.console("sidebartest factory")).contains("Sidebar: factory world and clock tokens resolved");

        var moduleFolder = server.directory().resolve("plugins/UltiTools/pluginConfig/UltiSideBar");
        var overrides = Files.createDirectories(moduleFolder.resolve("messages"));
        for (String locale : new String[]{"en", "zh"}) {
            Files.writeString(overrides.resolve(locale + ".yml"), """
                    sidebar.layout.title: '<#123abc>RGB title'
                    sidebar.layout.welcome: '<#da742b>RGB row'
                    """);
        }
        assertReloaded(server);
        assertThat(server.console("sidebartest hex")).contains("Sidebar: layout overrides retained exact RGB colors");

        var yaml = moduleFolder.resolve("config/sidebar.yml");
        assertThat(yaml).isRegularFile();
        Files.writeString(yaml, """
                enabled: true
                default-enabled: false
                update-interval: 20
                world-blacklist: []
                title: '&6%sidebarprobe_title%'
                lines: ['&a%sidebarprobe_line%', '%sidebarprobe_unknown%', '%sidebarprobe_fail%', '%server_time_foo%']
                """);
        assertReloaded(server);
        assertThat(server.console("sidebartest")).contains("Sidebar: installed PlaceholderAPI rendered the title and row");
        server.assertNoErrors();
    }

    private static void assertReloaded(RealServer server) {
        assertThat(server.console("sb reload")).containsAnyOf("UltiSideBar configuration has been reloaded!", "UltiSideBar 配置已重载！");
    }
}
