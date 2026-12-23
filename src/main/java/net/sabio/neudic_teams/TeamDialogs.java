package net.sabio.neudic_teams;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

public final class TeamDialogs {
    private TeamDialogs() {}

    private static MutableComponent text(String value, int color) {
        return Component.literal(value).withStyle(s -> s.withColor(color));
    }

    private static Component title(String value) {
        return Component.literal(value).withStyle(s -> s.withColor(0xFFAA00).withBold(true));
    }

    private static MutableComponent teamName(Team team) {
        MutableComponent name = Component.empty();
        team.tagComponent().ifPresent(tag -> name.append(tag).append(" "));
        return name.append(Component.literal(team.name()).withStyle(s -> s.withColor(team.color()).withBold(true)));
    }

    private static Component listLabel(Team team) {
        int cap = team.memberCap();
        return Component.empty()
                .append(teamName(team))
                .append(text("  Lv " + team.level() + "  -  ", 0xFFFFFF))
                .append(text(team.members().size() + "/" + cap, team.isFull() ? 0xFF5555 : 0xFFFFFF));
    }

    static int home(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);

        DialogBuilder dialog = DialogBuilder.create(title("Teams"));
        if (team == null) {
            dialog.text(text("You're not on a team yet.", 0xFFFFFF));
        } else {
            dialog.text(Component.empty()
                    .append(teamName(team))
                    .append(text("\n" + team.levelLabel(), 0xFFFFFF))
                    .append("\n").append(TeamCommands.xpBar(team))
                    .append(text("\nMembers " + team.members().size() + "/" + team.memberCap(), 0xFFFFFF)));
            dialog.button("Team Info", "Members, level and slots", "teams menu info");
            dialog.button("Quests", "Your team's active quests", "teams menu quests");
        }
        dialog.button("Team List", "Browse every team", "teams menu list");
        dialog.exit("Close", null).send(player);
        return 1;
    }

    static int info(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team = name == null ? data.teamOf(player.getUUID()).orElse(null) : data.find(name).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, name == null ? "You aren't on a team." : "There's no team named " + name + ".");
        }

        TeamCommands.Entry owner = TeamCommands.entry(server, team.owner());
        List<TeamCommands.Entry> members = team.members().stream()
                .filter(uuid -> !uuid.equals(team.owner()))
                .map(uuid -> TeamCommands.entry(server, uuid))
                .sorted(Comparator.comparing(TeamCommands.Entry::online).reversed()
                        .thenComparing(TeamCommands.Entry::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        MutableComponent roster = Component.empty()
                .append(Component.literal("Owner").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(TeamCommands.entryLine(owner))
                .append(Component.literal("\n\nMembers " + members.size() + "/" + (team.memberCap() - 1))
                        .withStyle(s -> s.withColor(0xFFAA00).withBold(true)));
        if (members.isEmpty()) roster.append(text("\n- None", 0xFFFFFF));
        for (TeamCommands.Entry entry : members) {
            roster.append(TeamCommands.entryLine(entry));
        }

        String self = name == null ? "teams menu info" : "teams menu info " + name;
        DialogBuilder.create(teamName(team))
                .text(Component.empty().append(text(team.levelLabel(), 0xFFFFFF)).append("\n").append(TeamCommands.xpBar(team)))
                .text(roster)
                .button("Refresh", "Update this page", self)
                .exit("Back", name == null ? "teams menu" : "teams menu list")
                .send(player);
        return 1;
    }

    static int list(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Team> teams = TeamData.get(source.getServer()).all();

        DialogBuilder dialog = DialogBuilder.create(title("Teams (" + teams.size() + ")"))
                .columns(1).buttonWidth(250)
                .text(text(teams.isEmpty() ? "There are no teams yet." : "Select a team to see detailed info.", 0xFFFFFF));
        for (Team team : teams) {
            dialog.button(listLabel(team), "View team info", "teams menu info " + team.name());
        }
        dialog.button("Refresh", "Update this list", "teams menu list")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int quests(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        DialogBuilder dialog = DialogBuilder.create(title("Team Quests"))
                .text(Component.empty().append(text(team.levelLabel(), 0xFFFFFF)).append("\n").append(TeamCommands.xpBar(team)));
        for (Component block : TeamQuests.blocks(server, team)) {
            dialog.text(block);
        }
        dialog.button("Refresh", "Update quest progress", "teams menu quests")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }
}
