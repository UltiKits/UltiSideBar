package com.ultikits.plugins.sidebar.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mockingDetails;

class MainTeamMirrorTest {
    @Test
    void copiesAllAttributesAndMakesNoWritesOnAnUnchangedRefresh() {
        var main = FakeScoreboards.board();
        var board = FakeScoreboards.board();
        var original = FakeScoreboards.addTeam(main, "staff", "[Staff] ", "Alex");
        original.displayName(Component.text("Moderators"));
        original.suffix(Component.text("!"));
        original.color(NamedTextColor.AQUA);
        original.setAllowFriendlyFire(false);
        original.setCanSeeFriendlyInvisibles(false);
        for (Team.Option option : Team.Option.values()) {
            original.setOption(option, Team.OptionStatus.NEVER);
        }

        var copied = new HashMap<String, Team>();
        MainTeamMirror.mirror(main, board, copied);
        var copy = board.getTeam("staff");
        assertThat(copy.displayName()).isEqualTo(Component.text("Moderators"));
        assertThat(copy.prefix()).isEqualTo(Component.text("[Staff] "));
        assertThat(copy.suffix()).isEqualTo(Component.text("!"));
        assertThat(copy.color()).isEqualTo(NamedTextColor.AQUA);
        assertThat(copy.allowFriendlyFire()).isFalse();
        assertThat(copy.canSeeFriendlyInvisibles()).isFalse();
        assertThat(copy.getEntries()).containsExactly("Alex");
        for (Team.Option option : Team.Option.values()) {
            assertThat(copy.getOption(option)).isEqualTo(Team.OptionStatus.NEVER);
        }

        clearInvocations(copy);
        MainTeamMirror.mirror(main, board, copied);
        assertThat(mockingDetails(copy).getInvocations()).noneMatch(invocation ->
                invocation.getMethod().getReturnType() == void.class || invocation.getMethod().getName().equals("removeEntry"));

        original.color(null);
        MainTeamMirror.mirror(main, board, copied);
        assertThat(copy.hasColor()).isFalse();
    }

    @Test
    void keepsExternalTeamsIncludingAReplacementUnderTheCopiedName() {
        var main = FakeScoreboards.board();
        var board = FakeScoreboards.board();
        var original = FakeScoreboards.addTeam(main, "staff", "[Staff] ", "Alex");
        var foreign = FakeScoreboards.addTeam(board, "other", "[Other] ", "Kim");
        var copied = new HashMap<String, Team>();
        MainTeamMirror.mirror(main, board, copied);
        board.getTeam("staff").unregister();
        var replacement = FakeScoreboards.addTeam(board, "staff", "[External] ", "Sam");

        MainTeamMirror.mirror(main, board, copied);
        original.unregister();
        MainTeamMirror.mirror(main, board, copied);

        assertThat(copied).isEmpty();
        assertThat(board.getTeam("staff")).isSameAs(replacement);
        assertThat(replacement.getEntries()).containsExactly("Sam");
        assertThat(replacement.prefix()).isEqualTo(Component.text("[External] "));
        assertThat(board.getTeam("other")).isSameAs(foreign);
    }
}
