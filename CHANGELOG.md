# Changelog

All notable changes to this project are documented in this file.
Format based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

本文件记录本项目的所有重要更改，格式基于 [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)。

## [4.0.1] - 2026-12-25

Requires UltiTools-API 7.8.0 or later. When updating from a version before 4.0.0, first read each of these changelog
sections that is newer than your version, in this order:

1. [2.0.0](https://github.com/UltiKits/UltiSideBar/blob/v4.0.1/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiSideBar/blob/v4.0.1/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiSideBar/blob/v4.0.1/CHANGELOG.md#400---2026-12-24)

需要 UltiTools-API 7.8.0 或更高版本。从 4.0.0 以前的版本升级时，请先按顺序阅读下列更新日志中比你当前版本新的各节：

1. [2.0.0](https://github.com/UltiKits/UltiSideBar/blob/v4.0.1/CHANGELOG.md#200---2026-10-21)
2. [3.0.0](https://github.com/UltiKits/UltiSideBar/blob/v4.0.1/CHANGELOG.md#300---2026-12-07)
3. [4.0.0](https://github.com/UltiKits/UltiSideBar/blob/v4.0.1/CHANGELOG.md#400---2026-12-24)

### Fixed

- `title: ''` in `config/sidebar.yml` now shows the built-in title, the same as `null` or nothing after the colon.
  4.0.0 refused to load the module. The limit of 32 characters is unchanged. The generated comment above `title` now
  names all three forms, and an unedited comment from an earlier version is updated at the next start or reload
  (UltiKits/UltiSideBar#86).
- `config/sidebar.yml` 中的 `title: ''` 现在显示内置标题，与 `null` 或冒号后留空相同。4.0.0 会拒绝加载本模块。
  32 个字符的上限不变。`title` 上方的生成注释现在写明这三种写法；旧版本生成且未改动的注释会在下次启动或重载时更新
  （UltiKits/UltiSideBar#86）。

## [4.0.0] - 2026-12-24

### Changed

- Requires UltiTools-API 7.8.0 or later (`api-version: 780`, previously `710`). An older framework refuses to
  load this module, so upgrade UltiTools before replacing this module's JAR. Commands, permissions,
  `config/sidebar.yml` and stored sidebar preferences are unchanged.
- 最低框架版本提高到 UltiTools-API 7.8.0（`api-version` 从 `710` 改为 `780`）。更早的框架会拒绝加载本模块，
  请先升级 UltiTools，再替换本模块的 JAR。命令、权限、`config/sidebar.yml` 和已保存的侧边栏偏好均不变。
- Showing the sidebar automatically no longer saves it as the player's own choice. Players who never used
  `/sidebar on`, `off` or `toggle` now follow `default-enabled`, also when you change it later. 3.0.0 saved "on" for
  every player it showed the sidebar to. Those saved rows cannot be told apart from real choices and are kept, so
  these players still see the sidebar after you set `default-enabled: false`, until they turn it off.
- 自动显示侧边栏不再保存为玩家自己的选择。从未使用过 `/sidebar on`、`off` 或 `toggle` 的玩家现在跟随
  `default-enabled`，以后修改该项也会生效。3.0.0 会给每个自动显示过侧边栏的玩家保存「开启」。这些旧记录无法与玩家自己的
  选择区分，因此会保留；把 `default-enabled` 设为 `false` 后，这些玩家仍会看到侧边栏，直到自己关闭。
- Each player's preference is read once per session instead of at every refresh. If you edit the preferences directly
  in the database, the player has to rejoin, or run `/sidebar reload`, before the edit takes effect.
- 每名玩家的偏好现在每次进服只读取一次，不再每次刷新都读取。如果您直接修改数据库中的偏好，需要玩家重新进服或执行
  `/sidebar reload` 才会生效。
- With SQLite storage, UltiTools-API 7.8.0 no longer syncs every commit to disk by default. A power loss or operating
  system crash can lose the last few sidebar choices; a server process crash does not. To sync every commit, set
  `sqlite.synchronous` to `FULL` in UltiTools' `config.yml` and restart.
- 使用 SQLite 存储时，UltiTools-API 7.8.0 默认不再对每次提交都强制落盘。断电或操作系统崩溃可能丢失最后几次侧边栏选择，
  仅服务器进程崩溃则不会。如需每次提交都落盘，请在 UltiTools 的 `config.yml` 中将 `sqlite.synchronous` 设为 `FULL` 并重启。

### Fixed

- Scores the server shows below names and in the player list, such as health, stay visible while the sidebar is on.
  3.0.0 hid them from every player who had the sidebar on.
- 开启侧边栏时，服务端显示在名字下方和玩家列表中的分数（例如生命值）现在仍然可见。3.0.0 会对开启侧边栏的玩家隐藏它们。
- `/sidebar on` and `/sidebar toggle` now say so when sidebars are disabled server-wide or hidden in the current world.
  3.0.0 said that the sidebar was enabled. The texts can be customized as `sidebar.toggle.server_disabled`
  and `sidebar.toggle.hidden_world`.
- 全服禁用侧边栏，或当前世界隐藏侧边栏时，`/sidebar on` 和 `/sidebar toggle` 现在会如实告知。3.0.0 会回复已开启。
  文案可通过 `sidebar.toggle.server_disabled` 和 `sidebar.toggle.hidden_world` 自定义。
- The sidebar now always waits half a second after a player joins, so another plugin can show its own scoreboard
  first. In 3.0.0 a refresh, a world change or a reload could show it sooner.
- 玩家进服后，侧边栏现在总会等待半秒，让其他插件先显示自己的计分板。在 3.0.0 中，定时刷新、切换世界或重载可能让它提前显示。
- `/sidebar off` within half a second of joining now stays off. 3.0.0 confirmed it, then turned the sidebar on again.
- 进服后半秒内执行 `/sidebar off` 现在会保持关闭。3.0.0 会先提示已关闭，随后又重新开启。
- If a player's preference cannot be read, the console logs a warning and the read is tried again after 5 seconds, then
  at growing intervals of up to 60 seconds. The player has no sidebar until it succeeds.
- 无法读取玩家偏好时，控制台会记录警告，并在 5 秒后重试，之后逐渐延长间隔，最长 60 秒。读取成功前该玩家没有侧边栏。

### Documentation

- The README now says that `ultisidebar.toggle` is granted to operators by default, so other players need it
  explicitly to use `/sidebar`. The permission itself has not changed.
- README 现在写明 `ultisidebar.toggle` 默认只给 OP，其他玩家需要单独授予才能使用 `/sidebar`。权限本身没有变化。

## [3.0.0] - 2026-12-07

### Changed

- Requires UltiTools-API 7.1.0 (`api-version: 710`), Paper 26.3 and Java 25. If using
  PlaceholderAPI, install 2.12.3 or later; 2.11.6 does not load on Paper 26.3.
- With `language: auto`, two players can see the built-in sidebar in different languages at the same time.
  Fresh installations generate `title: null` and `lines: null`. Null, missing and exact historical factory values
  use the built-in layout; edited `title` and `lines` are kept as written.
  UltiSideBar does not write translated layout values back to `sidebar.yml` on startup or reload.
  Explicit `lines: []` still warns and uses the built-in lines without replacing the stored list.
- Legacy `lang/` translations are not imported. Follow the [key mapping](docs/migration-6x-to-7x.md),
  copy edited translations to `plugins/UltiTools/pluginConfig/UltiSideBar/messages/<locale>.yml`,
  convert colour codes to MiniMessage, and reload the module. Restart the server to load a replacement JAR.
- The console still cannot run `/sidebar toggle`, `/sidebar on`, or `/sidebar off`. Brigadier now rejects
  those player-only subcommands as unrecognised input instead of sending the 6.x in-game-only reply.
- 控制台仍不能执行 `/sidebar toggle`、`/sidebar on` 或 `/sidebar off`；现在由 Brigadier 拒绝这些子命令，
  不再回复 6.x 的「只有游戏内可以执行这个指令！」。
- UltiSideBar changes no preference data format and stores no item stacks. Before rolling back the
  server, restore any item data written by other 7.x modules from a 6.x-compatible backup.
- 需要 UltiTools-API 7.1.0、Paper 26.3 和 Java 25。PlaceholderAPI 可选，最低 2.12.3；2.11.6 不兼容 Paper 26.3。
  首次安装生成 `title: null` 和 `lines: null`；`language: auto` 时各玩家看到自己的语言。
  模块不再保存布局译文，服主改过的字段保留原值。
  请按[键对照表](docs/migration-6x-to-7x.md)手动迁移 `lang/` 的修改到新的 `messages/` 覆盖文件。

### Fixed

- Sidebar rows keep refreshing after a player respawns or changes worlds.
- 玩家重生或切换世界后，侧栏继续刷新。

## [2.0.0] - 2026-10-21

### Changed

- This version requires UltiTools-API 6.3.0 or later and raises `api-version` in `plugin.yml` from
  `620` in the last release, 1.0.0, to `630`. Older frameworks refuse to load this module before its
  start-up logic runs. Upgrade UltiTools to 6.3.0 or later before replacing this module's JAR.
  Restart the server to load a new module JAR; `/ul reload` does not load it
  (UltiKits/UltiTools-Reborn#544).
- 本版本需要 UltiTools-API 6.3.0 或更高版本，并将 `plugin.yml` 中的 `api-version` 从上一个发布版本 1.0.0
  的 `620` 提升到 `630`。更早的框架会在模块启动逻辑运行之前拒绝加载本模块。请先将 UltiTools 升级到 6.3.0 或更高版本，再替换本模块的 JAR。
  加载新的模块 JAR 需要重启服务器；
  `/ul reload` 不会加载它（UltiKits/UltiTools-Reborn#544）。
- `plugin.yml` now declares `identify-string: ultisidebar`, the key of this module's entry in the
  UltiCloud catalogue. The framework's update check and `/upm update` skip a module that does not
  declare it, so this module now takes part in both: a later published version carrying the same key
  is reported at startup and can be installed with `/upm update` (UltiKits/UltiTools-Reborn#474).
- `plugin.yml` 现在声明 `identify-string: ultisidebar`，即本模块在 UltiCloud 模块目录中的条目键。框架的更新检查和
  `/upm update` 会跳过未声明该键的模块，因此本模块现在会参与两者：带有同一键的更高发布版本会在启动时提示，
  并可用 `/upm update` 安装（UltiKits/UltiTools-Reborn#474）。

- `lines: []` (or `lines: ~`) in `config/sidebar.yml`, and a `lines` value that is not a list (`''`, a word, a map), now runs the
  shipped 12 lines. The setting is declared `@NotEmpty`, and on UltiTools 6.3.0 the framework treats such a value as unusable: the
  sidebar runs on the shipped lines and the framework logs one WARNING naming `lines`, the value as written and that default.
  The file is left exactly as you wrote it. Earlier versions (UltiTools 6.2.x, UltiSideBar 1.0.0) reset `[]` to the default
  with a warning and, for `~`, wrote the default into the file. The sidebar shows the shipped lines in the server's language,
  like any built-in text, and the module adds no second WARNING ("the module's changes to 'lines' were not written") at
  start or `/ul reload`, and no report of unsaved changes when the server stops (UltiKits/UltiSideBar#36).
- `config/sidebar.yml` 中的 `lines: []`（或 `lines: ~`），以及不是列表的 `lines` 值（`''`、一个词、一个映射），现在改用出厂的 12 行。
  该设置声明了 `@NotEmpty`，在 UltiTools 6.3.0 上框架把这类值视为不可用：侧边栏改用出厂行，框架记录一条 WARNING，写明 `lines`、
  你写下的值与该默认值。文件保持你写的原样。早期版本（UltiTools 6.2.x、UltiSideBar 1.0.0）会把 `[]` 重置为默认值并给出警告，
  `~` 则会把默认值写入文件。侧边栏按服务器语言显示出厂行（与其他内置文本相同），模块也不再在启动或 `/ul reload` 时额外记录
  一条“模块对 'lines' 的更改未写入”的 WARNING，服务器停止时也不再报告未保存的更改（UltiKits/UltiSideBar#36）。
- A `lines` list of more than 15 entries now refuses the module at load, naming the field, the count and the bounds
  (`field 'lines' size 16 is out of bounds [1, 15]`), and the file is left as written. Earlier versions (UltiTools 6.2.x)
  reset an over-long list to the default with a warning (UltiKits/UltiSideBar#31).
- 超过 15 条的 `lines` 列表现在会在加载时拒绝本模块，并指出字段、条数与上限（`field 'lines' size 16 is out of bounds [1, 15]`），
  文件保持原样。早期版本（UltiTools 6.2.x）会把过长的列表重置为默认值并给出警告（UltiKits/UltiSideBar#31）。

- The sidebar's title and lines settings in `config/sidebar.yml` are written in the server's
  language when the module starts, and the file is what the sidebar shows (`title: '&6&lMy Server'`
  and English lines under `language: en`). A setting that is still built-in text — in any language,
  or a default an earlier version shipped — follows `language`: it is rewritten when the module starts
  or after `/ul reload`. An edited title and custom lines are kept, with one exception: even in an
  edited `lines` list, entries matching the complete old default `&e世界: &f%world_name%` or
  `&f%server_time_hh:mm:ss%` are still migrated to `&e世界: &f%player_world%` or
  `&f%server_time_HH:mm:ss%`, respectively, and the result is saved. Other lines are left unchanged
  by this migration. To keep a built-in text but stop it following
  `language`, change at least one character (UltiKits/UltiSideBar#24). The text written is this module's built-in text: edit these settings in `config/sidebar.yml`; an edit of
  the extracted language file does not change them (earlier versions never read them from the
  language file either).
- The console warnings for a missing PlaceholderAPI and for a `sidebar.yml` that cannot be saved now
  follow the `language` setting.
- `config/sidebar.yml` 中的侧边栏标题与内容行设置在模块启动时按服务器语言写入，文件内容即侧边栏显示的内容
  （`language: en` 下为 `title: '&6&lMy Server'` 与英文内容行）。仍为内置文本（任一语言的内置文本，或旧版本的
  出厂默认值）的设置会跟随 `language`：模块启动或执行 `/ul reload` 后改写为当前语言的文本。你改过的标题和自定义行会保留，
  但有一个例外：即使 `lines` 列表已经编辑过，其中完整匹配旧默认行 `&e世界: &f%world_name%` 或
  `&f%server_time_hh:mm:ss%` 的条目仍会分别迁移为 `&e世界: &f%player_world%` 或
  `&f%server_time_HH:mm:ss%`，并保存结果。此次迁移不会改动其他行。
  若想保留内置文本又不让它跟随语言，请至少改动一个字符（UltiKits/UltiSideBar#24）。写入的是本模块的内置文本：请在 `config/sidebar.yml` 中修改这些设置；修改已解压的语言文件不会改变它们（旧版本同样从不从语言文件读取它们）。
- 缺少 PlaceholderAPI 以及 `sidebar.yml` 无法保存时的控制台警告现在跟随 `language` 设置。

### Fixed

- The comments above the keys of `config/sidebar.yml` now come from the module's language files: a
  server set to `language: en` writes English comments on a fresh install (earlier versions wrote
  Chinese-only comments in every language). The comments the framework wrote on these six keys, the Chinese
  ones earlier versions wrote included, switch to the server's language at the next start, and after you
  change `language` and run a bare `/ul reload`; values are untouched, and a comment you wrote yourself is kept as
  you wrote it (UltiKits/UltiTools-Reborn#611) (UltiKits/UltiSideBar#32).
- `config/sidebar.yml` 中各配置项上方的注释现在取自模块的语言文件：`language: en` 的服务器全新安装时写入英文注释
  （此前所有语言下都写入纯中文注释）。框架在这六项上写下的注释（包括旧版本写下的中文注释）会在下次启动时、以及你修改
  `language` 并执行不带参数的 `/ul reload` 后切换为服务器语言；配置值不变，你自己写的注释保持原样（UltiKits/UltiTools-Reborn#611）
  （UltiKits/UltiSideBar#32）。
- The sidebar now recovers when another plugin changes the scoreboard it shows: if another plugin
  unregisters the sidebar's objective, clears or takes its display slot, or resets its scores, the next
  refresh registers the objective again, puts it back in the slot and draws every line again. When the
  lines change, only the lines this module wrote earlier are reset; before, every entry of the board was
  reset on every objective, which also erased another plugin's below-name, player-list or sidebar scores
  on the same board (UltiKits/UltiSideBar#30).
- 其他插件改动侧边栏所用的计分板后，侧边栏现在会恢复：若其他插件注销了侧边栏的目标、清空或占用了其显示位置、
  或重置了分数，下一次刷新会重新注册目标、放回显示位置并重画所有内容行。内容变化时只重置本模块之前写入的行；
  此前会对计分板上的每个条目在所有目标上执行重置，同时清掉其他插件在同一计分板上的名字下方、玩家列表或侧边栏分数
  （UltiKits/UltiSideBar#30）。
- Two sidebar lines that differ only after their 40th character now both show; previously the second
  one replaced the first (UltiKits/UltiSideBar#17).
- The sidebar now yields to another plugin's private scoreboard (such as UltiEssentials' scoreboard):
  that board stays on screen, and this sidebar appears once the player returns to the main scoreboard.
  A sidebar on the main scoreboard (including one set with vanilla commands) is still replaced, as in
  earlier versions. `/sidebar on`
  and `/sidebar toggle` now say when another scoreboard keeps the slot (the choice is still saved), and
  `/sidebar off` no longer removes another plugin's sidebar. When UltiEssentials' sidebar is also
  enabled, one console line says so after start-up (UltiKits/UltiSideBar#26).
- 侧边栏现在会对其它插件的私有计分板（例如 UltiEssentials 的计分板）让路：该计分板保持显示，玩家回到主计分板后
  本侧边栏才显示。主计分板上的侧边栏（包括用原版命令设置的侧边栏）仍会被顶替，与以往版本一致。
  `/sidebar on` 与 `/sidebar toggle` 在另一个计分板占用该位置时会如实说明（选择仍会保存），
  `/sidebar off` 也不再移除其它插件的侧边栏。UltiEssentials 的侧边栏同时开启时，启动后控制台会有一行提示
  （UltiKits/UltiSideBar#26）。
- Name prefixes and other main-scoreboard teams (UltiEssentials name prefixes, vanilla `/team` teams,
  other plugins' teams) now show while the sidebar is on. The sidebar's own scoreboard now carries the
  server's main-scoreboard teams and follows their changes on every refresh; previously every player
  with the sidebar on saw no team prefix on anybody. A sidebar line that reads exactly like a team
  member's name keeps its own look rather than taking that team's prefix (UltiKits/UltiSideBar#27).
- 侧边栏开启时，名字前缀和主计分板上的其它队伍（UltiEssentials 的名字前缀、原版 `/team` 队伍、其它插件的队伍）
  现在都会显示：侧边栏自己的计分板会带上服务器主计分板的队伍，并在每次刷新时跟随其变化；此前开着侧边栏的
  玩家看不到任何人的队伍前缀。与某个队伍成员名字完全相同的侧边栏行保持原样，不会带上该队伍的前缀（UltiKits/UltiSideBar#27）。
- 只在第 40 个字符之后才不同的两行侧边栏内容现在都会显示；此前第二行会顶替第一行（UltiKits/UltiSideBar#17）。
- With `default-enabled: false`, reloading (`/sidebar reload`, `/ul reload UltiSideBar`) now keeps the
  sidebar of an online player who turned it on themselves; previously the reload removed it and did not
  bring it back. `default-enabled` now applies only to a player with no stored choice
  (UltiKits/UltiSideBar#20).
- 在 `default-enabled: false` 时，重载（`/sidebar reload`、`/ul reload UltiSideBar`）现在会保留自己开启了侧边栏的在线
  玩家的侧边栏；此前重载会移除它且不再恢复。`default-enabled` 现在只作用于没有保存过选择的玩家（UltiKits/UltiSideBar#20）。
- Reloading this module (`/ul reload UltiSideBar` or `/sidebar reload`) now also refreshes its
  language catalogue, which the module's own reload override skipped; configuration is still
  reloaded exactly once, now by the framework instead of by the module. Unloading it with
  `/upm uninstall UltiSideBar` still runs the module's own sidebar shutdown first; afterwards the
  module's commands are now really removed and its listeners stop firing, where previously both
  stayed active until the server restarted (UltiKits/UltiSideBar#16).
- 重载本模块（`/ul reload UltiSideBar` 或 `/sidebar reload`）现在还会刷新其语言目录——此前本模块自身的重载
  覆盖方法跳过了这一步；配置仍然只重载一次，只是改由框架而非模块执行。通过 `/upm uninstall UltiSideBar`
  卸载本模块时仍会先执行本模块自身的侧边栏关闭；之后本模块的命令现在会被真正移除，其监听器也不再触发，
  此前两者都会保持生效，直到服务器重启（UltiKits/UltiSideBar#16）。
