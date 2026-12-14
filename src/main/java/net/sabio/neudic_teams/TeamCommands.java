package net.sabio.neudic_teams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public final class TeamCommands {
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
                        .executes(TeamCommands::leave)));
    }

    private static int create(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        UUID player = source.getPlayerOrException().getUUID();
        String name = StringArgumentType.getString(ctx, "name");
        TeamData data = TeamData.get(source.getServer());

        if (name.length() > 16) {
            return fail(source, "Team names can only have up to 16 characters!");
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
