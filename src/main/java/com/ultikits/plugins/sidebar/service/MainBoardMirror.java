package com.ultikits.plugins.sidebar.service;

import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Tracks only the copies owned by one private sidebar board. */
final class MainBoardMirror {
    private final Map<String, Team> teams = new HashMap<>();
    private final Map<String, Objective> objectives = new HashMap<>();

    void mirror(Scoreboard main, Scoreboard target) {
        if (main == null || main.equals(target)) {
            return;
        }
        MainTeamMirror.mirror(main, target, teams);
        Objective below = main.getObjective(DisplaySlot.BELOW_NAME);
        Objective list = main.getObjective(DisplaySlot.PLAYER_LIST);
        if (below == null && list == null && objectives.isEmpty()) {
            return;
        }
        // Include old entries so a score removed from the main board is reset on the copy.
        Set<String> entries = new HashSet<>(main.getEntries());
        entries.addAll(target.getEntries());
        mirrorSlot(target, DisplaySlot.BELOW_NAME, "ulti_below", below, entries);
        mirrorSlot(target, DisplaySlot.PLAYER_LIST, "ulti_list", list, entries);
    }

    private void mirrorSlot(Scoreboard target, DisplaySlot slot, String name, Objective source,
                            Set<String> entries) {
        Objective copy = target.getObjective(name);
        if (copy != null && !copy.equals(objectives.get(name))) {
            return;
        }
        if (source == null) {
            objectives.remove(name);
            if (copy != null) {
                copy.unregister();
            }
            return;
        }
        if (copy == null) {
            // Health and other automatic criteria can be read-only. Only the main board computes them.
            copy = target.registerNewObjective(name, Criteria.DUMMY, source.displayName());
            objectives.put(name, copy);
        } else if (!source.displayName().equals(copy.displayName())) {
            copy.displayName(source.displayName());
        }
        if (copy.getRenderType() != source.getRenderType()) {
            copy.setRenderType(source.getRenderType());
        }
        var format = source.numberFormat();
        if (!Objects.equals(format, copy.numberFormat())) {
            copy.numberFormat(format);
        }
        for (String entry : entries) {
            Score original = source.getScore(entry);
            Score mirrored = copy.getScore(entry);
            if (original.isScoreSet()) {
                int value = original.getScore();
                if (!mirrored.isScoreSet() || mirrored.getScore() != value) {
                    mirrored.setScore(value);
                }
                var override = original.numberFormat();
                if (!Objects.equals(override, mirrored.numberFormat())) {
                    mirrored.numberFormat(override);
                }
            } else if (mirrored.isScoreSet()) {
                mirrored.resetScore();
            }
        }
        if (!copy.equals(target.getObjective(slot))) {
            copy.setDisplaySlot(slot);
        }
    }
}
