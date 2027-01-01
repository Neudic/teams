package net.sabio.neudic_teams;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class TeamDialogs {
    private TeamDialogs() {}

    private static MutableComponent text(String value, int color) {
        return Component.literal(value).withStyle(s -> s.withColor(color));
    }

    private static Component title(String value) {
        return Component.literal(value).withStyle(s -> s.withColor(0xFFAA00).withBold(true));
    }

    private static Component labeled(String sprite, String text) {
        return Component.empty().append(Icons.item(sprite)).append(" ").append(Component.literal(text));
    }

    private static Component labeledBlock(String sprite, String text) {
        return Component.empty().append(Icons.block(sprite)).append(" ").append(Component.literal(text));
    }

    private static MutableComponent teamName(Team team) {
        MutableComponent name = Component.empty();
        team.tagComponent().ifPresent(tag -> name.append(tag).append(" "));
        return name.append(Component.literal(team.name()).withStyle(s -> s.withColor(team.color()).withBold(true)));
    }

    private static Component listLabel(Team team) {
        int cap = team.memberCap();
        return Component.empty()
                .append(Icons.head(team.owner(), null)).append(" ")
                .append(teamName(team))
                .append(text("  Lv " + team.level() + "  -  ", 0xFFFFFF))
                .append(text(team.members().size() + "/" + cap, team.isFull() ? 0xFF5555 : 0xFFFFFF));
    }

    private static MutableComponent rosterLine(TeamCommands.Entry e) {
        return Component.empty()
                .append("\n")
                .append(Icons.head(e.uuid(), e.name())).append(" ")
                .append(text("⬤ ", e.online() ? 0x55FF55 : 0x555555))
                .append(text(e.name(), e.online() ? 0xFFFFFF : 0xD4D4D4));
    }

    static int home(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);

        DialogBuilder dialog = DialogBuilder.create(title("Teams"));
        if (team == null) {
            dialog.text(text("You're not on a team yet.", 0xFFFFFF));
            dialog.button(labeled("emerald", "Create Team"), "Start your own team", "teams menu create");
            dialog.button(labeled("ender_pearl", !TeamInvites.received(player.getUUID()).isEmpty() ? "Invites (" + TeamInvites.received(player.getUUID()).size() + ")" : "Invites"), "Teams that invited you", "teams menu invites");
        } else {
            dialog.text(Component.empty()
                    .append(teamName(team))
                    .append("\n").append(TeamCommands.xpBar(team))
                    .append(text("\n\uD83D\uDC65 " + team.members().size() + "/" + team.memberCap(), 0xFFFFFF))
                    .append(text("\nVault " + TeamVaultCurve.slotsAt(team.level()) + "/27 slots", 0xD4D4D4)));
            dialog.button(labeled("book", "Team Info"), "Members, level and slots", "teams menu info");
            dialog.button(labeled("writable_book", "Quests"), "Your team's active quests", "teams menu quests");
            dialog.button(labeled("bundle", "Vault"), "Shared team storage", "teams vault");
            dialog.button(labeledBlock("iron_block", "Reinforced"), "Manage your team's reinforced containers", "teams menu reinforced");
        }
        dialog.button(labeled("paper", "Team List"), "Browse every team", "teams menu list");
        if (team != null) {
            dialog.button(labeled("compass_00", "Teammates"), "Find your teammates", "teams menu teammates");
            dialog.button(labeled("feather", "Team Chat"), "Message your teammates", "teams menu chat");
            dialog.button(labeled("comparator", "Settings"), "Tag and friendly fire", "teams menu settings");
            dialog.button(labeled("iron_door", "Leave Team"), "Leave " + team.name(), "teams menu leave");
            if (team.owner().equals(player.getUUID())) {
                dialog.button(labeled("lead", "Invite Player"), "Invite someone to your team", "teams menu invite");
                dialog.button(labeled("barrier", "Disband Team"), "Delete the team for everyone", "teams menu disband");
            }
        }
        if (isOp(source)) {
            dialog.button(labeled("nether_star", "Admin"), "Manage teams on this server", "teams menu admin");
        }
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
                .append(rosterLine(owner))
                .append(Component.literal("\n\nMembers [" + members.size() + "/" + (team.memberCap() - 1) + "]")
                        .withStyle(s -> s.withColor(0xFFAA00).withBold(true)));
        if (members.isEmpty()) roster.append(text("\n- None", 0xFFFFFF));
        for (TeamCommands.Entry entry : members) {
            roster.append(rosterLine(entry));
        }

        String self = name == null ? "teams menu info" : "teams menu info " + name;
        DialogBuilder.create(teamName(team))
                .text(Component.empty().append(TeamCommands.xpBar(team)))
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
                .text(Component.empty().append(TeamCommands.xpBar(team)));
        for (Component block : TeamQuests.blocks(server, team)) {
            dialog.text(block);
        }
        dialog.button("Refresh", "Update quest progress", "teams menu quests")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int create(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (TeamData.get(source.getServer()).teamOf(player.getUUID()).isPresent()) {
            return TeamCommands.fail(source, "Leave your team first.");
        }

        DialogBuilder.create(title("Create Team"))
                .text(text("The name for your team (16 chars, spaceless)", 0xD4D4D4))
                .textInput("name", Component.literal("Team name"), 16, "")
                .templateButton(labeled("emerald", "Create"), "Create the team", "teams create $(name)")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int invites(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (TeamData.get(source.getServer()).teamOf(player.getUUID()).isPresent()) {
            return TeamCommands.fail(source, "Leave your team first.");
        }

        List<TeamInvites.Invite> received = TeamInvites.received(player.getUUID());
        DialogBuilder dialog = DialogBuilder.create(title("Invites"))
                .text(text(received.isEmpty() ? "You have no pending invites." : "Teams that invited you to their roster.", 0xD4D4D4));
        for (TeamInvites.Invite invite : received) {
            dialog.button(Component.empty()
                    .append(Icons.head(invite.inviter(), invite.inviterName())).append(" Join ")
                    .append(Component.literal(invite.team()).withStyle(s -> s.withBold(true))),
                    "Invited by " + invite.inviterName(), "teams join " + invite.team());
            dialog.button(Component.literal("Decline").withStyle(s -> s.withColor(0xFF5555)), "Decline the invite to " + invite.team(), "teams decline " + invite.team());
        }
        dialog.button("Refresh", "Update this list", "teams menu invites")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int invite(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team = data.teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }
        if (!team.owner().equals(player.getUUID())) {
            return TeamCommands.fail(source, "Only the team owner can send invites.");
        }

        List<ServerPlayer> candidates = server.getPlayerList().getPlayers().stream()
                .filter(p -> data.teamOf(p.getUUID()).isEmpty())
                .toList();

        DialogBuilder dialog = DialogBuilder.create(title("Invite Players"))
                .text(text(team.name() + " has " + team.members().size() + "/" + team.memberCap() + " members.", 0xD4D4D4));
        if (candidates.isEmpty()) {
            dialog.text(text("Nobody online is invitable.", 0xD4D4D4));
        } else {
            dialog.options("player", Component.literal("Player"), candidates.stream()
                    .map(p -> new DialogBuilder.Option(p.getName().getString(), Component.literal(p.getName().getString()), false))
                    .toList())
                    .templateButton(labeled("emerald", "Send Invite"), "Invite the selected player", "teams invite $(player)");
        }
        for (TeamInvites.Invite pending : TeamInvites.sent(team.name())) {
            dialog.button(Component.empty()
                    .append(Icons.head(pending.invitee(), pending.inviteeName()))
                    .append(" Cancel " + pending.inviteeName()),
                    "Cancel the pending invite", "teams uninvite " + pending.inviteeName());
        }
        dialog.button("Refresh", "Update this page", "teams menu invite")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int leave(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        boolean owner = team.owner().equals(player.getUUID());
        DialogBuilder dialog = DialogBuilder.create(title("Leave Team")).columns(1);
        if (owner && team.members().size() > 1) {
            dialog.text(text("You are the owner of " + team.name() + ". Choose your successor:", 0xD4D4D4));
            team.members().stream()
                    .filter(uuid -> !uuid.equals(player.getUUID()))
                    .map(uuid -> server.getPlayerList().getPlayer(uuid))
                    .filter(Objects::nonNull)
                    .forEach(successor -> dialog.button(Component.empty().append(Icons.head(successor.getUUID(), successor.getName().getString())).append(" ").append(Component.literal(successor.getName().getString())), "Choose them as the new owner", "teams leave " + successor.getName().getString()));
            dialog.button(labeled("iron_door", "Automatic"), "The longest-standing member becomes owner", "teams leave");
        } else {
            dialog.text(text(owner ? "You're the only member, so leaving will disband the team." : "Leave " + team.name() + "?", 0xD4D4D4));
            dialog.button(labeled("iron_door", "Leave Team"), "Leave " + team.name(), "teams leave");
        }
        dialog.exit("Stay", "teams menu").send(player);
        return 1;
    }

    static int disband(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }
        if (!team.owner().equals(player.getUUID())) {
            return TeamCommands.fail(source, "Only the team owner can disband the team.");
        }

        DialogBuilder.create(title("Disband Team")).columns(1)
                .text(Component.empty()
                        .append(text("Disband ", 0xD4D4D4)).append(teamName(team))
                        .append(text("? This removes the team for all " + team.members().size() + " members and can't be undone.", 0xD4D4D4)))
                .button(Component.empty().append(Icons.item("barrier")).append(" ").append(Component.literal("Disband Team").withStyle(s -> s.withColor(0xFF5555))), "Permanently delete the team", "teams disband")
                .exit("Cancel", "teams menu")
                .send(player);
        return 1;
    }

    static int chat(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (TeamData.get(source.getServer()).teamOf(player.getUUID()).isEmpty()) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        DialogBuilder.create(title("Team Chat"))
                .text(text("Only your teammates will see this message.", 0xD4D4D4))
                .textInput("message", Component.literal("Message"), 256, "")
                .templateButton(labeled("arrow", "Send"), "Send to your team", "teams chat $(message)")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int teammates(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        List<TeamCommands.Entry> mates = team.members().stream() // oi mate
                .filter(uuid -> !uuid.equals(player.getUUID()))
                .map(uuid -> TeamCommands.entry(server, uuid))
                .sorted(Comparator.comparing(TeamCommands.Entry::online).reversed().thenComparing(TeamCommands.Entry::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        DialogBuilder dialog = DialogBuilder.create(title("Teammates"));
        if (mates.isEmpty()) {
            dialog.text(text("You don't have any teammates.", 0xD4D4D4));
        }
        for (TeamCommands.Entry mate : mates) {
            ServerPlayer online = server.getPlayerList().getPlayer(mate.uuid());
            String where = online == null ? "offline" : TeammateLocator.describe(player, online);
            MutableComponent row = Component.empty()
                    .append(Icons.head(mate.uuid(), mate.name())).append(" ")
                    .append(text(mate.name(), online == null ? 0x777777 : 0xFFFFFF))
                    .append(text(" (" + where + ")", 0xD4D4D4));
            if (online != null) {
                row.append("\n").append(text("[ Compass ]", 0x55FF55).withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand("/teams compass " + mate.name()))));
            }
            dialog.text(row);
        }
        dialog.button("Refresh", "Update this page", "teams menu teammates")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static boolean isOp(CommandSourceStack source) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
    }

    private static List<DialogBuilder.Option> colorOptions(Team team) {
        return TeamCommands.COLORS.stream().map(name -> {
            TextColor color = TextColor.parseColor(name).result().orElse(TextColor.fromRgb(0xFFFFFF));
            return new DialogBuilder.Option(name, Component.literal(name).withStyle(s -> s.withColor(color)), color.equals(team.color()));
        }).toList();
    }

    static int settings(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        MutableComponent summary = Component.empty()
                .append(text("Tag: ", 0xFFAA00))
                .append(team.tagComponent().orElse(text("None", 0xD4D4D4)))
                .append(text("\nFriendly fire: ", 0xD4D4D4))
                .append(team.friendlyFire() ? text("Enabled", 0x55FF55) : text("Disabled", 0xFF5555));

        DialogBuilder dialog = DialogBuilder.create(title("Team Settings")).text(summary);
        if (team.owner().equals(player.getUUID())) {
            dialog.textInput("tag", Component.literal("Tag (max 5 chars)"), 5, team.tag())
                    .options("color", Component.literal("Tag color"), colorOptions(team))
                    .templateButton(labeled("name_tag", "Set Tag"), "Change the tag text", "teams settings tag name $(tag)")
                    .templateButton(labeled("red_dye", "Set Color"), "Change the tag color", "teams settings tag color $(color)")
                    .button(labeled("iron_sword", team.friendlyFire() ? "Disable Friendly Fire" : "Enable Friendly Fire"), "Toggle damage between teammates", "teams settings friendlyFire " + !team.friendlyFire());
        } else {
            dialog.text(text("Only the team owner can change these.", 0xD4D4D4));
        }
        dialog.button("Refresh", "Update this page", "teams menu settings")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int admin(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        List<Team> teams = TeamData.get(source.getServer()).all();

        DialogBuilder dialog = DialogBuilder.create(title("Admin"));
        if (teams.isEmpty()) {
            dialog.text(text("There are no teams to manage yet.", 0xD4D4D4));
        } else {
            dialog.text(text("Add, set or query a team's XP or level.", 0xD4D4D4))
                    .options("team", Component.literal("Team"), teams.stream().map(t -> new DialogBuilder.Option(t.name(), teamName(t), false)).toList())
                    .textInput("amount", Component.literal("Amount"), 10, "1")
                    .options("unit", Component.literal("Unit"), List.of(
                            new DialogBuilder.Option("points", Component.literal("XP points"), true),
                            new DialogBuilder.Option("levels", Component.literal("Levels"), false)))
                    .templateButton(labeled("experience_bottle", "Add"), "Add to the team's XP or level", "teams admin xp add $(team) $(amount) $(unit)")
                    .templateButton(labeled("redstone", "Set"), "Set the team's XP or level", "teams admin xp set $(team) $(amount) $(unit)")
                    .templateButton(labeled("spyglass", "Query"), "Returns the team's current value", "teams admin xp query $(team) $(unit)");
        }
        dialog.button("Refresh", "Update this page", "teams menu admin")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    private static String dimensionName(String id) {
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "The End";
            default -> id;
        };
    }

    static int reinforced(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        List<ReinforcedData.Reinforced> entries = ReinforcedData.get(server).forTeam(team.name());
        int cap = ReinforceCurve.capAt(team.level());

        DialogBuilder dialog = DialogBuilder.create(title("Reinforced (" + entries.size() + "/" + cap + ")"))
                .text(text("Blocks other teams from opening these, and makes them take an extremely long time to break. Your team is immune to these effects.", 0xD4D4D4));
        if (entries.isEmpty()) {
            dialog.text(text("Your team doesn't have any reinforced containers yet.", 0xD4D4D4));
        }

        int index = 1;
        for (ReinforcedData.Reinforced entry : entries) {
            String where = "x " + entry.pos().getX() + ", y " + entry.pos().getY() + ", z " + entry.pos().getZ() + " - " + dimensionName(entry.dimension());
            if (entry.dimension().equals(ReinforcedData.dimensionOf(player.level()))) {
                where += " - " + Math.round(Math.sqrt(player.blockPosition().distSqr(entry.pos()))) + " m";
            }
            dialog.itemRow(entry.item(), Component.empty()
                    .append(text(index++ + ". ", 0xD4D4D4))
                    .append(Component.literal(entry.type()).withStyle(s -> s.withColor(0xFFFFFF).withBold(true)))
                    .append(text("\n" + where, 0xD4D4D4)));
        }

        index = 1;
        for (ReinforcedData.Reinforced entry : entries) {
            dialog.button(Component.literal("Remove #" + index++).withStyle(s -> s.withColor(0xFF5555)), "Stop reinforcing this " + entry.type(), "teams menu unreinforce " + entry.uuid());
        }
        dialog.button(labeledBlock("iron_block", "Reinforce"), "Reinforce the container you're currently looking at", "teams menu reinforce")
                .button("Refresh", "Update this page", "teams menu reinforced")
                .exit("Back", "teams menu")
                .send(player);
        return 1;
    }

    static int reinforceTarget(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        Reinforcements.Result result = Reinforcements.reinforce(player, team);
        if (result.ok()) {
            TeamCommands.succeed(source, result.message());
        } else {
            TeamCommands.fail(source, result.message());
        }
        return reinforced(source);
    }

    static int unreinforce(CommandSourceStack source, String id) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return TeamCommands.fail(source, "You aren't on a team.");
        }

        Reinforcements.Result result;
        try {
            result = Reinforcements.remove(source.getServer(), team, UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return TeamCommands.fail(source, "This isn't a valid container.");
        }
        if (result.ok()) {
            TeamCommands.succeed(source, result.message());
        } else {
            TeamCommands.fail(source, result.message());
        }
        return reinforced(source);
    }
}
