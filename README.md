# UltiSideBar

[![UltiTools](https://img.shields.io/badge/UltiTools--API-7.8.0%2B-blue.svg)](https://github.com/UltiKits/UltiTools-Reborn)

Requires **UltiTools-API 7.8.0 or later**. An older framework refuses to load this module (`api-version: 780`).

需要 **UltiTools-API 7.8.0 或更高版本**；更早的框架拒绝加载本模块（`api-version: 780`）。

一个功能强大的 Minecraft 服务器侧边栏插件，基于 UltiTools-API 框架开发，支持 PlaceholderAPI 变量和玩家偏好持久化。

## ✨ 功能特性

- 🎨 **自定义标题和内容** - 完全可配置的侧边栏标题和多行内容
- 🔄 **PlaceholderAPI 支持** - 支持所有 PAPI 变量，实现动态数据显示
- 💾 **偏好持久化** - 玩家的侧边栏开关状态自动保存到数据库
- ⚡ **性能优化** - 内容缓存机制，仅在内容变化时更新，减少网络开销
- 🌍 **世界黑名单** - 可配置在特定世界禁用侧边栏
- 🔥 **热重载** - 支持 `/sidebar reload` 实时重载配置，无需重启服务器
- 🌐 **多语言支持** - 内置中英文语言文件，支持自定义翻译

## 📦 安装

### 前置依赖

- **PlaceholderAPI 2.12.3 or later** (optional; required for PlaceholderAPI variables).
- **PlaceholderAPI 2.12.3 或更高版本**（可选；使用变量时需要）。

### 安装步骤

1. 下载 `UltiSideBar.jar`
2. 将文件放入服务器的 `plugins/UltiTools/plugins/` 目录
3. 重启服务器（`/ul reload` 不会加载新的模块 JAR）
4. 编辑 `plugins/UltiTools/pluginConfig/UltiSideBar/config/sidebar.yml` 配置文件
5. 执行 `/sidebar reload` 应用配置

## ⚙️ 配置

配置文件位于 `plugins/UltiTools/pluginConfig/UltiSideBar/config/sidebar.yml`

```yaml
# 启用侧边栏
enabled: true

# 侧边栏标题：null、'' 或冒号后留空，都使用本语言内置标题；填写则全服使用该标题
title: null

# 更新间隔（tick，20 tick = 1秒）
update-interval: 20

# 侧边栏内容：null 或留空使用本语言内置内容；填写则全服使用该列表
lines: null

# 禁用侧边栏的世界
world-blacklist:
  - "world_event"

# 玩家默认启用侧边栏
default-enabled: true
```

例如，将 `title` 设置为 `'&6&l生存服'`，将 `lines` 设置为 `['&7欢迎, &f%player_name%']`，即可为所有玩家使用这套自定义布局。

`lines` 最多 15 行。写得更多时，UltiTools 会在加载时拒绝加载本模块，并在控制台指出字段 `lines`、实际行数和上限 `[0, 15]`，
配置文件不会被改写；删减到 15 行以内后重启即可。这是按设计的行为：多出的行既不会被悄悄丢弃，也不会被自动截断。

`lines` takes at most 15 lines. If more are written, UltiTools refuses to load this module at start-up and the console names the
field `lines`, the number of lines written and the limit `[0, 15]`; the file is not rewritten. Reduce it to 15 lines or fewer and
restart. This is by design: extra lines are neither dropped silently nor cut automatically.

### Custom translations / 自定义翻译

With `language: auto` in `plugins/UltiTools/config.yml`, each player sees commands and the built-in
sidebar in their client's language. A configured `language: en` or `zh` still forces that language.
The console, logs and generated configuration comments use `fallback-language`. Use a full `/ul reload`
after changing either framework setting.

To migrate a customised 6.x `lang/` file, use the [old-to-new message key table](docs/migration-6x-to-7x.md).
Copy your translations to `plugins/UltiTools/pluginConfig/UltiSideBar/messages/<locale>.yml`, using the new
keys and MiniMessage tags instead of legacy colour codes. Apply the changes with `/ul reload UltiSideBar`.
The old `lang/` files are not imported automatically. JAR replacements require a server restart.

The module no longer saves translated `title` or `lines` to `config/sidebar.yml`. Each field is built-in when
missing, `null` (the generated default), or exactly equal to a historic Chinese or English factory value (the whole list for `lines`). If you edit
a field, your value is used for every player and is not overwritten. The framework still supplies missing settings
on startup and maintains generated comments. An empty title (`title: ''`) also uses the built-in title. `lines: []` still warns and uses built-in rows in memory.

在 `plugins/UltiTools/config.yml` 设置 `language: auto` 后，命令和内置侧栏按各玩家的客户端语言显示；
设置 `language: en` 或 `zh` 仍会强制使用该语言。控制台、日志与框架生成的配置注释使用
`fallback-language`。修改框架设置后执行不带模块名的 `/ul reload`。

升级时请参照[新旧消息键对照表](docs/migration-6x-to-7x.md)，将自定义译文从旧 `lang/` 复制到
`plugins/UltiTools/pluginConfig/UltiSideBar/messages/<locale>.yml`，改用新键和 MiniMessage 标签，
再执行 `/ul reload UltiSideBar`。旧文件不会自动导入；更换 JAR 必须重启服务器。

模块不再把译文写回 `config/sidebar.yml`。缺省、为 `null`（首次生成的默认值）或完全等于历史中、英文出厂值的 `title`、`lines`
各自按内置显示（`lines` 必须整列表相等）；手改值则所有玩家原样使用，不会被覆盖。框架仍会在启动时
补齐缺省键并维护生成注释。空字符串标题（`title: ''`）同样使用内置标题。`lines: []` 仍会告警，并仅在内存中使用内置内容。

### 颜色代码

使用 `&` 符号加颜色代码：

| 代码 | 颜色 | 代码 | 样式 |
|------|------|------|------|
| &0 | 黑色 | &l | 粗体 |
| &1 | 深蓝 | &m | 删除线 |
| &2 | 深绿 | &n | 下划线 |
| &3 | 深青 | &o | 斜体 |
| &4 | 深红 | &r | 重置 |
| &5 | 紫色 | | |
| &6 | 金色 | | |
| &7 | 灰色 | | |
| &8 | 深灰 | | |
| &9 | 蓝色 | | |
| &a | 浅绿 | | |
| &b | 青色 | | |
| &c | 红色 | | |
| &d | 粉色 | | |
| &e | 黄色 | | |
| &f | 白色 | | |

### 常用 PlaceholderAPI 变量

| 变量 | 描述 |
|------|------|
| `%player_name%` | 玩家名称 |
| `%player_ping%` | 玩家延迟 |
| `%player_health%` | 玩家生命值 |
| `%player_food_level%` | 玩家饥饿值 |
| `%server_online%` | 在线人数 |
| `%server_max_players%` | 最大人数 |
| `%server_tps%` | 服务器 TPS |
| `%player_world%` | 当前世界名 |
| `%vault_eco_balance%` | 玩家余额 |
| `%vault_eco_balance_formatted%` | 格式化余额 |
| `%server_time_HH:mm:ss%` | 服务器时间（24 小时制） |

更多变量请参考 [PlaceholderAPI Wiki](https://github.com/PlaceholderAPI/PlaceholderAPI/wiki/Placeholders)


## 📝 命令

| 命令 | 描述 | 权限 |
|------|------|------|
| `/sidebar` | 显示帮助信息 | `ultisidebar.toggle` |
| `/sidebar toggle` | 切换侧边栏开关 | `ultisidebar.toggle` |
| `/sidebar on` | 开启侧边栏 | `ultisidebar.toggle` |
| `/sidebar off` | 关闭侧边栏 | `ultisidebar.toggle` |
| `/sidebar reload` | 重载配置文件 | `ultisidebar.toggle` + `ultisidebar.admin` |

**命令别名:** `/sb`

## 🔐 权限

| 权限节点 | 描述 | 默认 |
|----------|------|------|
| `ultisidebar.toggle` | 允许玩家切换自己的侧边栏 | OP |
| `ultisidebar.admin` | 允许重载插件配置 | OP |

自动显示侧边栏由配置和玩家偏好决定，不检查命令权限。非 OP 玩家需要单独授予 `ultisidebar.toggle` 才能使用开关命令。例如，使用 LuckPerms 时可在控制台运行 `lp group default permission set ultisidebar.toggle true`，让默认组玩家自行开关侧边栏。重载还需要 `ultisidebar.admin`，请仅授予管理员。

## 📁 数据存储

玩家的侧边栏偏好设置会自动保存到 UltiTools 配置的数据源中（JSON/SQLite/MySQL），无需额外配置。

数据表结构：
- **表名:** `sidebar_preferences`
- **字段:** `player_uuid` (玩家UUID), `enabled` (是否启用)

## 🔧 技术细节

### 性能优化

- **内容缓存:** 每个玩家的侧边栏内容会被缓存，只有当 PlaceholderAPI 变量解析结果发生变化时才会更新 Scoreboard
- **异步检测:** PlaceholderAPI 在主线程执行，但内容比较在内存中完成，开销极小

### 配置热重载

执行 `/sidebar reload` 时会：

1. 重新加载 YAML 配置文件
2. 清空所有玩家的内容缓存
3. 强制刷新所有在线玩家的侧边栏

### 世界切换处理

- 玩家进入黑名单世界时，侧边栏自动隐藏
- 玩家离开黑名单世界时，侧边栏自动恢复（如果玩家未手动关闭）

### 侧边栏计分板的归属 / Who owns the sidebar's scoreboard

The sidebar is drawn on a private scoreboard this module assigns to each player who has it on. That scoreboard belongs to this module alone: another plugin must not write onto it (register its own objective named `sidebar`, or put a player into its own team on it). Such writes are not supported and may be overwritten. The module copies the main scoreboard's teams, below-name scores and player-list scores onto it, including custom number formats. Name prefixes and health stay visible, and changes appear on the next sidebar refresh. If another plugin's private scoreboard is already on screen, this sidebar waits until the player is back on the main scoreboard.

**This module replaces a sidebar set with vanilla commands.** A sidebar shown on the server's main scoreboard (`/scoreboard objectives setdisplay sidebar …`, or a plugin that draws on the main scoreboard) counts as a free slot, and this sidebar takes it for every player who has the sidebar on, as every earlier version did.

侧边栏画在本模块为每位开启侧边栏的玩家换上的私有计分板上。这块计分板只归本模块所有：其他插件不应往上面写东西（注册名为 `sidebar` 的目标，或把玩家放进自己在这块计分板上的队伍），这类写入不受支持，可能被覆盖。本模块会复制主计分板的队伍、名字下方和玩家列表中的分数，以及自定义数字格式。名字前缀和生命值仍然可见，改动会在侧边栏下次刷新时显示。若玩家屏幕上已经是其他插件的私有计分板，本侧边栏会等到玩家回到主计分板后再显示。

**本模块会盖掉用原版命令设置的侧边栏。** 显示在服务器主计分板上的侧边栏（`/scoreboard objectives setdisplay sidebar …`，或把侧边栏画在主计分板上的插件）视为空闲位置，开启侧边栏的玩家都会看到本模块的侧边栏，与以往所有版本一致。

## 📋 更新日志

### v1.0.0

- 🎉 初始版本发布
- ✅ PlaceholderAPI 变量支持
- ✅ 玩家偏好持久化存储
- ✅ 内容缓存性能优化
- ✅ 世界黑名单功能
- ✅ 配置热重载命令
- ✅ 多语言支持 (中/英)

## 🤝 贡献

欢迎提交 Issue 和 Pull Request！

## 📄 许可证

本项目基于 [MIT License](LICENSE) 开源。

## 🔗 相关链接

- [UltiTools-API 文档](https://doc.ultikits.com/)
- [UltiKits 官网](https://www.ultikits.com/)
- [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/)
