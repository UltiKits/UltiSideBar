# UltiSideBar — Feature Inventory

This document catalogues every operator- or player-visible function, command, content item and
configuration key in this repository, as read directly from source. It is an internal reference
for UAT execution and issue reconciliation — the public description of these features lives on
<https://doc.ultikits.com/>. Update this file in the same pull request as any feature change.

## Conventions

- **ID grammar:** `<repo-slug>.<area>.<action>`, dot-separated, every segment lowercase ASCII
  drawn from `[a-z0-9-]`. `<repo-slug>` is the repository name lowercased with no separators —
  `ultisidebar` here. `<area>` is the feature section's slug. `<action>` is the verb. A `config`
  row is the one shape that exceeds three segments and is exempt from the lowercase-ASCII rule for
  its key-path suffix: `<repo-slug>.config.<file-stem>.<yml key path>`, the key path keeping its
  own dots and its own casing verbatim from the yml file — a config ID is a citation of the key,
  not a re-derived slug. An ID changes only when the feature's identity changes, never on
  rewording. IDs are unique within a repository.
- **Kind**, exactly these eight values: `command`, `config`, `event`, `gui`, `scheduled`,
  `placeholder`, `persistence`, `gate`. The
  [reconciliation table](#reconciliation-command-family) shows how to check each Kind in the
  source. The two `ultisidebar.lifecycle.*` `event` rows under `## Lifecycle Hooks` describe
  framework-invoked hooks and are outside the handler count.
  This module has no `gui` rows (no GUI page class — a Bukkit scoreboard sidebar is not an
  inventory), no `scheduled` rows (periodic refresh uses an entity `Scheduler` task, not an
  `@Scheduled` annotation; the cadence is documented in `update-interval`), no
  `placeholder` rows (it consumes PlaceholderAPI variables via `PlaceholderAPI#setPlaceholders`
  inside a player's configured sidebar lines, it does not register its own expansion), and no
  `gate` rows (0 `@ConditionalOnConfig` sites) — all four Kinds stay in the vocabulary for
  cross-repository consistency even though none appears below.
- **Tier**, exactly three: `player`, `admin`, `internal`. Judged from what the feature is for, not
  from whether it carries a permission string — every command below carries one.
- **Manual**, exactly three: `detailed`, `brief`, `none`.
- **Target**, exactly four: `player`, `console`, `both`, or `n/a` — the first three read straight
  off `@CmdTarget` for a `command` row; it is a property, not a tier. `n/a` is for every other Kind
  (`config`, `event`, `persistence`) — the concept of "who this targets" does not apply to a config
  key or a background cleanup task the way it applies to a command.
- **Permission:** the literal node string, `none`, or `n/a`, each optionally suffixed with the
  literal text `(requireOp=true)` when the row's class-level `@CmdExecutor` carries that flag.
  This module's one `@CmdExecutor(permission = "ultisidebar.toggle")` sets no `requireOp`, so no
  row below carries that suffix. **Repository extension of the suffix grammar (shared with
  `Modules/UltiMenu/FEATURES.md`, which documents the same framework mechanism for a
  hand-written, non-framework-validated second check):** `ultisidebar.sidebar.reload` is gated by
  TWO permission checks in the Brigadier tree: the `ultisidebar.toggle` root permission AND the
  `ultisidebar.admin` permission on the `reload` literal. The Permission cell states both,
  connected by ` + `: `ultisidebar.toggle + ultisidebar.admin`.
  `n/a` is for every Kind that is not `command`.
- **Source:** `ClassName#member` — the class and member that actually reads or applies the
  feature — for every Kind, `config` included.
- **Row order:** by section, then by ID ascending within the section.
- **No manual prose:** no troubleshooting column, no explanatory paragraphs, no draft page text. A
  hazard noticed while reading becomes a negative checklist row or a filed issue, not a note here,
  except where a feature's actual runtime behaviour genuinely diverges from what it appears to do —
  that fact is itself part of "what the feature does" and is stated here as a plain, sourced
  observation, with the filed issue number, never as advice on how to fix it.
- **Localized factory layout:** the built-in title and rows use `messages/en.yml` and `messages/zh.yml`.
  With `language: auto` each player sees their own language. Historical unmodified factory values
  also use those messages; custom values are kept, and the module never saves translated layouts.

### Reconciliation command family

The canonical form for counting an annotation site across this repository's real sources:

```bash
find <repo-root> -path '*/src/main/java/*' -name '*.java' -not -path '*/target/*' \
  -not -path '*/.worktrees/*' -print0 | xargs -0 grep -nE '^[[:space:]]*@AnnotationName\b' | wc -l
```

This module is a single-root, single-file-per-class Maven project (no worktree directory,
no javadoc/string-literal false positive found for any
annotation kind measured below), so none of the three traps this command family defeats
(multi-root layout, git worktrees, javadoc/string mentions) actually changes any count for this
repository — the same robust command is still used, because it must work unmodified across all 18
repositories.

Run the command above from the repository root with `.` for `<repo-root>` and the annotation
name without its leading `@` for `AnnotationName`. Use `CmdMapping` to count `@CmdMapping` methods.

| Kind | Source check |
|---|---|
| `command` | Count `@CmdMapping` methods. |
| `config` | Count the six keys with `@ConfigEntry`. The layout and comment rows describe those keys. |
| `event` | Count 1 `@EventListener` class and 4 `@EventHandler` methods. Sidebar Lifecycle Events lists 5 feature rows because world changes account for two rows. |
| `gui` | No GUI page classes. |
| `scheduled` | Count `@Scheduled` methods. |
| `placeholder` | No PlaceholderAPI expansions registered. |
| `persistence` | Count `@Table` classes. |
| `gate` | Count `@ConditionalOnConfig` sites. |

**Positive control:** the line-start form returns `@CmdExecutor` = 1, `@CmdMapping` = 5,
`@EventListener` = 1 (class), `@EventHandler` = 4 (handler methods), `@Scheduled` = 0,
`@ConditionalOnConfig` = 0, `@ConfigEntity` = 1 (class), `@ConfigEntry` = 6, `@Table` = 1 —
confirmed by reading the source directly: 5 `@CmdMapping` sites on `SideBarCommand#toggle`,
`SideBarCommand#on`, `SideBarCommand#off`, `SideBarCommand#reload` and `SideBarCommand#help`
(empty format, bare command); 4 `@EventHandler` sites on `SideBarListener#onPlayerJoin`,
`SideBarListener#onPlayerQuit`, `SideBarListener#onPlayerRespawn` and
`SideBarListener#onWorldChange`; 6 `@ConfigEntry` sites on
`SideBarConfig#enabled`, `SideBarConfig#title`, `SideBarConfig#updateInterval`, `SideBarConfig#lines`,
`SideBarConfig#worldBlacklist` and `SideBarConfig#defaultEnabled`; and 1 `@Table` site on
`SideBarPreference`, not by trusting the count alone. This document's command-row count
matches the `@CmdMapping` annotation-site count exactly (5 against 5); its event-row count is 5
against 4 handler methods, because `onWorldChange` implements two independently observable
behaviours (see `## Sidebar Lifecycle Events` below), with the reason stated once here and in the
reconciliation table.
The two further `event`-Kind rows under `## Lifecycle Hooks` are not `@EventHandler` sites and are
not counted against that line: they are the framework-invoked `UltiSideBar#onReload()`/
`#onUnregister()` lifecycle hooks, catalogued as `event` because the framework, not a player command
or config read, triggers them.

## Sidebar Commands

`SideBarCommand` uses UltiTools' Brigadier registration. Its aliases are `sidebar` and `sb`, the
root permission is `ultisidebar.toggle`, and the description key is `sidebar.command.description`.
Automatic display does not check permissions. The unregistered root node defaults to OP. Grant it explicitly for non-OP players to change their preference.
Bare `/sidebar` and `/sidebar help` display the same help; only admins see the `reload` entry.

| ID | Feature | Kind | How to reach | Permission | Target | Tier | Manual | Source |
|---|---|---|---|---|---|---|---|---|
| ultisidebar.sidebar.toggle | Toggle the sender's own sidebar scoreboard on or off, based on its session preference or current default (see `ultisidebar.sidebar.preference-persistence`), console refused before this method runs (`@CmdTarget(PLAYER)` on this mapping). When enabling, the server and world restrictions described for `/sidebar on` also apply. Turning it on while another plugin's scoreboard holds the slot saves the choice and replies `sidebar.toggle.on_occupied` instead of `sidebar.toggle.on` (see `ultisidebar.compat.sidebar-yield`) | command | `/sidebar toggle` (alias `/sb toggle`) | ultisidebar.toggle | player | player | brief | SideBarCommand#toggle |
| ultisidebar.sidebar.on | If disabled server-wide, report that restriction without saving or displaying anything. In a blocked world, save the choice and report that the sidebar is hidden. Otherwise explicitly enable the sender's sidebar scoreboard; unlike `Modules/UltiEssentials`'s equivalent `/scoreboard on`, this method has NO "already enabled" branch — running it while already on keeps the same scoreboard object, refreshes it and sends the same success message again, it is not a no-op with a distinct message. While another plugin's scoreboard holds the slot, the choice is saved, that scoreboard stays on screen, and the reply is `sidebar.toggle.on_occupied` (`Your sidebar is on, but another scoreboard is showing right now; this sidebar appears when that one is turned off.`) — see `ultisidebar.compat.sidebar-yield` | command | `/sidebar on` | ultisidebar.toggle | player | player | brief | SideBarCommand#on |
| ultisidebar.sidebar.off | Explicitly disable the sender's sidebar scoreboard; like `.on`, has no "already disabled" branch — running it while already off sends the same success message again. The sender is returned to the server's main scoreboard only while this module's own board is on screen; another plugin's scoreboard is left where it is (see `ultisidebar.compat.sidebar-yield`) | command | `/sidebar off` | ultisidebar.toggle | player | player | brief | SideBarCommand#off |
| ultisidebar.sidebar.reload | Reload this module's configuration. `SideBarService#init` restarts periodic refresh for online players but defers initial display for pending joins. Their original task checks the current preference or default at tick 10. For other online players, `init()` restores the sidebar if their stored preference is enabled or, without a preference, `default-enabled` is `true` (`UltiKits/UltiSideBar#20`, fixed; see `ultisidebar.config.sidebar.default-enabled`'s own row). Also gated by TWO permission checks — see this row's own Permission cell for the mechanism split. Delegates to `UltiToolsPlugin#reloadSelf()`, a `final` framework template method as of UltiTools 6.3.0 (`UltiKits/UltiSideBar#16`): it reloads this module's configuration (once — this module no longer reloads it itself), re-creates the language catalogue from this module's language files, reports `@ConditionalOnConfig` drift, calls this module's `onReload()` hook (see `ultisidebar.lifecycle.reload`), and only then logs the framework's own `Module 'UltiSideBar' reloaded.` line. A change to the framework's `language` SETTING in `plugins/UltiTools/config.yml` is NOT picked up by this path — the catalogue is rebuilt for the language code read from the framework's cached `config.yml`, which only a bare `/ul reload` or a restart re-reads (`UltiKits/UltiTools-Reborn#502`, filed, not fixed here). Each reload leaves one configuration change listener on `SideBarConfig`. `SideBarService#resetSidebars` removes the old listener before `init()` registers its replacement (`UltiKits/UltiSideBar#21`, fixed; earlier versions added one more per reload, so each later reload rebuilt every enabled online sidebar once per accumulated listener) | command | `/sidebar reload` | ultisidebar.toggle + ultisidebar.admin | both | admin | detailed | SideBarCommand#reload |
| ultisidebar.sidebar.help | Print the command's own help lines (title, toggle, on, off — plus reload, only if the sender holds `ultisidebar.admin`); reachable both as the bare `/sidebar` (a real, empty-format `@CmdMapping`) and as `/sidebar help` (the framework's own literal-`help` short-circuit, routed to the identical method) | command | `/sidebar` (bare) or `/sidebar help` | ultisidebar.toggle | both | player | brief | SideBarCommand#help |

## Sidebar Lifecycle Events

`SideBarListener` — one `@EventListener` class with 4 `@EventHandler` methods, each delegating
straight to `SideBarService`. `onWorldChange` implements two independently observable behaviours
(hiding the sidebar on entering a blacklisted world, and re-showing it on leaving one), catalogued
as two rows — the reason the reconciliation table's `@EventListener` handler-method line reads 5
rows against 4 methods.

Periodic refresh cannot show a joining player's sidebar before the ten-tick join delay
expires. The refresh schedule stays aligned with the server's existing interval.

| ID | Feature | Kind | How to reach | Permission | Target | Tier | Manual | Source |
|---|---|---|---|---|---|---|---|---|
| ultisidebar.sidebar.auto-enable-on-join | 10 ticks (0.5s) after a player joins, auto-enable their sidebar IF their persisted preference (or, absent one, `default-enabled`) says enabled. A cross-world teleport before the join listener keeps the same ten-tick delay. Automatic display on join, initialization, configuration refresh and world change never writes a preference. The delayed callback re-checks the current choice and `player.isOnline()` and does nothing for a player who quit during the 10-tick delay, so it leaves no `playerScoreboards`/`contentCache` entry for an offline player (`UltiKits/UltiSideBar#19`, fixed; earlier versions enabled the sidebar unconditionally and left that entry behind). If the ten ticks expire while the player is on the death screen, the sidebar appears on respawn instead (`UltiKits/UltiSideBar#82`, fixed) | event | join the server with an enabled persisted preference, or no preference and `default-enabled: true` (the shipped default) | n/a | n/a | player | detailed | SideBarListener#onPlayerJoin, SideBarService#onPlayerJoin, SideBarService#onPlayerRespawn |
| ultisidebar.sidebar.cache-cleanup-on-quit | On quit, remove the player's in-memory scoreboard object, content cache and cached preference — this does NOT touch the persisted enabled/disabled preference row, only in-memory state; the DB preference from `ultisidebar.sidebar.preference-persistence` is what a later rejoin reads | event | quit the server with an active sidebar | n/a | n/a | internal | none | SideBarListener#onPlayerQuit, SideBarService#onPlayerQuit |
| ultisidebar.sidebar.world-blacklist-hide | Entering a world named in `world-blacklist` removes the visible sidebar immediately, regardless of the player's persisted enabled/disabled preference (the preference itself is untouched — this is a display-only hide, like `.cache-cleanup-on-quit`) | event | change into a world listed in `world-blacklist` (shipped default: `world_event`) while the sidebar is currently visible | n/a | n/a | player | brief | SideBarListener#onWorldChange, SideBarService#onWorldChange |
| ultisidebar.sidebar.world-blacklist-show | Leaving a blacklisted world for a non-blacklisted one re-shows the sidebar, IF the player's sidebar is otherwise enabled (config `enabled: true`, preference or inherited default enabled) and it is not already being displayed | event | change from a world listed in `world-blacklist` into one that is not, with an otherwise-enabled sidebar | n/a | n/a | player | brief | SideBarListener#onWorldChange, SideBarService#onWorldChange |
| ultisidebar.sidebar.refresh-across-respawn-and-dimension | A visible sidebar keeps refreshing at `update-interval` after the player respawns or enters another non-blacklisted dimension; the player does not need to enable it again. | event | respawn after dying or enter a non-blacklisted dimension with the sidebar enabled | n/a | n/a | player | detailed | SideBarService#startRefresh |

World changes and configuration refreshes, including module reloads, leave initial display to the original join task.

## Persistence

| ID | Feature | Kind | How to reach | Permission | Target | Tier | Manual | Source |
|---|---|---|---|---|---|---|---|---|
| ultisidebar.sidebar.preference-persistence | A player's sidebar enabled/disabled preference (set via `/sidebar toggle`/`on`/`off`) survives a server restart — backed by `SideBarPreference` (`@Table("sidebar_preferences")`) through the framework's own `DataOperator`, written synchronously at the moment of the toggle, not deferred to shutdown. Explicit on, off and toggle commands supersede pending join display. Refreshes use the session preference and current configuration. An unavailable preference suppresses automatic display. While refresh is active, a failed read retries separately after 100 ticks, doubling the delay up to 1200 ticks. A retry that comes due on the death screen is made on respawn instead. Quit and shutdown cancel pending work. Rejoining or reloading the module picks up changes visible to the data operator. The JSON operator may retain cached data after direct file edits. If duplicate rows ever exist for one player (e.g. from an external data-store edit), the service deterministically picks the row with the lexicographically-smallest entity id as canonical, rather than depending on undefined query-result ordering | persistence | run `/sidebar off`, restart the server, run `/sidebar toggle` | n/a | n/a | player | brief | SideBarService#prefersSidebar, SideBarService#setSidebarEnabledInDatabase, SideBarService#selectCanonicalPreference, SideBarPreference |

## Lifecycle Hooks

The framework invokes the module's `onReload()` and `onUnregister()` hooks. In 7.x `/upm uninstall`
queues removal for the next start; it does not unregister or disable the running module immediately.

| ID | Feature | Kind | How to reach | Permission | Target | Tier | Manual | Source |
|---|---|---|---|---|---|---|---|---|
| ultisidebar.lifecycle.reload | Re-read configuration, rebuild active sidebars using the stored preferences and log the localized reload message. | event | `/ul reload UltiSideBar` or `/sidebar reload` | n/a | n/a | admin | detailed | UltiSideBar#onReload, SideBarService#reload |
| ultisidebar.lifecycle.unload | Cancel pending join and refresh tasks, remove owned sidebars, and log the localized shutdown message. A queued removal leaves the module usable until normal shutdown, and the module is absent on the next start. | event | Server shutdown; queue removal with `/upm uninstall UltiSideBar` before shutdown | n/a | n/a | admin | brief | UltiSideBar#onUnregister, SideBarService#shutdown |

## Configuration

`@ConfigEntity("config/sidebar.yml")` binds six fields. Layout recognition and generated comments
are behaviors of the file, not additional keys.

| ID | Feature | Kind | How to reach | Permission | Target | Tier | Manual | Source |
|---|---|---|---|---|---|---|---|---|
| ultisidebar.config.sidebar.enabled | Master feature switch. When false, the module does not show sidebars regardless of stored preference. | config | `enabled` (default `true`) | n/a | n/a | admin | brief | SideBarConfig#enabled, SideBarService#enableSidebarWithResult |
| ultisidebar.config.sidebar.title | Scoreboard title; custom text keeps `&` colors and is passed through PlaceholderAPI, not `{player}` replacement. At most 32 characters; a longer title, or one made only of ASCII spaces, is rejected at load. An empty string (`''`), like `null`, uses the built-in title. A factory title is localized for the viewer. | config | `title` | n/a | n/a | admin | detailed | SideBarConfig#title, SideBarService#renderTitle |
| ultisidebar.config.sidebar.update-interval | Ticks between refreshes, validated at 1–1200. Refreshes run on a player entity task and retain the common refresh cadence. | config | `update-interval` (default `20`) | n/a | n/a | admin | detailed | SideBarConfig#updateInterval, SideBarService#startRefresh |
| ultisidebar.config.sidebar.lines | Ordered rows, with `&` colors and PlaceholderAPI variables. More than 15 lines is rejected at load. An explicit empty list keeps its warning and falls back to the localized built-in rows without saving them. | config | `lines` | n/a | n/a | admin | detailed | SideBarConfig#lines, SideBarService#renderLines |
| ultisidebar.config.sidebar.localized-layout | A null (the fresh-file default), missing or known factory title and list, and an empty-string title, localize independently for each player. Matching is exact, including the complete ordered lines list. The factory render uses the corrected `%player_world%` and `%server_time_HH:mm:ss%` tokens; a custom list is never partially migrated. Module code does not save layout values. | config | `title` and `lines` | n/a | n/a | admin | detailed | SideBarConfig#hasBuiltInTitle, SideBarConfig#hasBuiltInLines, SideBarService#renderLines |
| ultisidebar.config.sidebar.comments | UltiTools reads the six `sidebar.config.comment.*` messages for generated comments, in `fallback-language`. It may update its generated comments or fill missing keys without changing custom layout values. | config | Six `@ConfigEntry` keys | n/a | n/a | admin | none | SideBarConfig |
| ultisidebar.config.sidebar.world-blacklist | World names in which the sidebar is force-hidden regardless of the player's persisted preference (see `ultisidebar.sidebar.world-blacklist-hide`/`.world-blacklist-show`) | config | `config/sidebar.yml: world-blacklist (default: a single-entry list ["world_event"])` | n/a | n/a | admin | brief | SideBarConfig#worldBlacklist, SideBarService#enableSidebarWithResult, SideBarService#onWorldChange |
| ultisidebar.config.sidebar.default-enabled | A configuration-only reload removes this module’s board when the player no longer qualifies and leaves other plugins’ boards alone. This key sets the sidebar-enabled state assumed for a player with no explicit preference (their very first join, or after the data operator reports their row missing), consulted by `prefersSidebar`. Once a player has a stored preference, this key has no further effect on them: `SideBarService#init`'s online-player refresh loop (run at plugin enable AND on every `/sidebar reload`) defers pending joins until their original deadline and restores other eligible players when `prefersSidebar(...)` holds, so with `default-enabled: false` a reload keeps the sidebar of an online player with an explicitly-enabled preference (`UltiKits/UltiSideBar#20`, fixed; earlier versions also required `default-enabled: true` here and removed that player's sidebar on reload) | config | `config/sidebar.yml: default-enabled (default: true)` | n/a | n/a | admin | detailed | SideBarConfig#defaultEnabled, SideBarService#prefersSidebar, SideBarService#init |

## Compatibility with other scoreboards

A player views exactly one scoreboard at a time, and team prefixes, suffixes, colours and name-tag
options come from the scoreboard the player is viewing. This module shows its sidebar on a private
per-player scoreboard, so the rows below state how it treats the server's main scoreboard and another
module's sidebar (maintainer decision 2026-09-27). They are behaviours of `SideBarService`, not
annotation sites, and are outside the [annotation counts](#reconciliation-command-family).

| ID | Feature | Kind | How to reach | Permission | Target | Tier | Manual | Source |
|---|---|---|---|---|---|---|---|---|
| ultisidebar.compat.sidebar-yield | The sidebar slot goes to whichever sidebar a player sees first. This module shows its board only while the player views the server's main scoreboard or this module's own board: while another plugin's scoreboard (UltiEssentials' sidebar, for example) is on screen, this module leaves it on screen. Only an explicit `/sidebar on` or a `/sidebar toggle` that enables the sidebar saves an enabled preference. Automatic display attempts on join, world change and reload never write a preference. The refresh task (`update-interval`) shows this sidebar as soon as the player is back on the main scoreboard. Removing the sidebar (`/sidebar off`, a blacklisted world, reload, unload) returns the player to the main scoreboard only while this module's own board is on screen. One console line, `sidebar_log_other_sidebar`, is logged on the first server tick after start-up when this module's `enabled` and UltiEssentials' `features.scoreboard.enabled` are both true (`UltiKits/UltiSideBar#26`, fixed; earlier versions replaced whatever board the player had and reset the player to the main scoreboard unconditionally, so the last module to assign won). A sidebar shown on the server's main scoreboard (set with vanilla `/scoreboard objectives setdisplay sidebar …`, or drawn there by another plugin) counts as a free slot: this module's sidebar replaces it for every player who has the sidebar on, as every earlier version did (maintainer decision 2026-09-27, UltiKits/UltiSideBar#29). The private scoreboard this module assigns to a player belongs to this module alone (maintainer decision 2026-09-27, UltiKits/UltiEssentials#65). Another plugin must not write onto it: registering its own objective under this module's objective name (`sidebar`), or putting a player into its own team on that board, is not supported, and the module may overwrite or undo it. The module restores its own display there if another plugin changes it (a removed objective, a cleared or taken sidebar slot, reset lines), and changes only what it created on that board: its sidebar objective and the teams and objectives it copied from the main scoreboard. | event | show or remove the sidebar while another plugin's scoreboard is on screen; server start-up | n/a | n/a | player | brief | SideBarService#isSlotTakenByAnother, SideBarService#showSidebar, SideBarService#removeSidebar, SideBarService#scheduleOtherSidebarNotice, SideBarCommand#on, SideBarCommand#toggle |
| ultisidebar.compat.ultiessentials-prefix-visible | Every team on the server's main scoreboard — UltiEssentials name prefixes (`features.nameprefix`), vanilla `/team` teams, other plugins' teams — is copied onto the player's private sidebar scoreboard when the sidebar is shown and again on every refresh: display name, prefix, suffix, colour, friendly-fire and see-invisible flags, the three team options, and members. The copy is a diff (an unchanged team costs no write), and a copied team that no longer exists on the main scoreboard is removed from the private one; a team another plugin put on the private board itself stays, even under a copied team's name. A player with the sidebar on therefore sees the same prefixes as a player without it. A sidebar line whose text equals a team member's entry (a `%player_name%` line, for example) is given a distinct entry showing the same text, so the copied team's prefix, suffix and colour do not format the sidebar row (`UltiKits/UltiSideBar#27`, fixed; earlier versions showed no team prefix to a player whose sidebar was on) | event | show the sidebar (`/sidebar on`, join, world change, reload), then every refresh (`update-interval`) | n/a | n/a | player | brief | SideBarService#mirrorMainBoard, MainTeamMirror#mirror |
| ultisidebar.compat.main-displays | While the sidebar is on, below-name and player-list displays follow the main scoreboard. Each refresh copies changes to titles, render types, objective and per-score number formats, and scores, including zero scores, and removes cleared scores and displays. | event | Show the sidebar, then every refresh (`update-interval`) | n/a | n/a | player | brief | SideBarService#mirrorMainBoard, MainBoardMirror#mirror |
| ultisidebar.compat.board-recovery | Another plugin can change a player's private sidebar scoreboard while the player views it, and every refresh (`update-interval`) puts back what the sidebar needs: the `sidebar` objective is registered again when another plugin unregistered it (every line is then drawn again), the objective is put back in the sidebar slot when the slot was cleared or given to another objective, and every line is written again when a score of a line last written is missing. Only the lines the module wrote itself are reset when the lines change, per score of its own objective (`Score#resetScore`), never `Scoreboard#resetScores`, which clears an entry on every objective; so another plugin's objectives and scores on the same board stay. While the objective holds the slot and every line keeps its score, a refresh writes no score and does not set the slot (`UltiKits/UltiSideBar#30`, fixed; earlier versions returned when the objective was gone, set the slot only when the board was created, rewrote lines only when their text changed, and reset every entry of the board on a change). No vanilla command reaches a player's private board, so the behaviour is proven by `SideBarServiceBoardRecoveryTest` against a stateful board, not by a real-server row | event | every refresh (`update-interval`) while another plugin changes the player's sidebar board | n/a | n/a | player | none | SideBarService#updateSidebar, SideBarService#resetStaleScores |
