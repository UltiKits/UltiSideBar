# Migrate UltiSideBar 2.x translations to 3.x

Before replacing your JAR, back up your existing `config/sidebar.yml` and any customised `lang/` files.
Install UltiTools-API 7.1.0 or later on Paper 26.3 with Java 25, then restart to load the JAR.
UltiSideBar does not store item stacks, but other modules may write 7.x item data that 6.x cannot read.

Copy your custom translations to `plugins/UltiTools/pluginConfig/UltiSideBar/messages/<locale>.yml`
using the keys below. Convert `§a` to `<green>`, for example, while keeping `%PlaceholderAPI%`
placeholders unchanged. Apply changes with `/ul reload UltiSideBar`. For the built-in layout, the
old `sidebar_default_lines` contains 12 newline-separated rows; blank rows are fixed separators,
and non-blank rows map to the layout keys in order. Fresh files leave `title` and `lines` set to `null`
to use the built-in layout; exact historical factory values still select it as well. To give everyone the
same layout, configure `title` and `lines` directly in `config/sidebar.yml` instead.

| 6.x key | 7.x key | Original Chinese text | Original English text |
| --- | --- | --- | --- |
| `sidebar_enabled` | `sidebar.lifecycle.enabled` | `§aUltiSideBar 已启用！` | `§aUltiSideBar has been enabled!` |
| `sidebar_disabled` | `sidebar.lifecycle.disabled` | `§eUltiSideBar 已禁用！` | `§eUltiSideBar has been disabled!` |
| `sidebar_reloaded` | `sidebar.lifecycle.reloaded` | `§aUltiSideBar 配置已重载！` | `§aUltiSideBar configuration has been reloaded!` |
| `sidebar_toggle_on` | `sidebar.toggle.on` | `§a侧边栏已开启！` | `§aSidebar has been enabled!` |
| `sidebar_toggle_off` | `sidebar.toggle.off` | `§e侧边栏已关闭！` | `§eSidebar has been disabled!` |
| `sidebar_toggle_on_occupied` | `sidebar.toggle.on_occupied` | `§e侧边栏已开启，但当前正显示另一个计分板；它关闭后会显示本侧边栏。` | `§eYour sidebar is on, but another scoreboard is showing right now; this sidebar appears when that one is turned off.` |
| `sidebar_command_description` | `sidebar.command.description` | `切换侧边栏显示` | `Toggle sidebar display` |
| `sidebar_help_title` | `sidebar.help.title` | `§6=== UltiSideBar 帮助 ===` | `§6=== UltiSideBar Help ===` |
| `sidebar_help_toggle` | `sidebar.help.toggle` | `§e/sidebar toggle§f - 切换侧边栏` | `§e/sidebar toggle§f - Toggle sidebar` |
| `sidebar_help_on` | `sidebar.help.on` | `§e/sidebar on§f - 开启侧边栏` | `§e/sidebar on§f - Enable sidebar` |
| `sidebar_help_off` | `sidebar.help.off` | `§e/sidebar off§f - 关闭侧边栏` | `§e/sidebar off§f - Disable sidebar` |
| `sidebar_help_reload` | `sidebar.help.reload` | `§e/sidebar reload§f - 重载配置` | `§e/sidebar reload§f - Reload configuration` |
| `sidebar_default_title` | `sidebar.layout.title` | `&6&l我的服务器` | `&6&lMy Server` |
| `sidebar_default_lines` | `sidebar.layout.{welcome,online,world,balance,ping,time_label,time,address}` | `&7欢迎, &f%player_name%\n\n&e在线人数: &f%server_online%/%server_max_players%\n&e世界: &f%player_world%\n\n&e金币: &f%vault_eco_balance_formatted%\n&ePing: &f%player_ping%ms\n\n&7服务器时间\n&f%server_time_HH:mm:ss%\n\n&6play.example.com` | `&7Welcome, &f%player_name%\n\n&eOnline: &f%server_online%/%server_max_players%\n&eWorld: &f%player_world%\n\n&eBalance: &f%vault_eco_balance_formatted%\n&ePing: &f%player_ping%ms\n\n&7Server time\n&f%server_time_HH:mm:ss%\n\n&6play.example.com` |
| `sidebar_config_comment_enabled` | `sidebar.config.comment.enabled` | `启用侧边栏` | `Enable the sidebar` |
| `sidebar_config_comment_title` | `sidebar.config.comment.title` | `侧边栏标题（支持颜色代码和变量）` | `Sidebar title (supports colour codes and placeholders)` |
| `sidebar_config_comment_update_interval` | `sidebar.config.comment.update_interval` | `更新间隔（tick，20 tick = 1秒）` | `Update interval (ticks; 20 ticks = 1 second)` |
| `sidebar_config_comment_lines` | `sidebar.config.comment.lines` | `侧边栏内容（支持 PlaceholderAPI 变量）` | `Sidebar lines (supports PlaceholderAPI placeholders)` |
| `sidebar_config_comment_world_blacklist` | `sidebar.config.comment.world_blacklist` | `禁用侧边栏的世界` | `Worlds in which the sidebar is disabled` |
| `sidebar_config_comment_default_enabled` | `sidebar.config.comment.default_enabled` | `玩家默认启用侧边栏` | `Whether players have the sidebar enabled by default` |
| `sidebar_log_defaults_save_failed` | Removed; the module no longer saves layout values. | `替换旧版默认值后保存 sidebar.yml 失败：{ERROR}` | `Failed to save sidebar.yml after replacing old shipped defaults: {ERROR}` |
| `sidebar_log_papi_missing` | `sidebar.log.papi_missing` | `未找到 PlaceholderAPI！变量将无法使用。` | `PlaceholderAPI not found! Variables will not work.` |
| `sidebar_log_other_sidebar` | `sidebar.log.other_sidebar` | `UltiEssentials 的侧边栏（features.scoreboard）也已开启：每位玩家保留先显示的那个侧边栏，另一个在它关闭后显示。` | `UltiEssentials' sidebar (features.scoreboard) is also enabled: each player keeps whichever sidebar is shown first, and the other one appears when that one is turned off.` |
