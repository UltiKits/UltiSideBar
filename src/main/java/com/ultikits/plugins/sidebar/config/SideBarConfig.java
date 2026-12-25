package com.ultikits.plugins.sidebar.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.ultikits.ultitools.abstracts.AbstractConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntity;
import com.ultikits.ultitools.annotations.ConfigEntry;
import com.ultikits.ultitools.annotations.config.Pattern;
import com.ultikits.ultitools.annotations.config.Range;
import com.ultikits.ultitools.annotations.config.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigEntity("config/sidebar.yml")
public class SideBarConfig extends AbstractConfigEntity {
    private static final String SHIPPED_TITLE = "&6&l我的服务器";
    private static final String ENGLISH_TITLE = "&6&lMy Server";
    private static final List<String> SHIPPED_LINES = List.of(
            "&7欢迎, &f%player_name%", "", "&e在线人数: &f%server_online%/%server_max_players%",
            "&e世界: &f%player_world%", "", "&e金币: &f%vault_eco_balance_formatted%", "&ePing: &f%player_ping%ms",
            "", "&7服务器时间", "&f%server_time_HH:mm:ss%", "", "&6play.example.com");
    private static final List<String> FIRST_SHIPPED_LINES = historicalLines("&e世界: &f%world_name%");
    private static final List<String> SECOND_SHIPPED_LINES = historicalLines(SHIPPED_LINES.get(3));
    private static final List<String> ENGLISH_LINES = List.of(
            "&7Welcome, &f%player_name%", "", "&eOnline: &f%server_online%/%server_max_players%",
            "&eWorld: &f%player_world%", "", "&eBalance: &f%vault_eco_balance_formatted%", "&ePing: &f%player_ping%ms",
            "", "&7Server time", "&f%server_time_HH:mm:ss%", "", "&6play.example.com");

    @ConfigEntry(path = "enabled", comment = "{sidebar.config.comment.enabled}")
    private boolean enabled = true;

    @Pattern(regex = "(?s)(|.*[^\\x00-\\x20].*)")
    @Size(max = 32)
    @ConfigEntry(path = "title", comment = "{sidebar.config.comment.title}",
            previousComments = {"Sidebar title (supports colour codes and placeholders)", "侧边栏标题（支持颜色代码和变量）",
                    "Sidebar title: null or leave unset for the built-in title in each player's language; enter a value to override it for everyone (supports colour codes and placeholders)",
                    "侧边栏标题：填 null 或留空，按每个玩家的语言显示内置标题；填写自定义值则全服使用该标题（支持颜色代码和变量）"})
    private String title;

    @Range(min = 1, max = 1200)
    @ConfigEntry(path = "update-interval", comment = "{sidebar.config.comment.update_interval}")
    private int updateInterval = 20;

    @Size(max = 15)
    @ConfigEntry(path = "lines", comment = "{sidebar.config.comment.lines}",
            previousComments = {"Sidebar lines (supports PlaceholderAPI placeholders)", "侧边栏内容（支持 PlaceholderAPI 变量）"})
    private List<String> lines;

    @ConfigEntry(path = "world-blacklist", comment = "{sidebar.config.comment.world_blacklist}")
    private List<String> worldBlacklist = Collections.singletonList("world_event");

    @ConfigEntry(path = "default-enabled", comment = "{sidebar.config.comment.default_enabled}")
    private boolean defaultEnabled = true;

    public SideBarConfig() {
        super("config/sidebar.yml");
    }

    public boolean hasBuiltInTitle() {
        return title == null || title.isEmpty() || SHIPPED_TITLE.equals(title) || ENGLISH_TITLE.equals(title);
    }

    public boolean hasBuiltInLines() {
        return lines == null || lines.isEmpty() || SHIPPED_LINES.equals(lines) || FIRST_SHIPPED_LINES.equals(lines)
                || SECOND_SHIPPED_LINES.equals(lines) || ENGLISH_LINES.equals(lines);
    }

    private static List<String> historicalLines(String worldLine) {
        List<String> historical = new ArrayList<>(SHIPPED_LINES);
        historical.set(3, worldLine);
        historical.set(9, "&f%server_time_hh:mm:ss%");
        return List.copyOf(historical);
    }
}
