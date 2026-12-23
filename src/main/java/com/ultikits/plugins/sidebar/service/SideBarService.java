package com.ultikits.plugins.sidebar.service;

import com.ultikits.plugins.sidebar.config.LegacyConfigText;
import com.ultikits.plugins.sidebar.config.SideBarConfig;
import com.ultikits.plugins.sidebar.data.SideBarPreference;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.Service;
import com.ultikits.ultitools.exceptions.DataAccessException;
import com.ultikits.ultitools.interfaces.ConfigChangeListener;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskHandle;
import com.ultikits.ultitools.scheduling.TaskState;
import com.ultikits.ultitools.scheduling.Ticks;
import com.ultikits.ultitools.text.Messages;

import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing player sidebars.
 * <p>
 * The private scoreboard this service assigns to a player belongs to this service alone (maintainer
 * decision 2026-09-27, UltiKits/UltiEssentials#65): another plugin writing onto it - an objective of its
 * own named {@code sidebar}, or a player placed in its own team on that board - is outside the contract
 * and may be overwritten; the service changes only what it created there. A sidebar shown on the server's
 * main scoreboard counts as a free slot and is replaced, as in every earlier version (maintainer decision
 * 2026-09-27, UltiKits/UltiSideBar#29).
 *
 * @author wisdomme
 * @version 1.0.0
 */
@Service
public class SideBarService {
    
    @Autowired
    private UltiToolsPlugin plugin;

    @Autowired
    private SideBarConfig config;

    @Autowired
    private Scheduler scheduler;

    @Autowired
    private Messages messages;

    /** The module whose sidebar shares the player's sidebar slot with this one. */
    private static final String OTHER_SIDEBAR_MODULE = "UltiEssentials";

    /** That module's configuration file, relative to its module folder. */
    private static final String OTHER_SIDEBAR_CONFIG = "config/essentials.yml";

    /** That module's switch for its sidebar. */
    private static final String OTHER_SIDEBAR_KEY = "features.scoreboard.enabled";

    /** Longest entry text a scoreboard line keeps (the limit older clients enforce). */
    private static final int MAX_ENTRY_LENGTH = 40;

    /** The name of the one objective this service registers on each player's board. */
    private static final String OBJECTIVE_NAME = "sidebar";

    private static final List<String> DEFAULT_LINES = List.of(
            "sidebar.layout.welcome", "", "sidebar.layout.online", "sidebar.layout.world", "",
            "sidebar.layout.balance", "sidebar.layout.ping", "", "sidebar.layout.time_label",
            "sidebar.layout.time", "", "sidebar.layout.address");

    // Track player scoreboard state
    private final Map<UUID, Scoreboard> playerScoreboards = new ConcurrentHashMap<>();
    
    // Content cache for performance optimization (avoid unnecessary scoreboard updates)
    private final Map<UUID, List<String>> contentCache = new ConcurrentHashMap<>();

    private final Map<UUID, MainBoardMirror> boardMirrors = new ConcurrentHashMap<>();

    // Data operator for persistent storage
    private DataOperator<SideBarPreference> dataOperator;
    
    private static final int FIRST_RETRY_TICKS = 100;
    private static final int MAX_RETRY_TICKS = 1200;
    // No entry means unknown. An empty Optional means the player follows the current default.
    private final Map<UUID, Optional<Boolean>> preferences = new ConcurrentHashMap<>();
    private final Map<UUID, TaskHandle> refreshTasks = new HashMap<>();
    private final Map<UUID, TaskHandle> pendingJoins = new HashMap<>();
    private int refreshPeriodTicks;
    private int refreshStartTick;

    // The config change listener init() registered, removed again by shutdown()
    private ConfigChangeListener changeListener;

    // PlaceholderAPI availability
    private boolean placeholderApiAvailable = false;

    /**
     * Initialize the sidebar service.
     */
    public void init() {
        List<String> lines = config.getLines();
        if (lines != null && lines.isEmpty()) {
            plugin.getLogger().warn(logText("sidebar.log.empty_lines"));
        }

        // Initialize data operator for persistent storage
        dataOperator = plugin.getDataOperator(SideBarPreference.class);

        // Check PlaceholderAPI
        placeholderApiAvailable = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        if (!placeholderApiAvailable) {
            plugin.getLogger().warn(logText("sidebar.log.papi_missing"));
        }
        
        // Keep exactly one config change listener across reloads (UltiKits/UltiSideBar#21).
        if (changeListener != null) {
            config.removeChangeListener(changeListener);
        }
        changeListener = cfg -> {
            clearCache();
            refreshAllSidebars();
        };
        config.addChangeListener(changeListener);
        
        refreshPeriodTicks = config.isEnabled() ? config.getUpdateInterval() : 0;
        refreshStartTick = Bukkit.getCurrentTick();
        
        // Initialize for online players. The stored preference decides; default-enabled applies only
        // to a player with no stored preference, which prefersSidebar already encodes
        // (UltiKits/UltiSideBar#20).
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Refresh survives cancellation of a pending join and defers initial display itself.
            startRefresh(player);
            if (!pendingJoins.containsKey(player.getUniqueId()) && isSidebarEnabled(player)) {
                showSidebar(player);
            }
        }
    }
    
    /**
     * Shutdown the service.
     */
    public void shutdown() {
        pendingJoins.values().forEach(TaskHandle::cancel);
        pendingJoins.clear();
        resetSidebars();
    }

    private void resetSidebars() {
        refreshPeriodTicks = 0;
        refreshTasks.values().forEach(TaskHandle::cancel);
        refreshTasks.clear();

        if (changeListener != null) {
            config.removeChangeListener(changeListener);
            changeListener = null;
        }
        
        // Remove all scoreboards
        for (Player player : Bukkit.getOnlinePlayers()) {
            removeSidebar(player);
        }
        
        preferences.clear();
        playerScoreboards.clear();
        contentCache.clear();
        boardMirrors.clear();
    }
    
    /**
     * Reload configuration and refresh all sidebars.
     */
    public void reload() {
        // Keep each pending join on its original ten-tick deadline.
        resetSidebars();
        init();
    }
    
    /**
     * Clear content cache (called on config reload).
     */
    public void clearCache() {
        contentCache.clear();
    }
    
    /**
     * Refresh all online players' sidebars.
     */
    private void refreshAllSidebars() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            removeSidebar(player);
            if (!pendingJoins.containsKey(player.getUniqueId()) && isSidebarEnabled(player)) {
                showSidebar(player);
            }
        }
    }
    
    /**
     * Starts the entity-owned refresh on the established interval, even while another board holds the slot.
     */
    private void startRefresh(Player player) {
        if (refreshPeriodTicks == 0) {
            return;
        }

        long delay = 1L + Math.floorMod(refreshStartTick - Bukkit.getCurrentTick(), refreshPeriodTicks);
        refreshTasks.computeIfAbsent(player.getUniqueId(), ignored -> scheduler.entity(player).runRepeating(
                Ticks.of(delay), Ticks.of(refreshPeriodTicks), task -> refresh(player)));
    }

    private void restartRefresh(Player player) {
        cancel(refreshTasks.remove(player.getUniqueId()));
        startRefresh(player);
    }
    
    /**
     * Refreshes the sidebar for the player that owns the task.
     */
    private void refresh(Player player) {
        Optional<Boolean> preference = preferences.get(player.getUniqueId());
        if (preference == null || !config.isEnabled() || !isWorldAllowed(player)
                || !preference.orElseGet(config::isDefaultEnabled)) {
            return;
        }
        Scoreboard own = playerScoreboards.get(player.getUniqueId());
        if (own != null && own.equals(player.getScoreboard())) {
            mirrorMainBoard(player, own);
            updateSidebar(player);
        } else if (!pendingJoins.containsKey(player.getUniqueId())) {
            // A refresh can run on tick one. Leave initial display to the delayed join task.
            // Shows this sidebar once the slot is free again (another scoreboard was put away);
            // while another scoreboard holds it, showSidebar leaves that one on screen
            // (UltiKits/UltiSideBar#26).
            showSidebar(player);
        }
    }

    private void mirrorMainBoard(Player player, Scoreboard board) {
        if (board == null) {
            return;
        }
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager != null) {
            boardMirrors.computeIfAbsent(player.getUniqueId(), uuid -> new MainBoardMirror())
                    .mirror(manager.getMainScoreboard(), board);
        }
    }
    
    /**
     * Enable sidebar for player.
     */
    public void enableSidebar(Player player) {
        enableSidebarWithResult(player);
    }

    public enum SidebarResult {
        SHOWN, OCCUPIED, HIDDEN_IN_WORLD, SERVER_DISABLED, OFF
    }

    public SidebarResult enableSidebarWithResult(Player player) {
        if (!config.isEnabled()) {
            return SidebarResult.SERVER_DISABLED;
        }
        setSidebarEnabledInDatabase(player.getUniqueId(), true);
        // An explicit enable supersedes the delayed join, even after a reload.
        cancel(pendingJoins.remove(player.getUniqueId()));
        if (!isWorldAllowed(player)) {
            return SidebarResult.HIDDEN_IN_WORLD;
        }
        return showSidebar(player);
    }

    /**
     * Shows this module's sidebar board to the player, unless another scoreboard holds the slot.
     * <p>
     * The slot is free when the player views the server's main scoreboard or this module's own
     * board. When another plugin's scoreboard is on screen (UltiEssentials' sidebar, for example),
     * the first one shown keeps it and this method changes nothing; the update loop shows this
     * sidebar once the slot is free again (maintainer decision 2026-09-27, UltiKits/UltiSideBar#26).
     */
    private SidebarResult showSidebar(Player player) {
        if (isSlotTakenByAnother(player)) {
            return SidebarResult.OCCUPIED;
        }
        Scoreboard scoreboard = playerScoreboards.get(player.getUniqueId());
        if (scoreboard == null) {
            scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
            registerSidebarObjective(scoreboard, renderTitle(player));
            playerScoreboards.put(player.getUniqueId(), scoreboard);
            boardMirrors.remove(player.getUniqueId());
        }
        mirrorMainBoard(player, scoreboard);
        if (!scoreboard.equals(player.getScoreboard())) {
            player.setScoreboard(scoreboard);
        }

        updateSidebar(player);
        return SidebarResult.SHOWN;
    }

    /**
     * Whether another plugin's scoreboard holds the player's sidebar slot: the player views neither
     * the server's main scoreboard nor this module's own board.
     *
     * @param player the player
     * @return {@code true} if this module's sidebar yields to the scoreboard on screen
     */
    public boolean isSlotTakenByAnother(Player player) {
        Scoreboard current = player.getScoreboard();
        if (current == null || current.equals(playerScoreboards.get(player.getUniqueId()))) {
            return false;
        }
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        return manager == null || !current.equals(manager.getMainScoreboard());
    }
    
    /**
     * Disable sidebar for player.
     */
    public void disableSidebar(Player player) {
        cancel(pendingJoins.remove(player.getUniqueId()));
        setSidebarEnabledInDatabase(player.getUniqueId(), false);
        removeSidebar(player);
    }
    
    /**
     * Remove sidebar from player.
     */
    public void removeSidebar(Player player) {
        Scoreboard own = playerScoreboards.remove(player.getUniqueId());
        contentCache.remove(player.getUniqueId());
        boardMirrors.remove(player.getUniqueId());
        
        // Return the player to the main scoreboard only while this module's board is on screen:
        // another plugin's scoreboard stays where it is (UltiKits/UltiSideBar#26).
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager != null && own != null && own.equals(player.getScoreboard())) {
            player.setScoreboard(manager.getMainScoreboard());
        }
    }
    
    /**
     * Check if sidebar is enabled for player.
     */
    public boolean isSidebarEnabled(Player player) {
        return config.isEnabled() && loadForDisplay(player, FIRST_RETRY_TICKS) && isWorldAllowed(player);
    }

    private boolean isWorldAllowed(Player player) {
        return !config.getWorldBlacklist().contains(player.getWorld().getName());
    }

    private boolean loadForDisplay(Player player, int retryTicks) {
        UUID id = player.getUniqueId();
        try {
            return prefersSidebar(id);
        } catch (DataAccessException failure) {
            plugin.getLogger().warn(failure.getMessage());
            if (refreshPeriodTicks > 0) {
                pendingJoins.computeIfAbsent(id, ignored -> scheduler.entity(player).runLater(Ticks.of(retryTicks), () -> {
                    pendingJoins.remove(id);
                    if (player.isOnline() && config.isEnabled() && !preferences.containsKey(id)) {
                        loadForDisplay(player, Math.min(retryTicks * 2, MAX_RETRY_TICKS));
                    }
                }));
            }
            return false;
        }
    }

    private boolean prefersSidebar(UUID playerUuid) {
        return preferences.computeIfAbsent(playerUuid, this::loadPreference)
                .orElseGet(config::isDefaultEnabled);
    }

    private Optional<Boolean> loadPreference(UUID playerUuid) {
        List<SideBarPreference> rows = dataOperator.query()
                .where("player_uuid")
                .eq(playerUuid.toString())
                .list();
        return Optional.ofNullable(selectCanonicalPreference(rows)).map(SideBarPreference::getEnabled);
    }

    /**
     * Select a deterministic row when duplicate preference rows exist for a player.
     * <p>
     * The ORM does not guarantee query order here, so using list order makes duplicate
     * rows first-row-wins and can flip sidebar state between reads. Prefer the stable
     * entity id as the canonical row without deleting or migrating duplicate rows.
     * </p>
     */
    private SideBarPreference selectCanonicalPreference(List<SideBarPreference> preferences) {
        return preferences.stream()
            .filter(Objects::nonNull)
            .min(Comparator.comparing(SideBarPreference::getId, Comparator.nullsLast(String::compareTo)))
            .orElse(null);
    }
    
    /**
     * Set sidebar enabled state in database.
     */
    private void setSidebarEnabledInDatabase(UUID playerUuid, boolean enabled) {
        List<SideBarPreference> existing = dataOperator.query()
            .where("player_uuid")
            .eq(playerUuid.toString())
            .list();

        if (existing.isEmpty()) {
            // Insert new record
            SideBarPreference pref = new SideBarPreference(playerUuid.toString(), enabled);
            dataOperator.insert(pref);
        } else {
            // Update the deterministic canonical row; do not delete or migrate duplicates.
            SideBarPreference pref = selectCanonicalPreference(existing);
            if (pref == null) {
                return;
            }
            dataOperator.update("enabled", enabled, pref.getId());
        }
        preferences.put(playerUuid, Optional.of(enabled));
    }
    
    /**
     * Toggle sidebar for player.
     * 
     * @return true if now enabled
     */
    public boolean toggleSidebar(Player player) {
        SidebarResult result = toggleSidebarWithResult(player);
        return result != SidebarResult.OFF && result != SidebarResult.SERVER_DISABLED;
    }

    public SidebarResult toggleSidebarWithResult(Player player) {
        if (prefersSidebar(player.getUniqueId())) {
            disableSidebar(player);
            return SidebarResult.OFF;
        }
        return enableSidebarWithResult(player);
    }

    /**
     * Update sidebar for player.
     * <p>
     * The player's board is this service's own, but another plugin can still change it while the player
     * views it. Every update therefore puts back what the sidebar needs and another plugin may have taken:
     * the objective (registered again when it is gone), its sidebar slot (restored when it was cleared or
     * given to another objective) and its scores (every line is written again when one of the lines last
     * written is missing). A change of the lines resets only the entries this service wrote itself, on its
     * own objective, never an entry of another objective on the board (UltiKits/UltiSideBar#30).
     */
    public void updateSidebar(Player player) {
        Scoreboard scoreboard = playerScoreboards.get(player.getUniqueId());
        if (scoreboard == null) {
            return;
        }

        Component title = renderTitle(player);
        List<String> previous = contentCache.get(player.getUniqueId());
        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        // Set when the board no longer shows the lines last written, so every line is drawn again.
        boolean redraw = false;
        // Set when the objective was registered in this update and so holds no score yet.
        boolean freshObjective = false;
        if (objective == null) {
            // Another plugin unregistered the objective. The new one starts empty, so the lines
            // remembered no longer describe what is shown.
            objective = registerSidebarObjective(scoreboard, title);
            redraw = true;
            freshObjective = true;
        }
        setDisplayName(objective, title);
        if (!freshObjective) {
            // The rest of what another plugin can change on this board: the sidebar slot (cleared, or
            // given to another objective) and the scores (reset).
            if (!objective.equals(scoreboard.getObjective(DisplaySlot.SIDEBAR))) {
                objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            }
            if (previous != null) {
                for (String entry : previous) {
                    if (!objective.getScore(entry).isScoreSet()) {
                        redraw = true;
                        break;
                    }
                }
            }
        }

        // Get lines
        List<String> lines = renderLines(player);
        if (lines == null || lines.isEmpty()) {
            return;
        }

        // Parse and build new content. Every entry of a team on this board counts as taken: a line
        // equal to one (a %player_name% line for a player in a prefixed team) would otherwise be that
        // team member's own entry, and the copied team's prefix, suffix and colour would format the
        // sidebar row. Such a line gets a distinct entry that shows the same text (UltiKits/UltiSideBar#27).
        List<String> newContent = new ArrayList<>();
        Set<String> usedEntries = new HashSet<>();
        for (Team team : scoreboard.getTeams()) {
            usedEntries.addAll(team.getEntries());
        }

        for (String line : lines) {
            String entry = LegacyConfigText.scoreEntry(parsePlaceholders(player, line));
            newContent.add(uniqueEntry(entry, usedEntries));
        }

        // Check if content changed (performance optimization)
        if (!redraw && newContent.equals(previous)) {
            return; // No change, every line still holds its score
        }

        // Update cache
        contentCache.put(player.getUniqueId(), new ArrayList<>(newContent));

        // Clear the entries this objective scored that are no longer shown. Only this objective's own
        // scores go: Scoreboard#resetScores(entry) would clear the entry on every objective of the board.
        if (!freshObjective) {
            resetStaleScores(scoreboard, objective, previous, newContent);
        }

        // Add new entries (reverse order for correct display)
        int score = newContent.size();
        for (String entry : newContent) {
            try {
                objective.getScore(entry).setScore(score--);
            } catch (Exception e) {
                // Ignore invalid entries
            }
        }
    }

    /**
     * Registers this service's objective on a board and puts it in the sidebar slot.
     */
    private Objective registerSidebarObjective(Scoreboard scoreboard, Component title) {
        Objective objective = scoreboard.registerNewObjective(OBJECTIVE_NAME, Criteria.DUMMY, title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        return objective;
    }

    private static void setDisplayName(Objective objective, Component title) {
        try {
            objective.displayName(title);
        } catch (Exception ignored) {
            // Ignore title too long errors
        }
    }

    private Component renderTitle(Player player) {
        String title = config.hasBuiltInTitle() ? renderLayoutText(player, "sidebar.layout.title") : config.getTitle();
        return LegacyConfigText.text(parsePlaceholders(player, title));
    }

    private List<String> renderLines(Player player) {
        if (!config.hasBuiltInLines()) {
            return config.getLines();
        }
        return DEFAULT_LINES.stream().map(key -> key.isEmpty() ? "" : renderLayoutText(player, key)).toList();
    }

    private String renderLayoutText(Player player, String key) {
        return LegacyComponentSerializer.legacyAmpersand().serialize(messages.render(messages.key(key), player));
    }

    /**
     * Resets, on this service's own objective only, the scores of the entries it wrote earlier and no
     * longer shows. Without a record of what was written (the cache was cleared), every entry of the
     * board that this objective holds a score for and that is no longer shown goes.
     */
    private void resetStaleScores(Scoreboard scoreboard, Objective objective, List<String> previous,
                                  List<String> shown) {
        Set<String> candidates = previous != null
                ? new LinkedHashSet<>(previous) : new LinkedHashSet<>(scoreboard.getEntries());
        candidates.removeAll(shown);
        for (String entry : candidates) {
            try {
                Score stale = objective.getScore(entry);
                if (stale.isScoreSet()) {
                    stale.resetScore();
                }
            } catch (Exception ignored) {
                // Ignore an entry the board no longer accepts
            }
        }
    }

    /**
     * Truncates a rendered line to the entry length limit first and only then makes it unique
     * against the entries already used, so two lines that differ only after the limit still become
     * two entries (UltiKits/UltiSideBar#17). A duplicate gets invisible reset codes appended, and
     * enough of its text is cut to keep the whole entry within the limit.
     */
    static String uniqueEntry(String rendered, Set<String> usedEntries) {
        String base = truncate(rendered, MAX_ENTRY_LENGTH);
        String candidate = base;
        String marker = "";
        while (usedEntries.contains(candidate)) {
            marker = marker + LegacyComponentSerializer.SECTION_CHAR + 'r';
            candidate = truncate(base, MAX_ENTRY_LENGTH - marker.length()) + marker;
        }
        usedEntries.add(candidate);
        return candidate;
    }

    /**
     * Cuts text to at most {@code max} characters, dropping a trailing colour-code character that
     * the cut would leave without its code.
     */
    private static String truncate(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        String cut = text.substring(0, Math.max(0, max));
        if (cut.endsWith(String.valueOf(LegacyComponentSerializer.SECTION_CHAR))) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut;
    }

    /**
     * Parse PlaceholderAPI placeholders.
     */
    private String parsePlaceholders(Player player, String text) {
        if (placeholderApiAvailable) {
            try {
                return PlaceholderAPI.setPlaceholders(player, text);
            } catch (Exception e) {
                return text;
            }
        }
        return text;
    }
    
    /**
     * Schedules the one start-up notice for a server that also runs UltiEssentials' sidebar. It runs
     * on the first server tick, after every module has been loaded, whatever their load order.
     */
    public void scheduleOtherSidebarNotice() {
        scheduler.global().run(this::reportOtherSidebar);
    }

    /**
     * Logs one line when this module's sidebar and UltiEssentials' sidebar are both enabled: each
     * player keeps whichever is shown first, and the other one waits (UltiKits/UltiSideBar#26).
     */
    private void reportOtherSidebar() {
        if (!config.isEnabled()) {
            return;
        }
        for (UltiToolsPlugin module : UltiToolsPlugin.getPluginManager().getPluginList()) {
            if (OTHER_SIDEBAR_MODULE.equals(module.getPluginName())
                    && isOtherSidebarEnabled(module.getResourceFolderPath())) {
                plugin.getLogger().info(logText("sidebar.log.other_sidebar"));
                return;
            }
        }
    }

    /**
     * Reads UltiEssentials' own switch for its sidebar from that module's configuration file; the
     * switch defaults to on, as it ships.
     */
    private static boolean isOtherSidebarEnabled(String moduleFolder) {
        File file = new File(moduleFolder, OTHER_SIDEBAR_CONFIG);
        if (!file.isFile()) {
            return true;
        }
        return YamlConfiguration.loadConfiguration(file).getBoolean(OTHER_SIDEBAR_KEY, true);
    }

    /**
     * Handle player join.
     */
    public void onPlayerJoin(Player player) {
        startRefresh(player);
        if (loadForDisplay(player, FIRST_RETRY_TICKS)) {
            // Delay to allow other plugins to load. A player who quits within the delay has already
            // been cleaned up by onPlayerQuit; enabling them anyway would leave a board and a cache
            // entry that nothing removes again (UltiKits/UltiSideBar#19).
            pendingJoins.computeIfAbsent(player.getUniqueId(), id -> scheduler.entity(player).runLater(Ticks.of(10), () -> {
                if (pendingJoins.remove(id) != null && player.isOnline() && isSidebarEnabled(player)) {
                    showSidebar(player);
                }
            }));
        }
    }
    
    /**
     * Handle player quit.
     */
    public void onPlayerQuit(Player player) {
        cancel(refreshTasks.remove(player.getUniqueId()));
        cancel(pendingJoins.remove(player.getUniqueId()));
        preferences.remove(player.getUniqueId());
        playerScoreboards.remove(player.getUniqueId());
        contentCache.remove(player.getUniqueId());
        boardMirrors.remove(player.getUniqueId());
    }

    private static void cancel(TaskHandle task) {
        if (task != null) {
            task.cancel();
        }
    }

    private String logText(String key) {
        return PlainTextComponentSerializer.plainText().serialize(messages.render(messages.key(key), Audience.empty()));
    }

    /**
     * Handle player respawn.
     */
    public void onPlayerRespawn(Player player) {
        restartRefresh(player);
        // A one-shot task that came due while the player lay dead ends RETIRED without running its body,
        // which is what removes the entry. Do the work it missed (UltiKits/UltiSideBar#82).
        TaskHandle pending = pendingJoins.get(player.getUniqueId());
        if (pending != null && pending.state() == TaskState.RETIRED) {
            pendingJoins.remove(player.getUniqueId());
            if (isSidebarEnabled(player)) {
                showSidebar(player);
            }
        }
    }
    
    /**
     * Handle world change.
     */
    public void onWorldChange(Player player) {
        boolean blacklisted = !isWorldAllowed(player);
        if (refreshTasks.containsKey(player.getUniqueId())) {
            restartRefresh(player);
        } else if (!blacklisted) {
            // Before our join listener runs, only an explicitly shown sidebar may need hiding.
            return;
        }
        if (blacklisted) {
            removeSidebar(player);
        } else if (!pendingJoins.containsKey(player.getUniqueId()) && isSidebarEnabled(player)
                && !playerScoreboards.containsKey(player.getUniqueId())) {
            showSidebar(player);
        }
    }
}
