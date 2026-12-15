package net.sabio.neudic_teams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public final class TeamCommands {
    private static final List<String> COLORS = List.of(
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold",
            "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"
    );

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("teams")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(TeamCommands::create)))
                .then(Commands.literal("join")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        TeamData.get(ctx.getSource().getServer()).names(), builder))
                                .executes(TeamCommands::join)))
                .then(Commands.literal("leave")
                        .executes(TeamCommands::leave))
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
                                                StringArgumentType.getString(ctx, "color")))))));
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
        return succeed(source, "Created team " + name + ".");
    }

    private static int join(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        String name = StringArgumentType.getString(ctx, "name");
        TeamData data = TeamData.get(source.getServer());

        if (data.teamOf(player).isPresent()) {
            return fail(source, "Leave your current team first.");
        }
        Team team = data.find(name).orElse(null);
        if (team == null) {
            return fail(source, "The team " + name + " does not exist.");
        }

        data.join(team, player);
        refreshTabList(source.getServer());
        return succeed(source, "Joined team " + team.name() + ".");
    }

    private static int leave(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        TeamData data = TeamData.get(source.getServer());

        Team team = data.teamOf(player).orElse(null);
        if (team == null) {
            return fail(source, "You aren't on a team.");
        }

        data.leave(team, player);
        refreshTabList(source.getServer());
        return succeed(source, "Left team " + team.name() + ".");
    }

    private static int succeed(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }
}
