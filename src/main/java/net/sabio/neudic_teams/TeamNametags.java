package net.sabio.neudic_teams;

import net.minecraft.network.chat.Component;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Locale;

public final class TeamNametags {
    public static void update(ServerPlayer player) {
        ServerScoreboard board = player.level().getServer().getScoreboard();
        String playerName = player.getScoreboardName();
        Team team = TeamData.get(player.level().getServer()).teamOf(player.getUUID()).orElse(null);
        Component tag = team == null ? null : team.tagComponent().orElse(null);

        if (tag == null) {
            PlayerTeam current = board.getPlayersTeam(playerName);
            if (current != null && current.getName().startsWith("teams.")) {
                board.removePlayerFromTeam(playerName, current);
                if (current.getPlayers().isEmpty()) board.removePlayerTeam(current);
            }
            return;
        }

        String id = "teams." + team.name().toLowerCase(Locale.ROOT);
        PlayerTeam scoreTeam = board.getPlayerTeam(id);
        if (scoreTeam == null) {
            scoreTeam = board.addPlayerTeam(id);
        }

        scoreTeam.setPlayerPrefix(Component.empty().append(tag).append(" "));
        scoreTeam.setSeeFriendlyInvisibles(false);
        board.addPlayerToTeam(playerName, scoreTeam);
    }
}
