package net.sabio.neudic_teams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

import java.util.*;

public final class TeamCommands {
    static final List<String> COLORS = List.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold",
            "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"
    );
    record Entry(String name, boolean online, UUID uuid) {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("teams")
                .executes(TeamCommands::menu)
                .then(Commands.literal("menu")
                        .executes(TeamCommands::menu)
                        .then(Commands.literal("info")
                                .executes(ctx -> TeamDialogs.info(ctx.getSource(), null))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(ctx -> TeamDialogs.info(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.literal("list")
                                .executes(ctx -> TeamDialogs.list(ctx.getSource())))
                        .then(Commands.literal("quests")
                                .executes(ctx -> TeamDialogs.quests(ctx.getSource())))
                        .then(Commands.literal("reinforced")
                                .executes(ctx -> TeamDialogs.reinforced(ctx.getSource())))
                        .then(Commands.literal("reinforce")
                                .executes(ctx -> TeamDialogs.reinforceTarget(ctx.getSource())))
                        .then(Commands.literal("unreinforce")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> TeamDialogs.unreinforce(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("create")
                                .executes(ctx -> TeamDialogs.create(ctx.getSource())))
                        .then(Commands.literal("teammates")
                                .executes(ctx -> TeamDialogs.teammates(ctx.getSource())))
                        .then(Commands.literal("invites")
                                .executes(ctx -> TeamDialogs.invites(ctx.getSource())))
                        .then(Commands.literal("invite")
                                .executes(ctx -> TeamDialogs.invite(ctx.getSource())))
                        .then(Commands.literal("leave")
                                .executes(ctx -> TeamDialogs.leave(ctx.getSource())))
                        .then(Commands.literal("disband")
                                .executes(ctx -> TeamDialogs.disband(ctx.getSource())))
                        .then(Commands.literal("chat")
                                .executes(ctx -> TeamDialogs.chat(ctx.getSource())))
                        .then(Commands.literal("settings")
                                .executes(ctx -> TeamDialogs.settings(ctx.getSource())))
                        .then(Commands.literal("admin")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(ctx -> TeamDialogs.admin(ctx.getSource()))))
                .then(Commands.literal("chat")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(TeamCommands::chat)))
                .then(Commands.literal("teammates")
                        .executes(ctx -> TeamDialogs.teammates(ctx.getSource())))
                .then(Commands.literal("compass")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(teammateNames(ctx.getSource()), builder))
                                .executes(TeamCommands::compass)))
                .then(Commands.literal("vault")
                        .executes(TeamCommands::vault))
                .then(Commands.literal("reinforce")
                        .executes(TeamCommands::reinforce))
                .then(Commands.literal("unreinforce")
                        .executes(TeamCommands::unreinforce))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(TeamCommands::invite)))
                .then(Commands.literal("uninvite")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(pendingNames(ctx.getSource()), builder))
                                .executes(TeamCommands::uninvite)))
                .then(Commands.literal("invites")
                        .executes(TeamCommands::invites))
                .then(Commands.literal("decline")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(TeamInvites.teamNames(ctx.getSource().getPlayerOrException()), builder))
                                .executes(TeamCommands::decline)))
                .then(Commands.literal("admin")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("xp")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("team", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        TeamData.get(ctx.getSource().getServer()).names(), builder))
                                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                        .executes(ctx -> adminAdjust(ctx, false, false))
                                                        .then(Commands.literal("points")
                                                                .executes(ctx -> adminAdjust(ctx, false, false)))
                                                        .then(Commands.literal("levels")
                                                                .executes(ctx -> adminAdjust(ctx, false, true))))))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("team", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        TeamData.get(ctx.getSource().getServer()).names(), builder))
                                                .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                        .executes(ctx -> adminAdjust(ctx, true, false))
                                                        .then(Commands.literal("points")
                                                                .executes(ctx -> adminAdjust(ctx, true, false)))
                                                        .then(Commands.literal("levels")
                                                                .executes(ctx -> adminAdjust(ctx, true, true))))))
                                .then(Commands.literal("query")
                                        .then(Commands.argument("team", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        TeamData.get(ctx.getSource().getServer()).names(), builder))
                                                .then(Commands.literal("points")
                                                        .executes(ctx -> adminQuery(ctx, false)))
                                                .then(Commands.literal("levels")
                                                        .executes(ctx -> adminQuery(ctx, true)))))))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(TeamCommands::create)))
                .then(Commands.literal("disband")
                        .executes(TeamCommands::disband))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx, null))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        TeamData.get(ctx.getSource().getServer()).names(), builder))
                                .executes(ctx -> info(ctx, StringArgumentType.getString(ctx, "name")))))
                .then(Commands.literal("join")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        TeamInvites.teamNames(ctx.getSource().getPlayer()), builder))
                                .executes(TeamCommands::join)))
                .then(Commands.literal("leave")
                        .executes(ctx -> leave(ctx, null))
                        .then(Commands.argument("newOwner", EntityArgument.player())
                                .executes(ctx -> leave(ctx, EntityArgument.getPlayer(ctx, "newOwner")))))
                .then(Commands.literal("list")
                        .executes(TeamCommands::list))
                .then(Commands.literal("quests")
                        .executes(TeamCommands::quests))
                .then(Commands.literal("settings")
                        .executes(TeamCommands::settings)
                        .then(Commands.literal("friendlyFire")
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(ctx -> friendlyFire(ctx, BoolArgumentType.getBool(ctx, "enabled")))))
                        .then(Commands.literal("tag")
                                .then(Commands.literal("name")
                                        .then(Commands.argument("tag", StringArgumentType.word())
                                                .executes(ctx -> tag(ctx, StringArgumentType.getString(ctx, "tag"), null))))
                                .then(Commands.literal("color")
                                        .then(Commands.argument("color", StringArgumentType.greedyString())
                                                .suggests((_, builder) -> SharedSuggestionProvider.suggest(COLORS, builder))
                                                .executes(ctx -> tag(ctx, null, StringArgumentType.getString(ctx, "color")))))
                                .then(Commands.argument("tag", StringArgumentType.word())
                                        .executes(ctx -> tag(ctx, StringArgumentType.getString(ctx, "tag"), null))
                                        .then(Commands.argument("color", StringArgumentType.greedyString())
                                                .suggests((_, builder) -> SharedSuggestionProvider.suggest(COLORS, builder))
                                                .executes(ctx -> tag(ctx,
                                                        StringArgumentType.getString(ctx, "tag"),
                                                        StringArgumentType.getString(ctx, "color"))))))));
        }

    private static int tag(CommandContext<CommandSourceStack> ctx, String newTag, String colorName) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        TeamData data = TeamData.get(source.getServer());

        Team team = data.teamOf(player).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }
        if (!team.owner().equals(player)) {
            return fail(source, "You don't have permission to change the tag.");
        }
        if (newTag != null && newTag.length() > 5) {
            return fail(source, "Team tags can only have up to 5 characters.");
        }

        TextColor color = team.color();
        if (colorName != null) {
            color = TextColor.parseColor(colorName).result().orElse(null);
            if (color == null) {
                return fail(source, "Unknown color: " + colorName);
            }
        }

        String tag = newTag != null ? newTag : team.tag();
        data.setTag(team, tag, color);
        refreshTabList(source.getServer());

        if (newTag != null) {
            return succeed(source, "Team tag set to [" + tag + "].");
        } else {
            return succeed(source, "Team tag color set to " + colorName + "." + (tag.isEmpty() ? " Set a tag name to apply it." : ""));
        }
    }

    private static void refreshTabList(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(TeamNametags::update);
        server.getPlayerList().broadcastAll(new ClientboundPlayerInfoUpdatePacket(
                EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME),
                server.getPlayerList().getPlayers()));
    }

    private static int create(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        String name = StringArgumentType.getString(ctx, "name");
        TeamData data = TeamData.get(source.getServer());

        if (name.length() > 16) {
            return fail(source, "Team names can only have up to 16 characters.");
        }
        if (data.teamOf(player).isPresent()) {
            return fail(source, "Leave your current team first.");
        }
        if (data.find(name).isPresent()) {
            return fail(source, "A team with that name already exists.");
        }

        data.create(name, player);
        TeamInvites.clearTeam(name);
        TeamQuestData.get(source.getServer()).clear(name);
        return succeed(source, "Created team " + name + ".");
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer self = source.getPlayerOrException();
        UUID player = self.getUUID();
        String name = StringArgumentType.getString(ctx, "name");
        TeamData data = TeamData.get(source.getServer());

        if (data.teamOf(player).isPresent()) {
            return fail(source, "Leave your current team first.");
        }
        Team team = data.find(name).orElse(null);
        if (team == null) {
            return fail(source, "The team " + name + " does not exist.");
        }
        if (!TeamInvites.has(player, team.name())) {
            return fail(source, "You haven't been invited to " + team.name() + ".");
        }
        if (team.isFull()) {
            int unlock = team.nextSlotLevel();
            return fail(source, team.name() + " is full (" + team.members().size() + "/" + team.memberCap() + ")." + (unlock > 0 ? " The next slot unlocks at Lvl " + unlock + "." : ""));
        }

        data.join(team, player);
        TeamInvites.clear(player);
        refreshTabList(source.getServer());
        notifyTeam(source.getServer(), team, player, membershipMessage(team, self, "joined"));
        return succeed(source, "Joined team " + team.name() + ".");
    }

    private static int leave(CommandContext<CommandSourceStack> ctx, ServerPlayer successor) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer self = source.getPlayerOrException();
        UUID player = self.getUUID();
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team = data.teamOf(player).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }

        UUID successorId = null;
        if (successor != null) {
            if (!team.owner().equals(player)) {
                return fail(source, "Only the team owner can choose a successor.");
            }
            if (successor.getUUID().equals(player)) {
                return fail(source, "You can't pick yourself.");
            }
            if (!team.members().contains(successor.getUUID())) {
                return fail(source, successor.getName().getString() + " isn't on your team.");
            }
            successorId = successor.getUUID();
        }

        boolean wasOwner = team.owner().equals(player);
        data.leave(team, player, successorId);
        int returned = data.find(team.name()).isEmpty() ? TeamVaultData.get(server).release(team, self) : 0;
        if (data.find(team.name()).isEmpty()) {
            Reinforcements.clearTeam(server, team.name());
        }
        refreshTabList(server);
        notifyTeam(server, team, player, membershipMessage(team, self, "left"));

        if (wasOwner) {
            data.find(team.name()).ifPresent(left -> {
                ServerPlayer newOwner = server.getPlayerList().getPlayer(left.owner());
                if (newOwner != null) {
                    newOwner.sendSystemMessage(framed(Component.literal("You are now the owner of team " + left.name() + ".")));
                }
            });
        }

        return succeed(source, "Left team " + team.name() + "." + (returned > 0 ? " All vault items now belong to you." : ""));
    }

    private static int disband(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer self = source.getPlayerOrException();
        UUID player = self.getUUID();
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team = data.teamOf(player).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }
        if (!team.owner().equals(player)) {
            return fail(source, "Only the team owner can disband the team.");
        }

        TeamVaultData.get(server).release(team, self);
        Reinforcements.clearTeam(server, team.name());
        data.disband(team);
        refreshTabList(server);

        for (UUID uuid : team.members()) {
            if (uuid.equals(player)) continue;
            ServerPlayer member = server.getPlayerList().getPlayer(uuid);
            if (member != null) {
                member.sendSystemMessage(framed(Component.literal("Team " + team.name() + " was disbanded.")));
            }
        }
        return succeed(source, "Disbanded team " + team.name() + ". All vault items now belong to you.");
    }

    static Entry entry(MinecraftServer server, UUID uuid) {
        return new Entry(nameOf(server, uuid), server.getPlayerList().getPlayer(uuid) != null, uuid);
    }

    static MutableComponent entryLine(Entry e) {
        MutableComponent line = Component.literal("\n- ").withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4)));
        line.append(Component.literal("⬤ ").withStyle(s -> s.withColor(e.online() ? TextColor.fromRgb(0x55FF55) : TextColor.fromRgb(0x555555))));
        return line.append(Component.literal(e.name()).withStyle(s -> s.withColor(e.online() ? TextColor.fromRgb(0xFFFFFF) : TextColor.fromRgb(0xD4D4D4))));
    }

    private static String nameOf(MinecraftServer server, UUID uuid) {
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            return online.getName().getString();
        }
        return server.services().nameToIdCache().get(uuid)
                .map(NameAndId::name)
                .orElse("Unknown");
    }

    private static int info(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team;
        if (name == null) {
            team = data.teamOf(source.getPlayerOrException().getUUID()).orElse(null);
            if (team == null) {
                return fail(source, "You aren't currently on a team. Use /teams info <name> to look up an existing team.");
            }
        } else {
            team = data.find(name).orElse(null);
            if (team == null) {
                return fail(source, "There's no team named " + name + ".");
            }
        }

        Entry owner = entry(server, team.owner());
        List<Entry> members = team.members().stream()
                .filter(uuid -> !uuid.equals(team.owner()))
                .map(uuid -> entry(server, uuid))
                .sorted(Comparator.comparing(Entry::online).reversed()
                        .thenComparing(Entry::name, String.CASE_INSENSITIVE_ORDER))
                .toList();

        MutableComponent header = Component.empty().append(Component.literal(">>  ").withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4))));
        team.tagComponent().ifPresent(tag -> header.append(tag).append(" "));
        header.append(Component.literal("Team " + team.name())
                    .withStyle(s -> s.withColor(team.color()).withBold(true)))
                .append(Component.literal("  <<").withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4))));
        MutableComponent message = Component.empty().append(centered(header, ("Team " + team.name()).length()));

        message.append("\n").append(xpBar(team)).append("\n");

        message.append(Component.literal("\nOwner [" + (owner.online() ? 1 : 0) + "/1]").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(entryLine(owner))
                .append("\n");

        message.append(Component.literal("\nMembers [" + members.size() + "/" + (team.memberCap() - 1) + "]").withStyle(s -> s.withColor(0xFFAA00).withBold(true)));
        if (members.isEmpty()) {
            message.append(Component.literal("\n- None").withStyle(s -> s.withColor(0xD4D4D4)));
        }
        for (Entry e : members) {
            message.append(entryLine(e));
        }

        source.sendSuccess(() -> framed(message), false);
        return 1;
    }

    static Component xpBar(Team team) {
        return Component.literal("Lv " + team.level() + " ")
                .append(ProgressBar.render(team.levelProgress(), 20, 0x55FF55))
                .append(Component.literal(" " + (int) (team.levelProgress() * 100) + "%").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal(" (" + team.currentLevelXp() + "/" + team.levelXpNeeded() + " XP)").withStyle(s -> s.withColor(0xD4D4D4)));
    }

    private static int pxWidth(String text) {
        int width = 0;
        for (char c : text.toCharArray()) {
            width += switch (c) {
                case 'i', '!', '.', ',', ':', ';', '|' -> 2;
                case '\'', 'l' -> 3;
                case ' ', 'I', 't', '[', ']', '(', ')', '*' -> 4;
                case 'f', 'k', '<', '>' -> 5;
                default -> 6;
            };
        }
        return width;
    }

    public static Component centered(Component line, int boldChars) {
        int pad = (320 - pxWidth(line.getString()) - boldChars) / 2 / 4;
        return Component.literal(" ".repeat(Math.max(pad, 0))).append(line);
    }

    private static void notifyTeam(MinecraftServer server, Team team, UUID except, Component message) {
        for (UUID uuid : team.members()) {
            if (uuid.equals(except)) continue;
            ServerPlayer member = server.getPlayerList().getPlayer(uuid);
            if (member != null) {
                member.sendSystemMessage(framed(message));
            }
        }
    }

    private static Component membershipMessage(Team team, ServerPlayer player, String action) {
        return Component.empty()
                .append(Component.literal(player.getName().getString())
                        .withStyle(s -> s.withColor(team.color())))
                .append(Component.literal(" " + action + " the team.")
                        .withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4))));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        List<Team> teams = TeamData.get(server).all();

        if (teams.isEmpty()) {
            return succeed(source, "There are no teams yet. Create one with /teams create.");
        }

        MutableComponent message = Component.empty()
                .append(Component.literal(">> ").withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4))))
                .append(Component.literal("Teams [" + teams.size() + "]")
                        .withStyle(s -> s.withColor(TextColor.fromRgb(0xFFAA00)).withBold(true)))
                .append(Component.literal(" <<").withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4))));

        for (Team team : teams) {
            int total = team.members().size();

            message.append(Component.literal("\n- ").withStyle(s -> s.withColor(TextColor.fromRgb(0xD4D4D4))));
            team.tagComponent().ifPresent(tag -> message.append(tag).append(" "));
            message.append(Component.literal(team.name())
                            .withStyle(s -> s.withColor(team.color())
                                    .withClickEvent(new ClickEvent.RunCommand("/teams info " + team.name()))))
                    .append(Component.literal(" [" + total + "/" + team.memberCap() + "]"))
                    .append(Component.literal(" Lv " + team.level() + " (" + team.xp() + " XP)").withStyle(s -> s.withColor(0xD4D4D4)));
        }

        source.sendSuccess(() -> framed(message), false);
        return 1;
    }

    public static int friendlyFire(CommandContext<CommandSourceStack> ctx, boolean enabled) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team = data.teamOf(player).orElse(null);
        if (team == null) {
            return fail(source, "You're not on a team.");
        }
        if (!team.owner().equals(player)) {
            return fail(source, "Only the team owner can change team settings.");
        }
        String state = enabled ? "enabled" : "disabled";
        if (team.friendlyFire() == enabled) {
            return fail(source, "Friendly fire is already " + state + ".");
        }

        data.setFriendlyFire(team, enabled);
        notifyTeam(server, team, player, Component.literal("Friendly fire was " + state + " for your team.").withStyle(s -> s.withColor(0xD4D4D4)));
        return succeed(source, "Friendly fire " + state + ".");
    }

    private static int settings(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        TeamData data = TeamData.get(source.getServer());

        Team team = data.teamOf(source.getPlayerOrException().getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You're not on a team.");
        }

        MutableComponent message = Component.empty()
                .append(Component.literal(">> ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal("Team Settings").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(Component.literal(" <<\n").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal("Tag: ").withStyle(s -> s.withColor(0xFFAA00)))
                .append(team.tagComponent().orElse(Component.literal("None").withStyle(s -> s.withColor(0xD4D4D4))))
                .append(Component.literal("\nFriendly fire: ").withStyle(s -> s.withColor(0xFFAA00)))
                .append(team.friendlyFire()
                    ? Component.literal("Enabled").withStyle(s -> s.withColor(0x55FF55)) : Component.literal("Disabled").withStyle(s -> s.withColor(0xFF5555)));

        source.sendSuccess(() -> framed(message), false);
        return 1;
    }

    private static int chat(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer self = source.getPlayerOrException();

        if (TeamData.get(source.getServer()).teamOf(self.getUUID()).isEmpty()) {
            return fail(source, "You're not on a team.");
        }

        TeamChat.sendToTeam(self, StringArgumentType.getString(ctx, "message"));
        return 1;
    }

    public static Component framed(Component body) {
        return Component.empty()
                .append(Component.literal("-".repeat(320 / 6)).withStyle(s -> s.withColor(0x555555)))
                .append("\n")
                .append(body);
    }

    private static int adminAdjust(CommandContext<CommandSourceStack> ctx, boolean set, boolean levels) {
        CommandSourceStack source = ctx.getSource();
        TeamData data = TeamData.get(source.getServer());
        String name = StringArgumentType.getString(ctx, "team");
        int amount = IntegerArgumentType.getInteger(ctx, "amount");

        Team team = data.find(name).orElse(null);
        if (team == null) {
            return fail(source, "There's no team named " + name + ".");
        }
        if (set && amount < 0) {
            return fail(source, "You can't set a negative amount.");
        }

        int newXp;
        if (levels) {
            int level = set ? amount : team.level() + amount;
            newXp = Team.xpForLevel(Math.max(level, 1));
        } else {
            newXp = set ? amount : Math.clamp((long) team.xp() + amount, 0, Integer.MAX_VALUE);
        }
        data.setXp(team, newXp);

        Team updated = data.find(name).orElseThrow();
        TeamLevelUps.announce(source.getServer(), updated, team.level(), updated.level());
        return succeed(source, updated.name() + " is now level " + updated.level() + " with " + updated.xp() + " XP.");
    }

    private static int adminQuery(CommandContext<CommandSourceStack> ctx, boolean levels) {
        CommandSourceStack source = ctx.getSource();
        String name = StringArgumentType.getString(ctx, "team");
        Team team = TeamData.get(source.getServer()).find(name).orElse(null);
        if (team == null) {
            return fail(source, "There's no team named " + name + ".");
        }

        int value = levels ? team.level() : team.xp();
        succeed(source, team.name() + " has " + value + (levels ? " levels." : " XP."));
        return value;
    }

    private static int quests(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();

        Team team = TeamData.get(server).teamOf(source.getPlayerOrException().getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You're not on a team.");
        }

        source.sendSuccess(() -> framed(TeamQuests.summary(server, team)), false);
        return 1;
    }

    private static int menu(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return TeamDialogs.home(ctx.getSource());
    }

    private static List<String> pendingNames(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return List.of();
        }
        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        return team == null ? List.of() : TeamInvites.sent(team.name()).stream().map(TeamInvites.Invite::inviteeName).toList();
    }

    private static Component inviteButtons(String team) {
        return Component.empty()
                .append(Component.literal("[Accept]").withStyle(s -> s.withColor(0x55FF55).withClickEvent(new ClickEvent.RunCommand("/teams join " + team))))
                .append(" ")
                .append(Component.literal("[Decline]").withStyle(s -> s.withColor(0xFF5555).withClickEvent(new ClickEvent.RunCommand("/teams decline " + team))));
    }

    private static int invite(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer self = source.getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        MinecraftServer server = source.getServer();
        TeamData data = TeamData.get(server);

        Team team = data.teamOf(self.getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }
        if (!team.owner().equals(self.getUUID())) {
            return fail(source, "Only the team owner can send invites.");
        }
        if (target.getUUID().equals(self.getUUID())) {
            return fail(source, "You can't invite yourself.");
        }
        if (data.teamOf(target.getUUID()).isPresent()) {
            return fail(source, target.getName().getString() + " is already on a team.");
        }
        if (team.isFull()) {
            return fail(source, team.name() + " is full (" + team.members().size() + "/" + team.memberCap() + ").");
        }

        TeamInvites.send(team.name(), self, target);
        target.sendSystemMessage(framed(Component.empty()
                .append(Component.literal(self.getName().getString()).withStyle(s -> s.withColor(0xFFFFFF)))
                .append(Component.literal(" invited you to join ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal(team.name()).withStyle(s -> s.withColor(team.color()).withBold(true)))
                .append(Component.literal(". ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(inviteButtons(team.name()))));
        notifyTeam(server, team, self.getUUID(), Component.literal(self.getName().getString() + " invited " + target.getName().getString() + ".").withStyle(s -> s.withColor(0xD4D4D4)));
        return succeed(source, "Invited " + target.getName().getString() + " to " + team.name() + ". It expires in 5 minutes.");
    }

    private static int uninvite(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        String name = StringArgumentType.getString(ctx, "player");

        Team team = TeamData.get(source.getServer()).teamOf(player).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }
        if (!team.owner().equals(player)) {
            return fail(source, "Only the team owner can cancel invites.");
        }
        if (!TeamInvites.revoke(team.name(), name)) {
            return fail(source, "There's no pending invite for " + name + ".");
        }
        return succeed(source, "Cancelled the invite for " + name + ".");
    }

    private static int decline(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        String name = StringArgumentType.getString(ctx, "name");

        if (!TeamInvites.has(player, name)) {
            return fail(source, "You don't have an invite to " + name + ".");
        }
        TeamInvites.remove(player, name);
        return succeed(source, "Declined the invite to " + name + ".");
    }

    private static int invites(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        List<TeamInvites.Invite> received = TeamInvites.received(source.getPlayerOrException().getUUID());
        if (received.isEmpty()) {
            return succeed(source, "You have no pending invites.");
        }

        MutableComponent message = Component.empty()
                .append(Component.literal(">> ").withStyle(s -> s.withColor(0xD4D4D4)))
                .append(Component.literal("Invites [" + received.size() + "]").withStyle(s -> s.withColor(0xFFAA00).withBold(true)))
                .append(Component.literal(" <<").withStyle(s -> s.withColor(0xD4D4D4)));
        for (TeamInvites.Invite invite : received) {
            message.append(Component.literal("\n- " + invite.team() + " from " + invite.inviterName() + " ").withStyle(s -> s.withColor(0xD4D4D4)))
                    .append(inviteButtons(invite.team()));
        }
        source.sendSuccess(() -> framed(message), false);
        return 1;
    }

    private static List<String> teammateNames(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return List.of();
        }
        MinecraftServer server = source.getServer();
        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        return team == null ? List.of() : team.members().stream()
                .filter(uuid -> !uuid.equals(player.getUUID()))
                .map(uuid -> nameOf(server, uuid))
                .toList();
    }

    private static int compass(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        String name = StringArgumentType.getString(ctx, "player");

        Team team = TeamData.get(server).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }
        UUID target = team.members().stream()
                .filter(uuid -> !uuid.equals(player.getUUID()) && nameOf(server, uuid).equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
        if (target == null) {
            return fail(source, name + " isn't your teammate.");
        }
        if (!TeammateLocator.give(player, target, nameOf(server, target))) {
            return fail(source, "Your inventory is full.");
        }
        return succeed(source, "The compass for " + nameOf(server, target) + " is in your inventory.");
    }

    private static int vault(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();

        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }

        TeamVaultData.get(source.getServer()).open(player, team);
        return 1;
    }

    private static int reinforce(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();

        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }

        Reinforcements.Result result = Reinforcements.reinforce(player, team);
        return result.ok() ? succeed(source, result.message()) : fail(source, result.message());
    }

    private static int unreinforce(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();

        Team team = TeamData.get(source.getServer()).teamOf(player.getUUID()).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }

        Reinforcements.Result result = Reinforcements.unreinforce(player, team);
        return result.ok() ? succeed(source, result.message()) : fail(source, result.message());
    }

    static int succeed(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }
}